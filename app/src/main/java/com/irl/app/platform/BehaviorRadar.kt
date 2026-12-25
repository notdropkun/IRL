package com.irl.app.platform

import com.irl.app.data.HourlyRhythm
import com.irl.app.data.IrlSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal enum class RadarPattern { PING_PONG, EMPTY_PICKUP, SCROLL_BOUT, BEDTIME }

internal data class ScrollBoutStatus(
    val boutNumberToday: Int,
    val currentBoutMinutes: Int,
    val unbrokenMillis: Long,
    val recentSwitches10m: Int,
    val activePackage: String,
) {
    fun formatOngoingLine(): String {
        val base = "Bout #$boutNumberToday today · $currentBoutMinutes min unbroken"
        return if (recentSwitches10m >= 3) "$base · $recentSwitches10m switches in 10m" else base
    }
}

internal data class RadarCueCandidate(
    val pattern: RadarPattern,
    val packageName: String?,
    val count: Int,
    val minutes: Int,
    val bedtimeNightKey: String?,
)

internal data class RadarDayAnalysis(
    val hourlyRows: List<HourlyRhythm>,
    val activeScrollBout: ScrollBoutStatus?,
    val candidate: RadarCueCandidate?,
    val todayScrollBouts: Int,
    val todayEmptyPickups: Int,
    val todayHops: Int,
    val bedtimeNightKey: String?,
    val bedtimeActiveMillis: Long,
)

internal object BehaviorRadar {
    const val HOP_WINDOW_MILLIS = 10 * 60_000L
    const val EMPTY_PICKUP_WINDOW_MILLIS = 60 * 60_000L
    const val EMPTY_PICKUP_MAX_DURATION_MILLIS = 30_000L
    const val EMPTY_PICKUP_MAX_APP_MILLIS = 10_000L
    const val SCROLL_BOUT_BRIDGE_MILLIS = 60_000L
    const val SCROLL_BOUT_MIN_MILLIS = 5 * 60_000L
    const val SCROLL_BOUT_CUE_MILLIS = 20 * 60_000L
    const val BEDTIME_CUE_MILLIS = 10 * 60_000L
    const val HOP_THRESHOLD = 4
    const val EMPTY_PICKUP_THRESHOLD = 4

    private data class HourSlice(val hour: Int, val start: Long, val end: Long)
    private class HourAccumulator(val hour: Int) {
        var activeMillis: Long = 0L
        var eligibleMillis: Long = 0L
        var emptyPickupCount: Int = 0
        var scrollBoutCount: Int = 0
        var hopCount: Int = 0
        var longestSocialStreakMillis: Long = 0L
    }

    private data class BoutState(
        var activeMillis: Long = 0L,
        var countedToday: Boolean = false,
        var gapStartedAt: Long? = null,
    )

    private data class BedtimeWindow(val nightKey: String, val start: Long, val end: Long)

