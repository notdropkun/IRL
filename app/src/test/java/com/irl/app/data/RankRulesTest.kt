package com.irl.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RankRulesTest {
    private val start = LocalDate.of(2026, 3, 2)

    @Test
    fun usesApprovedRankThresholdsAndKeepsBronzeAtZero() {
        assertEquals(listOf(0, 5, 12, 20, 30, 42, 55, 70), RankRules.tiers.map { it.threshold })
        assertEquals("Bronze", RankRules.summarize(emptyList()).tier.name)
    }

    @Test
    fun baselineCanEarnGoalPointWithoutPreviousAndComparableWeekCanEarnBoth() {
        val baseline = evaluation(start, current = 700, previous = null, goalPoint = true)
        val improvedStart = start.plusWeeks(1)
        val improved = evaluation(improvedStart, current = 658, previous = 700, goalPoint = true)

        val result = RankRules.summarize(listOf(baseline, improved))

        assertEquals(3, result.points)
        assertEquals(2, result.goalWeeks)
        assertEquals(1, result.improvementWeeks)
        assertEquals("Bronze", result.tier.name)
        assertEquals("Silver", result.nextTier?.name)
    }

    @Test
    fun mixedGoalsCannotEarnMaintenanceAndWorseningUsageNeverRemovesPoints() {
        val baseline = evaluation(start, 700, null, goalPoint = false)
        val nextStart = start.plusWeeks(1)
        val evaluated = evaluation(nextStart, 770, 700, goalPoint = false)

        val result = RankRules.summarize(listOf(baseline, evaluated))

        assertEquals(0, result.points)
        assertEquals(0, result.goalWeeks)
        assertEquals(0, result.improvementWeeks)
        assertTrue(result.pointsToNext > 0)
    }

    @Test
    fun oldGoalMaintenanceFlagWithoutAuditableDailyGoalDoesNotCount() {
        val prior = evaluation(start.minusWeeks(1), 800, null, goalPoint = false)
        val oldEvaluation = evaluation(start, 700, 800, goalPoint = false).copy(maintainedGoal = true)

        val result = RankRules.summarize(listOf(prior, oldEvaluation))

        assertEquals(1, result.points)
        assertEquals(0, result.goalWeeks)
        assertEquals(1, result.improvementWeeks)
        assertEquals("Silver", result.nextTier?.name)
    }

    @Test
    fun improvementDuringAWeekThatMissesItsGoalStillEarnsNoPenalty() {
        val baseline = evaluation(start, 700_000, null, goalPoint = false)
        val nextStart = start.plusWeeks(1)
        val improved = evaluation(nextStart, 658_000, 700_000, goalPoint = false)

        val result = RankRules.summarize(listOf(baseline, improved))

        assertEquals(1, result.points)
        assertEquals(0, result.goalWeeks)
        assertEquals(1, result.improvementWeeks)
    }

    @Test
    fun awardedGoalPointUsesDurableEvaluationSnapshotWithoutDailyRows() {
        val evaluation = evaluation(start, 620, null, goalPoint = true)

        val result = RankRules.summarize(listOf(evaluation))

        assertEquals(1, result.points)
        assertEquals(1, result.goalWeeks)
    }

    @Test
    fun disciplinePenaltyDeductsRankPointsAndDemotesAcrossTierBorder() {
        val weeks = (0L..4L).map { idx -> evaluation(start.plusWeeks(idx), 620, null, goalPoint = true) }
        val silver = RankRules.summarize(weeks, dailyXpNet = 0, disciplinePenaltyXp = 0)
        assertEquals(5, silver.points)
        assertEquals("Silver", silver.tier.name)

        val demoted = RankRules.summarize(weeks, dailyXpNet = 0, disciplinePenaltyXp = 50)
        assertEquals(4, demoted.points)
        assertEquals("Bronze", demoted.tier.name)
    }

    private fun evaluation(
        start: LocalDate,
        current: Long,
        previous: Long?,
        goalPoint: Boolean?,
    ) = WeeklyEvaluation(
        periodStart = start.toString(),
        periodEnd = start.plusDays(6).toString(),
        previousMillis = previous,
        currentMillis = current,
        reductionPercent = previous?.let { (it - current) * 100.0 / it },
        reclaimedMillis = previous?.let { (it - current).coerceAtLeast(0) },
        isValid = true,
        xpAwarded = 0,
        achievementId = null,
        zoneId = "UTC",
        exclusionRevision = 0,
        rankGoalPointAwarded = goalPoint,
    )
}
