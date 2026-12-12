package com.irl.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TaskRulesTest {
    @Test
    fun pausedTimeIsFrozenAndSurvivesResumesEditsAndStaleDeliveries() {
        val running = TaskRules.newTask("Read", "one", 5, 0)!!
        val paused = TaskRules.pause(running, 20_123)!!
        assertEquals(279_877L, paused.pausedRemainingMillis)
        assertNull(paused.dueAt)
        assertNull(TaskRules.expire(paused, 800_000))
        assertNull(TaskRules.dismiss(paused, 800_000, activeCard = true))
        assertNull(TaskRules.restoreActiveNotice(paused, 800_000))
        assertNull(TaskRules.pause(paused, 900_000))
        val extended = TaskRules.extend(paused, 5, 900_000)!!
        val resumed = TaskRules.resume(extended, 1_000_000)!!
        assertEquals(1_579_877L, resumed.dueAt)
        assertNull(TaskRules.resume(resumed, 1_100_000))
        assertEquals(1_279_877L, TaskRules.edit(resumed, "Read", 5, 1_110_000)!!.dueAt)
        assertEquals(TaskStatus.COMPLETED, TaskRules.complete(paused, 900_000)?.status)
        assertEquals(TaskStatus.CANCELLED, TaskRules.cancel(paused)?.status)
        assertEquals(TaskStatus.ELAPSED, TaskRules.pause(running, 300_000)?.status)
    }

    @Test
    fun nativeDraftsAllowExactlyTheThreePresetsAndStartOnlyOnce() {
        val draft = TaskRules.draft("and breathe", "one", 1_000)!!
        assertNull(TaskRules.startDraft(draft, 6, 2_000))
        listOf(5, 15, 30).forEach { minutes ->
            val started = TaskRules.startDraft(draft, minutes, 2_000)!!
            assertEquals(TaskStatus.ACTIVE, started.status)
            assertEquals(2_000 + minutes * 60_000L, started.dueAt)
            assertNull(TaskRules.startDraft(started, minutes, 3_000))
        }
    }

    @Test
    fun timerDoesNotFinishTaskAndElapsedTaskMayBeExtendedOrCompleted() {
        val active = TaskRules.newTask("Read", "two", 5, 0)!!
        assertNull(TaskRules.expire(active, 299_999))
        val elapsed = TaskRules.expire(active, 300_000)!!
        assertEquals(TaskStatus.ELAPSED, elapsed.status)
        assertNull(elapsed.completedAt)
        assertNull(TaskRules.expire(elapsed, 300_000))
        val extended = TaskRules.extend(elapsed, 5, 400_000)!!
        assertEquals(TaskStatus.ACTIVE, extended.status)
        assertEquals(700_000L, extended.dueAt)
        val completed = TaskRules.complete(extended, 500_000)!!
        assertEquals(500_000L, completed.completedAt)
        assertNull(TaskRules.cancel(completed))
        assertNull(TaskRules.extend(completed, 5, 500_000))
    }

    @Test
    fun dismissalDoesNotCompleteAndFollowUpRunsOnce() {
        val active = TaskRules.newTask("Read", "two", 5, 0)!!
        assertNull(TaskRules.markFollowUpSent(active, 1))
        val dismissed = TaskRules.dismiss(active, 1)!!
        assertEquals(TaskStatus.ACTIVE, dismissed.status)
        assertNull(TaskRules.dismiss(dismissed, 2))
        val elapsed = TaskRules.expire(dismissed, 300_000)!!
        assertNull(elapsed.dismissedAt)
        assertNull(TaskRules.dismiss(elapsed, 300_500, activeCard = true))
        val swipedAfterExpiry = TaskRules.dismiss(elapsed, 301_000)!!
        assertNull(TaskRules.restoreActiveNotice(swipedAfterExpiry, 900_000))
        val sent = TaskRules.markFollowUpSent(swipedAfterExpiry, 901_000)!!
        assertNull(TaskRules.markFollowUpSent(sent, 902_000))
    }

    @Test
    fun activeTimerReturnsWithItsOriginalDeadlineAcrossRepeatedSwipes() {
        val task = TaskRules.newTask("Read", "timer", 5, 0)!!
        var current = task
        for (now in listOf(1_000L, 9_000L)) {
            current = TaskRules.dismiss(current, now, activeCard = true)!!
            assertNull(TaskRules.restoreActiveNotice(current, now + 4_999))
            current = TaskRules.restoreActiveNotice(current, now + 5_000)!!
            assertEquals(task, current)
        }
    }

    @Test
    fun swipesNearExpiryCannotBringBackAnActiveTimer() {
        val task = TaskRules.newTask("Read", "timer", 5, 0)!!
        val dismissed = TaskRules.dismiss(task, 299_000, activeCard = true)!!
        assertNull(TaskRules.restoreActiveNotice(dismissed, 304_000))
        assertNull(TaskRules.expire(dismissed, 300_000)?.dismissedAt)
        val late = TaskRules.dismiss(task, 301_000, activeCard = true)!!
        assertEquals(TaskStatus.ELAPSED, late.status)
        assertEquals(301_000L, late.dismissedAt)
        assertNull(TaskRules.restoreActiveNotice(late, 310_000))
    }

    @Test
    fun notificationTitleValidationRemovesNonprintingControlsAndBoundsLength() {
        assertNull(TaskRules.draft("\u0000\n \t", "one", 0))
        assertNull(TaskRules.draft("\u200B\uFEFF", "one", 0))
        assertEquals("Hello world", TaskRules.draft(" Hello\nworld\u202E ", "one", 0)?.title)
        val bounded = TaskRules.draft("🙂".repeat(130), "one", 0)
        assertNotNull(bounded)
        assertEquals(120, bounded!!.title.codePointCount(0, bounded.title.length))
    }
}
