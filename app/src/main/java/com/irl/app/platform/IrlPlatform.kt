package com.irl.app.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.irl.app.VariantFeatures
import com.irl.app.widget.IrlWidgets
import com.irl.app.widget.WidgetKind
import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlRepository
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.LauncherStyle
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardRules
import com.irl.app.data.Task
import com.irl.app.data.TaskRules
import com.irl.app.data.TaskStatus
import com.irl.app.data.USAGE_RECONCILIATION_LOOKBACK_DAYS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

interface PlatformOwner {
    val platform: IrlPlatform
}

class IrlPlatform internal constructor(
    context: Context,
    private val repository: IrlRepository,
    private val clock: Clock,
    private val usage: UsageSource,
    private val metadata: DataStore<Preferences>,
) {
    constructor(context: Context, repository: IrlRepository, clock: Clock = Clock.systemUTC()) : this(
        context, repository, clock, AndroidUsageSource(context.applicationContext),
        context.applicationContext.deliveryPreferences,
    )

    private val app = context.applicationContext
    private val access = AndroidAccess(app)
    private val notifications = IrlNotifications(app, access)
    private val alarmManager = app.getSystemService(AlarmManager::class.java)
    private val lock = Mutex()
    private val mutableMascotEvents = MutableSharedFlow<MascotEvent>(
        replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    /** Non-replaying, one-slot bridge. Consumers must treat events as optional and time limited. */
    val mascotEvents: SharedFlow<MascotEvent> = mutableMascotEvents
    private val toggleEngine = AnchorToggleEngine(repository)
    private val mutableAnchorUndo = MutableStateFlow<AnchorUndoToken?>(null)
    internal val anchorUndo: StateFlow<AnchorUndoToken?> = mutableAnchorUndo.asStateFlow()
    private val scheduled = mutableMapOf<String, AlarmSlot>()
    private val recentCopy = mutableMapOf<Pair<MessageEvent, NotificationPersonality>, ArrayDeque<String>>()
    private val displayListenerRegistered = AtomicBoolean()
    private val awarenessHandler = Handler(Looper.getMainLooper())
    private val awarenessScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var awarenessCallback: Runnable? = null
    private var awarenessAlarmAt: Long? = null
    @Volatile private var awarenessError: String? = null
    private var restoreOverallOnNextSample = true
    private var restoreAppOnNextSample = true

    /** Publish an ephemeral cue only; no persistence, notification, or background work is added. */
    internal fun publishMascotEvent(dialogueId: String) {
        val emittedAt = clock.millis()
        mutableMascotEvents.tryEmit(MascotEvent(dialogueId, emittedAt, emittedAt + MASCOT_EVENT_TTL_MILLIS))
    }

    /** Installed launchable apps for the two app-reminder selection lists. */
    internal fun installedApps(): List<InstalledApp> {
        val packageManager = app.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(query, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != app.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { result ->
                val application = result.activityInfo.applicationInfo
                InstalledApp(
                    packageName = result.activityInfo.packageName,
                    label = result.loadLabel(packageManager).toString(),
                    suggestedSocial = NotificationRouting.isSuggestedSocial(
                        result.activityInfo.packageName, application.category,
                    ),
                )
            }
            .sortedBy { it.label.lowercase(java.util.Locale.getDefault()) }
            .toList()
    }

    fun start() {
        notifications.channels()
        if (displayListenerRegistered.compareAndSet(false, true)) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_DATE_CHANGED)
            }
            // SCREEN_ON/OFF, USER_PRESENT and DATE_CHANGED are protected system broadcasts.
            // Android 14+ drops them for NOT_EXPORTED receivers ("Exported Denial").
            ContextCompat.registerReceiver(app, AwarenessDisplayReceiver(), filter, ContextCompat.RECEIVER_EXPORTED)
        }
        awarenessScope.launch {
            WorkManager.getInstance(app).enqueueUniquePeriodicWork(
                "irl.periodic-reconcile",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ReconcileWorker>(15, TimeUnit.MINUTES).build(),
            )
        }
    }

    suspend fun reconcile() = onPlatform {
        val now = clock.millis()
        val zone = ZoneId.systemDefault()
        val settings = repository.settingsSnapshot()
        refreshTasks(settings, now)
        val date = now.dateIn(zone)
        reconcileAwareness(settings, now, zone, date)
        reconcileWeekly(settings, now, date)
        IrlWidgets.update(app, repository, WidgetKind.DAILY)
        IrlWidgets.update(app, repository, WidgetKind.WEEKLY)
        IrlWidgets.update(app, repository, WidgetKind.HEATMAP)
        IrlWidgets.update(app, repository, WidgetKind.BENTO)
        syncSystemSurfaces(settings)
    }

    internal suspend fun awarenessOpportunity(
        screenOff: Boolean,
        fromAlarm: Boolean,
        localDeadline: Long? = null,
    ) = onPlatform {
        if (localDeadline != null && localDeadline != awarenessAlarmAt) return@onPlatform
        if (fromAlarm && awarenessAlarmAt?.let { it > SystemClock.elapsedRealtime() } == true) return@onPlatform
        if (fromAlarm || localDeadline != null) cancelAwarenessAlarm()
        if (screenOff) {
            cancelAwarenessAlarm()
            notifications.clearApp()
        }
        val now = clock.millis()
        val zone = ZoneId.systemDefault()
        reconcileAwareness(repository.settingsSnapshot(), now, zone, now.dateIn(zone), forceSample = true)
        IrlWidgets.update(app, repository, WidgetKind.DAILY)
        IrlWidgets.update(app, repository, WidgetKind.HEATMAP)
        IrlWidgets.update(app, repository, WidgetKind.BENTO)
    }

    suspend fun refreshTaskNotifications() = onPlatform {
        refreshTasks(repository.settingsSnapshot(), clock.millis())
    }

    suspend fun resetLocalData() = onPlatform {
        val ids = metadata.data.first()[DeliveryKeys.alarmIds].orEmpty() +
            repository.tasks.first().map(Task::id)
        ids.forEach(::cancelAlarm)
        cancelAwarenessAlarm()
        notifications.clearAll()
        recentCopy.clear()
        mutableAnchorUndo.value = null
        repository.reset()
        metadata.edit { it.clear() }
        WidgetKind.entries.forEach { IrlWidgets.update(app, repository, it) }
    }

    internal suspend fun triggerAnchor(anchorId: String): AnchorTriggerOutcome = onPlatform {
        val outcome = toggleEngine.trigger(anchorId)
        val now = clock.millis()
        when (outcome) {
            is AnchorTriggerOutcome.Activated -> {
                repository.syncRioMilestones()
                mutableAnchorUndo.value = null
                val settings = repository.settingsSnapshot()
                if (outcome.startedTask != null) {
                    refreshTasks(settings, now, immediateId = outcome.startedTask.id)
                    publishMascotEvent(MascotDialogueIds.TASK_STARTED)
                }
                WidgetKind.entries.forEach { IrlWidgets.update(app, repository, it) }
                syncSystemSurfaces(settings)
            }
            is AnchorTriggerOutcome.ToggledOff -> {
                repository.syncRioMilestones()
                mutableAnchorUndo.value = outcome.undoToken
                val settings = repository.settingsSnapshot()
                if (outcome.completedTask != null) {
                    refreshTasks(settings, now)
                    if (notifications.canPostTask()) {
                        val presentation = nextPresentation(
                            MessageEvent.TASK_COMPLETED,
                            settings,
                            NotificationValues(taskName = outcome.completedTask.title),
                        )
                        if (notifications.taskCompleted(outcome.completedTask.title, presentation.text, presentation.art)) {
                            publishMascotEvent(MascotDialogueIds.TASK_COMPLETED)
                        }
                    }
                }
                WidgetKind.entries.forEach { IrlWidgets.update(app, repository, it) }
                syncSystemSurfaces(settings)
            }
            is AnchorTriggerOutcome.Debounced, AnchorTriggerOutcome.UnknownAnchor -> Unit
        }
        outcome
    }

    internal suspend fun undoAnchorToggle(token: AnchorUndoToken): Boolean = onPlatform {
        val restored = toggleEngine.undoToggleOff(token)
        if (mutableAnchorUndo.value?.id == token.id) mutableAnchorUndo.value = null
        if (restored) {
            val settings = repository.settingsSnapshot()
            refreshTasks(settings, clock.millis())
            WidgetKind.entries.forEach { IrlWidgets.update(app, repository, it) }
            syncSystemSurfaces(settings)
        }
        restored
    }

    private suspend fun syncSystemSurfaces(settings: IrlSettings) {
        IrlTileService.requestRefresh(app)
        RitualShortcuts.sync(
            app,
            LauncherStyle.from(settings),
            IrlSpace.fromId(settings.activeSpaceId),
            repository.widgetTask(),
        )
    }

    internal fun clearAnchorUndo(tokenId: String? = null) {
        if (tokenId == null || mutableAnchorUndo.value?.id == tokenId) {
            mutableAnchorUndo.value = null
        }
    }

    internal suspend fun publishScreenReminder(title: String, body: String): Boolean =
        onPlatform { postScreenReminder(title, body, null) }

    internal suspend fun receive(action: String, id: String, minutes: Int?, reply: CharSequence?) =
        onPlatform {
            val now = clock.millis()
            val settings = repository.settingsSnapshot()
            when (action) {
                Delivery.REPLY -> {
                    if (!settings.overallAwarenessEnabled || !settings.monitoringEnabled || !access.canNotify()) {
                        clearScreenReminder()
                        return@onPlatform
                    }
                    val prefs = metadata.data.first()
                    if (id != prefs[DeliveryKeys.replyToken] || !notifications.hasScreen()) return@onPlatform
                    val title = normalizeReply(reply) ?: return@onPlatform
                    val draft = repository.createNotificationDraft(id, title) ?: return@onPlatform
                    publishMascotEvent("task_remote_create")
                    metadata.edit { it.remove(DeliveryKeys.replyToken) }
                    showDraft(draft, settings)
                    val zone = ZoneId.systemDefault()
                    reconcileAwareness(settings, now, zone, now.dateIn(zone))
                }
                Delivery.START -> if (minutes != null && isNotificationDuration(minutes)) {
                    if (repository.startDraft(id, minutes) != null) {
                        publishMascotEvent(MascotDialogueIds.TASK_STARTED)
                        notifications.clearDraft()
                        refreshTasks(settings, now, immediateId = id)
                    }
                }
                Delivery.COMPLETE -> {
                    val completed = repository.completeTask(id)
                    refreshTasks(settings, now)
                    if (completed != null && notifications.canPostTask()) {
                        val presentation = nextPresentation(
                            MessageEvent.TASK_COMPLETED, settings, NotificationValues(taskName = completed.title),
                        )
                        if (notifications.taskCompleted(completed.title, presentation.text, presentation.art)) {
                            publishMascotEvent(MascotDialogueIds.TASK_COMPLETED)
                        }
                    }
                }
                Delivery.COMPLETE_AND_LOCK -> {
                    val completed = repository.completeTask(id)
                    refreshTasks(settings, now)
                    if (completed != null) {
                        publishMascotEvent(MascotDialogueIds.TASK_COMPLETED)
                    }
                    app.sendBroadcast(
                        Intent(IrlAccessibilityService.ACTION_LOCK_SCREEN).setPackage(app.packageName),
                    )
                }
                Delivery.EXTEND -> {
                    if (repository.extendTask(id, PhoneGateRules.EXTRA_MINUTES) != null) {
                        publishMascotEvent("task_time_extended")
                    }
                    refreshTasks(settings, now)
                }
                Delivery.CANCEL -> {
                    if (repository.cancelTask(id) != null) publishMascotEvent(MascotDialogueIds.TASK_CANCELLED)
                    refreshTasks(settings, now)
                }
                Delivery.DISMISS, Delivery.DISMISS_ACTIVE_TASK -> {
                    val dismissed = repository.markTaskDismissed(id, activeCard = action == Delivery.DISMISS_ACTIVE_TASK)
                    if (dismissed != null) publishMascotEvent("task_notification_dismissed")
                    val due = dismissed?.dueAt
                    if (dismissed?.status == TaskStatus.ACTIVE && due != null && notifications.canPostTask()) {
                        val restoreAt = checkNotNull(dismissed.dismissedAt) + TaskRules.NOTIFICATION_RESTORE_DELAY
                        if (restoreAt < due) requestTaskNoticeRestore(id, (restoreAt - now).coerceAtLeast(1L))
                    }
                    refreshTasks(settings, now)
                }
                Delivery.RESTORE_TASK -> {
                    refreshTasks(settings, now)
                }
                Delivery.DISMISS_DRAFT -> {
                    metadata.edit { it[DeliveryKeys.dismissedDraft] = id }
                }
                Delivery.DISMISS_OVERALL -> dismissOverall(settings, id, now)
                Delivery.DISMISS_APP -> metadata.edit {
                    if (it[DeliveryKeys.appNoticeToken] == id) {
                        it[DeliveryKeys.appNoticeDismissed] = true
                        it[DeliveryKeys.appDismissedAt] = now
                        it.remove(DeliveryKeys.appNoticeToken)
                        DeliveryKeys.recordAppDismissal(it, now.dateIn(ZoneId.systemDefault()).toString())
                    }
                }
                Delivery.TIMER -> {
                    scheduled.remove(id)
                    refreshTasks(settings, now)
                }
            }
        }

    private suspend fun dismissOverall(settings: IrlSettings, id: String, now: Long) {
        val prefs = metadata.data.first()
        val postedToken = prefs[DeliveryKeys.overallNotificationToken] ?: prefs[DeliveryKeys.replyToken]
        if (postedToken != id) return
        val bucket = prefs[DeliveryKeys.overallMilestone]
        metadata.edit {
            if (bucket != null) it[DeliveryKeys.overallDismissed] = bucket
            it.remove(DeliveryKeys.replyToken)
            it.remove(DeliveryKeys.overallNotificationToken)
            it[DeliveryKeys.overallDismissedAt] = now
        }
        publishMascotEvent("usage_notification_dismissed")
        if (!settings.onboardingComplete || !settings.monitoringEnabled || !access.hasUsageAccess()) return
        val zone = ZoneId.systemDefault()
        val today = now.dateIn(zone)
        if (prefs[DeliveryKeys.awarenessDay] != dayScope(today, zone)) {
            reconcileAwareness(settings, now, zone, today, forceSample = true)
            return
        }
        val recorded = prefs[DeliveryKeys.awarenessSampleTotal]
        scheduleNextAwareness(settings, recorded ?: 0, canAdvance = usage.isUnlockedAndInteractive() == true)
        updateOverall(settings, recorded, prefs[DeliveryKeys.dayCoverageKnown] == true, false, restoreAfterSwipe = true)
    }

    private suspend fun reconcileAwareness(
        settings: IrlSettings,
        now: Long,
        zone: ZoneId,
        today: LocalDate,
        forceSample: Boolean = false,
    ) {
        var prefs = metadata.data.first()
        val monitoring = settings.onboardingComplete && settings.monitoringEnabled
        if (!monitoring) {
            if (settings.trackingSince != null) repository.updateSettings { it.copy(trackingSince = null) }
            clearScreenReminder()
            notifications.clearScreenMilestone()
            notifications.clearApp()
            cancelAwarenessAlarm()
            if (prefs[DeliveryKeys.awarenessActivation] != null) metadata.edit(DeliveryKeys::pauseAwareness)
            return
        }

        val scope = dayScope(today, zone)
        val dayChanged = prefs[DeliveryKeys.awarenessDay] != scope
        if (dayChanged) {
            // Legacy installs stored an activation-wide high-water mark. A date or zone
            // change also invalidates dismissal tokens, buckets and cached card content.
            clearScreenReminder()
            prefs = metadata.edit { DeliveryKeys.beginAwarenessDay(it, scope) }
            notifications.clearApp()
            notifications.clearScreenMilestone()
            restoreOverallOnNextSample = true
            restoreAppOnNextSample = true
        }
        if (prefs[DeliveryKeys.awarenessActivation] == null) {
            metadata.edit {
                DeliveryKeys.removeOldReminders(it)
                it[DeliveryKeys.awarenessActivation] = settings.trackingSince?.coerceAtMost(now) ?: now
            }
        }
        if (!settings.overallAwarenessEnabled || !notifications.canPostScreen()) {
            clearScreenReminder()
            notifications.clearScreenMilestone()
            if (prefs[DeliveryKeys.overallMilestone] != null) metadata.edit {
                it.remove(DeliveryKeys.overallMilestone)
                it.remove(DeliveryKeys.overallDismissed)
                it.remove(DeliveryKeys.overallStyle)
                it.remove(DeliveryKeys.overallScope)
            }
        }
        if (!settings.appAwarenessEnabled || !access.canNotify()) {
            notifications.clearApp()
            if (prefs[DeliveryKeys.appNoticePackage] != null) metadata.edit(DeliveryKeys::clearAppNotice)
        }
        if (!access.hasUsageAccess()) {
            if (settings.trackingSince != null) repository.updateSettings { it.copy(trackingSince = null) }
            notifications.clearApp()
            notifications.clearScreenMilestone()
            cancelAwarenessAlarm()
            updateOverall(settings, null, false, true)
            return
        }
        // Arm recovery before invoking UsageStats/Room, which can outlive a broadcast's time budget.
        scheduleNextAwareness(settings, prefs[DeliveryKeys.awarenessSampleTotal] ?: 0L)
        trackUsage(settings, now, zone, today, forceSample || dayChanged)
    }

    private suspend fun trackUsage(initial: IrlSettings, now: Long, zone: ZoneId, today: LocalDate, forceSample: Boolean) {
        val prefs = metadata.data.first()
        val postedApp = prefs[DeliveryKeys.appNoticePackage]
        if (postedApp != null && !isAppReminderEligible(initial, postedApp)) {
            notifications.clearApp()
            metadata.edit(DeliveryKeys::clearAppNotice)
        }
        val pastZone = prefs[DeliveryKeys.zone]
        val lastUsageAt = prefs[DeliveryKeys.lastUsageAt] ?: 0L
        val timeMovedBack = now < lastUsageAt
        val zoneChanged = pastZone != null && pastZone != zone.id
        val newCoverage = initial.trackingSince == null ||
            (timeMovedBack && initial.trackingSince != lastUsageAt)

        if (newCoverage) {
            // On a clock rewind, keep the stored day totals and wait out the ambiguous repeated
            // wall-clock interval. Otherwise the same events could be counted into both segments.
            val resumeAt = if (timeMovedBack && !zoneChanged) lastUsageAt else now
            val resumeDate = resumeAt.dateIn(zone).toString()
            val earlier = if (!zoneChanged) {
                repository.usageOnDates(listOf(resumeDate)).firstOrNull {
                    it.zoneId == zone.id && it.reconciledAt <= resumeAt
                }
            } else null
            // Record a fixed prefix before advancing the start in DataStore. Later reconciliations
            // recompute the resumed portion from its start without adding a prior resumed sample.
            metadata.edit {
                DeliveryKeys.storePrefix(it, resumeAt, earlier)
                it[DeliveryKeys.zone] = zone.id
                if (zoneChanged) it[DeliveryKeys.lastUsageAt] = now
                if (zoneChanged || timeMovedBack) DeliveryKeys.clearAppNotice(it)
            }
            repository.updateSettings { current ->
                if (current.monitoringEnabled) current.copy(trackingSince = resumeAt) else current
            }
        }
        val settings = if (newCoverage) repository.settingsSnapshot() else initial
        val since = settings.trackingSince ?: return
        if (since >= now) {
            updateOverall(settings, prefs[DeliveryKeys.awarenessSampleTotal], false, false,
                suppressHeadsUp = settings.mutedAppPackages.isNotEmpty())
            scheduleNextAwareness(settings, prefs[DeliveryKeys.awarenessSampleTotal] ?: 0L)
            return
        }
        val elapsedSinceSample = now - lastUsageAt
        val settingJustChanged = (settings.exclusionsChangedAt ?: 0L) >= lastUsageAt
        val appearance = VariantFeatures.notificationSettings(app, settings)
        val styleChanged = prefs[DeliveryKeys.overallStyle] != awarenessStyle(appearance, false) ||
            (notifications.hasApp() && prefs[DeliveryKeys.appNoticeStyle] != awarenessStyle(appearance, false))
        val pendingOverall = settings.overallAwarenessEnabled && notifications.canPostScreen() &&
            (prefs[DeliveryKeys.overallMilestone] == null || styleChanged || !notifications.hasScreen() ||
                (notifications.hasScreen() && prefs[DeliveryKeys.replyToken] == null))
        if (!forceSample && !newCoverage && !settingJustChanged && !pendingOverall &&
            elapsedSinceSample in 0 until RECONCILIATION_COOLDOWN) return

        // Screen and milestone callbacks need today's interval. Periodic, boot and rollover
        // reconciliation revisit earlier days while Android still retains their events.
        val currentDayOnly = forceSample && !zoneChanged && !newCoverage && lastUsageAt.dateIn(zone) == today
        val firstDay = maxOf(if (currentDayOnly) today else today.minusDays(USAGE_RECONCILIATION_LOOKBACK_DAYS),
            since.dateIn(zone))
        val prelude = firstDay.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val signals = usage.events(prelude, now, trackForeground = true)
        if (!access.hasUsageAccess()) {
            repository.updateSettings { it.copy(trackingSince = null) }
            notifications.clearApp()
            cancelAwarenessAlarm()
            updateOverall(settings, null, false, true)
            return
        }
        if (signals == null) {
            updateOverall(settings, prefs[DeliveryKeys.awarenessSampleTotal], false, false,
                suppressHeadsUp = settings.mutedAppPackages.isNotEmpty())
            recordAwarenessError("Android usage events unavailable")
            return
        }
        awarenessError = null

        val dates = (0..today.toEpochDay() - firstDay.toEpochDay()).map(firstDay::plusDays)
        val old = repository.storedUsageOnDates(dates.map(LocalDate::toString)).associateBy(DailyUsage::date)
        val coveragePrefs = if (newCoverage) metadata.data.first() else prefs
        val snapshots = mutableListOf<DailyUsage>()
        val actualState = usage.isUnlockedAndInteractive()
        val launchers = usage.launcherPackages()

        for (date in dates) {
            val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val start = maxOf(since, dayStart)
            val end = minOf(now, date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            if (end <= start) continue
            val previous = old[date.toString()]
            val exclusionsSince = settings.exclusionsChangedAt ?: Long.MIN_VALUE
            val changedBeforeEnd = exclusionsSince < end
            if (date < today && (!changedBeforeEnd ||
                    (previous != null && (previous.zoneId != zone.id ||
                        previous.exclusionRevision != settings.exclusionRevision)))
            ) continue

            val totalSample = UsageTimeline.measure(signals, start, end, settings.excludedPackages, launchers)
            val stateMismatch = date == today && actualState != null &&
                actualState != totalSample.interactiveAtEnd
            val credibleEnd = if (stateMismatch) minOf(end, signals.lastOrNull()?.at ?: start) else end
            val confirmed = if (stateMismatch) {
                UsageTimeline.measure(signals, start, credibleEnd, settings.excludedPackages, launchers)
                    .copy(coverageKnown = false)
            } else totalSample
            val eligibleStart = maxOf(start, exclusionsSince)
            val confirmedEligible = if (eligibleStart > start) {
                UsageTimeline.measure(signals, eligibleStart, credibleEnd, settings.excludedPackages, launchers)
            } else confirmed

            val prefix = DeliveryKeys.findPrefix(coveragePrefs, since, date.toString(), zone.id)
                ?.takeIf { it.totalMillis in 0..(start - dayStart) && it.eligibleMillis in 0..it.totalMillis }
            val segment = confirmed.copy(eligibleMillis = confirmedEligible.eligibleMillis)
            val combined = prefix?.let { segment.withEarlierCoverage(it, settings.exclusionRevision) } ?: segment
            val complete = date < today && prefix == null && start == dayStart && eligibleStart == dayStart &&
                confirmed.coverageKnown && signals.isNotEmpty()
            val sameSettings = previous?.zoneId == zone.id && RewardRules.validDay(previous) &&
                previous.totalMillis <= end - dayStart &&
                previous.exclusionRevision == settings.exclusionRevision
            if (previous?.isComplete == true && sameSettings && !complete) continue
            if (date < today && previous != null && !RewardRules.validDay(previous) && !complete) continue
            if (signals.isEmpty() || (!confirmed.coverageKnown &&
                    previous != null && sameSettings && combined.totalMillis < previous.totalMillis)
            ) continue
            snapshots += DailyUsage(
                date = date.toString(),
                totalMillis = combined.totalMillis,
                eligibleMillis = combined.eligibleMillis,
                isComplete = complete,
                reconciledAt = now,
                zoneId = zone.id,
                goalMinutes = when {
                    date.toString() in settings.unstableGoalDates -> null
                    previous != null -> previous.goalMinutes
                    date == today -> settings.dailyGoalMinutes
                    else -> null
                },
                exclusionRevision = settings.exclusionRevision,
            )
        }

        if (snapshots.isNotEmpty()) {
            repository.replaceDailyUsage(snapshots)
            if (initial.trackingSince == null && lastUsageAt > 0) publishMascotEvent("usage_restored")
        }
        metadata.edit {
            it[DeliveryKeys.zone] = zone.id
            it[DeliveryKeys.lastUsageAt] = now
        }
        updateAwareness(settings, appearance, signals, since, now, today, zone, actualState, launchers)
        if (prefs[DeliveryKeys.checkedHistoricalUsage] != true) {
            repairOlderInvalidDays(settings, since, today, now)
            metadata.edit { it[DeliveryKeys.checkedHistoricalUsage] = true }
        }
    }

    private suspend fun repairOlderInvalidDays(
        settings: IrlSettings, since: Long, today: LocalDate, now: Long,
    ) {
        for (row in repository.invalidDailyUsage()) {
            val date = runCatching { LocalDate.parse(row.date) }.getOrNull() ?: continue
            if (date >= today || row.exclusionRevision != settings.exclusionRevision) continue
            val zone = runCatching { ZoneId.of(row.zoneId) }.getOrNull() ?: continue
            val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
            if (since > start || (settings.exclusionsChangedAt ?: 0L) > start) continue
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            if (end > now) continue
            val prelude = date.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val queryEnd = minOf(now, date.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli())
            val events = usage.events(prelude, queryEnd, trackForeground = true) ?: continue
            val sample = UsageTimeline.measure(events, start, end, settings.excludedPackages, usage.launcherPackages())
            if (events.isNotEmpty() && sample.coverageKnown) {
                repository.replaceDailyUsage(listOf(row.copy(
                    totalMillis = sample.totalMillis, eligibleMillis = sample.eligibleMillis,
                    isComplete = true, reconciledAt = now,
                )))
                publishMascotEvent("usage_reconciliation")
            }
        }
    }

    private suspend fun updateAwareness(
        settings: IrlSettings,
        appearance: IrlSettings,
        signals: List<UsageSignal>,
        coverageStart: Long,
        now: Long,
        today: LocalDate,
        zone: ZoneId,
        actualState: Boolean?,
        launchers: Set<String>,
    ) {
        val prefs = metadata.data.first()
        val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val start = maxOf(coverageStart, dayStart)
        val sample = UsageTimeline.measure(signals, start, now, emptySet(), launchers)
        val mismatch = actualState != null && sample.interactiveAtEnd != actualState
        val verified = if (mismatch) {
            UsageTimeline.measure(signals, start, signals.lastOrNull()?.at ?: start, emptySet(), launchers)
        } else sample
        val prefix = if (prefs[DeliveryKeys.awarenessCoverage] == coverageStart) {
            prefs[DeliveryKeys.awarenessClosedTotal]
        } else prefs[DeliveryKeys.awarenessSampleTotal]
        val recorded = confirmedDailyMillis(dayStart, start, now, prefix, verified, mismatch)
        val full = start == dayStart && sample.coverageKnown && !mismatch && signals.isNotEmpty()
        metadata.edit {
            it[DeliveryKeys.awarenessCoverage] = coverageStart
            it[DeliveryKeys.awarenessClosedTotal] = prefix?.takeIf { value -> value in 0..(start - dayStart) } ?: 0L
            if (recorded != null) it[DeliveryKeys.awarenessSampleTotal] = recorded
            else it.remove(DeliveryKeys.awarenessSampleTotal)
            it[DeliveryKeys.dayCoverageKnown] = full
        }
        // Measure the foreground independently of the app-reminder toggle: muted apps still
        // suppress the separate overall heads-up interruption while the silent card advances.
        val foreground = if (actualState == true && !mismatch) {
            ForegroundAwareness.measure(signals, start, now)
        } else null
        val foregroundMuted = !NotificationRouting.shouldPostHeadsUp(
            foreground?.packageName, settings.mutedAppPackages,
        )
        val eligibleForAppReminder = foreground?.let { isAppReminderEligible(settings, it.packageName) } == true
        val appInfo = foreground?.takeIf { eligibleForAppReminder }?.let { awarenessAppInfo(it.packageName) }
        val socialPackages = effectiveSocialPackages(settings, signals)
        val radarAnalysis = BehaviorRadar.analyze(
            events = signals,
            dayStart = dayStart,
            now = now,
            date = today,
            zone = zone,
            settings = settings,
            socialPackages = socialPackages,
            launcherPackages = launchers,
            lastBedtimeNightKey = prefs[DeliveryKeys.lastRadarBedtimeNight],
        )
        repository.replaceHourlyRhythm(
            date = today.toString(),
            zoneId = zone.id,
            exclusionRevision = settings.exclusionRevision,
            rows = radarAnalysis.hourlyRows,
        )
        val feedbackWeights = NotificationCopy.feedbackWeights(repository.awarenessFeedbackSnapshot())
        updateOverall(
            settings = settings,
            recorded = recorded,
            fullDay = full,
            needsAccess = false,
            appearance = appearance,
            suppressHeadsUp = foregroundMuted,
            feedbackWeights = feedbackWeights,
        )
        val boutSummary = radarAnalysis.activeScrollBout
            ?.takeIf { it.activePackage == foreground?.packageName }
            ?.formatOngoingLine()
        val appDelay = updateAppAwareness(
            settings = settings,
            appearance = appearance,
            sample = foreground,
            info = appInfo,
            now = now,
            today = today,
            zone = zone,
            actualState = actualState,
            detectLoop = settings.loopAwareness && !mismatch,
            boutSummary = boutSummary,
            feedbackWeights = feedbackWeights,
        )
        publishRadarHintIfEligible(
            settings = settings,
            appearance = appearance,
            candidate = radarAnalysis.candidate,
            now = now,
            feedbackWeights = feedbackWeights,
        )
        scheduleNextAwareness(settings, recorded ?: 0, canAdvance = !mismatch && verified.interactiveAtEnd == true,
            appDelay = appDelay)
    }

    internal suspend fun receiveRadarFeedback(pattern: RadarPattern, variantKey: String, helpful: Boolean) = onPlatform {
        repository.recordAwarenessFeedback(pattern.name, variantKey, helpful, clock.millis())
        notifications.clearRadarHint()
    }

    private fun effectiveSocialPackages(settings: IrlSettings, signals: List<UsageSignal>): Set<String> {
        if (settings.socialAppSelectionInitialized) return settings.socialAppPackages
        return signals.mapNotNullTo(mutableSetOf()) { signal ->
            val pkg = signal.app ?: return@mapNotNullTo null
            val category = runCatching { app.packageManager.getApplicationInfo(pkg, 0).category }.getOrNull()
            pkg.takeIf { NotificationRouting.isSuggestedSocial(it, category) }
        }
    }

    private fun arbiterHistory(prefs: Preferences): AwarenessArbiter.History = AwarenessArbiter.History(
        lastHeadsUpAt = prefs[DeliveryKeys.lastGlobalHeadsUpAt] ?: 0L,
        lastPingPongAt = prefs[DeliveryKeys.lastRadarPingPongAt] ?: 0L,
        lastEmptyPickupAt = prefs[DeliveryKeys.lastRadarEmptyPickupAt] ?: 0L,
        lastScrollBoutAt = prefs[DeliveryKeys.lastRadarScrollBoutAt] ?: 0L,
        lastBedtimeNightKey = prefs[DeliveryKeys.lastRadarBedtimeNight],
    )

    private suspend fun publishRadarHintIfEligible(
        settings: IrlSettings,
        appearance: IrlSettings,
        candidate: RadarCueCandidate?,
        now: Long,
        feedbackWeights: Map<String, Double>,
    ) {
        if (candidate == null || !notifications.canPostRadar()) return
        val prefs = metadata.data.first()
        val approved = AwarenessArbiter.approveRadarCue(candidate, now, arbiterHistory(prefs)) ?: return
        val rotationKey = intPreferencesKey("radar_copy_" + approved.pattern.name.lowercase())
        val index = prefs[rotationKey] ?: 0
        val appLabel = approved.packageName?.let { pkg ->
            runCatching {
                normalizeReply(app.packageManager.getApplicationInfo(pkg, 0).loadLabel(app.packageManager))
            }.getOrNull()
        }
        val selection = NotificationCopy.selectRadarHint(
            pattern = approved.pattern,
            personality = appearance.notificationPersonality,
            index = index,
            count = approved.count,
            minutes = approved.minutes,
            appName = appLabel,
            feedbackWeights = feedbackWeights,
        )
        val feedbackId = UUID.randomUUID().toString()
        if (notifications.radarHint(
                feedbackId = feedbackId,
                pattern = approved.pattern,
                variantKey = selection.variantKey,
                title = selection.title,
                body = selection.body,
                silent = !settings.soundEffectsEnabled,
            )
        ) {
            metadata.edit {
                it[rotationKey] = index + 1
                it[DeliveryKeys.lastGlobalHeadsUpAt] = now
                when (approved.pattern) {
                    RadarPattern.PING_PONG -> it[DeliveryKeys.lastRadarPingPongAt] = now
                    RadarPattern.EMPTY_PICKUP -> it[DeliveryKeys.lastRadarEmptyPickupAt] = now
                    RadarPattern.SCROLL_BOUT -> it[DeliveryKeys.lastRadarScrollBoutAt] = now
                    RadarPattern.BEDTIME -> approved.bedtimeNightKey?.let { key ->
                        it[DeliveryKeys.lastRadarBedtimeNight] = key
                    }
                }
            }
        }
    }

    private fun isAppReminderEligible(settings: IrlSettings, packageName: String): Boolean {
        if (settings.socialAppSelectionInitialized) {
            return NotificationRouting.shouldPostAppReminder(packageName, settings.mutedAppPackages, settings.socialAppPackages)
        }
        return packageName !in settings.mutedAppPackages && NotificationRouting.isSuggestedSocial(
            packageName,
            runCatching { app.packageManager.getApplicationInfo(packageName, 0).category }.getOrNull(),
        )
    }

    private suspend fun updateOverall(
        settings: IrlSettings,
        recorded: Long?,
        fullDay: Boolean,
        needsAccess: Boolean,
        appearance: IrlSettings? = null,
        restoreAfterSwipe: Boolean = false,
        suppressHeadsUp: Boolean = false,
        feedbackWeights: Map<String, Double> = emptyMap(),
    ) {
        if (!settings.overallAwarenessEnabled || !notifications.canPostScreen()) return
        val prefs = metadata.data.first()
        val bucket = awarenessMilestone(recorded ?: 0L)
        val previousBucket = prefs[DeliveryKeys.overallMilestone]
        val renderedSettings = appearance ?: VariantFeatures.notificationSettings(app, settings)
        val style = awarenessStyle(renderedSettings, needsAccess)
        val visible = notifications.hasScreen()
        val restore = restoreAfterSwipe || (!visible && prefs[DeliveryKeys.overallDismissed] != null)
        val scope = if (recorded == null) "waiting" else if (fullDay) "complete" else "partial"
        if (!shouldPublishOverall(
                bucket, previousBucket ?: -1L, prefs[DeliveryKeys.overallDismissed],
                restoreOverallOnNextSample, visible,
                prefs[DeliveryKeys.overallStyle] != style || prefs[DeliveryKeys.overallScope] != scope ||
                    prefs[DeliveryKeys.replyToken] == null || (previousBucket != null && bucket < previousBucket),
                restoreAfterSwipe = restore,
            )
        ) {
            restoreOverallOnNextSample = false
            return
        }
        val duration = recorded ?: 0L
        val title = when {
            needsAccess || recorded == null -> "Screen-time awareness"
            else -> "${formatAwarenessTime(duration)} active today"
        }
        val now = clock.millis()
        val advancing = recorded != null && !needsAccess && shouldAlertOverallMilestone(
            bucket, previousBucket, restore, usage.isUnlockedAndInteractive() == true,
        )
        val event = if (duration >= 60 * MILLIS_PER_MINUTE) MessageEvent.EXTENDED else MessageEvent.SCREEN
        val values = NotificationValues(totalMinutes = (duration / MILLIS_PER_MINUTE).toInt())
        val presentation = nextPresentation(event, settings, values, renderedSettings, feedbackWeights)
        val body = when {
            needsAccess -> "Allow Usage Access to show measured active time."
            recorded == null -> "Waiting for today’s screen-time records."
            fullDay -> "${presentation.text} • Daily goal: ${settings.dailyGoalMinutes} min"
            else -> "${presentation.text} • Recorded today; coverage may be partial."
        }
        val canAlertHeadsUp = advancing && !suppressHeadsUp &&
            AwarenessArbiter.canEmitHeadsUp(now, arbiterHistory(prefs)) &&
            (!AwarenessArbiter.shouldSoftenRoutineMilestone(IrlSpace.fromId(settings.activeSpaceId)) ||
                event == MessageEvent.EXTENDED)
        if (postScreenReminder(title, body, presentation.art.takeUnless { needsAccess })) {
            if (canAlertHeadsUp) {
                publishMascotEvent(when {
                    event == MessageEvent.EXTENDED -> MascotDialogueIds.USAGE_EXTENDED
                    duration >= 30 * MILLIS_PER_MINUTE -> "usage_intermission"
                    else -> MascotDialogueIds.USAGE_CHECKIN
                })
            }
            metadata.edit {
                it[DeliveryKeys.overallMilestone] = bucket
                it[DeliveryKeys.overallPublishedAt] = clock.millis()
                it[DeliveryKeys.overallStyle] = style
                it[DeliveryKeys.overallScope] = scope
                if (canAlertHeadsUp) it[DeliveryKeys.lastGlobalHeadsUpAt] = now
                if (restore) it.remove(DeliveryKeys.overallDismissed)
            }
            if (canAlertHeadsUp) notifications.screenMilestone(
                title, body, presentation.art, silent = !settings.soundEffectsEnabled,
            )
        }
        restoreOverallOnNextSample = false
    }

    private suspend fun updateAppAwareness(
        settings: IrlSettings,
        appearance: IrlSettings,
        sample: ForegroundAppUsage?,
        info: ApplicationInfo?,
        now: Long,
        today: LocalDate,
        zone: ZoneId,
        actualState: Boolean?,
        detectLoop: Boolean,
        boutSummary: String? = null,
        feedbackWeights: Map<String, Double> = emptyMap(),
    ): Long? {
        if (!settings.appAwarenessEnabled || !notifications.canPostApp() || actualState != true) {
            notifications.clearApp()
            return null
        }
        val shown = notifications.hasApp()
        if (sample == null || info == null) {
            if (shown) notifications.clearApp()
            return null
        }
        val nextSampleIn = awarenessSampleDelay(sample.activeMillis)
        if (sample.activeMillis < APP_AWARENESS_THRESHOLD) {
            if (shown) notifications.clearApp()
            return nextSampleIn
        }
        val prefs = metadata.data.first()
        val previous = DeliveryKeys.appHistory(prefs).let {
            if (it.postedAt > 0L && it.postedAt.dateIn(zone) != today) AppNoticeHistory() else it
        }
        val sameApp = sample.packageName == previous.packageName
        val milestone = awarenessMilestone(sample.activeMillis)
        val style = awarenessStyle(appearance, false)
        if (!sameApp && shown) {
            notifications.clearApp()
            publishMascotEvent("app_left")
        }
        val boutChanged = shown && sameApp && prefs[DeliveryKeys.appBoutSummary] != boutSummary
        val reason = eligibleAppNotice(
            sample, previous, now, DeliveryKeys.dismissedAppBucket(prefs, today.toString(), sample.packageName)
                ?: previous.usageBucket.takeIf { sameApp && prefs[DeliveryKeys.appNoticeDismissed] == true },
            allowRefresh = if (shown) style != prefs[DeliveryKeys.appNoticeStyle] || boutChanged else restoreAppOnNextSample,
            detectLoop = detectLoop, lastLoopAt = prefs[DeliveryKeys.lastLoopPrompt],
        )
        restoreAppOnNextSample = false
        if (reason == null) return nextSampleIn
        val event = if (reason == AppNoticeReason.RETURN || reason == AppNoticeReason.LOOP) {
            MessageEvent.APP_RETURN
        } else MessageEvent.APP_USAGE
        val label = normalizeReply(info.loadLabel(app.packageManager)) ?: return null
        val copy = nextPresentation(
            event, settings,
            NotificationValues(
                appName = label,
                appMinutes = (sample.activeMillis / MILLIS_PER_MINUTE).toInt(),
                observedAppOpenings = sample.observedOpenings,
                recentOpenings = sample.recentOpenings.takeIf { reason == AppNoticeReason.LOOP },
            ),
            appearance,
            feedbackWeights,
        )
        val token = UUID.randomUUID().toString()
        val title = "$label — ${formatAwarenessTime(sample.activeMillis)}"
        val icon = runCatching { info.loadIcon(app.packageManager) }.getOrNull()
        if (notifications.appAwareness(title, "${copy.text} • Recorded here today.", icon, token, copy.art, boutSummary)) {
            publishMascotEvent(when (reason) {
                AppNoticeReason.LOOP -> "usage_repeat_open"
                AppNoticeReason.RETURN -> MascotDialogueIds.APP_RETURN
                else -> MascotDialogueIds.APP_USAGE
            })
            metadata.edit {
                if (reason == AppNoticeReason.LOOP) it[DeliveryKeys.lastLoopPrompt] = now
                it[DeliveryKeys.appNoticePackage] = sample.packageName
                it[DeliveryKeys.appNoticeBucket] = milestone
                it[DeliveryKeys.appNoticeVisit] = sample.visitStart
                it[DeliveryKeys.appNoticeAt] = now
                it[DeliveryKeys.appNoticeToken] = token
                it[DeliveryKeys.appNoticeStyle] = style
                if (boutSummary != null) it[DeliveryKeys.appBoutSummary] = boutSummary
                else it.remove(DeliveryKeys.appBoutSummary)
                it[DeliveryKeys.appNoticeDismissed] = false
            }
        } else {
            recordAwarenessError("Android rejected app awareness publication")
        }
        return nextSampleIn
    }

    private fun awarenessStyle(settings: IrlSettings, needsAccess: Boolean) =
        "${settings.notificationPersonality}|${settings.chaoticIntensity}|${settings.notificationImagesEnabled}|" +
            "${settings.dailyGoalMinutes}|${settings.loopAwareness}|$needsAccess"

    private fun awarenessAppInfo(packageName: String): ApplicationInfo? {
        if (packageName == app.packageName || packageName == "android" ||
            packageName == "com.android.systemui" || packageName == "com.android.settings" ||
            packageName.contains("emergency", ignoreCase = true)
        ) return null
        val packageManager = app.packageManager
        val dialer = app.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        if (packageName == dialer || packageManager.getLaunchIntentForPackage(packageName) == null) return null
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        if (packageManager.queryIntentActivities(home, 0).any { it.activityInfo.packageName == packageName }) return null
        if (packageManager.queryIntentActivities(Intent(Settings.ACTION_SETTINGS), 0)
                .any { it.activityInfo.packageName == packageName }
        ) return null
        return try {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, 0)
                .takeIf { it.flags and ApplicationInfo.FLAG_PERSISTENT == 0 }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private suspend fun postScreenReminder(title: String, body: String, art: Bitmap?): Boolean {
        val token = UUID.randomUUID().toString()
        metadata.edit {
            it[DeliveryKeys.replyToken] = token
            it[DeliveryKeys.overallNotificationToken] = token
        }
        val posted = notifications.screen(title, body, token, art)
        if (!posted) {
            recordAwarenessError("Android rejected overall notification publication")
            clearScreenReminder()
        }
        return posted
    }

    private suspend fun clearScreenReminder() {
        notifications.clearScreen()
        val prefs = metadata.data.first()
        if (prefs[DeliveryKeys.replyToken] != null || prefs[DeliveryKeys.overallNotificationToken] != null) {
            metadata.edit {
                it.remove(DeliveryKeys.replyToken)
                it.remove(DeliveryKeys.overallNotificationToken)
            }
        }
    }

    private suspend fun reconcileWeekly(settings: IrlSettings, now: Long, today: LocalDate) {
        val newest = repository.evaluateWeeks(today).lastOrNull {
            it.isValid && (it.xpAwarded > 0 || it.achievementId != null)
        }
        val prefs = metadata.data.first()
        if (!settings.weeklyCelebrationsEnabled) {
            notifications.clearWeekly()
            if (prefs[DeliveryKeys.pendingWeek] != null) clearPendingWeek()
            return
        }
        if (newest != null && newest.periodStart > (prefs[DeliveryKeys.lastCelebratedWeek] ?: "")) {
            metadata.edit {
                it[DeliveryKeys.pendingWeek] = newest.periodStart
                it[DeliveryKeys.pendingWeekAt] = now
                it[DeliveryKeys.pendingXp] = newest.xpAwarded
            }
        }
        val pending = metadata.data.first()
        val period = pending[DeliveryKeys.pendingWeek] ?: return
        if (now - (pending[DeliveryKeys.pendingWeekAt] ?: 0) > DAY) {
            clearPendingWeek()
            return
        }
        if (!notifications.canPostWeekly()) return
        val xp = pending[DeliveryKeys.pendingXp] ?: 0
        val rewards = repository.rewards.first()
        val evaluation = rewards.evaluations.firstOrNull { it.periodStart == period }
        val event = if (rewards.achievements.any { it.periodStart == period }) {
            MessageEvent.ACHIEVEMENT
        } else MessageEvent.WEEKLY
        val presentation = nextPresentation(
            event, settings,
            NotificationValues(
                weeklyReductionPercent = evaluation?.reductionPercent?.toInt(),
                reclaimedMinutes = evaluation?.reclaimedMillis?.let { (it / MILLIS_PER_MINUTE).toInt() },
                xpEarned = xp,
            ),
        )
        val body = if (xp > 0) "Weekly recap available · +$xp XP" else "Your weekly recap is ready."
        if (notifications.weekly(presentation.text, body, presentation.art)) {
            metadata.edit {
                it[DeliveryKeys.lastCelebratedWeek] = period
                it.remove(DeliveryKeys.pendingWeek)
                it.remove(DeliveryKeys.pendingWeekAt)
                it.remove(DeliveryKeys.pendingXp)
            }
        }
    }

    private suspend fun clearPendingWeek() {
        metadata.edit {
            it.remove(DeliveryKeys.pendingWeek)
            it.remove(DeliveryKeys.pendingWeekAt)
            it.remove(DeliveryKeys.pendingXp)
        }
    }

    private suspend fun refreshTasks(
        settings: IrlSettings,
        now: Long,
        immediateId: String? = null,
    ) {
        val canNotify = notifications.canPostTask()
        val canFollowUp = notifications.canPostFollowUp()
        val tasks = repository.tasks.first()
        val open = tasks.filter { it.status == TaskStatus.ACTIVE || it.status == TaskStatus.ELAPSED }
        val draft = tasks.filter { it.status == TaskStatus.DRAFT && now - it.createdAt in 0..DAY }
            .maxByOrNull(Task::createdAt)
        val dismissedDraft = metadata.data.first()[DeliveryKeys.dismissedDraft]
        if (draft == null) notifications.clearDraft()
        else if (draft.id != dismissedDraft && !notifications.hasDraft() &&
            (canNotify || notifications.canPostScreen())
        ) {
            showDraft(draft, settings)
        }
        notifications.clearObsoleteTasks(open.mapTo(mutableSetOf(), Task::id))

        val nextIds = mutableSetOf<String>()
        for (candidate in open) {
            val task = if (candidate.status == TaskStatus.ACTIVE &&
                candidate.dueAt?.let { it <= now } == true
            ) {
                MediaPauseController.pauseActiveMedia(app)
                repository.expireTask(candidate.id) ?: repository.getTask(candidate.id) ?: continue
            } else {
                candidate
            }
            if (task.status != TaskStatus.ACTIVE && task.status != TaskStatus.ELAPSED) continue

            if (task.status == TaskStatus.ACTIVE) {
                if (!canNotify) notifications.clearTask(task.id)
                else {
                    val running = if (task.dismissedAt != null) repository.restoreActiveTaskNotice(task.id) else task
                    if (running != null) {
                        cancelTaskNoticeRestore(task.id)
                        val fingerprint = taskFingerprint(running)
                        if (notifications.currentTaskFingerprint(task.id) != fingerprint) {
                            val remainingMinutes = running.dueAt?.let { due ->
                                ((due - now + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE).toInt()
                            }?.takeIf { it > 0 }
                            val copy = nextPresentation(
                                MessageEvent.TASK_CREATED, settings,
                                NotificationValues(taskName = running.title, taskMinutesRemaining = remainingMinutes),
                            )
                            if (notifications.task(running, copy.text, fingerprint, silent = true, art = copy.art) &&
                                task.dismissedAt != null && running.dueAt == task.dueAt) {
                                publishMascotEvent("task_deadline")
                            }
                        }
                    }
                }
                if (task.dueAt?.let { it > now && scheduleAlarm(task.id, it) } == true) nextIds += task.id
                continue
            }

            cancelTaskNoticeRestore(task.id)
            val followUpAt = task.dismissedAt?.let { at ->
                if (task.followUpSentAt == null && settings.taskFollowUpsEnabled) {
                    at + settings.taskFollowUpMinutes * MILLIS_PER_MINUTE
                } else null
            }
            var nextAt: Long? = null
            if (canFollowUp && followUpAt != null) {
                if (followUpAt > now) nextAt = followUpAt
                else {
                    val copy = nextPresentation(
                        MessageEvent.FOLLOW_UP, settings, NotificationValues(taskName = task.title),
                    )
                    if (notifications.task(
                            task, copy.text, taskFingerprint(task), silent = false, followUp = true,
                            art = copy.art, hapticsEnabled = settings.hapticsEnabled,
                        )
                    ) {
                        publishMascotEvent(MascotDialogueIds.TASK_FOLLOWUP)
                        repository.markTaskFollowUpSent(task.id)
                    }
                }
            } else if (canNotify && task.dismissedAt == null) {
                val fingerprint = taskFingerprint(task)
                if (notifications.currentTaskFingerprint(task.id) != fingerprint) {
                    val copy = nextPresentation(MessageEvent.ELAPSED, settings, NotificationValues(taskName = task.title))
                    if (notifications.task(
                            task, copy.text, fingerprint, silent = task.id == immediateId,
                            art = copy.art, hapticsEnabled = settings.hapticsEnabled,
                        )
                    ) {
                        publishMascotEvent("task_timer_expired")
                    }
                }
            } else if (canFollowUp && task.status == TaskStatus.ELAPSED && task.followUpSentAt != null) {
                val shown = notifications.currentTaskFingerprint(task.id)
                val elapsed = taskFingerprint(task)
                if (shown != null && shown != elapsed) {
                    val copy = nextPresentation(MessageEvent.ELAPSED, settings, NotificationValues(taskName = task.title))
                    if (notifications.task(task, copy.text, elapsed, silent = true, followUp = true, art = copy.art)) {
                        publishMascotEvent("task_still_active")
                    }
                }
            }
            if (nextAt != null && scheduleAlarm(task.id, nextAt)) nextIds += task.id
        }
        val previousIds = metadata.data.first()[DeliveryKeys.alarmIds].orEmpty()
        (previousIds - nextIds).forEach(::cancelAlarm)
        if (previousIds != nextIds) metadata.edit { it[DeliveryKeys.alarmIds] = nextIds }
        IrlWidgets.update(app, repository, WidgetKind.TASK)
        IrlWidgets.update(app, repository, WidgetKind.BENTO)
    }

    private suspend fun showDraft(task: Task, settings: IrlSettings) {
        val copy = nextPresentation(MessageEvent.TASK_CREATED, settings, NotificationValues(taskName = task.title))
        notifications.draft(task, "${copy.text} • Choose a timer.", copy.art)
    }

    private suspend fun nextPresentation(
        event: MessageEvent,
        settings: IrlSettings,
        values: NotificationValues,
        appearance: IrlSettings? = null,
        feedbackWeights: Map<String, Double> = emptyMap(),
    ): Presentation {
        val renderedSettings = (appearance ?: VariantFeatures.notificationSettings(app, settings)).copy(
            notificationPersonality = NotificationPersonality.CHAOTIC,
            chaoticIntensity = com.irl.app.data.ChaoticIntensity.UNHINGED,
        )
        val key = DeliveryKeys.rotation(event)
        val prefs = metadata.data.first()
        val current = prefs[key] ?: 0
        val recent = prefs[DeliveryKeys.recentImages]?.split('|')?.filter(String::isNotBlank).orEmpty()
        val art = if (renderedSettings.notificationImagesEnabled) {
            val recentIds = recent.toSet()
            val imported = if (renderedSettings.notificationPersonality == NotificationPersonality.CHAOTIC) {
                VariantFeatures.importedPicture(app, event, current, recentIds)
            } else null
            imported ?: run {
                val extended = VariantFeatures.allCosmeticsAvailable(app) ||
                    repository.rewards.first().unlocked.any { it.id == "meme_pack" }
                NotificationArt.select(event, renderedSettings.notificationPersonality, current, extended, recentIds,
                    NotificationArt.preferredReaction(event, values, renderedSettings.chaoticIntensity))
                    ?.let { image -> NotificationArt.bitmap(app, image.drawableId)?.let { NotificationPicture(image.id, it) } }
            }
        } else null
        metadata.edit {
            it[key] = current + 1
            if (art != null) {
                it[DeliveryKeys.recentImages] = (recent + art.id).takeLast(4).joinToString("|")
            } else if (renderedSettings.notificationImagesEnabled && recent.isNotEmpty()) {
                // A sparse event category can run out of recent-safe assets. Let a text-only
                // refresh age the history so future compatible images can rotate back in.
                it[DeliveryKeys.recentImages] = recent.drop(1).joinToString("|")
            }
        }
        val tone = renderedSettings.notificationPersonality
        val usedMessages = recentCopy.getOrPut(event to tone) { ArrayDeque() }
        val recentMessages = usedMessages.toSet()
        val chaotic = tone == NotificationPersonality.CHAOTIC
        val copy = NotificationCopy.select(
            event, tone, current, values,
            recentMessages = if (chaotic) emptySet() else recentMessages,
            recentTemplates = if (chaotic) recentMessages else emptySet(),
            intensity = renderedSettings.chaoticIntensity,
            feedbackWeights = feedbackWeights,
        )
        usedMessages.addLast(if (chaotic) copy.template else copy.text)
        if (usedMessages.size > 4) usedMessages.removeFirst()
        return Presentation(copy.text, art?.bitmap)
    }

    private fun scheduleNextAwareness(
        settings: IrlSettings, recorded: Long, canAdvance: Boolean = false, appDelay: Long? = null,
    ) {
        val overall = settings.overallAwarenessEnabled && notifications.canPostScreen()
        val perApp = settings.appAwarenessEnabled && notifications.canPostApp()
        if (!overall && !perApp) {
            cancelAwarenessAlarm()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val overallDelay = if (overall && canAdvance) awarenessSampleDelay(recorded) else AWARENESS_STEP
        val wallTime = clock.millis()
        val zone = ZoneId.systemDefault()
        val midnightDelay = wallTime.dateIn(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - wallTime
        val delay = if (usage.isUnlockedAndInteractive() == true) {
            minOf(midnightDelay, overallDelay, appDelay ?: AWARENESS_STEP)
        } else midnightDelay
        val nextAt = now + delay
        if (keepAwarenessAlarm(awarenessAlarmAt, nextAt)) return
        awarenessCallback?.let(awarenessHandler::removeCallbacks)
        // One deadline has two delivery paths. The local callback helps while Android keeps
        // this process runnable. The non-waking alarm can recover after process death.
        val callback = Runnable {
            awarenessScope.launch {
                try {
                    awarenessOpportunity(screenOff = false, fromAlarm = false, localDeadline = nextAt)
                } catch (_: IOException) {
                    recordAwarenessError("Awareness sample could not read local data")
                }
            }
        }
        awarenessAlarmAt = nextAt
        awarenessCallback = callback
        awarenessHandler.postDelayed(callback, delay)
        awarenessPending(PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)?.let {
            alarmManager?.set(AlarmManager.ELAPSED_REALTIME, nextAt, it)
        }
    }

    private fun cancelAwarenessAlarm() {
        awarenessCallback?.let(awarenessHandler::removeCallbacks)
        awarenessCallback = null
        awarenessPending(PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)?.let { pending ->
            alarmManager?.cancel(pending)
            pending.cancel()
        }
        awarenessAlarmAt = null
    }

    internal fun recordAwarenessError(message: String) { awarenessError = message }

    internal suspend fun awarenessDiagnostics(): AwarenessDiagnostics = onPlatform {
        val settings = repository.settingsSnapshot()
        val prefs = metadata.data.first()
        val recorded = prefs[DeliveryKeys.awarenessSampleTotal] ?: 0L
        AwarenessDiagnostics(
            monitoring = settings.onboardingComplete && settings.monitoringEnabled,
            recordedMillis = recorded,
            lastReconciledAt = prefs[DeliveryKeys.lastUsageAt],
            overallPublishedAt = prefs[DeliveryKeys.overallPublishedAt],
            appPublishedAt = prefs[DeliveryKeys.appNoticeAt],
            overallDismissedAt = prefs[DeliveryKeys.overallDismissedAt],
            appDismissedAt = prefs[DeliveryKeys.appDismissedAt],
            overallPresent = notifications.hasScreen(),
            appPresent = notifications.hasApp(),
            lastPublishedMilestone = prefs[DeliveryKeys.overallMilestone],
            nextMilestone = awarenessMilestone(recorded) + 1,
            sampleDueInMillis = awarenessAlarmAt?.let { (it - SystemClock.elapsedRealtime()).coerceAtLeast(0) },
            usageAccess = access.hasUsageAccess(),
            notificationsAllowed = access.canNotify(),
            overallAllowed = settings.overallAwarenessEnabled,
            appAllowed = settings.appAwarenessEnabled,
            overallChannelEnabled = notifications.screenChannelEnabled(),
            appChannelEnabled = notifications.appChannelEnabled(),
            interactive = usage.isUnlockedAndInteractive() == true,
            batteryRestricted = access.isBatteryRestricted(),
            lastError = awarenessError,
        )
    }

    private fun awarenessPending(flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        app, 0, Intent(app, AwarenessSampleReceiver::class.java).setAction(AwarenessSampleReceiver.SAMPLE_ACTION), flags,
    )

    private fun taskFingerprint(task: Task) = "actions3|${task.status}|${task.dueAt}|${task.title}"

    private fun requestTaskNoticeRestore(id: String, delayMillis: Long) {
        val pending = Delivery.pending(app, Delivery.RESTORE_TASK, id)
        alarmManager?.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + delayMillis, pending)
        awarenessScope.launch {
            delay(delayMillis)
            try {
                refreshTaskNotifications()
            } catch (failure: IOException) {
                android.util.Log.w("IrlReceiver", "Could not restore the active timer notification", failure)
            }
        }
    }

    private fun cancelTaskNoticeRestore(id: String) {
        Delivery.existing(app, Delivery.RESTORE_TASK, id)?.let { pending ->
            alarmManager?.cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleAlarm(id: String, at: Long): Boolean {
        val manager = alarmManager ?: return false
        val exact = access.hasExactAlarms()
        val next = AlarmSlot(at, exact)
        if (scheduled[id] == next) return true
        val pending = Delivery.pending(app, Delivery.TIMER, id)
        try {
            if (exact) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            scheduled[id] = AlarmSlot(at, false)
            return true
        }
        scheduled[id] = next
        return true
    }

    private fun cancelAlarm(id: String) {
        cancelTaskNoticeRestore(id)
        val pending = Delivery.pending(app, Delivery.TIMER, id)
        alarmManager?.cancel(pending)
        pending.cancel()
        scheduled.remove(id)
    }

    private fun Long.dateIn(zone: ZoneId) = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

    private suspend fun <T> onPlatform(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { lock.withLock { block() } }

    private data class AlarmSlot(val at: Long, val exact: Boolean)
    private data class Presentation(val text: String, val art: Bitmap?)

    private companion object {
        const val MASCOT_EVENT_TTL_MILLIS = 10_000L
        const val DAY = 24L * 60 * MILLIS_PER_MINUTE
        const val RECONCILIATION_COOLDOWN = 30_000L
    }
}
