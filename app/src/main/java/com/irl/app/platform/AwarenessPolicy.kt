package com.irl.app.platform

internal const val AWARENESS_STEP = 5 * MILLIS_PER_MINUTE
internal const val APP_AWARENESS_THRESHOLD = AWARENESS_STEP
private const val RETURN_GAP = 30_000L
private const val APP_POST_COOLDOWN = MILLIS_PER_MINUTE

internal fun awarenessMilestone(activeMillis: Long): Long = activeMillis.coerceAtLeast(0L) / AWARENESS_STEP

internal fun awarenessSampleDelay(activeMillis: Long): Long =
    (AWARENESS_STEP - activeMillis.coerceAtLeast(0L) % AWARENESS_STEP).coerceAtLeast(1_000L)

internal fun keepAwarenessAlarm(armedAt: Long?, nextAt: Long): Boolean =
    armedAt != null && armedAt <= nextAt + 5_000L

internal fun eligibleAppNotice(
    sample: ForegroundAppUsage,
    previous: AppNoticeHistory,
    now: Long,
    dismissedBucket: Long?,
    allowRefresh: Boolean = false,
    detectLoop: Boolean = false,
    lastLoopAt: Long? = null,
): AppNoticeReason? {
    if (dismissedBucket != null && awarenessMilestone(sample.activeMillis) <= dismissedBucket) return null
    if (detectLoop && sample.activeMillis >= APP_AWARENESS_THRESHOLD &&
        (previous.postedAt == 0L || now - previous.postedAt >= APP_POST_COOLDOWN) &&
        loopDue(sample, lastLoopAt, now)
    ) return AppNoticeReason.LOOP
    return appNoticeReason(sample, previous, now) ?: AppNoticeReason.MILESTONE.takeIf {
        dismissedBucket == null && allowRefresh && sample.packageName == previous.packageName
    }
}

internal fun shouldPublishOverall(
    milestone: Long,
    lastPublished: Long,
    dismissedAt: Long?,
    mayRecover: Boolean,
    visible: Boolean,
    contentChanged: Boolean,
    restoreAfterSwipe: Boolean = false,
): Boolean {
    if (restoreAfterSwipe && dismissedAt != null && milestone == dismissedAt) return true
    if (dismissedAt != null && milestone <= dismissedAt) return false
    return milestone > lastPublished || (!visible && mayRecover) || (visible && contentChanged)
}

internal fun shouldAlertOverallMilestone(
    bucket: Long, previousBucket: Long?, restoreAfterSwipe: Boolean, interactive: Boolean,
): Boolean = previousBucket != null && bucket > previousBucket && !restoreAfterSwipe && interactive

internal data class ForegroundAppUsage(
    val packageName: String,
    val activeMillis: Long,
    val visitStart: Long,
    val previousExit: Long?,
    val observedOpenings: Int = 0,
    val recentOpenings: Int = 0,
)

internal fun loopDue(sample: ForegroundAppUsage, lastPromptAt: Long?, now: Long): Boolean =
    sample.recentOpenings >= 3 && (lastPromptAt == null || now - lastPromptAt >= 30 * MILLIS_PER_MINUTE)

internal fun intentionDue(startedAt: Long, lastPromptFor: Long?, now: Long): Boolean =
    startedAt > 0 && lastPromptFor != startedAt &&
        now - startedAt in (10 * MILLIS_PER_MINUTE)..(120 * MILLIS_PER_MINUTE)

/**
 * Samples are based on actual Android usage events, never a list of installed apps. Only one
 * foreground visit is attributed at a time. Split-screen participants can take turns, but never
 * receive credit for the same wall-clock interval.
 */
