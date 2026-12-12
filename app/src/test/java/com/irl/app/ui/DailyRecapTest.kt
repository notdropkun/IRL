package com.irl.app.ui

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class DailyRecapTest {
    private val zone = ZoneId.of("America/New_York")
    private val day = LocalDate.of(2026, 11, 1)
    private val today = day.plusDays(1)
    private val data = UiUsageDay(day, 60_000, 60_000, true, zone.id)
    private fun finished(time: Long) = UiTask(time.toString(), "Read", 5, null, UiTaskStatus.Completed, time)

    @Test fun repeatedHourAndMidnightBelongToTheCorrectRecap() {
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val previous = data.copy(date = day.minusDays(1), totalMillis = 90_000)
        val state = IrlUiState(today = today, tasks = listOf(finished(start), finished(end - 1), finished(end)),
            days = listOf(data, previous, previous.copy(date = day.minusDays(2), zoneId = "Asia/Kolkata")))
        val recap = dailyRecap(state, zone)
        assertEquals(2, recap.completedTasks)
        assertEquals(-30_000L, recap.deltaFromAverage)
        assertEquals(recap, dailyRecap(state, ZoneId.of("Asia/Kolkata")))
    }

    @Test fun missingPartialAndHiddenComparisonsRemainDistinct() {
        val empty = IrlUiState(today = today)
        assertNull(dailyRecap(empty, zone).day)
        val previous = data.copy(date = day.minusDays(1))
        val partial = empty.copy(days = listOf(data.copy(complete = false), previous))
        assertNull(dailyRecap(partial, zone).deltaFromAverage)
        val hidden = empty.copy(settings = UiSettings(comparisonsEnabled = false), days = listOf(data, previous))
        assertNull(dailyRecap(hidden, zone).deltaFromAverage)
        assertFalse(dailyRecap(hidden, zone).showComparisons)
    }
}
