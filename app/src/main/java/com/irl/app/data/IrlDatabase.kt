package com.irl.app.data

import androidx.room.Dao
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [DailyUsage::class, Task::class, WeeklyEvaluation::class, RewardTransaction::class,
        Achievement::class, UnlockedReward::class, WorldAnchor::class, HourlyRhythm::class,
        AwarenessFeedback::class],
    version = 4,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
internal abstract class IrlDatabase : RoomDatabase() {
    abstract fun records(): IrlDao
}

internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `world_anchors` (`id` TEXT NOT NULL, `label` TEXT NOT NULL, `triggerKind` TEXT NOT NULL, `spaceId` TEXT NOT NULL, `taskTitle` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `lastTriggeredAt` INTEGER NOT NULL, `triggerCount` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `hourly_rhythm` (`date` TEXT NOT NULL, `hour` INTEGER NOT NULL, `zoneId` TEXT NOT NULL, `exclusionRevision` INTEGER NOT NULL, `activeMillis` INTEGER NOT NULL, `eligibleMillis` INTEGER NOT NULL, `emptyPickupCount` INTEGER NOT NULL, `scrollBoutCount` INTEGER NOT NULL, `hopCount` INTEGER NOT NULL, `longestSocialStreakMillis` INTEGER NOT NULL, `reconciledAt` INTEGER NOT NULL, PRIMARY KEY(`date`, `hour`, `zoneId`, `exclusionRevision`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `awareness_feedback` (`id` TEXT NOT NULL, `patternKind` TEXT NOT NULL, `variantKey` TEXT NOT NULL, `helpful` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE weekly_evaluations ADD COLUMN rankGoalPointAwarded INTEGER")
        db.execSQL(
            """UPDATE weekly_evaluations
                SET rankGoalPointAwarded = CASE WHEN
                    isValid = 1
                    AND date(periodEnd) = date(periodStart, '+6 days')
                    AND zoneId IS NOT NULL
                    AND exclusionRevision IS NOT NULL
                    AND currentMillis IS NOT NULL
                    AND currentMillis >= 0
                    AND (
                        SELECT COUNT(*) = 7
                            AND COUNT(DISTINCT goalMinutes) = 1
                            AND SUM(eligibleMillis) = weekly_evaluations.currentMillis
                            AND SUM(CASE WHEN eligibleMillis <= goalMinutes * 60000 THEN 1 ELSE 0 END) >= 5
                        FROM daily_usage
                        WHERE daily_usage.date BETWEEN weekly_evaluations.periodStart AND weekly_evaluations.periodEnd
                            AND daily_usage.isComplete = 1
                            AND daily_usage.zoneId = weekly_evaluations.zoneId
                            AND daily_usage.exclusionRevision = weekly_evaluations.exclusionRevision
                            AND daily_usage.goalMinutes IS NOT NULL
                    )
                    THEN 1 ELSE 0 END""",
        )
        val invalidWeeks = mutableSetOf<String>()
        db.query(
            """SELECT week.periodStart, day.date, day.totalMillis, day.eligibleMillis, day.zoneId
                FROM weekly_evaluations week JOIN daily_usage day
                    ON day.date BETWEEN week.periodStart AND week.periodEnd
                WHERE week.rankGoalPointAwarded = 1""".trimIndent(),
        ).use { rows ->
            while (rows.moveToNext()) {
                val day = DailyUsage(rows.getString(1), rows.getLong(2), rows.getLong(3), true, 0L, rows.getString(4))
                if (!RewardRules.validDay(day)) invalidWeeks += rows.getString(0)
            }
        }
        for (start in invalidWeeks) {
            db.execSQL("UPDATE weekly_evaluations SET rankGoalPointAwarded = 0 WHERE periodStart = ?", arrayOf(start))
        }
    }
}

internal val ALL_IRL_MIGRATIONS = arrayOf(MIGRATION_2_3, MIGRATION_3_4)

@Dao
internal interface IrlDao {
    @Query("SELECT * FROM daily_usage ORDER BY date")
    fun observeUsage(): Flow<List<DailyUsage>>

    @Query("SELECT * FROM daily_usage ORDER BY date")
    suspend fun usage(): List<DailyUsage>

    @Query("SELECT * FROM daily_usage WHERE date IN (:dates)")
    suspend fun usageByDate(dates: List<String>): List<DailyUsage>

    @Query("SELECT * FROM daily_usage WHERE date >= :startDate ORDER BY date")
    suspend fun usageSince(startDate: String): List<DailyUsage>

    @Upsert
    suspend fun upsertUsage(days: List<DailyUsage>)

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC, id")
    fun observeTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC, id")
    suspend fun tasks(): List<Task>

    @Query("""SELECT * FROM tasks WHERE status IN ('ACTIVE','ELAPSED','PAUSED')
        ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'ELAPSED' THEN 1 ELSE 2 END,
        dueAt, createdAt DESC, id LIMIT 1""")
    suspend fun widgetTask(): Task?

    @Query("""SELECT * FROM tasks WHERE status IN ('ACTIVE','ELAPSED','PAUSED','DRAFT')
        ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'ELAPSED' THEN 1 WHEN 'PAUSED' THEN 2 ELSE 3 END,
        dueAt, createdAt DESC, id LIMIT 4""")
    suspend fun widgetTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun task(id: String): Task?

    @Insert
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id AND status IN ('COMPLETED', 'CANCELLED')")
    suspend fun deleteTask(id: String): Int

    @Query("SELECT * FROM weekly_evaluations ORDER BY periodStart DESC")
    suspend fun evaluations(): List<WeeklyEvaluation>

    @Query("SELECT * FROM weekly_evaluations WHERE isValid = 1 AND periodEnd < :today ORDER BY periodEnd DESC LIMIT 1")
    suspend fun latestWidgetWeek(today: String): WeeklyEvaluation?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvaluation(evaluation: WeeklyEvaluation): Long

    @Query("SELECT * FROM reward_transactions ORDER BY timestamp DESC, id")
    suspend fun transactions(): List<RewardTransaction>

    @Query("SELECT COALESCE(SUM(xpDelta), 0) FROM reward_transactions")
    suspend fun balance(): Int

    @Insert
    suspend fun insertTransaction(transaction: RewardTransaction)

    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC, id")
    suspend fun achievements(): List<Achievement>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(achievement: Achievement)

    @Query("SELECT * FROM unlocked_rewards ORDER BY unlockedAt DESC, id")
    suspend fun unlockedRewards(): List<UnlockedReward>

    @Query("SELECT EXISTS(SELECT 1 FROM unlocked_rewards WHERE id = :id)")
    suspend fun isUnlocked(id: String): Boolean

    @Insert
    suspend fun insertUnlockedReward(reward: UnlockedReward)

    @Query("SELECT * FROM world_anchors ORDER BY createdAt DESC, id")
    fun observeAnchors(): Flow<List<WorldAnchor>>

    @Query("SELECT * FROM world_anchors ORDER BY createdAt DESC, id")
    suspend fun anchors(): List<WorldAnchor>

    @Query("SELECT * FROM world_anchors WHERE id = :id")
    suspend fun anchor(id: String): WorldAnchor?

    @Upsert
    suspend fun upsertAnchor(anchor: WorldAnchor)

    @Query("DELETE FROM world_anchors WHERE id = :id")
    suspend fun deleteAnchor(id: String): Int

    @Query("SELECT * FROM hourly_rhythm ORDER BY date, hour")
    fun observeHourlyRhythm(): Flow<List<HourlyRhythm>>

    @Query("SELECT * FROM hourly_rhythm ORDER BY date, hour")
    suspend fun hourlyRhythm(): List<HourlyRhythm>

    @Query("SELECT * FROM hourly_rhythm WHERE date = :date ORDER BY hour")
    suspend fun hourlyRhythmForDate(date: String): List<HourlyRhythm>

    @Query("SELECT * FROM hourly_rhythm WHERE date BETWEEN :startDate AND :endDate ORDER BY date, hour")
    suspend fun hourlyRhythmBetween(startDate: String, endDate: String): List<HourlyRhythm>

    @Upsert
    suspend fun upsertHourlyRhythm(rows: List<HourlyRhythm>)

    @Query("DELETE FROM hourly_rhythm WHERE date = :date AND zoneId = :zoneId AND exclusionRevision = :exclusionRevision")
    suspend fun clearHourlyRhythmForScope(date: String, zoneId: String, exclusionRevision: Long)

    @Query("SELECT * FROM awareness_feedback ORDER BY createdAt DESC, id")
    fun observeAwarenessFeedback(): Flow<List<AwarenessFeedback>>

    @Query("SELECT * FROM awareness_feedback ORDER BY createdAt DESC, id")
    suspend fun awarenessFeedback(): List<AwarenessFeedback>

    @Upsert
    suspend fun upsertAwarenessFeedback(feedback: AwarenessFeedback)

    @Query("DELETE FROM daily_usage")
    suspend fun clearUsage()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM weekly_evaluations")
    suspend fun clearEvaluations()

    @Query("DELETE FROM reward_transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM unlocked_rewards")
    suspend fun clearUnlockedRewards()

    @Query("DELETE FROM world_anchors")
    suspend fun clearAnchors()

    @Query("DELETE FROM hourly_rhythm")
    suspend fun clearHourlyRhythm()

    @Query("DELETE FROM awareness_feedback")
    suspend fun clearAwarenessFeedback()
}