    fun analyze(
        events: List<UsageSignal>,
        dayStart: Long,
        now: Long,
        date: LocalDate,
        zone: ZoneId,
        settings: IrlSettings,
        socialPackages: Set<String>,
        launcherPackages: Set<String>,
        lastBedtimeNightKey: String? = null,
    ): RadarDayAnalysis {
        val dayEnd = minOf(now, date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
        val slices = buildHourSlices(date, zone, dayStart, dayEnd)
        val buckets = Array(24) { HourAccumulator(it) }
        val activeSocial = socialPackages - settings.excludedPackages - launcherPackages

        val bedtimeWindow = resolveBedtimeWindow(now, zone, settings)
        var bedtimeActiveMillis = 0L

        var screenOn: Boolean? = null
        var locked: Boolean? = null
        val foreground = linkedSetOf<Pair<String, String?>>()
        var cursor = events.firstOrNull()?.at?.let { minOf(it, dayStart) } ?: dayStart

        var sessionStart: Long? = null
        var sessionNonLauncherMillis = 0L
        val emptyPickupTimes = mutableListOf<Long>()

        var lastNonLauncherApp: String? = null
        val recentSocialTransitions = mutableListOf<Pair<Long, String>>()
        var todayHops = 0
        var todayEmptyPickups = 0
        var todayScrollBouts = 0

        var bout: BoutState? = null
        var currentScrollSessionApp: String? = null

        fun interactive(): Boolean = screenOn == true && locked == false
        fun currentForegroundApp(): String? = if (interactive()) {
            foreground.lastOrNull { it.first !in launcherPackages }?.first
        } else null

        fun hourOf(ts: Long): Int = Instant.ofEpochMilli(ts).atZone(zone).hour

        fun closeBoutIfGapExceeded(at: Long) {
            val activeBout = bout ?: return
            val gapStart = activeBout.gapStartedAt ?: return
            if (at - gapStart >= SCROLL_BOUT_BRIDGE_MILLIS) {
                bout = null
            }
        }

        fun countBoutMilestoneIfNeeded(at: Long) {
            val activeBout = bout ?: return
            if (!activeBout.countedToday && activeBout.activeMillis >= SCROLL_BOUT_MIN_MILLIS && at >= dayStart) {
                activeBout.countedToday = true
                todayScrollBouts++
                if (at in dayStart until dayEnd) {
                    buckets[hourOf(at)].scrollBoutCount++
                }
            }
        }

        fun advanceInterval(to: Long) {
            val from = cursor
            if (to <= from) return
            val duration = to - from
            val isInteractive = interactive()
            val hasNonLauncher = isInteractive && foreground.any { it.first !in launcherPackages }
            val hasEligible = isInteractive && foreground.any {
                it.first !in launcherPackages && it.first !in settings.excludedPackages
            }
            val fgApp = currentForegroundApp()
            val inSocial = fgApp != null && fgApp in activeSocial

            if (hasNonLauncher) {
                sessionNonLauncherMillis += duration
            }
            if (inSocial) {
                val activeBout = bout ?: BoutState().also { bout = it }
                if (activeBout.gapStartedAt != null) {
                    if (from - activeBout.gapStartedAt!! >= SCROLL_BOUT_BRIDGE_MILLIS) {
                        bout = BoutState()
                    } else {
                        activeBout.gapStartedAt = null
                    }
                }
                val current = bout!!
                val wasCounted = current.countedToday
                val beforeMillis = current.activeMillis
                current.activeMillis += duration
                currentScrollSessionApp = fgApp
                if (!wasCounted && current.activeMillis >= SCROLL_BOUT_MIN_MILLIS) {
                    val crossedAt = from + (SCROLL_BOUT_MIN_MILLIS - beforeMillis).coerceAtLeast(0L)
                    countBoutMilestoneIfNeeded(crossedAt)
                }
            } else {
                val activeBout = bout
                if (activeBout != null && activeBout.gapStartedAt == null) {
                    activeBout.gapStartedAt = from
                }
                closeBoutIfGapExceeded(to)
            }

            if (hasEligible && bedtimeWindow != null && from < bedtimeWindow.end && to > bedtimeWindow.start) {
                val overlap = minOf(to, bedtimeWindow.end) - maxOf(from, bedtimeWindow.start)
                if (overlap > 0L) bedtimeActiveMillis += overlap
            }

            val clippedStart = maxOf(from, dayStart)
            val clippedEnd = minOf(to, dayEnd)
            if (clippedEnd > clippedStart) {
                for (slice in slices) {
                    if (slice.end <= clippedStart) continue
                    if (slice.start >= clippedEnd) break
                    val overlap = minOf(clippedEnd, slice.end) - maxOf(clippedStart, slice.start)
                    if (overlap > 0L) {
                        val acc = buckets[slice.hour]
                        if (hasNonLauncher) acc.activeMillis += overlap
                        if (hasEligible) acc.eligibleMillis += overlap
                        if (inSocial) {
                            val activeLen = bout?.activeMillis ?: 0L
                            if (activeLen > acc.longestSocialStreakMillis) {
                                acc.longestSocialStreakMillis = activeLen
                            }
                        }
                    }
                }
            }
            cursor = to
        }

        for (event in events) {
            if (event.at > now) break
            if (event.at > cursor) advanceInterval(event.at)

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
                Signal.APP_RESUMED -> event.app?.let { pkg ->
                    if (screenOn != false) {
                        val key = pkg to event.activity
                        foreground.remove(key)
                        foreground.add(key)
                    }
                }
                Signal.APP_PAUSED -> event.app?.let { pkg ->
                    foreground.remove(pkg to event.activity)
                }
                Signal.SHUTDOWN, Signal.STARTUP -> {
                    screenOn = false
                    locked = null
                    foreground.clear()
                    bout = null
                }
            }

            val nowInteractive = interactive()
            if (!wasInteractive && nowInteractive) {
                sessionStart = event.at
                sessionNonLauncherMillis = 0L
            } else if (wasInteractive && !nowInteractive) {
                val started = sessionStart
                if (started != null) {
                    val sessionDuration = event.at - started
                    if (sessionDuration in 1L until EMPTY_PICKUP_MAX_DURATION_MILLIS &&
                        sessionNonLauncherMillis < EMPTY_PICKUP_MAX_APP_MILLIS
                    ) {
                        emptyPickupTimes += event.at
                        if (event.at in dayStart until dayEnd) {
                            todayEmptyPickups++
                            buckets[hourOf(event.at)].emptyPickupCount++
                        }
                    }
                }
                sessionStart = null
                sessionNonLauncherMillis = 0L
            }

            if (nowInteractive && event.signal == Signal.APP_RESUMED) {
                val resumedApp = event.app
                if (resumedApp != null && resumedApp !in launcherPackages) {
                    if (resumedApp != lastNonLauncherApp) {
                        if (lastNonLauncherApp != null && resumedApp in activeSocial) {
                            recentSocialTransitions += event.at to resumedApp
                            if (event.at in dayStart until dayEnd) {
                                todayHops++
                                buckets[hourOf(event.at)].hopCount++
                            }
                        }
                        lastNonLauncherApp = resumedApp
                    }
                    if (resumedApp in activeSocial) {
                        val activeBout = bout
                        if (activeBout?.gapStartedAt != null) {
                            if (event.at - activeBout.gapStartedAt!! < SCROLL_BOUT_BRIDGE_MILLIS) {
                                activeBout.gapStartedAt = null
                            } else {
                                bout = BoutState()
                            }
                        }
                    }
                }
            }
        }

        if (now > cursor) advanceInterval(now)

        val hopCutoff = now - HOP_WINDOW_MILLIS
        val windowTransitions = recentSocialTransitions.filter { it.first in hopCutoff..now }
        val recentSwitches10m = windowTransitions.size
        val distinctHopPackages = windowTransitions.mapTo(mutableSetOf()) { it.second }

        val pickupCutoff = now - EMPTY_PICKUP_WINDOW_MILLIS
        val recentEmptyPickups60m = emptyPickupTimes.count { it in pickupCutoff..now }

        val fgApp = currentForegroundApp()
        val fgSocial = fgApp != null && fgApp in activeSocial
        val fgUnmuted = fgApp != null && fgApp !in settings.mutedAppPackages

        val currentBout = bout?.takeIf {
            it.gapStartedAt == null || now - it.gapStartedAt!! < SCROLL_BOUT_BRIDGE_MILLIS
        }
        val activeScrollBout = if (fgSocial && fgUnmuted && currentBout != null && currentBout.activeMillis >= SCROLL_BOUT_MIN_MILLIS) {
            ScrollBoutStatus(
                boutNumberToday = todayScrollBouts.coerceAtLeast(1),
                currentBoutMinutes = (currentBout.activeMillis / 60_000L).toInt().coerceAtLeast(1),
                unbrokenMillis = currentBout.activeMillis,
                recentSwitches10m = recentSwitches10m,
                activePackage = fgApp,
            )
        } else null

        val candidate = when {
            settings.radarBedtimeEnabled &&
                bedtimeWindow != null &&
                now in bedtimeWindow.start until bedtimeWindow.end &&
                bedtimeActiveMillis >= BEDTIME_CUE_MILLIS &&
                lastBedtimeNightKey != bedtimeWindow.nightKey -> RadarCueCandidate(
                pattern = RadarPattern.BEDTIME,
                packageName = null,
                count = 1,
                minutes = (bedtimeActiveMillis / 60_000L).toInt(),
                bedtimeNightKey = bedtimeWindow.nightKey,
            )
            settings.radarScrollBoutEnabled &&
                fgSocial && fgUnmuted &&
                currentBout != null &&
                currentBout.activeMillis >= SCROLL_BOUT_CUE_MILLIS -> RadarCueCandidate(
                pattern = RadarPattern.SCROLL_BOUT,
                packageName = currentScrollSessionApp ?: fgApp,
                count = todayScrollBouts.coerceAtLeast(1),
                minutes = (currentBout.activeMillis / 60_000L).toInt(),
                bedtimeNightKey = null,
            )
            settings.radarHoppingEnabled &&
                fgSocial && fgUnmuted &&
                recentSwitches10m >= HOP_THRESHOLD &&
                distinctHopPackages.size >= 2 -> RadarCueCandidate(
                pattern = RadarPattern.PING_PONG,
                packageName = fgApp,
                count = recentSwitches10m,
                minutes = 10,
                bedtimeNightKey = null,
            )
            settings.radarEmptyPickupEnabled &&
                recentEmptyPickups60m >= EMPTY_PICKUP_THRESHOLD -> RadarCueCandidate(
                pattern = RadarPattern.EMPTY_PICKUP,
                packageName = null,
                count = recentEmptyPickups60m,
                minutes = 60,
                bedtimeNightKey = null,
            )
            else -> null
        }

        val dateString = date.toString()
        val hourlyRows = buckets.map { acc ->
            HourlyRhythm(
                date = dateString,
                hour = acc.hour,
                zoneId = zone.id,
                exclusionRevision = settings.exclusionRevision,
                activeMillis = acc.activeMillis,
                eligibleMillis = acc.eligibleMillis,
                emptyPickupCount = acc.emptyPickupCount,
                scrollBoutCount = acc.scrollBoutCount,
                hopCount = acc.hopCount,
                longestSocialStreakMillis = acc.longestSocialStreakMillis,
                reconciledAt = now,
            )
        }

        return RadarDayAnalysis(
            hourlyRows = hourlyRows,
            activeScrollBout = activeScrollBout,
            candidate = candidate,
            todayScrollBouts = todayScrollBouts,
            todayEmptyPickups = todayEmptyPickups,
            todayHops = todayHops,
            bedtimeNightKey = bedtimeWindow?.nightKey,
            bedtimeActiveMillis = bedtimeActiveMillis,
        )
    }

