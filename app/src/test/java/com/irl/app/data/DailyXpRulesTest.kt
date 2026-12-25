package com.irl.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyXpRulesTest {
    private fun day(date: String, hours: Long, complete: Boolean = true, zone: String = "UTC") =
        DailyUsage(
            date = date,
            totalMillis = hours * 3_600_000L,
            eligibleMillis = hours * 3_600_000L,
            isComplete = complete,
            reconciledAt = 1L,
            zoneId = zone,
        )

    @Test
    fun earnsAndLosesTenXpPerHourComparedToYesterday() {
        val today = LocalDate.parse("2026-12-25")
        val days = listOf(
            day("2026-12-20", hours = 10),
            day("2026-12-21", hours = 4),  // 6h less -> +60 XP
            day("2026-12-22", hours = 5),  // 1h more -> -10 XP
            day("2026-12-23", hours = 11), // 6h more -> -60 XP
            day("2026-12-24", hours = 6),  // 5h less -> +50 XP
        )
        val summary = DailyXpRules.compute(days, today)
        assertTrue(summary.hasData)
        assertEquals(110, summary.last7GainedXp)
        assertEquals(70, summary.last7LostXp)
        assertEquals(40, summary.last7NetXp)
        assertEquals(40, summary.allTimeNetXp)
        assertEquals(50, summary.latest?.deltaXp)
    }

    @Test
    fun ignoresIncompleteDaysAndMismatchedTimeZones() {
        val today = LocalDate.parse("2026-12-25")
        val days = listOf(
            day("2026-12-23", hours = 8, complete = true, zone = "UTC"),
            day("2026-12-24", hours = 2, complete = true, zone = "Asia/Kolkata"), // mismatched zone
            day("2026-12-25", hours = 1, complete = false, zone = "Asia/Kolkata"), // incomplete today
        )
        val summary = DailyXpRules.compute(days, today)
        assertFalse(summary.hasData)
        assertEquals(0, summary.last7GainedXp)
        assertEquals(0, summary.last7LostXp)
    }

    @Test
    fun capsSingleDaySwingAtHundredXpAndHandlesRankPoints() {
        val today = LocalDate.parse("2026-12-25")
        val days = listOf(
            day("2026-12-22", hours = 16),
            day("2026-12-23", hours = 1),  // 15h less -> capped +100
            day("2026-12-24", hours = 18), // 17h more -> capped -100
        )
        val summary = DailyXpRules.compute(days, today)
        assertEquals(100, summary.last7GainedXp)
        assertEquals(100, summary.last7LostXp)
        assertEquals(0, summary.allTimeNetXp)

        assertEquals(2, DailyXpRules.rankPointsFromXp(120))
        assertEquals(-1, DailyXpRules.rankPointsFromXp(-60))
        val rank = RankRules.summarize(emptyList(), dailyXpNet = -200)
        assertEquals(0, rank.points)
        assertEquals("Bronze", rank.tier.name)
    }
}
