package com.irl.app.platform

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class UsageTimelineTest {
    @Test
    fun `unlocked display with no foreground application adds no screen time`() {
        val events = listOf(event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(10, Signal.APP_RESUMED, "reader"), event(20, Signal.APP_PAUSED, "reader"))
        assertEquals(10L, UsageTimeline.measure(events, 0, 60, emptySet()).totalMillis)
    }

    @Test
    fun `upgrade and rollover discard only prior awareness scope`() {
        val preferences = mutablePreferencesOf(
            DeliveryKeys.awarenessSampleTotal to 34 * 3_600_000L,
            DeliveryKeys.overallMilestone to 408L,
            DeliveryKeys.overallNotificationToken to "previous-card",
            DeliveryKeys.pendingXp to 50,
            DeliveryKeys.alarmIds to setOf("running-task"),
        )
        DeliveryKeys.beginAwarenessDay(preferences, "2026-12-08|Asia/Kolkata")
        assertEquals(null, preferences[DeliveryKeys.awarenessSampleTotal])
        assertEquals(null, preferences[DeliveryKeys.overallMilestone])
        assertEquals(null, preferences[DeliveryKeys.overallNotificationToken])
        preferences[DeliveryKeys.overallMilestone] = 2L
        DeliveryKeys.beginAwarenessDay(preferences, "2026-12-08|Asia/Kolkata")
        assertEquals(2L, preferences[DeliveryKeys.overallMilestone])
        DeliveryKeys.beginAwarenessDay(preferences, "2026-12-09|Asia/Kolkata")
        assertEquals(null, preferences[DeliveryKeys.overallMilestone])
        assertEquals(setOf("running-task"), preferences[DeliveryKeys.alarmIds])
        assertEquals(50, preferences[DeliveryKeys.pendingXp])
    }
    @Test
    fun `overnight monitoring ignores a legacy 34 hour total and restarts buckets at local midnight`() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 12, 8)
        val midnight = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val start = midnight - 11 * 60_000L
        val events = listOf(event(start, Signal.DISPLAY_ON), event(start, Signal.UNLOCKED),
            event(start, Signal.APP_RESUMED, "reader"))
        val now = midnight + 3 * 60_000L
        val after = UsageTimeline.measure(events, midnight, now, emptySet())
        val today = requireNotNull(confirmedDailyMillis(midnight, midnight, now, 34 * 3_600_000L, after, false))
        assertEquals(180_000L, today)
        assertEquals(0L, awarenessMilestone(today))
        assertEquals(660_000L, UsageTimeline.measure(events, start, midnight, emptySet()).totalMillis)
        assertFalse(dayScope(date, zone) == dayScope(date.minusDays(1), zone))
        assertFalse(dayScope(date, zone) == dayScope(date, ZoneId.of("UTC")))
    }

    @Test
    fun `fall back day includes both repeated hours and unknown samples stay unknown`() {
        val zone = ZoneId.of("America/New_York")
        val date = LocalDate.of(2026, 11, 1)
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = listOf(event(start, Signal.DISPLAY_ON), event(start, Signal.UNLOCKED),
            event(start, Signal.APP_RESUMED, "reader"))
        val day = UsageTimeline.measure(events, start, end, emptySet())
        assertEquals(25 * 3_600_000L, confirmedDailyMillis(start, start, end, null, day, false))
        val unknown = UsageTimeline.measure(emptyList(), start, end, emptySet())
        assertEquals(null, confirmedDailyMillis(start, start, end, null, unknown, false))
    }

    @Test
    fun `resumed confirmed usage accepts only an earlier same-day segment that fits before restart`() {
        val sample = UsageMeasurement(20, 20, false, true)
        assertEquals(50L, confirmedDailyMillis(1_000, 1_040, 1_080, 30L, sample, false))
        assertEquals(20L, confirmedDailyMillis(1_000, 1_040, 1_080, 90L, sample, false))
        assertEquals(null, confirmedDailyMillis(1_000, 1_040, 1_030, 30L, sample, false))
    }

    @Test
    fun `an unlocked interval is counted once even with overlapping apps`() {
        val events = listOf(
            event(0, Signal.DISPLAY_OFF), event(0, Signal.LOCKED),
            event(10, Signal.DISPLAY_ON), event(12, Signal.UNLOCKED),
            event(13, Signal.APP_RESUMED, "first"), event(14, Signal.APP_RESUMED, "second"),
            event(20, Signal.APP_PAUSED, "first"), event(30, Signal.LOCKED),
            event(40, Signal.DISPLAY_OFF),
        )
        val result = UsageTimeline.measure(events, 5, 50, emptySet())
        assertEquals(17L, result.totalMillis)
        assertEquals(17L, result.eligibleMillis)
        assertTrue(result.coverageKnown)
    }

    @Test
    fun `local midnight partitions a continuous session without double counting`() {
        val events = listOf(
            event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(0, Signal.APP_RESUMED, "reader"),
            event(20, Signal.DISPLAY_OFF),
        )
        val previous = UsageTimeline.measure(events, 5, 15, emptySet())
        val current = UsageTimeline.measure(events, 15, 25, emptySet())
        assertEquals(10L, previous.totalMillis)
        assertEquals(5L, current.totalMillis)
    }

    @Test
    fun `exclusions apply only while all known foreground apps are excluded`() {
        val events = listOf(
            event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(5, Signal.APP_RESUMED, "school"), event(15, Signal.APP_RESUMED, "other"),
            event(20, Signal.APP_PAUSED, "school"), event(30, Signal.DISPLAY_OFF),
        )
        val result = UsageTimeline.measure(events, 0, 40, setOf("school"))
        assertEquals(25L, result.totalMillis)
        assertEquals(15L, result.eligibleMillis)
    }

    @Test
    fun `missing initial state cannot prove zero usage`() {
        val events = listOf(event(70, Signal.DISPLAY_OFF))
        val result = UsageTimeline.measure(events, 20, 90, emptySet())
        assertEquals(0L, result.totalMillis)
        assertFalse(result.coverageKnown)
    }

    @Test
    fun `shutdown closes activity and startup never treats device downtime as usage`() {
        val events = listOf(
            event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(0, Signal.APP_RESUMED, "reader"),
            event(15, Signal.SHUTDOWN), event(60, Signal.STARTUP),
            event(65, Signal.DISPLAY_ON), event(70, Signal.UNLOCKED),
            event(70, Signal.APP_RESUMED, "reader"),
        )
        val result = UsageTimeline.measure(events, 0, 100, emptySet())
        assertEquals(45L, result.totalMillis)
        assertFalse(result.coverageKnown)
    }

    @Test
    fun `startup without shutdown cannot charge the open tail to screen time`() {
        val events = listOf(
            event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(10, Signal.APP_RESUMED, "first"), event(80, Signal.STARTUP),
            event(90, Signal.DISPLAY_ON), event(95, Signal.UNLOCKED),
            event(95, Signal.APP_RESUMED, "reader"),
        )
        val result = UsageTimeline.measure(events, 0, 100, emptySet())
        assertEquals(5L, result.totalMillis)
        assertFalse(result.coverageKnown)
    }

    @Test
    fun `resumed day keeps a fixed earlier aggregate without counting it twice`() {
        val prior = UsageCoveragePrefix(150, 90, exclusionRevision = 2)
        val firstSample = UsageMeasurement(20, 10, true, true)
        val laterSample = firstSample.copy(totalMillis = 50, eligibleMillis = 40)
        assertEquals(170L, firstSample.withEarlierCoverage(prior, 2).totalMillis)
        assertEquals(100L, firstSample.withEarlierCoverage(prior, 2).eligibleMillis)
        val later = laterSample.withEarlierCoverage(prior, 2)
        assertEquals(200L, later.totalMillis)
        assertEquals(130L, later.eligibleMillis)
    }

    @Test
    fun `changed exclusions keep recorded total but exclude incompatible eligible prefix`() {
        val sample = UsageMeasurement(50, 40, true, false)
        val session = sample.withEarlierCoverage(UsageCoveragePrefix(150, 90, 2), 3)
        assertEquals(200L, session.totalMillis)
        assertEquals(40L, session.eligibleMillis)
    }

    @Test
    fun `launcher, locked, and screen off intervals add no time to either total`() {
        val home = "fixture.dynamic.launcher"
        val events = listOf(event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(0, Signal.APP_RESUMED, home), event(10, Signal.APP_RESUMED, "reader"),
            event(20, Signal.APP_PAUSED, "reader"), event(30, Signal.LOCKED),
            event(30, Signal.APP_RESUMED, "reader"), event(40, Signal.DISPLAY_OFF))
        val result = UsageTimeline.measure(events, 0, 50, emptySet(), setOf(home))
        assertEquals(10L, result.totalMillis)
        assertEquals(10L, result.eligibleMillis)
    }

    @Test
    fun `a startup just after midnight cannot certify an open prior day tail`() {
        val events = listOf(event(0, Signal.DISPLAY_ON), event(0, Signal.UNLOCKED),
            event(0, Signal.APP_RESUMED, "reader"), event(10, Signal.STARTUP))
        val previous = UsageTimeline.measure(events, 0, 5, emptySet())
        assertEquals(0L, previous.totalMillis)
        assertFalse(previous.coverageKnown)
    }

    private fun event(at: Long, signal: Signal, app: String? = null) = UsageSignal(at, signal, app)
}
