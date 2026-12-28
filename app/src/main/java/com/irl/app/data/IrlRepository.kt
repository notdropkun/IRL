package com.irl.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.withTransaction
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.irlPreferences by preferencesDataStore(
    name = "irl_preferences",
    produceMigrations = {
        listOf(
            SettingsStore.awarenessMigration,
            SettingsStore.allFeaturesOnV1Migration,
            SettingsStore.polishDefaultsV1Migration,
        )
    },
)

class IrlRepository internal constructor(
    private val database: IrlDatabase,
    private val preferences: DataStore<Preferences>,
    private val clock: Clock,
) {
    constructor(context: Context, clock: Clock = Clock.systemUTC()) : this(
        Room.databaseBuilder(context.applicationContext, IrlDatabase::class.java, "irl.db")
            .addMigrations(*ALL_IRL_MIGRATIONS)
            .build(),
        context.applicationContext.irlPreferences,
        clock,
    )

    private val dao = database.records()
    private val writes = Mutex()

    val settings: Flow<IrlSettings> = preferences.data.map(SettingsStore::read).distinctUntilChanged()
    val tasks: Flow<List<Task>> = dao.observeTasks().distinctUntilChanged()
    val dailyUsage: Flow<List<DailyUsage>> = dao.observeUsage()
        .map { days -> days.filter(RewardRules::validDay) }.distinctUntilChanged()
    internal suspend fun storedUsageOnDates(dates: List<String>): List<DailyUsage> = dao.usageByDate(dates)
    internal suspend fun usageOnDates(dates: List<String>): List<DailyUsage> =
        storedUsageOnDates(dates).filter(RewardRules::validDay)
    internal suspend fun invalidDailyUsage(): List<DailyUsage> = dao.usage().filterNot(RewardRules::validDay)
    val rewards: Flow<RewardState> = database.invalidationTracker
        .createFlow("weekly_evaluations", "reward_transactions", "achievements", "unlocked_rewards")
        .map { database.withTransaction { rewardSnapshot() } }
        .distinctUntilChanged()
    val anchors: Flow<List<WorldAnchor>> = dao.observeAnchors().distinctUntilChanged()
    val hourlyRhythm: Flow<List<HourlyRhythm>> = dao.observeHourlyRhythm().distinctUntilChanged()
    val awarenessFeedback: Flow<List<AwarenessFeedback>> = dao.observeAwarenessFeedback().distinctUntilChanged()

    suspend fun settingsSnapshot(): IrlSettings = settings.first()

    suspend fun updateSettings(transform: (IrlSettings) -> IrlSettings) {
        writes.withLock {
            preferences.edit { values ->
                val previous = SettingsStore.read(values)
                SettingsStore.write(values, previous, transform(previous), clock.millis())
            }
        }
    }

    suspend fun replaceDailyUsage(days: List<DailyUsage>) {
        val supplied = days.filter(RewardRules::validDay)
            .groupBy { it.date }
            .values
            .map { candidates -> candidates.maxBy(DailyUsage::reconciledAt) }
        if (supplied.isEmpty()) return
        write {
            supplied.chunked(500).forEach { batch ->
                val existing = dao.usageByDate(batch.map(DailyUsage::date)).associateBy(DailyUsage::date)
                val refreshed = batch.filter { day ->
                    existing[day.date]?.let { day.reconciledAt >= it.reconciledAt } ?: true
                }
                if (refreshed.isNotEmpty()) dao.upsertUsage(refreshed)
            }
        }
    }

    suspend fun createDraft(title: String): Task? = write {
        TaskRules.draft(title, UUID.randomUUID().toString(), clock.millis())?.also { dao.insertTask(it) }
    }

    internal suspend fun createNotificationDraft(id: String, title: String): Task? = write {
        val existing = dao.task(id)
        if (existing != null) return@write existing.takeIf { it.status == TaskStatus.DRAFT }
        TaskRules.draft(title, id, clock.millis())?.also { dao.insertTask(it) }
    }

    suspend fun createTask(title: String, minutes: Int): Task? = write {
        TaskRules.newTask(title, UUID.randomUUID().toString(), minutes, clock.millis())?.also { dao.insertTask(it) }
    }

    suspend fun getTask(id: String): Task? = dao.task(id)

    internal suspend fun widgetTask() = dao.widgetTask()
    internal suspend fun widgetTasks() = dao.widgetTasks()
    internal suspend fun widgetDays(today: LocalDate) = usageOnDates(listOf(today.toString(), today.minusDays(1).toString()))
    internal suspend fun widgetHeatmapDays(today: LocalDate, count: Int = 70) =
        dao.usageSince(today.minusDays((count - 1).coerceAtLeast(0).toLong()).toString()).filter(RewardRules::validDay)
    internal suspend fun widgetWeek(today: LocalDate) = dao.latestWidgetWeek(today.toString())

    suspend fun startDraft(id: String, minutes: Int): Task? = changeTask(id) {
        TaskRules.startDraft(it, minutes, clock.millis())
    }

    suspend fun editTask(id: String, title: String, minutes: Int? = null): Task? = changeTask(id) {
        TaskRules.edit(it, title, minutes, clock.millis())
    }

    suspend fun completeTask(id: String): Task? = write {
        val completed = dao.task(id)?.let { TaskRules.complete(it, clock.millis()) }?.also {
            dao.updateTask(it)
        }
        if (completed != null) syncRioMilestonesInWrite()
        completed
    }

    suspend fun pauseTask(id: String): Task? = changeTask(id) { TaskRules.pause(it, clock.millis()) }

    suspend fun resumeTask(id: String): Task? = changeTask(id) { TaskRules.resume(it, clock.millis()) }

    suspend fun cancelTask(id: String): Task? = changeTask(id, TaskRules::cancel)

    suspend fun extendTask(id: String, minutes: Int): Task? = changeTask(id) {
        TaskRules.extend(it, minutes, clock.millis())
    }

    suspend fun expireTask(id: String): Task? = changeTask(id) { TaskRules.expire(it, clock.millis()) }

    suspend fun markTaskDismissed(id: String, activeCard: Boolean = false): Task? =
        changeTask(id) { TaskRules.dismiss(it, clock.millis(), activeCard) }

    internal suspend fun restoreActiveTaskNotice(id: String): Task? =
        changeTask(id) { TaskRules.restoreActiveNotice(it, clock.millis()) }

    suspend fun markTaskFollowUpSent(id: String): Task? = changeTask(id) {
        TaskRules.markFollowUpSent(it, clock.millis())
    }

    suspend fun deleteTask(id: String): Boolean = write { dao.deleteTask(id) == 1 }

    suspend fun anchorsList(): List<WorldAnchor> = dao.anchors()

    suspend fun getAnchor(id: String): WorldAnchor? = dao.anchor(id)

    suspend fun saveAnchor(anchor: WorldAnchor): WorldAnchor? {
        val cleanLabel = anchor.label.trim().take(40)
        if (cleanLabel.isEmpty() || anchor.id.isBlank()) return null
        val sanitized = anchor.copy(
            label = cleanLabel,
            spaceId = IrlSpace.fromId(anchor.spaceId).id,
            taskTitle = anchor.taskTitle.trim().take(120),
            durationMinutes = anchor.durationMinutes.coerceIn(1, 1_440),
        )
        return write {
            dao.upsertAnchor(sanitized)
            sanitized
        }
    }

    suspend fun deleteAnchor(id: String): Boolean = write { dao.deleteAnchor(id) == 1 }

    suspend fun recordAnchorTrigger(id: String, now: Long = clock.millis()): WorldAnchor? = write {
        val existing = dao.anchor(id) ?: return@write null
        val updated = existing.copy(lastTriggeredAt = now, triggerCount = existing.triggerCount + 1)
        dao.upsertAnchor(updated)
        syncRioMilestonesInWrite()
        updated
    }

    suspend fun syncRioMilestones(): Set<String> = write { syncRioMilestonesInWrite() }

    suspend fun replaceHourlyRhythm(
        date: String,
        zoneId: String,
        exclusionRevision: Long,
        rows: List<HourlyRhythm>,
    ) {
        val valid = rows.filter {
            it.date == date && it.zoneId == zoneId && it.exclusionRevision == exclusionRevision && it.hour in 0..23
        }
        write {
            dao.clearHourlyRhythmForScope(date, zoneId, exclusionRevision)
            if (valid.isNotEmpty()) dao.upsertHourlyRhythm(valid)
        }
    }

    suspend fun hourlyRhythmForDate(date: String): List<HourlyRhythm> = dao.hourlyRhythmForDate(date)

    suspend fun hourlyRhythmBetween(startDate: String, endDate: String): List<HourlyRhythm> =
        dao.hourlyRhythmBetween(startDate, endDate)

    suspend fun recordAwarenessFeedback(
        patternKind: String,
        variantKey: String,
        helpful: Boolean,
        now: Long = clock.millis(),
    ): AwarenessFeedback {
        val entry = AwarenessFeedback(
            id = UUID.randomUUID().toString(),
            patternKind = patternKind,
            variantKey = variantKey,
            helpful = if (helpful) 1 else -1,
            createdAt = now,
        )
        write { dao.upsertAwarenessFeedback(entry) }
        return entry
    }

    suspend fun awarenessFeedbackSnapshot(): List<AwarenessFeedback> = dao.awarenessFeedback()

    internal suspend fun <T> withAnchorTransition(
        action: suspend (
            settings: IrlSettings,
            updateSettings: suspend ((IrlSettings) -> IrlSettings) -> IrlSettings,
            dao: IrlDao,
            now: Long,
        ) -> T,
    ): T = writes.withLock {
        val now = clock.millis()
        database.withTransaction {
            var current = settings.first()
            action(
                current,
                { transform ->
                    preferences.edit { values ->
                        val previous = SettingsStore.read(values)
                        current = transform(previous)
                        SettingsStore.write(values, previous, current, now)
                    }
                    current
                },
                dao,
                now,
            )
        }
    }

    suspend fun evaluateWeeks(today: LocalDate): List<WeeklyEvaluation> = write {
        val now = clock.millis()
        val pending = RewardRules.pendingWeeks(dao.usage(), dao.evaluations(), today)
        val persisted = pending.filter { week ->
            if (dao.insertEvaluation(week) == -1L) return@filter false
            if (week.xpAwarded > 0) {
                dao.insertTransaction(
                    RewardTransaction(
                        id = "week:${week.periodStart}",
                        xpDelta = week.xpAwarded,
                        type = RewardTransactionType.WEEKLY_AWARD,
                        relatedId = week.periodStart,
                        timestamp = now,
                    ),
                )
            }
            week.achievementId?.let { dao.insertAchievement(Achievement(it, now, week.periodStart)) }
            if (week.maintainedGoal && week.achievementId != RewardCatalog.STEADY_PACE) {
                dao.insertAchievement(Achievement(RewardCatalog.STEADY_PACE, now, week.periodStart))
            }
            true
        }
        if (persisted.isNotEmpty()) syncRioMilestonesInWrite()
        persisted
    }

    suspend fun redeemReward(id: String): Boolean = write {
        val reward = RewardCatalog.items.firstOrNull { it.id == id } ?: return@write false
        if (dao.isUnlocked(id) || dao.balance() < reward.priceXp) return@write false
        val now = clock.millis()
        dao.insertUnlockedReward(UnlockedReward(id, now))
        dao.insertTransaction(
            RewardTransaction("reward:$id", -reward.priceXp, RewardTransactionType.COSMETIC_UNLOCK, id, now),
        )
        true
    }

    suspend fun applyDisciplinePenalty(amountXp: Int = 50, relatedId: String = "reels_override"): Boolean = write {
        val penalty = amountXp.coerceAtLeast(1)
        val now = clock.millis()
        dao.insertTransaction(
            RewardTransaction(
                id = "penalty:${UUID.randomUUID()}",
                xpDelta = -penalty,
                type = RewardTransactionType.DISCIPLINE_PENALTY,
                relatedId = relatedId,
                timestamp = now,
            ),
        )
        syncRioMilestonesInWrite()
        true
    }

    suspend fun reset() = writes.withLock {
        // Finish the requested wipe even if the screen that initiated it goes away.
        withContext(NonCancellable) {
            database.withTransaction {
                dao.clearUsage()
                dao.clearTasks()
                dao.clearEvaluations()
                dao.clearTransactions()
                dao.clearAchievements()
                dao.clearUnlockedRewards()
                dao.clearAnchors()
                dao.clearHourlyRhythm()
                dao.clearAwarenessFeedback()
            }
            preferences.edit { it.clear() }
            Unit
        }
    }

    suspend fun exportJson(): String = writes.withLock {
        val currentSettings = settingsSnapshot()
        database.withTransaction {
            LocalExport.encode(
                now = clock.millis(),
                settings = currentSettings,
                usage = dao.usage(),
                tasks = dao.tasks(),
                rewards = rewardSnapshot(),
                transactions = dao.transactions(),
                anchors = dao.anchors(),
                hourlyRhythm = dao.hourlyRhythm(),
                awarenessFeedback = dao.awarenessFeedback(),
            )
        }
    }

    private suspend fun rewardSnapshot(): RewardState {
        val transactions = dao.transactions()
        val penaltyXp = transactions
            .filter { it.type == RewardTransactionType.DISCIPLINE_PENALTY }
            .sumOf { (-it.xpDelta).coerceAtLeast(0) }
        return RewardState(
            balanceXp = dao.balance(),
            evaluations = dao.evaluations(),
            achievements = dao.achievements(),
            unlocked = dao.unlockedRewards(),
            penaltyXp = penaltyXp,
        )
    }

    private suspend fun changeTask(id: String, change: (Task) -> Task?): Task? = write {
        dao.task(id)?.let(change)?.also { dao.updateTask(it) }
    }

    private suspend fun syncRioMilestonesInWrite(): Set<String> {
        val completedTasks = dao.tasks().count { it.status == TaskStatus.COMPLETED }
        val anchorTriggers = dao.anchors().sumOf { it.triggerCount.coerceAtLeast(0) }
        val evaluations = dao.evaluations()
        val completeWeeks = evaluations.count { it.isValid }
        val today = Instant.ofEpochMilli(clock.millis()).atZone(ZoneId.systemDefault()).toLocalDate()
        val dailyXpNet = DailyXpRules.compute(dao.usage(), today).allTimeNetXp
        val penaltyXp = dao.transactions()
            .filter { it.type == RewardTransactionType.DISCIPLINE_PENALTY }
            .sumOf { (-it.xpDelta).coerceAtLeast(0) }
        val rankPoints = RankRules.summarize(evaluations, dailyXpNet, disciplinePenaltyXp = penaltyXp).points
        var updatedSet = emptySet<String>()
        preferences.edit { values ->
            val previous = SettingsStore.read(values)
            updatedSet = RioMilestones.resolveUnlocked(
                existing = previous.unlockedRioMilestones,
                completedTasks = completedTasks,
                anchorTriggers = anchorTriggers,
                completeWeeks = completeWeeks,
                rankPoints = rankPoints,
            )
            if (updatedSet != previous.unlockedRioMilestones) {
                SettingsStore.write(
                    values,
                    previous,
                    previous.copy(unlockedRioMilestones = updatedSet),
                    clock.millis(),
                )
            }
        }
        return updatedSet
    }

    private suspend fun <T> write(action: suspend () -> T): T =
        writes.withLock { database.withTransaction { action() } }
}
