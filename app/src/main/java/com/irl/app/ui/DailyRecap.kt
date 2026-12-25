package com.irl.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.absoluteValue

internal const val RECAP_DISMISSAL_PREFS = "daily_recap_dismissals"
internal const val RECAP_DISMISSAL_KEY = "dismissed_dates"

internal data class DailyRecap(
    val date: LocalDate,
    val day: UiUsageDay?,
    val deltaFromAverage: Long?,
    val completedTasks: Int,
    val week: UiWeeklyRecap?,
    val showComparisons: Boolean,
) {
    /** A recap only earns space when yesterday left something real to summarise. */
    val hasNewData: Boolean get() = day != null || completedTasks > 0
}

internal fun dailyRecap(state: IrlUiState, zone: ZoneId = ZoneId.systemDefault()): DailyRecap {
    val date = state.today.minusDays(1)
    val day = state.days.find { it.date == date }
    val earlier = state.days.filter { it.complete && it.date < date && it.date >= date.minusDays(7) && it.zoneId == day?.zoneId }
    val delta = if (state.settings.comparisonsEnabled && day?.complete == true && earlier.isNotEmpty()) {
        day.totalMillis - earlier.sumOf { it.totalMillis } / earlier.size
    } else null
    val recordedZone = day?.zoneId?.let(ZoneId::of) ?: zone
    val start = date.atStartOfDay(recordedZone).toInstant().toEpochMilli()
    val end = state.today.atStartOfDay(recordedZone).toInstant().toEpochMilli()
    val completed = state.tasks.count { task ->
        task.status == UiTaskStatus.Completed && task.finishedAtMillis?.let { it in start until end } == true
    }
    val week = state.rewards.recaps.filter { it.valid && it.weekStart.plusDays(6) <= date }.maxByOrNull { it.weekStart }
    return DailyRecap(date, day, delta, completed, week, state.settings.comparisonsEnabled)
}

@Composable
internal fun DailyRecapCard(recap: DailyRecap, onDismiss: (() -> Unit)? = null) {
    GlassCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionLabel("Daily recap") }
            if (onDismiss != null) {
                Box(
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Dismiss recap" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(irlColors.mutedFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        IrlGlyph(IrlIcon.Close, irlColors.secondaryText, Modifier.size(14.dp))
                    }
                }
            }
        }
        Text(recap.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), style = MaterialTheme.typography.titleLarge)
        val day = recap.day
        Text(when {
            day == null -> "Screen time unavailable for this day."
            day.complete -> "${formatUsage(day.totalMillis)} of screen time"
            else -> "${formatUsage(day.totalMillis)} recorded · partial day"
        })
        recap.deltaFromAverage?.let { delta ->
            Text(if (delta == 0L) "Right on your recent daily average." else
                "${formatUsage(delta.absoluteValue)} ${if (delta < 0) "less" else "more"} than your recent daily average.")
        }
        Text(when (recap.completedTasks) {
            0 -> "No tasks marked done."
            1 -> "1 task marked done."
            else -> "${recap.completedTasks} tasks marked done."
        })
        if (recap.showComparisons) {
            val week = recap.week
            val change = week?.improvementPercent
            Text(when {
                week == null -> "Weekly progress will appear after a complete week."
                week.reclaimedMillis > 0 -> "${formatUsage(week.reclaimedMillis)} reclaimed in your latest comparable week."
                change == null -> "Your weekly baseline is ready."
                change < 0 -> "Eligible screen time was ${NumberFormat.getPercentInstance().format(-change / 100)} higher in your latest comparable week."
                else -> "Eligible screen time held steady in your latest comparable week."
            }, color = irlColors.secondaryText)
        }
    }
}

private val moments = listOf(
    "Read one page of a book you already have nearby.",
    "Take a short walk and look for something you haven’t noticed before.",
    "Hum the chorus of a song you know by heart.",
    "Write down one thing you want to remember about today.",
    "Pick one small piece of something you’ve been meaning to learn.",
    "Ask someone nearby how their day is going.",
    "Listen to a whole song with the screen turned over.",
)

@Composable
internal fun MomentsCard(date: LocalDate) {
    var index by rememberSaveable(date) { mutableIntStateOf(Math.floorMod(date.toEpochDay(), moments.size.toLong()).toInt()) }
    GlassCard {
        SectionLabel("IRL Moments")
        Text(moments[index], style = MaterialTheme.typography.titleMedium)
        IrlButton("Another idea", { index = (index + 1) % moments.size })
    }
}

