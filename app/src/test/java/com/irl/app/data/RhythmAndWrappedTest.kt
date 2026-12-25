package com.irl.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RhythmAndWrappedTest {
    @Test
    fun wrappedComputesStrictlyFromVerifiedCompleteDaysAndValidWeeks() {
        val summary = WrappedSummary.compute(
            tierName = "Silver",
            rankPoints = 5,
            tierColor = 0xFFD0DCE8L,
            completeDays = listOf(120 * 60_000L, 60 * 60_000L),
            validWeeksReclaimedMillis = listOf(45 * 60_000L, 0L),
            validWeekImprovements = listOf(14.5, -3.0),
            completedTaskCount = 6,
            anchorTriggerCounts = listOf(3, 2, 0),
        )

        assertEquals(2, summary.verifiedCompleteDays)
        assertEquals(2, summary.completeWeeks)
        assertEquals(180 * 60_000L, summary.totalVerifiedScreenMillis)
        assertEquals(90 * 60_000L, summary.averageVerifiedDailyMillis)
        assertEquals(45 * 60_000L, summary.reclaimedMillis)
        assertEquals(14.5, summary.bestImprovementPercent ?: 0.0, 0.01)
        assertEquals(6, summary.completedTasks)
        assertEquals(5, summary.physicalAnchorUses)

        val defaultHighlights = summary.privacySafeHighlights(includeExactScreenTime = false)
        assertFalse(defaultHighlights.any { it.contains("daily average") })
        assertTrue(defaultHighlights.any { it.contains("45m reclaimed") })

        val expandedHighlights = summary.privacySafeHighlights(includeExactScreenTime = true)
        assertTrue(expandedHighlights.any { it.contains("1h 30m daily average") })
    }

    @Test
    fun wrappedWithoutCompleteDaysHasNullScreenTimeMetricsAndTruthfulHighlights() {
        val summary = WrappedSummary.compute(
            tierName = "Bronze",
            rankPoints = 0,
            tierColor = 0xFFCD945EL,
            completeDays = emptyList(),
            validWeeksReclaimedMillis = emptyList(),
            validWeekImprovements = emptyList(),
            completedTaskCount = 0,
            anchorTriggerCounts = emptyList(),
        )

        assertFalse(summary.hasVerifiedHistory)
        assertNull(summary.totalVerifiedScreenMillis)
        assertNull(summary.averageVerifiedDailyMillis)
        val lines = summary.privacySafeHighlights(includeExactScreenTime = true)
        assertTrue(lines.any { it.contains("first comparable week") })
        assertFalse(lines.any { it.contains("daily average") })
    }

    @Test
    fun hourlyRhythmOverviewIdentifiesPeakAndBehaviorCounts() {
        val rows = listOf(
            HourlyRhythm("2026-12-25", 9, "UTC", 0, 15 * 60_000L, 12 * 60_000L, 1, 0, 0, 0L, 100L),
            HourlyRhythm("2026-12-25", 21, "UTC", 0, 48 * 60_000L, 42 * 60_000L, 3, 2, 4, 24 * 60_000L, 100L),
        )
        val overview = HourlyRhythmOverview.summarize(rows)
        assertEquals(21, overview.peakHour)
        assertEquals(63 * 60_000L, overview.totalActiveMillis)
        assertEquals(2, overview.scrollBouts)
        assertEquals(4, overview.emptyPickups)
        assertEquals(4, overview.socialHops)
        assertEquals(24 * 60_000L, overview.longestSocialStreakMillis)
    }
}
