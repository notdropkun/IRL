package com.irl.app.platform

import com.irl.app.data.AwarenessFeedback
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.NotificationPersonality
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BehaviorRadarTest {
    private val social = setOf("com.social.a", "com.social.b")
    private val launchers = setOf("com.android.launcher")

    @Test
    fun pingPongDetectsFourSwitchesAcrossDistinctSocialAppsAndRespectsMutedApps() {
        val zone = ZoneOffset.UTC
        val date = LocalDate.of(2026, 12, 20)
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val m = 60_000L
        val events = listOf(
            UsageSignal(dayStart, Signal.DISPLAY_ON),
            UsageSignal(dayStart, Signal.UNLOCKED),
            UsageSignal(dayStart + m, Signal.APP_RESUMED, "com.social.a"),
            UsageSignal(dayStart + 2 * m, Signal.APP_RESUMED, "com.social.b"),
            UsageSignal(dayStart + 3 * m, Signal.APP_RESUMED, "com.social.a"),
            UsageSignal(dayStart + 4 * m, Signal.APP_RESUMED, "com.social.b"),
            UsageSignal(dayStart + 5 * m, Signal.APP_RESUMED, "com.social.a"),
        )
        val settings = IrlSettings(radarBedtimeEnabled = false)
        val analysis = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayStart + 6 * m,
            date = date,
            zone = zone,
            settings = settings,
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertEquals(RadarPattern.PING_PONG, analysis.candidate?.pattern)
        assertEquals(4, analysis.todayHops)

        val mutedAnalysis = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayStart + 6 * m,
            date = date,
            zone = zone,
            settings = settings.copy(mutedAppPackages = setOf("com.social.a")),
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertNull(mutedAnalysis.candidate)
    }

    @Test
    fun emptyPickupsExcludeSustainedAppUseAndTriggerOnceAfterFourInAnHour() {
        val zone = ZoneOffset.UTC
        val date = LocalDate.of(2026, 12, 20)
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val events = buildList {
            for (i in 0 until 4) {
                val base = dayStart + (i + 1) * 600_000L
                add(UsageSignal(base, Signal.DISPLAY_ON))
                add(UsageSignal(base, Signal.UNLOCKED))
                add(UsageSignal(base + 1_000L, Signal.APP_RESUMED, "com.android.launcher"))
                add(UsageSignal(base + 12_000L, Signal.LOCKED))
                add(UsageSignal(base + 12_000L, Signal.DISPLAY_OFF))
            }
            // Intentional short app check (18s in non-launcher app) should NOT count as empty pickup
            val real = dayStart + 3_000_000L
            add(UsageSignal(real, Signal.DISPLAY_ON))
            add(UsageSignal(real, Signal.UNLOCKED))
            add(UsageSignal(real + 1_000L, Signal.APP_RESUMED, "com.notes.app"))
            add(UsageSignal(real + 20_000L, Signal.DISPLAY_OFF))
        }
        val analysis = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayStart + 3_300_000L,
            date = date,
            zone = zone,
            settings = IrlSettings(radarBedtimeEnabled = false),
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertEquals(4, analysis.todayEmptyPickups)
        assertEquals(RadarPattern.EMPTY_PICKUP, analysis.candidate?.pattern)
    }

    @Test
    fun scrollBoutsBridgeShortLocksSurfaceOngoingCounterAndTriggerAtTwentyMinutes() {
        val zone = ZoneOffset.UTC
        val date = LocalDate.of(2026, 12, 20)
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val m = 60_000L
        val events = listOf(
            UsageSignal(dayStart + 10 * m, Signal.DISPLAY_ON),
            UsageSignal(dayStart + 10 * m, Signal.UNLOCKED),
            UsageSignal(dayStart + 10 * m, Signal.APP_RESUMED, "com.social.a"),
            // Brief 30s lock bridges cleanly into same bout
            UsageSignal(dayStart + 18 * m, Signal.LOCKED),
            UsageSignal(dayStart + 18 * m + 30_000L, Signal.UNLOCKED),
            UsageSignal(dayStart + 18 * m + 30_000L, Signal.APP_RESUMED, "com.social.b"),
        )
        val ongoingAt18 = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayStart + 28 * m,
            date = date,
            zone = zone,
            settings = IrlSettings(radarBedtimeEnabled = false),
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertNotNull(ongoingAt18.activeScrollBout)
        assertEquals(1, ongoingAt18.todayScrollBouts)
        assertTrue(ongoingAt18.activeScrollBout!!.formatOngoingLine().contains("Bout #1 today"))

        val triggeredAt21 = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayStart + 31 * m,
            date = date,
            zone = zone,
            settings = IrlSettings(radarBedtimeEnabled = false),
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertEquals(RadarPattern.SCROLL_BOUT, triggeredAt21.candidate?.pattern)
    }

    @Test
    fun bedtimeDriftHandlesMidnightWraparoundAndDstFallBackMatchesTotalUsage() {
        val zone = ZoneId.of("America/New_York")
        val dstDate = LocalDate.of(2026, 11, 1) // 25-hour fall-back day
        val dayStart = dstDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = dstDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = listOf(
            UsageSignal(dayStart, Signal.DISPLAY_ON),
            UsageSignal(dayStart, Signal.UNLOCKED),
            UsageSignal(dayStart, Signal.APP_RESUMED, "com.social.a"),
        )
        val settings = IrlSettings(
            radarBedtimeEnabled = true,
            bedtimeStartMinutes = 23 * 60,
            bedtimeEndMinutes = 7 * 60,
        )
        val checkAt = dayStart + 20 * 60_000L // 00:20 local time -> inside wrapped 23:00-07:00 window!
        val bedtimeAnalysis = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = checkAt,
            date = dstDate,
            zone = zone,
            settings = settings,
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertEquals("2026-10-31", bedtimeAnalysis.bedtimeNightKey)
        assertEquals(RadarPattern.BEDTIME, bedtimeAnalysis.candidate?.pattern)

        val fullDst = BehaviorRadar.analyze(
            events = events,
            dayStart = dayStart,
            now = dayEnd,
            date = dstDate,
            zone = zone,
            settings = settings,
            socialPackages = social,
            launcherPackages = launchers,
        )
        assertEquals(24, fullDst.hourlyRows.size)
        assertEquals(25 * 3_600_000L, fullDst.hourlyRows.sumOf { it.activeMillis })
        assertEquals(UsageTimeline.measure(events, dayStart, dayEnd, emptySet()).totalMillis,
            fullDst.hourlyRows.sumOf { it.activeMillis })
    }

    @Test
    fun arbiterEnforcesTenMinuteGlobalGateAndPatternCooldownsWithoutEscalating() {
        val candidate = RadarCueCandidate(RadarPattern.PING_PONG, "com.social.a", 4, 10, null)
        val now = 100 * 60_000L
        assertNull(
            AwarenessArbiter.approveRadarCue(
                candidate,
                now,
                AwarenessArbiter.History(lastHeadsUpAt = now - 9 * 60_000L),
            ),
        )
        assertNull(
            AwarenessArbiter.approveRadarCue(
                candidate,
                now,
                AwarenessArbiter.History(lastPingPongAt = now - 29 * 60_000L),
            ),
        )
        assertNotNull(
            AwarenessArbiter.approveRadarCue(
                candidate,
                now,
                AwarenessArbiter.History(
                    lastHeadsUpAt = now - 10 * 60_000L,
                    lastPingPongAt = now - 30 * 60_000L,
                ),
            ),
        )
        assertTrue(AwarenessArbiter.shouldSoftenRoutineMilestone(IrlSpace.DEEP_FOCUS))
        assertFalse(AwarenessArbiter.shouldSoftenRoutineMilestone(IrlSpace.DEFAULT))
    }

    @Test
    fun copyFeedbackWeightsPreferHelpfulVariantOutsideExplorationTurns() {
        val weights = NotificationCopy.feedbackWeights(
            listOf(
                AwarenessFeedback("1", "PING_PONG", "PING_PONG|CASUAL|0", helpful = -1, createdAt = 1L),
                AwarenessFeedback("2", "PING_PONG", "PING_PONG|CASUAL|1", helpful = 1, createdAt = 2L),
            ),
        )
        val chosen = NotificationCopy.selectRadarHint(
            pattern = RadarPattern.PING_PONG,
            personality = NotificationPersonality.CASUAL,
            index = 1, // non-exploration slot (index % 5 != 0)
            count = 4,
            minutes = 10,
            feedbackWeights = weights,
        )
        assertEquals("PING_PONG|CASUAL|1", chosen.variantKey)
    }
}
