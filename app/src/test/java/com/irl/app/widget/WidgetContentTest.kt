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

    @Test fun heatmapBuildsTenAlignedWeeksAndMapsGoalHeatLevels() {
        val goalMs = settings.dailyGoalMinutes * 60_000L // 4h
        val days = listOf(
            DailyUsage(date.minusDays(3).toString(), (goalMs * 0.3).toLong(), (goalMs * 0.3).toLong(), true, 0, "UTC"),
            DailyUsage(date.minusDays(2).toString(), (goalMs * 0.8).toLong(), (goalMs * 0.8).toLong(), true, 0, "UTC"),
            DailyUsage(date.minusDays(1).toString(), (goalMs * 1.2).toLong(), (goalMs * 1.2).toLong(), true, 0, "UTC"),
            DailyUsage(date.toString(), (goalMs * 1.8).toLong(), (goalMs * 1.8).toLong(), false, 0, "UTC"),
        )
        val heatmap = heatmapWidget(days, date, zone, access = true, settings = settings)
        assertEquals(70, heatmap.cells.size)
        assertEquals(1, heatmap.cells.count { it.isToday })
        val byDate = heatmap.cells.associateBy { it.date }
        assertEquals(1, byDate[date.minusDays(3)]?.level)
        assertEquals(2, byDate[date.minusDays(2)]?.level)
        assertEquals(3, byDate[date.minusDays(1)]?.level)
        assertEquals(4, byDate[date]?.level)
        assertEquals(0, byDate[date.minusDays(10)]?.level)
        assertTrue(heatmap.summary.contains("avg"))
        assertEquals("Usage access needed", heatmapWidget(days, date, zone, access = false, settings = settings).summary)
    }

    @Test fun bentoCombinesDailyTimeReelsUsesAndTopTwoTasks() {
        val today = DailyUsage(date.toString(), 90 * 60_000L, 90 * 60_000L, false, 0, "UTC")
        val yesterday = today.copy(date = date.minusDays(1).toString(), totalMillis = 120 * 60_000L, isComplete = true)
        val t1 = TaskRules.newTask("Read", "a", 15, 0)!!
        val t2 = TaskRules.newTask("Walk", "b", 10, 0)!!
        val t3 = TaskRules.newTask("Stretch", "c", 5, 0)!!
        val reels = com.irl.app.platform.ReelsDailyState(date.toString(), count = 12, bonus = 0, usesRemaining = 5, dailyUsesGrant = 5)

        val bento = bentoWidget(
            days = listOf(today, yesterday),
            today = date,
            zone = zone,
            access = true,
            settings = settings,
            tasks = listOf(t1, t2, t3),
            now = 60_000L,
            reels = reels,
        )
        assertEquals("1h 30m", bento.timeText)
        assertEquals("of 4h goal", bento.goalText)
        assertEquals(0.375f, bento.goalFraction, 0.01f)
        assertEquals("Yesterday 2h", bento.dailyDetail)
        assertEquals("REELS", bento.statusLabel)
        assertEquals("12 today · Tired", bento.statusValue)
        assertTrue(bento.statusOpensReels)
        assertEquals(2, bento.tasks.size)

        val noReels = bentoWidget(
            days = listOf(today),
            today = date,
            zone = zone,
            access = true,
            settings = settings.copy(reelsCounterEnabled = false, activeSpaceId = "deep_focus"),
            tasks = emptyList(),
            now = 60_000L,
            reels = reels,
        )
        assertEquals("SPACE", noReels.statusLabel)
        assertEquals("Deep Focus", noReels.statusValue)
        assertFalse(noReels.statusOpensReels)
        assertTrue(noReels.tasks.isEmpty())
    }
}