    private fun buildHourSlices(
        date: LocalDate,
        zone: ZoneId,
        dayStart: Long,
        dayEnd: Long,
    ): List<HourSlice> {
        if (dayEnd <= dayStart) return emptyList()
        val slices = mutableListOf<HourSlice>()
        var cursorZdt = date.atStartOfDay(zone)
        while (true) {
            val start = cursorZdt.toInstant().toEpochMilli()
            if (start >= dayEnd) break
            val nextZdt = cursorZdt.plusHours(1)
            val end = minOf(dayEnd, nextZdt.toInstant().toEpochMilli())
            if (end > dayStart) {
                slices += HourSlice(cursorZdt.hour, maxOf(start, dayStart), end)
            }
            cursorZdt = nextZdt
        }
        return slices
    }

    private fun resolveBedtimeWindow(now: Long, zone: ZoneId, settings: IrlSettings): BedtimeWindow? {
        if (!settings.radarBedtimeEnabled) return null
        val startMin = settings.bedtimeStartMinutes?.coerceIn(0, 1_439) ?: return null
        val endMin = settings.bedtimeEndMinutes?.coerceIn(0, 1_439) ?: return null
        if (startMin == endMin) return null
        val zdt = Instant.ofEpochMilli(now).atZone(zone)
        val minuteOfDay = zdt.hour * 60 + zdt.minute
        val localDate = zdt.toLocalDate()
        val nightDate = if (startMin > endMin && minuteOfDay < endMin) localDate.minusDays(1) else localDate
        val windowStart = nightDate.atStartOfDay(zone).plusMinutes(startMin.toLong()).toInstant().toEpochMilli()
        val endDate = if (startMin < endMin) nightDate else nightDate.plusDays(1)
        val windowEnd = endDate.atStartOfDay(zone).plusMinutes(endMin.toLong()).toInstant().toEpochMilli()
        if (windowEnd <= windowStart) return null
        return BedtimeWindow(nightDate.toString(), windowStart, windowEnd)
    }
}
