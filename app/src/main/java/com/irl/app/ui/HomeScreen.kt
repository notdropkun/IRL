package com.irl.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HomeScreen(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    mascot: @Composable (HomeMascotLayout) -> Unit = { header -> header({}, {}) },
    onSettings: () -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingGoal by rememberSaveable { mutableStateOf(false) }
    val settings = state.settings
    val day = state.days.firstOrNull { it.date == state.today }
    val active = state.tasks.filter { it.status in ongoingStatuses }
    val recap = state.rewards.recaps.filter { it.valid }.maxByOrNull { it.weekStart }
    val week = remember(state.days, state.today) {
        val byDate = state.days.associateBy { it.date }
        (6L downTo 0L).map { offset ->
            val date = state.today.minusDays(offset)
            date to byDate[date]
        }
    }

    Screen(header = {
        mascot { button, caption ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("irl.", color = irlColors.accentText, style = MaterialTheme.typography.headlineMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleButton(IrlIcon.Plus, "New task") { creating = true }
                        button()
                        CircleButton(IrlIcon.Settings, "Settings", onSettings)
                    }
                }
                caption()
            }
        }
    }) {
        item {
            PageTitle("Today", state.today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)))
        }
        item {
            ScreenTimeCard(
                state = state,
                day = day,
                onPermission = { onAction(IrlAction.OpenUsageAccess) },
                onEditGoal = { editingGoal = true },
            )
        }
        item {
            WeekCard(week, if (settings.comparisonsEnabled) recap else null, settings.comparisonsEnabled)
        }
        if (settings.dailyRecapEnabled) item(key = "daily_recap") {
            DailyRecapCard(dailyRecap(state))
        }
        if (settings.momentsEnabled) item(key = "moments") { MomentsCard(state.today) }
        item {
            GlassCard {
                Text("Your tasks", style = MaterialTheme.typography.titleLarge, color = irlColors.primaryText)
                val task = active.firstOrNull { it.status == UiTaskStatus.Active || it.status == UiTaskStatus.Elapsed }
                    ?: active.firstOrNull { it.status == UiTaskStatus.Paused }
                val motion = LocalIrlMotion.current
                AnimatedContent(
                    targetState = task,
                    contentKey = { it?.id },
                    transitionSpec = {
                        (fadeIn(tween(if (motion) 180 else 0)) togetherWith fadeOut(tween(if (motion) 90 else 0))).using(null)
                    },
                    label = "Home task",
                ) { activeTask ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeTask == null) {
                            Text("Nothing in progress.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                        } else {
                            Text(activeTask.title, style = MaterialTheme.typography.titleMedium, color = irlColors.primaryText)
                            TaskTiming(activeTask)
                            IrlButton("Mark done", { onAction(IrlAction.CompleteTask(activeTask.id)) }, icon = IrlIcon.Check)
                        }
                    }
                }
            }
        }
    }
    if (creating) {
        TaskEditor(onDismiss = { creating = false }) { title, minutes ->
            onAction(IrlAction.CreateTask(title, minutes))
            creating = false
        }
    }
    if (editingGoal) {
        IntervalEditor(UiInterval.Goal, settings.goalMinutes, onDismiss = { editingGoal = false }) {
            onAction(IrlAction.SetInterval(UiInterval.Goal, it))
            editingGoal = false
        }
    }
}

@Composable
private fun ScreenTimeCard(state: IrlUiState, day: UiUsageDay?, onPermission: () -> Unit, onEditGoal: () -> Unit) {
    val colors = irlColors
    val settings = state.settings
    val usageAllowed = state.permissions.usageGranted
    val usage = day?.takeIf { usageAllowed }
    val goalMillis = settings.goalMinutes * 60_000L
    val fraction = usage?.let { (it.eligibleMillis.toDouble() / goalMillis.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f) }
    val hasExclusions = settings.excludedPackages.isNotEmpty()
    Column(
        Modifier.fillMaxWidth().glassSurface(colors, elevation = 5.dp,
            fill = Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Screen time today", style = MaterialTheme.typography.labelLarge, color = colors.heroSecondary)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 278.dp && LocalDensity.current.fontScale < 1.32f) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ScreenTimeFigure(usage, settings.goalMinutes, Modifier.weight(1f))
                    GoalRing(fraction, settings.reducedMotion)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenTimeFigure(usage, settings.goalMinutes)
                    if (fraction != null) GoalRing(fraction, settings.reducedMotion)
                }
            }
        }
        val status = when {
            !usageAllowed -> "Enable usage access to see today's screen time."
            !settings.monitorEnabled -> "Monitoring is paused."
            usage == null -> "Waiting for today's activity records."
            usage.eligibleMillis >= goalMillis -> "Your goal is a guide. Make the rest of your day intentional."
            hasExclusions -> "${formatUsage(usage.eligibleMillis)} counts toward your goal so far."
            else -> null
        }
        if (status != null) Text(status, style = MaterialTheme.typography.bodyMedium, color = colors.heroSecondary)
        if (usage != null && !usage.complete && settings.monitorEnabled) {
            Text(
                "Recorded so far. Android activity records can have gaps.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.heroSecondary,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!usageAllowed) IrlButton("Enable usage access", onPermission, filled = true)
            IrlButton("Edit goal", onEditGoal)
        }
    }
}

