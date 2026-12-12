package com.irl.app.data

import java.time.Duration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardRulesTest {
    private val start = LocalDate.of(2026, 3, 2)

    @Test
    fun allTierBoundariesAwardAtMostOneTier() {
        val expected = listOf(
            -1.0 to 0, 0.0 to 0, 0.01 to 25, 4.999 to 25, 5.0 to 50,
            9.999 to 50, 10.0 to 100, 14.999 to 100, 15.0 to 250,
            19.999 to 250, 20.0 to 500, 29.999 to 500, 30.0 to 750, 100.0 to 750,
        )
        expected.forEach { (reduction, xp) ->
            assertEquals("reduction $reduction", xp, RewardRules.tier(reduction)?.xp ?: 0)
        }
    }

    @Test
    fun firstCompletePeriodStartsAfterMissingDataAndIgnoresToday() {
        val days = (week(start, 100) + week(start.plusWeeks(1), 100)).filterNot {
            it.date == start.plusDays(1).toString()
        }
        val evaluations = RewardRules.pendingWeeks(days, emptyList(), start.plusWeeks(2))
        assertEquals(1, evaluations.size)
        assertEquals(start.plusDays(2).toString(), evaluations.single().periodStart)
        assertNull(evaluations.single().previousMillis)
        assertEquals(0, evaluations.single().xpAwarded)
    }

    @Test
    fun incompleteWeekCannotEarnAndNextCompleteWeekUsesPreviousComparablePeriod() {
        val baseline = week(start, 100)
        val incomplete = week(start.plusWeeks(1), 20).drop(1)
        val current = week(start.plusWeeks(2), 90)
        val periods = RewardRules.pendingWeeks(baseline + incomplete + current, emptyList(), start.plusWeeks(3))
        assertEquals(3, periods.size)
        assertFalse(periods[1].isValid)
        assertEquals(0, periods[1].xpAwarded)
        assertEquals(10.0, periods[2].reductionPercent!!, 0.0)
        assertEquals(70L, periods[2].reclaimedMillis)
        assertEquals(100, periods[2].xpAwarded)
        assertTrue(RewardRules.pendingWeeks(baseline + incomplete + current, periods, start.plusWeeks(3)).isEmpty())
    }

    @Test
    fun incompletePeriodStaysProvisionalThroughTheLastRequeryDay() {
        val ended = start.plusWeeks(2)
        val baseline = week(start, 100)
        val history = RewardRules.pendingWeeks(baseline, emptyList(), start.plusWeeks(1))
        val incomplete = week(start.plusWeeks(1), 90).dropLast(1)

        for (today in listOf(ended, ended.plusDays(1))) {
            assertTrue(RewardRules.pendingWeeks(baseline + incomplete, history, today).isEmpty())
        }
        val finalized = RewardRules.pendingWeeks(baseline + incomplete, history, ended.plusDays(2)).single()
        assertFalse(finalized.isValid)
        assertEquals(0, finalized.xpAwarded)
    }

    @Test
    fun repairedPeriodCanEarnBeforeTheRequeryWindowCloses() {
        val ended = start.plusWeeks(2)
        val baseline = week(start, 100)
        val lastDay = start.plusDays(13).toString()
        val next = week(start.plusWeeks(1), 90)
        val pending = next.map { if (it.date == lastDay) it.copy(isComplete = false) else it }

        val firstRun = RewardRules.pendingWeeks(baseline + pending, emptyList(), ended)
        assertEquals(1, firstRun.size)
        val repaired = RewardRules.pendingWeeks(baseline + next, firstRun, ended.plusDays(1)).single()
        assertTrue(repaired.isValid)
        assertEquals(100, repaired.xpAwarded)
        assertTrue(RewardRules.pendingWeeks(baseline + next, firstRun + repaired, ended.plusDays(2)).isEmpty())
    }

    @Test
    fun zeroBaselineAndExclusionChangesCannotAwardAnImprovement() {
        val zeroBaseline = week(start, 0)
        val busier = week(start.plusWeeks(1), 100)
        val changed = week(start.plusWeeks(2), 10, exclusionRevision = 1)
        val periods = RewardRules.pendingWeeks(zeroBaseline + busier + changed, emptyList(), start.plusWeeks(3))
        assertNull(periods[1].reductionPercent)
        assertNull(periods[2].previousMillis)
        assertTrue(periods.all { it.xpAwarded == 0 })
    }

    @Test
    fun maintainsGoalWithoutRequiringReductionAndRejectsMixedTimezoneCoverage() {
        val week = week(start, 90, goalMinutes = 180)
        val next = week(start.plusWeeks(1), 90, goalMinutes = 180).mapIndexed { index, day ->
            if (index == 2) day.copy(zoneId = "Asia/Kolkata") else day
        }
        val periods = RewardRules.pendingWeeks(week + next, emptyList(), start.plusWeeks(2).plusDays(2))
        assertEquals("steady_pace", periods[0].achievementId)
        assertTrue(periods[0].isValid)
        assertFalse(periods[1].isValid)
    }

    @Test
    fun mixedOrMissingDailyGoalsDoNotCreateTheSteadyPaceAchievement() {
        val stable = week(start, 90, goalMinutes = 180)
        val mixed = week(start.plusWeeks(1), 90, goalMinutes = 180).mapIndexed { index, day ->
            if (index == 6) day.copy(goalMinutes = 240) else day
        }
        val missing = week(start.plusWeeks(2), 90, goalMinutes = 180).mapIndexed { index, day ->
            if (index == 4) day.copy(goalMinutes = null) else day
        }

        val periods = RewardRules.pendingWeeks(stable + mixed + missing, emptyList(), start.plusWeeks(3).plusDays(2))

        assertEquals("steady_pace", periods[0].achievementId)
        assertEquals(0, periods[1].xpAwarded)
        assertEquals(null, periods[1].achievementId)
        assertEquals(0, periods[2].xpAwarded)
        assertEquals(null, periods[2].achievementId)
    }

    @Test
    fun dayCoverageUsesActualLocalDayLengthDuringDaylightSavingTransitions() {
        val dayMillis = Duration.ofDays(1).toMillis()
        val spring = DailyUsage("2026-03-08", dayMillis, 0, true, 0, "America/New_York")
        val fall = spring.copy(date = "2026-11-01", totalMillis = Duration.ofHours(25).toMillis())
        assertFalse(RewardRules.validDay(spring))
        assertTrue(RewardRules.validDay(spring.copy(totalMillis = Duration.ofHours(23).toMillis())))
        assertTrue(RewardRules.validDay(fall))
    }

    private fun week(
        first: LocalDate,
        eligibleMillis: Long,
        exclusionRevision: Long = 0,
        goalMinutes: Int? = null,
    ) = (0L..6).map {
        DailyUsage(first.plusDays(it).toString(), eligibleMillis, eligibleMillis, true, 0, "UTC", goalMinutes, exclusionRevision)
    }
}
