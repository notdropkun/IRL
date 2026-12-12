package com.irl.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPolicyTest {
    @Test
    fun appOpeningCountUsesMeaningfulEntriesAndIgnoresActivityChangesAndUnlocks() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            activity(1, Signal.APP_RESUMED, "first", "Main"),
            activity(2, Signal.APP_RESUMED, "first", "Details"),
            activity(2, Signal.APP_PAUSED, "first", "Main"),
            activity(3, Signal.APP_RESUMED, "second", "Main"),
            activity(3, Signal.APP_PAUSED, "first", "Details"),
            activity(4, Signal.APP_RESUMED, "first", "Main"),
            signal(5, Signal.LOCKED), signal(5, Signal.DISPLAY_OFF),
            signal(6, Signal.DISPLAY_ON), signal(6, Signal.UNLOCKED),
            activity(6, Signal.APP_RESUMED, "first", "Main"),
        )
        val usage = requireNotNull(ForegroundAwareness.measure(events, 0, 7 * minute))
        assertEquals("first", usage.packageName)
        assertEquals(2, usage.observedOpenings)
    }

    @Test
    fun onlyNewConfirmedInteractiveMilestonesShowPopups() {
        assertFalse(shouldAlertOverallMilestone(4, null, false, true))
        assertFalse(shouldAlertOverallMilestone(4, 4, false, true))
        assertFalse(shouldAlertOverallMilestone(4, 3, true, true))
        assertFalse(shouldAlertOverallMilestone(4, 3, false, false))
        assertTrue(shouldAlertOverallMilestone(4, 3, false, true))
        assertTrue(shouldAlertOverallMilestone(7, 4, false, true))
        assertFalse(shouldAlertOverallMilestone(7, 7, false, true))
    }

    @Test
    fun `a delayed Android alarm keeps its deadline until the sample is consumed`() {
        assertTrue(keepAwarenessAlarm(5 * minute, 10 * minute))
        assertTrue(keepAwarenessAlarm(5 * minute, 9 * minute))
        assertFalse(keepAwarenessAlarm(null, 10 * minute))
        assertFalse(keepAwarenessAlarm(10 * minute, 5 * minute))
    }

    @Test
    fun `dismissed app card stays hidden until the next five minute bucket even after switching`() {
        val previous = AppNoticeHistory("first", 3, 20 * minute, 30 * minute)
        val duringVisit = ForegroundAppUsage("first", 16 * minute, 20 * minute, null)
        assertNull(eligibleAppNotice(duringVisit, previous, 32 * minute, dismissedBucket = 3))
        val returning = duringVisit.copy(visitStart = 35 * minute, previousExit = 34 * minute)
        assertNull(eligibleAppNotice(returning, previous, 36 * minute, dismissedBucket = 3))
        assertNull(eligibleAppNotice(returning, previous.copy(packageName = "other"), 36 * minute, dismissedBucket = 3))
        assertEquals(AppNoticeReason.RETURN, eligibleAppNotice(returning.copy(activeMillis = 20 * minute),
            previous, 36 * minute, dismissedBucket = 3))
    }

    @Test
    fun `overall starts immediately and uses five minute active milestones`() {
        assertEquals(0L, awarenessMilestone(0))
        assertEquals(0L, awarenessMilestone(5 * minute - 1))
        assertEquals(1L, awarenessMilestone(5 * minute))
        assertEquals(3L, awarenessMilestone(17 * minute))
        assertEquals(3 * minute, awarenessSampleDelay(17 * minute))
        assertTrue(shouldPublishOverall(0, -1, null, false, false, false))
        assertFalse(shouldPublishOverall(0, 0, null, false, true, false))
        assertTrue(shouldPublishOverall(3, 0, null, false, true, false))
        assertFalse(shouldPublishOverall(3, 3, null, false, true, false))
    }

    @Test
    fun `dismissed ongoing notice can only return at a new milestone`() {
        assertFalse(shouldPublishOverall(3, 3, 3, true, false, true))
        assertTrue(shouldPublishOverall(4, 3, 3, false, false, false))
        assertTrue(shouldPublishOverall(3, 3, null, true, false, false))
        assertFalse(shouldPublishOverall(3, 3, null, false, false, false))
    }

    @Test
    fun `two dismissals across process recovery never consume future overall milestones`() {
        var last = -1L
        var dismissed: Long? = null
        for (bucket in 0L..2L) {
            assertTrue(shouldPublishOverall(bucket, last, dismissed, false, false, false))
            last = bucket
            dismissed = bucket
            assertFalse(shouldPublishOverall(bucket, last, dismissed, true, false, true))
        }
        assertTrue(shouldPublishOverall(5, last, dismissed, false, false, false))
        assertFalse(shouldPublishOverall(5, 5, dismissed, false, true, false))
    }

    @Test
    fun `each swipe can restore the overall card within the same bucket while refreshes do not`() {
        repeat(3) {
            assertTrue(shouldPublishOverall(14, 14, 14, false, false, false, restoreAfterSwipe = true))
            assertFalse(shouldPublishOverall(14, 14, 14, true, false, true))
        }
        assertTrue(shouldPublishOverall(15, 14, 14, false, false, false))
    }

    @Test
    fun `overall usage is independent of app labels and excludes locked or powered off time`() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            signal(1, Signal.APP_RESUMED, "first"), signal(2, Signal.APP_RESUMED, "second"),
            signal(4, Signal.LOCKED), signal(10, Signal.DISPLAY_OFF),
            signal(20, Signal.DISPLAY_ON), signal(20, Signal.UNLOCKED), signal(20, Signal.APP_RESUMED, "first"),
        )
        val measured = UsageTimeline.measure(events, 0, 21 * minute, emptySet())
        assertEquals(4 * minute, measured.totalMillis)
        assertEquals(0L, awarenessMilestone(measured.totalMillis))
    }

    @Test
    fun `app awareness starts at five minutes and follows meaningful visits or usage buckets`() {
        val app = ForegroundAppUsage("first", 5 * minute, 20 * minute, 5 * minute)
        assertNull(appNoticeReason(app.copy(activeMillis = 5 * minute - 1), AppNoticeHistory(), 30 * minute))
        assertEquals(AppNoticeReason.RETURN, appNoticeReason(app, AppNoticeHistory(), 30 * minute))
        val previous = AppNoticeHistory("first", 1, 20 * minute, 30 * minute)
        assertNull(appNoticeReason(app, previous, 31 * minute))
        assertNull(appNoticeReason(app.copy(packageName = "second"), previous, 30 * minute + 2))
        assertEquals(
            AppNoticeReason.MILESTONE,
            appNoticeReason(app.copy(activeMillis = 10 * minute), previous, 35 * minute),
        )
        assertEquals(
            AppNoticeReason.RETURN,
            appNoticeReason(app.copy(visitStart = 35 * minute, previousExit = 34 * minute), previous, 36 * minute),
        )
    }

    @Test
    fun `overlapping apps and duplicate activity events do not inflate time or replace the foreground`() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            activity(0, Signal.APP_RESUMED, "first", "Main"),
            activity(5, Signal.APP_RESUMED, "second", "Main"),
            activity(7, Signal.APP_RESUMED, "first", "Main"),
            activity(8, Signal.APP_RESUMED, "second", "Details"),
            activity(9, Signal.APP_PAUSED, "second", "Main"),
            activity(10, Signal.APP_PAUSED, "second", "Details"),
        )
        val during = requireNotNull(ForegroundAwareness.measure(events, 0, 10 * minute))
        assertEquals("second", during.packageName)
        assertEquals(5 * minute, during.activeMillis)
        assertEquals(5 * minute, during.visitStart)
        val after = requireNotNull(ForegroundAwareness.measure(events, 0, 20 * minute))
        assertEquals("first", after.packageName)
        assertEquals(15 * minute, after.activeMillis)
        assertEquals(5 * minute, after.previousExit)
    }

    @Test
    fun `per-app time pauses while locked and ignores usage before activation`() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            signal(1, Signal.APP_RESUMED, "first"),
            signal(5, Signal.LOCKED), signal(6, Signal.APP_RESUMED, "first"),
            signal(8, Signal.DISPLAY_OFF), signal(12, Signal.DISPLAY_ON),
            signal(13, Signal.UNLOCKED), signal(14, Signal.APP_RESUMED, "first"),
        )
        assertNull(ForegroundAwareness.measure(events, 3 * minute, 10 * minute))
        val sample = requireNotNull(ForegroundAwareness.measure(events, 3 * minute, 20 * minute))
        assertEquals(8 * minute, sample.activeMillis)
        assertEquals(14 * minute, sample.visitStart)
        assertEquals(5 * minute, sample.previousExit)
    }

    @Test
    fun `activity resumed behind a lit keyguard starts counting at unlock`() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            activity(1, Signal.APP_RESUMED, "prior", "Main"),
            signal(3, Signal.LOCKED),
            activity(4, Signal.APP_RESUMED, "revealed", "Main"),
            activity(5, Signal.APP_RESUMED, "paused", "Main"),
            activity(6, Signal.APP_PAUSED, "paused", "Main"),
            signal(20, Signal.UNLOCKED),
        )
        assertNull(ForegroundAwareness.measure(events, 0, 19 * minute))
        val current = requireNotNull(ForegroundAwareness.measure(events, 0, 36 * minute))
        assertEquals("revealed", current.packageName)
        assertEquals(16 * minute, current.activeMillis)
        assertEquals(20 * minute, current.visitStart)
        assertEquals(AppNoticeReason.THRESHOLD, appNoticeReason(current, AppNoticeHistory(), 36 * minute))
    }

    @Test
    fun `a reboot gap can leave a partial total but never creates active milestones from downtime`() {
        val events = listOf(
            signal(0, Signal.DISPLAY_ON), signal(0, Signal.UNLOCKED),
            signal(0, Signal.APP_RESUMED, "reader"), signal(20, Signal.APP_RESUMED, "reader"), signal(120, Signal.STARTUP),
            signal(125, Signal.DISPLAY_ON), signal(130, Signal.UNLOCKED),
            signal(130, Signal.APP_RESUMED, "reader"),
        )
        val raw = UsageTimeline.measure(events, 0, 155 * minute, emptySet())
        assertFalse(raw.coverageKnown)
        assertEquals(45 * minute, raw.totalMillis)
        assertEquals(9L, awarenessMilestone(raw.totalMillis))
    }

    @Test
    fun `rotation changes the selected message and wraps`() {
        val options = listOf("a", "b", "c")
        assertNotEquals(rotateMessage(options, 0), rotateMessage(options, 1))
        assertEquals(rotateMessage(options, 0), rotateMessage(options, 3))
    }

    @Test
    fun `notification task text strips control characters and rejects empty input`() {
        assertEquals("read a chapter", normalizeReply("  read\n a\t chapter\u0000 "))
        assertNull(normalizeReply(" \n \u0000"))
        assertEquals(120, normalizeReply("x".repeat(180))?.length)
    }

    @Test
    fun `duration presets do not accept arbitrary PendingIntent values`() {
        assertTrue(listOf(5, 15, 30).all(::isNotificationDuration))
        assertFalse(listOf(0, -5, 10, 31, Int.MAX_VALUE).any(::isNotificationDuration))
    }

    private fun signal(at: Int, type: Signal, app: String? = null) =
        UsageSignal(at * minute, type, app)

    private fun activity(at: Int, type: Signal, app: String, name: String) =
        UsageSignal(at * minute, type, app, name)

    private companion object {
        const val minute = 60_000L
    }
}
