package com.irl.app.data

import java.time.LocalDate

internal data class RankTier(
    val name: String,
    val threshold: Int,
    val emblem: String,
    val color: Long,
)

internal data class RankProgress(
    val points: Int,
    val goalWeeks: Int,
    val improvementWeeks: Int,
    val tier: RankTier,
    val nextTier: RankTier?,
    val pointsToNext: Int,
)

internal object RankRules {
    val tiers = listOf(
        RankTier("Bronze", 0, "I", 0xFFD4A289),
        RankTier("Silver", 5, "II", 0xFFDCDADC),
        RankTier("Gold", 12, "III", 0xFFEDD294),
        RankTier("Platinum", 20, "IV", 0xFFB0E2DF),
        RankTier("Diamond", 30, "V", 0xFFD4E3FF),
        RankTier("Ascendant", 42, "VI", 0xFFA7E6BA),
        RankTier("Immortal", 55, "VII", 0xFFD9BFEF),
        RankTier("IRL Legend", 70, "★", 0xFFC7EDFF),
    )

    fun summarize(
        evaluations: List<WeeklyEvaluation>,
        dailyXpNet: Int = 0,
        disciplinePenaltyXp: Int = 0,
    ): RankProgress {
        val sorted = evaluations.distinctBy(WeeklyEvaluation::periodStart).sortedBy(WeeklyEvaluation::periodStart)
        val verified = sorted.mapNotNull { evaluation ->
            val start = runCatching { LocalDate.parse(evaluation.periodStart) }.getOrNull() ?: return@mapNotNull null
            val end = runCatching { LocalDate.parse(evaluation.periodEnd) }.getOrNull() ?: return@mapNotNull null
            val zone = evaluation.zoneId ?: return@mapNotNull null
            val exclusion = evaluation.exclusionRevision ?: return@mapNotNull null
            val current = evaluation.currentMillis ?: return@mapNotNull null
            if (!evaluation.isValid || end != start.plusDays(6) || current < 0) return@mapNotNull null

            val prior = sorted.asSequence()
                .filter { it.isValid && it.periodStart < evaluation.periodStart && it.zoneId == zone && it.exclusionRevision == exclusion }
                .maxByOrNull(WeeklyEvaluation::periodStart)
            val comparable = evaluation.previousMillis?.let { previous ->
                prior?.currentMillis == previous
            } ?: false
            val improvement = if (comparable) {
                val previous = requireNotNull(evaluation.previousMillis)
                previous > 0 && (previous - current) * 100.0 / previous >= 5.0
            } else {
                false
            }
            evaluation.periodStart to Pair(evaluation.rankGoalPointAwarded == true, improvement)
        }.toMap()

        val goalWeeks = verified.values.count { it.first }
        val improvementWeeks = verified.values.count { it.second }
        val effectiveNetXp = dailyXpNet - disciplinePenaltyXp.coerceAtLeast(0)
        val points = (goalWeeks + improvementWeeks + DailyXpRules.rankPointsFromXp(effectiveNetXp)).coerceAtLeast(0)
        val tier = tiers.last { points >= it.threshold }
        val nextTier = tiers.firstOrNull { it.threshold > points }
        return RankProgress(
            points = points,
            goalWeeks = goalWeeks,
            improvementWeeks = improvementWeeks,
            tier = tier,
            nextTier = nextTier,
            pointsToNext = nextTier?.let { it.threshold - points } ?: 0,
        )
    }
}