@Composable
private fun ScreenTimeFigure(day: UiUsageDay?, goalMinutes: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(day?.let { formatUsage(it.totalMillis) } ?: "—", style = MaterialTheme.typography.displayLarge, color = irlColors.heroInk)
        Text(
            "${formatUsage(goalMinutes * 60_000L)} daily goal",
            style = MaterialTheme.typography.bodyMedium,
            color = irlColors.heroSecondary,
        )
    }
}

@Composable
private fun GoalRing(progress: Float?, reducedMotion: Boolean) {
    val colors = irlColors
    val target = progress ?: 0f
    val animatedProgress by animateFloatAsState(target, spring(stiffness = Spring.StiffnessLow), label = "Daily goal progress")
    val description = if (progress == null) "Usage progress unavailable" else "Daily goal progress"
    Box(
        Modifier.size(103.dp).semantics {
            contentDescription = description
            if (progress != null) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 7.dp.toPx()
            drawCircle(colors.heroProgress.copy(alpha = .09f), radius = size.minDimension * .36f)
            drawTrackArc(colors.heroTrack, 1f, stroke)
            val fraction = (if (reducedMotion) target else animatedProgress).coerceIn(0f, 1f)
            if (fraction > 0f) drawTrackArc(colors.heroProgress, fraction, stroke)
        }
        IrlGlyph(IrlIcon.Usage, colors.heroProgress, Modifier.size(26.dp))
    }
}

@Composable
private fun WeekCard(
    week: List<Pair<LocalDate, UiUsageDay?>>,
    recap: UiWeeklyRecap?,
    comparisonsEnabled: Boolean,
) {
    val available = week.mapNotNull { it.second }
    val scale = available.maxOfOrNull { it.totalMillis }?.coerceAtLeast(1L) ?: 1L
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
    val letterFormatter = DateTimeFormatter.ofPattern("EEEEE")
    GlassCard {
        Text("The last 7 days", style = MaterialTheme.typography.titleLarge, color = irlColors.primaryText)
        if (available.isEmpty()) {
            Text("Your screen-time history will appear as activity records become available.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
        } else {
            val total = available.sumOf { it.totalMillis }
            val complete = available.size == 7 && available.all { it.complete }
            Text("${formatUsage(total)} ${if (complete) "total" else "recorded so far"}", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEachIndexed { index, (date, usage) ->
                    val description = when {
                        usage == null -> "no data"
                        !usage.complete -> "${formatUsage(usage.totalMillis)}, partial data"
                        else -> formatUsage(usage.totalMillis)
                    }
                    val ratio = if (usage == null) 0f else usage.totalMillis.toFloat() / scale.toFloat()
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = "${date.format(dateFormatter)}, $description"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(.7f).height(59.dp).clip(CircleShape).background(irlColors.mutedFill),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (usage != null) {
                                val fill = if (index == week.lastIndex) irlColors.action else Sage
                                Box(
                                    Modifier.fillMaxWidth().height((59f * ratio).coerceIn(4f, 59f).dp)
                                        .clip(CircleShape).background(fill.copy(alpha = if (usage.complete) 1f else .55f)),
                                )
                            }
                        }
                        Text(date.format(letterFormatter), color = irlColors.secondaryText, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (comparisonsEnabled) {
            val text = when {
                recap == null -> "Time reclaimed will show after two comparable weeks."
                recap.reclaimedMillis > 0 -> "${formatUsage(recap.reclaimedMillis)} reclaimed in your latest comparable week"
                recap.improvementPercent != null -> "Some weeks are busier than others."
                else -> "Your weekly baseline is ready."
            }
            Text(text, color = irlColors.accentText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal fun formatUsage(millis: Long): String {
    val minutes = millis.coerceAtLeast(0) / 60_000
    val hours = minutes / 60
    val remaining = minutes % 60
    return when {
        hours > 0 && remaining > 0 -> "${hours}h ${remaining}m"
        hours > 0 -> "${hours}h"
        millis > 0 && minutes == 0L -> "<1m"
        else -> "${minutes}m"
    }
}