internal object ForegroundAwareness {
    fun measure(events: List<UsageSignal>, start: Long, end: Long): ForegroundAppUsage? {
        if (end <= start) return null
        var screenOn = false
        var unlocked = false
        var cursor = start
        val resumed = linkedSetOf<Pair<String, String?>>()
        val appMillis = mutableMapOf<String, Long>()
        val lastExit = mutableMapOf<String, Long>()
        val openings = mutableMapOf<String, Int>()
        val recentOpenings = mutableMapOf<String, Int>()
        val windowStart = maxOf(start, end - 10 * MILLIS_PER_MINUTE)
        var lastForegroundApp: String? = null
        var visitStart = start
        var previousExit: Long? = null

        fun primary(): String? =
            if (screenOn && unlocked) resumed.lastOrNull()?.first else null

        fun accumulate(to: Long, active: String?) {
            if (to <= cursor) return
            if (active != null) appMillis[active] = (appMillis[active] ?: 0L) + to - cursor
            cursor = to
        }

        for (event in events) {
            if (event.at >= end) break
            val before = primary()
            if (event.signal == Signal.STARTUP && screenOn) {
                cursor = maxOf(cursor, event.at)
            } else {
                accumulate(event.at, before)
            }
            when (event.signal) {
                Signal.DISPLAY_ON -> screenOn = true
                Signal.DISPLAY_OFF -> {
                    screenOn = false
                    resumed.clear()
                }
                Signal.LOCKED -> {
                    unlocked = false
                    resumed.clear()
                }
                Signal.UNLOCKED -> unlocked = true
                Signal.APP_RESUMED -> event.app?.let { name ->
                    val activity = name to event.activity
                    // Android can resume the activity being revealed before the keyguard reports
                    // unlock. Keep that candidate while the display is on. primary() still
                    // excludes all locked time, and lock, off, or a pause removes stale activities.
                    if (screenOn) resumed.add(activity)
                }
                Signal.APP_PAUSED -> event.app?.let { resumed.remove(it to event.activity) }
                Signal.SHUTDOWN, Signal.STARTUP -> {
                    screenOn = false
                    unlocked = false
                    resumed.clear()
                    recentOpenings.clear()
                    lastForegroundApp = null
                }
            }
            val after = primary()
            if (before != after) {
                if (before != null) lastExit[before] = event.at
                if (after != null) {
                    visitStart = event.at
                    previousExit = lastExit[after]
                    if (event.at >= start && event.signal == Signal.APP_RESUMED && after != lastForegroundApp) {
                        if (event.at >= windowStart) recentOpenings[after] = (recentOpenings[after] ?: 0) + 1
                        val count = openings[after] ?: 0
                        if (count == 0 || previousExit?.let { event.at - it >= RETURN_GAP } == true) {
                            openings[after] = count + 1
                        }
                    }
                    lastForegroundApp = after
                }
            }
        }
        val current = primary()
        accumulate(end, current)
        return current?.let { name ->
            ForegroundAppUsage(name, appMillis[name] ?: 0L, visitStart, previousExit,
                openings[name] ?: 0, recentOpenings[name] ?: 0)
        }
    }
}

internal data class AppNoticeHistory(
    val packageName: String? = null,
    val usageBucket: Long = -1,
    val visitStart: Long = 0,
    val postedAt: Long = 0,
)

internal enum class AppNoticeReason { THRESHOLD, RETURN, MILESTONE, LOOP }

internal fun appNoticeReason(
    sample: ForegroundAppUsage,
    previous: AppNoticeHistory,
    now: Long,
): AppNoticeReason? {
    if (sample.activeMillis < APP_AWARENESS_THRESHOLD ||
        (previous.postedAt > 0 && now - previous.postedAt < APP_POST_COOLDOWN)
    ) return null
    val meaningfullyReturned = sample.previousExit?.let { sample.visitStart - it >= RETURN_GAP } == true
    if (sample.packageName != previous.packageName) {
        return if (meaningfullyReturned) AppNoticeReason.RETURN else AppNoticeReason.THRESHOLD
    }
    if (sample.visitStart > previous.visitStart && meaningfullyReturned) return AppNoticeReason.RETURN
    if (awarenessMilestone(sample.activeMillis) > previous.usageBucket) return AppNoticeReason.MILESTONE
    return null
}

internal fun formatAwarenessTime(millis: Long): String {
    val minutes = millis.coerceAtLeast(0L) / MILLIS_PER_MINUTE
    return if (minutes < 60L) "$minutes min" else "${minutes / 60L} h ${minutes % 60L} min"
}
