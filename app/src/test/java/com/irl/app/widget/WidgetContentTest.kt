package com.irl.app.widget

import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlSettings
import com.irl.app.data.TaskRules
import com.irl.app.data.WeeklyEvaluation
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class WidgetContentTest {
    private val date = LocalDate.of(2026, 12, 8)
    private val zone = ZoneId.of("UTC")
    private val settings = IrlSettings()

    @Test fun dailyShowsOnlyLocalDayAndRespectsCoverageAndPermissions() {
        val today = DailyUsage(date.toString(), 3_600_000, 1_800_000, false, 0, "UTC")
        val yesterday = today.copy(date = date.minusDays(1).toString(), isComplete = true)
        val days = listOf(today, yesterday)
        val card = dailyWidget(days, date, zone, true, settings)
        assertEquals("1h", card.value)
        assertTrue(card.detail.contains("Partial"))
        assertTrue(card.detail.contains("Yesterday"))
        assertEquals("Usage access needed", dailyWidget(days, date, zone, false, settings).value)
        assertFalse(dailyWidget(days, date, zone, true, settings.copy(hideComparisons = true)).detail.contains("Yesterday"))
        assertEquals("Awaiting records", dailyWidget(days, date.plusDays(1), zone, true, settings).value)
    }

    @Test fun taskCardFollowsDeadlineAndPauseState() {
        val task = TaskRules.newTask("Stretch", "one", 5, 0)!!
        assertEquals(task.id, taskWidget(task, 60_000).taskId)
        assertEquals(task.dueAt, taskWidget(task, 60_000).deadline)
        assertEquals("Time’s up", taskWidget(task, 300_000).detail)
        val paused = taskWidget(TaskRules.pause(task, 60_000), 400_000)
        assertNull(paused.deadline)
        assertEquals("Paused · 4m remaining", paused.detail)
        assertNull(taskWidget(null, 0).taskId)
    }

    @Test fun weeklyShowsActualComparablePeriod() {
        val week = WeeklyEvaluation("2026-11-30", "2026-12-06", 7_200_000, 3_600_000, 50.0, 3_600_000, true, 500, null)
        assertEquals("1h", weeklyWidget(week, true, true).value)
        assertEquals("Versus your previous comparable week", weeklyWidget(week, true, true).detail)
        assertEquals("Comparisons off", weeklyWidget(week, false, true).value)
        assertEquals("No time reclaimed", weeklyWidget(week.copy(reclaimedMillis = 0), true, true).value)
        assertEquals("Building a baseline", weeklyWidget(week.copy(previousMillis = null), true, true).value)
        assertEquals("Building a baseline", weeklyWidget(null, true, true).value)
    }

    @Test fun taskListExcludesCompletedAndIncludesOpenTasks() {
        val active = TaskRules.newTask("Read", "a", 5, 0)!!
        val paused = TaskRules.pause(TaskRules.newTask("Walk", "b", 10, 0)!!, 60_000)!!
        val completed = TaskRules.complete(TaskRules.newTask("Done", "c", 5, 0)!!, 100)!!
        val items = taskListWidget(listOf(active, paused, completed), 60_000)
        assertEquals(2, items.size)
        assertEquals("Read", items[0].title)
        assertEquals("Walk", items[1].title)
        assertEquals("Paused", items[1].meta)
    }
}
