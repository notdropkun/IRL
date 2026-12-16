package com.irl.app

import com.irl.app.data.DailyUsage
import com.irl.app.data.RewardRules
import com.irl.app.data.WeeklyEvaluation
import java.time.LocalDate

internal object CreatorSimulation {
    fun evaluate(reduction: Int): WeeklyEvaluation {
        val start = LocalDate.of(2026, 1, 5)
        val days = (0L..13).map { index ->
            val minutes = if (index < 7) 100 else 100 - reduction.coerceIn(0, 100)
            val duration = minutes * 60_000L
            DailyUsage(
                date = start.plusDays(index).toString(),
                totalMillis = duration,
                eligibleMillis = duration,
                isComplete = true,
                reconciledAt = 0L,
                zoneId = "UTC",
                goalMinutes = 60,
            )
        }
        return RewardRules.pendingWeeks(days, emptyList(), start.plusDays(14)).last()
    }
}
