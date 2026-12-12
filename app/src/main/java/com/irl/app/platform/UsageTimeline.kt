package com.irl.app.platform

import java.time.LocalDate
import java.time.ZoneId

internal fun dayScope(date: LocalDate, zone: ZoneId) = "foreground|$date|${zone.id}"

internal enum class Signal {
    DISPLAY_ON, DISPLAY_OFF, LOCKED, UNLOCKED, APP_RESUMED, APP_PAUSED, SHUTDOWN, STARTUP,
}

internal data class UsageSignal(
    val at: Long,
    val signal: Signal,
    val app: String? = null,
    val activity: String? = null,
)

internal data class UsageMeasurement(
    val totalMillis: Long,
    val eligibleMillis: Long,
    val coverageKnown: Boolean,
    val interactiveAtEnd: Boolean?,
)

internal data class UsageCoveragePrefix(
    val totalMillis: Long,
    val eligibleMillis: Long,
    val exclusionRevision: Long,
)

/** Only a verified segment from this local day may contribute to a notification bucket. */
internal fun confirmedDailyMillis(
    midnight: Long,
    segmentStart: Long,
    now: Long,
    earlierMillis: Long?,
    segment: UsageMeasurement,
    liveStateMismatch: Boolean,
): Long? {
    if (segmentStart !in midnight..now) return null
    val prefix = earlierMillis?.takeIf { it in 0..(segmentStart - midnight) } ?: 0L
    if (segment.totalMillis !in 0..(now - segmentStart)) return null
    if (prefix == 0L && segment.totalMillis == 0L && now > midnight &&
        (liveStateMismatch || !segment.coverageKnown)) return null
    return prefix + segment.totalMillis
}

internal fun UsageMeasurement.withEarlierCoverage(
    prefix: UsageCoveragePrefix,
    revision: Long,
): UsageMeasurement = copy(
    totalMillis = totalMillis + prefix.totalMillis,
    eligibleMillis = eligibleMillis + if (prefix.exclusionRevision == revision) prefix.eligibleMillis else 0L,
)

internal object UsageTimeline {
    /**
     * Measures the union of foreground app intervals on an unlocked, interactive display.
     * Home activities and essential-use exclusions have different effects on the totals.
     */
    fun measure(
        events: List<UsageSignal>,
        start: Long,
        end: Long,
        excludedPackages: Set<String>,
        launcherPackages: Set<String> = emptySet(),
    ): UsageMeasurement {
        if (end <= start) return UsageMeasurement(0, 0, false, null)
        var screenOn: Boolean? = null
        var locked: Boolean? = null
        val foreground = mutableSetOf<Pair<String, String?>>()
        var total = 0L
        var eligible = 0L
        var known = true
        var cursor = start

        fun interactive(): Boolean? = when {
            screenOn == false || locked == true -> false
            screenOn == true && locked == false -> true
            else -> null
        }

        fun addUntil(to: Long) {
            val duration = to - cursor
            if (duration <= 0) return
            when (interactive()) {
                true -> {
                    if (foreground.any { it.first !in launcherPackages }) {
                        total += duration
                        if (foreground.any { it.first !in launcherPackages && it.first !in excludedPackages }) {
                            eligible += duration
                        }
                    }
                }
                null -> known = false
                false -> Unit
            }
            cursor = to
        }

        // The Android event cursor already returns events in chronological order. Preserve its
        // ordering for same-timestamp events.
        for (event in events) {
            if (event.at >= end) {
                // Startup can invalidate the open interval before midnight as well as after it.
                if (event.signal == Signal.STARTUP && screenOn != false) {
                    cursor = end
                    known = false
                }
                break
            }
            if (event.at > start) {
                if (event.signal == Signal.STARTUP && screenOn != false) {
                    // A missing shutdown event leaves the prior session without a reliable end.
                    // Skip the interval after the last observed event rather than adding downtime.
                    cursor = event.at
                    known = false
                } else addUntil(event.at)
            }
            val wasInteractive = interactive()
            when (event.signal) {
                Signal.DISPLAY_ON -> screenOn = true
                Signal.DISPLAY_OFF -> {
                    screenOn = false
                    foreground.clear()
                }
                Signal.LOCKED -> {
                    locked = true
                    foreground.clear()
                }
                Signal.UNLOCKED -> locked = false
                Signal.APP_RESUMED -> event.app?.let { foreground.add(it to event.activity) }
                Signal.APP_PAUSED -> event.app?.let { foreground.remove(it to event.activity) }
                Signal.SHUTDOWN, Signal.STARTUP -> {
                    // A persisted shutdown boundary can predate actual shutdown. An open
                    // interval crossing that boundary cannot prove a complete day.
                    if (event.at >= start && (wasInteractive == true ||
                            (event.signal == Signal.STARTUP && screenOn != false))
                    ) known = false
                    foreground.clear()
                    screenOn = false
                    locked = null
                }
            }
        }
        addUntil(end)
        return UsageMeasurement(total, eligible, known, interactive())
    }

}
