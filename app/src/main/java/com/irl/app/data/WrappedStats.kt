package com.irl.app.data

/**
 * Aggregated IRL Wrapped metrics derived strictly from verified complete days and comparable weeks.
 * Incomplete days and unverified weeks never contribute to screen-time totals or reclaimed claims.
 */
data class WrappedSummary(
    val tierName: String,
    val rankPoints: Int,
    val tierColor: Long,
    val completeWeeks: Int,
    val verifiedCompleteDays: Int,
    val totalVerifiedScreenMillis: Long?,
    val averageVerifiedDailyMillis: Long?,
    val reclaimedMillis: Long,
    val bestImprovementPercent: Double?,
    val completedTasks: Int,
    val physicalAnchorUses: Int,
) {
    val hasVerifiedHistory: Boolean
        get() = verifiedCompleteDays > 0 || completeWeeks > 0 || completedTasks > 0 || physicalAnchorUses > 0

    fun privacySafeHighlights(includeExactScreenTime: Boolean): List<String> = buildList {
        add(
            when (completeWeeks) {
                0 -> "Still building your first comparable week"
                1 -> "1 complete comparable week verified"
                else -> "$completeWeeks complete comparable weeks verified"
            },
        )
        if (reclaimedMillis > 0L) {
            add("${formatCompactDuration(reclaimedMillis)} reclaimed across verified weeks")
        }
        add(
            when (completedTasks) {
                0 -> "0 offline tasks finished yet"
                1 -> "1 offline task completed"
                else -> "$completedTasks offline tasks completed"
            },
        )
        if (physicalAnchorUses > 0) {
            val timesWord = if (physicalAnchorUses == 1) "time" else "times"
            add("Physical anchors tapped $physicalAnchorUses $timesWord")
        }
        if (includeExactScreenTime && verifiedCompleteDays > 0 && averageVerifiedDailyMillis != null) {
            add(
                "${formatCompactDuration(averageVerifiedDailyMillis)} daily average across $verifiedCompleteDays complete days",
            )
        }
    }

    companion object {
        fun compute(
            tierName: String,
            rankPoints: Int,
            tierColor: Long,
            completeDays: List<Long>,
            validWeeksReclaimedMillis: List<Long>,
            validWeekImprovements: List<Double>,
            completedTaskCount: Int,
            anchorTriggerCounts: List<Int>,
        ): WrappedSummary {
            val verifiedDays = completeDays.filter { it >= 0L }
            val totalScreen = verifiedDays.takeIf { it.isNotEmpty() }?.sum()
            val avgScreen = verifiedDays.takeIf { it.isNotEmpty() }?.let { it.sum() / it.size }
            val reclaimed = validWeeksReclaimedMillis.filter { it > 0L }.sum()
            val bestImprovement = validWeekImprovements.filter { it > 0.0 }.maxOrNull()
            return WrappedSummary(
                tierName = tierName,
                rankPoints = rankPoints.coerceAtLeast(0),
                tierColor = tierColor,
                completeWeeks = validWeeksReclaimedMillis.size,
                verifiedCompleteDays = verifiedDays.size,
                totalVerifiedScreenMillis = totalScreen,
                averageVerifiedDailyMillis = avgScreen,
                reclaimedMillis = reclaimed,
                bestImprovementPercent = bestImprovement,
                completedTasks = completedTaskCount.coerceAtLeast(0),
                physicalAnchorUses = anchorTriggerCounts.filter { it > 0 }.sum(),
            )
        }

        internal fun formatCompactDuration(millis: Long): String {
            val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return when {
                hours == 0L -> "${minutes}m"
                minutes == 0L -> "${hours}h"
                else -> "${hours}h ${minutes}m"
            }
        }
    }
}

internal data class HourlyRhythmOverview(
    val totalActiveMillis: Long,
    val scrollBouts: Int,
    val emptyPickups: Int,
    val socialHops: Int,
    val peakHour: Int?,
    val longestSocialStreakMillis: Long,
) {
    companion object {
        fun summarize(rows: List<HourlyRhythm>): HourlyRhythmOverview {
            val peak = rows.maxByOrNull { it.activeMillis }?.takeIf { it.activeMillis > 0L }?.hour
            return HourlyRhythmOverview(
                totalActiveMillis = rows.sumOf { it.activeMillis.coerceAtLeast(0L) },
                scrollBouts = rows.sumOf { it.scrollBoutCount.coerceAtLeast(0) },
                emptyPickups = rows.sumOf { it.emptyPickupCount.coerceAtLeast(0) },
                socialHops = rows.sumOf { it.hopCount.coerceAtLeast(0) },
                peakHour = peak,
                longestSocialStreakMillis = rows.maxOfOrNull { it.longestSocialStreakMillis.coerceAtLeast(0L) } ?: 0L,
            )
        }
    }
}
