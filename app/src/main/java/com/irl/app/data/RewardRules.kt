package com.irl.app.data

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

internal const val USAGE_RECONCILIATION_LOOKBACK_DAYS = 2L

data class CosmeticReward(val id: String, val title: String, val priceXp: Int)

internal data class RewardTier(val minimum: Double, val id: String, val title: String, val xp: Int)

object RewardCatalog {
    const val STEADY_PACE = "steady_pace"

    val items = listOf(
        CosmeticReward("meme_pack", "Extra meme pack", 150),
        CosmeticReward("glass_theme", "Glass theme", 250),
        CosmeticReward("alternate_icon", "Alternate app icon", 500),
        CosmeticReward("cozy_personality", "Cozy personality", 150),
        CosmeticReward("twilight_glass", "Twilight glass", 250),
        CosmeticReward("iris_palette", "Iris accents", 175),
        CosmeticReward("dusk_icon", "Dusk app icon", 350),
    )

    internal val tiers = listOf(
        RewardTier(0.0, "small_wins", "Small Wins", 25),
        RewardTier(5.0, "first_step", "First Step", 50),
        RewardTier(10.0, "touch_grass", "Touch Grass", 100),
        RewardTier(15.0, "focus_builder", "Focus Builder", 250),
        RewardTier(20.0, "time_master", "Time Master", 500),
        RewardTier(30.0, "certified_irl", "Certified IRL", 750),
    )

    fun achievementTitle(id: String): String =
        if (id == STEADY_PACE) "Steady Pace" else tiers.firstOrNull { it.id == id }?.title ?: id
}

internal object RewardRules {
    fun tier(reductionPercent: Double): RewardTier? =
        if (reductionPercent > 0.0) RewardCatalog.tiers.last { reductionPercent >= it.minimum } else null

    fun validDay(day: DailyUsage): Boolean {
        val date = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return false
        val zone = runCatching { ZoneId.of(day.zoneId) }.getOrNull() ?: return false
        val dayLength = Duration.between(date.atStartOfDay(zone), date.plusDays(1).atStartOfDay(zone)).toMillis()
        return dayLength > 0 && day.totalMillis in 0..dayLength && day.eligibleMillis in 0..day.totalMillis
    }

    fun pendingWeeks(
        days: List<DailyUsage>,
        history: List<WeeklyEvaluation>,
        today: LocalDate,
    ): List<WeeklyEvaluation> {
        val byDate = days.filter { it.isComplete && validDay(it) }.associateBy { it.date }
        var start = history.maxOfOrNull { LocalDate.parse(it.periodStart) }?.plusWeeks(1)
            ?: byDate.keys.asSequence().sorted().map(LocalDate::parse).firstOrNull {
                it.plusWeeks(1) <= today && completeWeek(it, byDate) != null
            }
            ?: return emptyList()
        val comparableHistory = history.filter { it.isValid }
            .sortedBy { it.periodEnd }
            .associateBy { it.zoneId to it.exclusionRevision }
            .toMutableMap()
        val result = mutableListOf<WeeklyEvaluation>()
        val firstRequeryDay = today.minusDays(USAGE_RECONCILIATION_LOOKBACK_DAYS)
        while (start.plusWeeks(1) <= today) {
            val complete = completeWeek(start, byDate)
            val lastDay = start.plusDays(6)
            if (complete == null && lastDay >= firstRequeryDay) break
            val coverage = complete?.first()?.let { it.zoneId to it.exclusionRevision }
            val previous = coverage?.let { comparableHistory[it]?.currentMillis }
            val evaluation = evaluate(start, complete, previous)
            if (coverage != null) comparableHistory[coverage] = evaluation
            result += evaluation
            start = start.plusWeeks(1)
        }
        return result
    }

    private fun completeWeek(start: LocalDate, byDate: Map<String, DailyUsage>): List<DailyUsage>? {
        val week = (0L..6L).map { byDate[start.plusDays(it).toString()] ?: return null }
        val first = week.first()
        return week.takeIf { days ->
            days.all { it.zoneId == first.zoneId && it.exclusionRevision == first.exclusionRevision }
        }
    }

    private fun evaluate(start: LocalDate, week: List<DailyUsage>?, previous: Long?): WeeklyEvaluation {
        val current = week?.sumOf { it.eligibleMillis }
        val reclaimed = if (previous != null && current != null) (previous - current).coerceAtLeast(0) else null
        val reduction = if (previous != null && previous > 0 && current != null) {
            (previous - current) * 100.0 / previous
        } else {
            null
        }
        val tier = reduction?.let(::tier)
        val goals = week?.map(DailyUsage::goalMinutes).orEmpty()
        val stableGoal = goals.firstOrNull()?.takeIf { goal -> goals.all { it == goal } }
        val maintained = stableGoal != null && week?.count { day ->
            day.eligibleMillis <= Duration.ofMinutes(stableGoal.toLong()).toMillis()
        }?.let { it >= 5 } == true
        val first = week?.first()
        return WeeklyEvaluation(
            periodStart = start.toString(),
            periodEnd = start.plusDays(6).toString(),
            previousMillis = previous,
            currentMillis = current,
            reductionPercent = reduction,
            reclaimedMillis = reclaimed,
            isValid = week != null,
            xpAwarded = tier?.xp ?: 0,
            achievementId = tier?.id ?: RewardCatalog.STEADY_PACE.takeIf { maintained },
            zoneId = first?.zoneId,
            exclusionRevision = first?.exclusionRevision,
            maintainedGoal = maintained,
            rankGoalPointAwarded = maintained,
        )
    }
}
