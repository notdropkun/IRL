package com.irl.app.ui

import android.content.Context

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irl.app.data.DailyXpSummary
import com.irl.app.data.IrlSpace
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HomeScreen(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    mascot: @Composable (HomeMascotLayout) -> Unit = { header -> header({}, {}) },
    onOpenSpaces: () -> Unit = {},
    onSettings: () -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingGoal by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(RECAP_DISMISSAL_PREFS, Context.MODE_PRIVATE)
    }
    var dismissedRecaps by remember {
        mutableStateOf(prefs.getStringSet(RECAP_DISMISSAL_KEY, emptySet()).orEmpty())
    }
    val settings = state.settings
    val day = state.days.firstOrNull { it.date == state.today }
    val recap = state.rewards.recaps.filter { it.valid }.maxByOrNull { it.weekStart }
    val week = remember(state.days, state.today) {
        val byDate = state.days.associateBy { it.date }
        (6L downTo 0L).map { offset ->
            val date = state.today.minusDays(offset)
            date to byDate[date]
        }
    }
    val daily = remember(state.days, state.tasks, state.rewards, settings) { dailyRecap(state) }
    val recapDate = daily.date.toString()
    val recapDismissed = recapDate in dismissedRecaps

    Screen(header = {
        mascot { button, caption ->
            Column(Modifier.fillMaxWidth()) {
                HeaderBar {
                    Wordmark()
                    Spacer(Modifier.weight(1f))
                    QuickAddPill { creating = true }
                    button()
                    HeaderAction(IrlIcon.Settings, "Settings", onSettings)
                }
                caption()
            }
        }
    }) {
        item {
            val todayFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
            PageTitle(
                "Today", state.today.format(todayFormatter),
                titleStyle = IrlDisplayTitle.copy(fontSize = 38.sp, lineHeight = 42.sp),
            ) {
                SpaceStatusBadge(settings.activeSpace, onOpenSpaces)
            }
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
            WeekCard(
                week = week,
                goalMillis = settings.goalMinutes * 60_000L,
                recap = if (settings.comparisonsEnabled) recap else null,
                dailyXp = state.dailyXp,
                comparisonsEnabled = settings.comparisonsEnabled,
            )
        }
        if (settings.momentsEnabled && settings.activeSpace != IrlSpace.DEEP_FOCUS) item(key = "moments") { MomentsCard(state.today) }
        val showRecap = settings.dailyRecapEnabled && !recapDismissed && daily.hasNewData
        if (settings.dailyRecapEnabled && daily.hasNewData) {
            item(key = "daily_recap_$recapDate") {
                val motion = LocalIrlMotion.current
                AnimatedVisibility(
                    visible = showRecap,
                    enter = if (motion) fadeIn(tween(220)) + expandVertically(tween(240)) else EnterTransition.None,
                    exit = if (motion) fadeOut(tween(150)) + shrinkVertically(tween(180)) else ExitTransition.None,
                ) {
                    DailyRecapCard(daily) {
                        dismissedRecaps = dismissedRecaps + recapDate
                        prefs.edit().putStringSet(RECAP_DISMISSAL_KEY, dismissedRecaps).apply()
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
private fun SpaceStatusBadge(space: IrlSpace, onClick: () -> Unit) {
    val colors = irlColors
    val active = space != IrlSpace.DEFAULT
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (active) colors.action else colors.mutedFill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Active space ${space.label}. Open Spaces tab" }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IrlGlyph(
            IrlIcon.Space,
            if (active) colors.onAction else colors.accentText,
            Modifier.size(16.dp),
        )
        Text(
            space.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) colors.onAction else colors.accentText,
        )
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
        SplitFlapTime(
            text = day?.let { formatUsage(it.totalMillis) } ?: "—",
            style = MaterialTheme.typography.displayLarge,
            color = irlColors.heroInk,
        )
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
    goalMillis: Long,
    recap: UiWeeklyRecap?,
    dailyXp: DailyXpSummary,
    comparisonsEnabled: Boolean,
) {
    val available = week.mapNotNull { it.second }
    val scale = maxOf(available.maxOfOrNull { it.totalMillis } ?: 0L, goalMillis).coerceAtLeast(1L)
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val letterFormatter = remember { DateTimeFormatter.ofPattern("EEEEE") }
    val motion = LocalIrlMotion.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    var selectedIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    GlassCard {
        Text("The last 7 days", style = MaterialTheme.typography.titleLarge, color = irlColors.primaryText)
        if (available.isEmpty()) {
            Text("Your screen-time history will appear as activity records become available.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
        } else {
            val total = available.sumOf { it.totalMillis }
            val complete = available.size == 7 && available.all { it.complete }
            CountUpMillisText(
                targetMillis = total,
                style = MaterialTheme.typography.bodyMedium,
                color = irlColors.secondaryText,
                format = { shown -> "${formatUsage(shown)} ${if (complete) "total" else "recorded so far"}" },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEachIndexed { index, (date, usage) ->
                    val description = when {
                        usage == null -> "no data"
                        !usage.complete -> "${formatUsage(usage.totalMillis)}, partial data"
                        else -> formatUsage(usage.totalMillis)
                    }
                    val targetRatio = if (usage == null) 0f else (usage.totalMillis.toFloat() / scale.toFloat()).coerceIn(0f, 1f)
                    val animatedRatio = remember(index) { Animatable(if (motion) 0f else targetRatio) }
                    LaunchedEffect(targetRatio, motion) {
                        if (!motion) {
                            animatedRatio.snapTo(targetRatio)
                        } else {
                            delay(index * 36L)
                            animatedRatio.animateTo(targetRatio, tween(340, easing = FastOutSlowInEasing))
                        }
                    }
                    val isSelected = selectedIndex == index
                    Column(
                        Modifier.weight(1f)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .clearAndSetSemantics {
                                selected = isSelected
                                contentDescription = "${date.format(dateFormatter)}, $description"
                            }
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                view.performLightClick(haptics)
                                selectedIndex = if (isSelected) null else index
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(.68f).height(59.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            when {
                                usage == null -> {
                                    // Unavailable/missing days remain clearly distinct from measured 0m or usage bars.
                                    Box(
                                        Modifier.fillMaxWidth(.6f).height(3.dp).clip(CircleShape)
                                            .background(irlColors.rim.copy(alpha = 0.42f))
                                            .then(if (isSelected) Modifier.border(1.dp, irlColors.accentText, CircleShape) else Modifier),
                                    )
                                }
                                usage.totalMillis <= 0L -> {
                                    Box(
                                        Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                                            .border(1.2.dp, irlColors.accentText.copy(alpha = if (isSelected) 1f else 0.65f), CircleShape),
                                    )
                                }
                                else -> {
                                    val fill = if (index == week.lastIndex || isSelected) irlColors.action else irlColors.accentText.copy(alpha = 0.58f)
                                    val ratio = if (motion) animatedRatio.value else targetRatio
                                    val barHeight = (4f + 55f * ratio).coerceIn(4f, 59f).dp
                                    Box(
                                        Modifier.fillMaxWidth().height(barHeight)
                                            .clip(CircleShape)
                                            .background(fill.copy(alpha = if (usage.complete) 1f else .65f))
                                            .then(if (isSelected) Modifier.border(1.5.dp, irlColors.highlight, CircleShape) else Modifier),
                                    )
                                }
                            }
                        }
                        Text(
                            date.format(letterFormatter),
                            color = if (isSelected) irlColors.accentText else irlColors.secondaryText,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            val selectedDay = selectedIndex?.let { week.getOrNull(it) }
            if (selectedDay != null) {
                val (date, usage) = selectedDay
                val detail = when {
                    usage == null -> "No data"
                    !usage.complete -> "${formatUsage(usage.totalMillis)} · partial"
                    else -> formatUsage(usage.totalMillis)
                }
                Text(
                    "${date.format(shortDateFormatter)} · $detail",
                    style = MaterialTheme.typography.labelLarge,
                    color = irlColors.accentText,
                )
            }
        }
        if (comparisonsEnabled) {
            if (dailyXp.hasData) {
                val gained = dailyXp.last7GainedXp
                val lost = dailyXp.last7LostXp
                Row(
                    Modifier.fillMaxWidth()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                        .background(irlColors.mutedFill)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Daily XP (7 days)",
                        style = MaterialTheme.typography.labelLarge,
                        color = irlColors.secondaryText,
                    )
                    Text(
                        "+$gained XP gained · -$lost XP lost",
                        style = MaterialTheme.typography.labelLarge,
                        color = irlColors.accentText,
                    )
                }
            }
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
