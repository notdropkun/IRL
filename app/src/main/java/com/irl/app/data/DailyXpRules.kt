package com.irl.app.data

import java.time.LocalDate

data class DailyXpEntry(
    val date: LocalDate,
    val previousDate: LocalDate,
    val deltaMillis: Long,
    val deltaXp: Int,
)

data class DailyXpSummary(
    val entries: List<DailyXpEntry> = emptyList(),
    val last7GainedXp: Int = 0,
    val last7LostXp: Int = 0,
    val last7NetXp: Int = 0,
    val allTimeNetXp: Int = 0,
) {
    val latest: DailyXpEntry? get() = entries.maxByOrNull { it.date }
    val hasData: Boolean get() = entries.isNotEmpty()
}

/**
 * Pure daily XP calculation comparing each complete calendar day against its previous complete
 * calendar day in the same time zone:
 *  - Using less time than yesterday earns +10 XP per hour (+1 XP per 6 minutes), capped at +100 XP/day.
 *  - Using more time than yesterday loses -10 XP per hour (-1 XP per 6 minutes), capped at -100 XP/day.
 */
internal object DailyXpRules {
    const val MILLIS_PER_XP = 6 * 60_000L
    const val MAX_DAILY_XP = 100
    const val XP_PER_RANK_POINT = 50

    fun compute(days: List<DailyUsage>, today: LocalDate): DailyXpSummary {
        val completeByDate = days
            .filter { it.isComplete && RewardRules.validDay(it) }
            .associateBy { LocalDate.parse(it.date) }

        val entries = completeByDate.entries
            .sortedBy { it.key }
            .mapNotNull { (date, current) ->
                val prevDate = date.minusDays(1)
                val previous = completeByDate[prevDate] ?: return@mapNotNull null
                if (previous.zoneId != current.zoneId) return@mapNotNull null
                val savedMillis = previous.totalMillis - current.totalMillis
                val deltaXp = (savedMillis / MILLIS_PER_XP).toInt().coerceIn(-MAX_DAILY_XP, MAX_DAILY_XP)
                DailyXpEntry(
                    date = date,
                    previousDate = prevDate,
                    deltaMillis = savedMillis,
                    deltaXp = deltaXp,
                )
            }

        val windowStart = today.minusDays(6)
        val last7 = entries.filter { it.date in windowStart..today }
        val gained = last7.filter { it.deltaXp > 0 }.sumOf { it.deltaXp }
        val lost = last7.filter { it.deltaXp < 0 }.sumOf { -it.deltaXp }
        return DailyXpSummary(
            entries = entries,
            last7GainedXp = gained,
            last7LostXp = lost,
            last7NetXp = gained - lost,
            allTimeNetXp = entries.sumOf { it.deltaXp },
        )
    }

    fun rankPointsFromXp(netXp: Int): Int = netXp / XP_PER_RANK_POINT
}
