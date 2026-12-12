package com.irl.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.irl.app.ui.DailyRecap
import com.irl.app.ui.DailyRecapCard
import com.irl.app.ui.IrlButton
import com.irl.app.ui.UiUsageDay
import com.irl.app.ui.UiWeeklyRecap
import java.time.LocalDate

@Composable
internal fun CreatorRecapPreview() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    IrlButton(if (expanded) "Hide sample recap" else "Preview daily recap", { expanded = !expanded })
    if (expanded) {
        val date = LocalDate.of(2026, 12, 7)
        DailyRecapCard(DailyRecap(
            date = date,
            day = UiUsageDay(date, 5_400_000L, 5_400_000L, true),
            deltaFromAverage = -900_000L,
            completedTasks = 2,
            week = UiWeeklyRecap(date.minusDays(6), true, 3_600_000L),
            showComparisons = true,
        ))
    }
}
