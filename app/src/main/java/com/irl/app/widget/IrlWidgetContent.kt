package com.irl.app.widget

import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import com.irl.app.data.WeeklyEvaluation
import com.irl.app.platform.ReelsDailyState
import com.irl.app.ui.formatUsage
import java.time.LocalDate
import java.time.ZoneId

internal data class WidgetContent(
    val label: String,
    val value: String,
    val detail: String = "",
    val taskId: String? = null,
    val deadline: Long? = null,
    val goalFraction: Float? = null,
)

internal data class TaskWidgetItem(
    val id: String,
    val title: String,
    val meta: String,
)

/** Heat level 0..4 where 0 = no record, 1 = <50% goal, 2 = 50–99%, 3 = 100–149%, 4 = >=150%. */
internal data class HeatmapCell(
    val date: LocalDate,
    val level: Int,
    val isToday: Boolean,
)

internal data class HeatmapWidgetContent(
    val label: String,
    val summary: String,
    val goalLabel: String,
    val cells: List<HeatmapCell>,
)

internal data class BentoWidgetContent(
    val timeText: String,
    val goalText: String,
    val dailyDetail: String,
    val goalFraction: Float,
    val statusLabel: String,
    val statusValue: String,
    val statusOpensReels: Boolean,
    val tasks: List<TaskWidgetItem>,
)

internal fun dailyWidget(days: List<DailyUsage>, today: LocalDate, zone: ZoneId, access: Boolean, settings: IrlSettings): WidgetContent {
    val label = "Screen time today"
    if (!access) return WidgetContent(label, "Usage access needed", "Open IRL to enable access.", goalFraction = 0f)
    val localDays = days.filter { it.zoneId == zone.id }
    val current = localDays.find { it.date == today.toString() }
        ?: return WidgetContent(label, "Awaiting records", if (settings.monitoringEnabled) "" else "Monitoring paused", goalFraction = 0f)
    val previous = localDays.find { it.date == today.minusDays(1).toString() && it.isComplete }
    val goalMillis = (settings.dailyGoalMinutes * 60_000L).coerceAtLeast(1L)
    val fraction = (current.eligibleMillis.toDouble() / goalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    val details = buildList {
        if (!settings.monitoringEnabled) add("Monitoring paused") else if (!current.isComplete) add("Partial data")
        if (!settings.hideComparisons && previous != null) add("Yesterday ${formatUsage(previous.totalMillis)}")
    }
    return WidgetContent(label, formatUsage(current.totalMillis), details.joinToString(" · "), goalFraction = fraction)
}

internal fun taskListWidget(tasks: List<Task>, now: Long): List<TaskWidgetItem> =
    tasks.filter { it.status != TaskStatus.COMPLETED && it.status != TaskStatus.CANCELLED }
        .take(4)
        .map { task ->
            val meta = when (task.status) {
                TaskStatus.ACTIVE -> {
                    val left = ((task.dueAt ?: now) - now).coerceAtLeast(0L)
                    if (left > 0L) formatUsage(left) else "Time’s up"
                }
                TaskStatus.PAUSED -> "Paused"
                TaskStatus.ELAPSED -> "Time’s up"
                TaskStatus.DRAFT -> "Ready"
                else -> ""
            }
            TaskWidgetItem(task.id, task.title, meta)
        }

internal fun taskWidget(task: Task?, now: Long): WidgetContent {
    val label = "Active task"
    if (task == null) return WidgetContent(label, "No active task", "Open IRL to start one.")
    val deadline = task.dueAt?.takeIf { task.status == TaskStatus.ACTIVE && it > now }
    val detail = when {
        task.status == TaskStatus.PAUSED -> "Paused · ${formatUsage(task.pausedRemainingMillis ?: 0L)} remaining"
        deadline != null -> ""
        else -> "Time’s up"
    }
    return WidgetContent(label, task.title, detail, task.id, deadline)
}

internal fun weeklyWidget(week: WeeklyEvaluation?, comparisons: Boolean, access: Boolean): WidgetContent {
    val label = "Estimated time reclaimed"
    if (!access) return WidgetContent(label, "Usage access needed", "Open IRL to enable access.")
    if (!comparisons) return WidgetContent(label, "Comparisons off", "Change this in IRL settings.")
    val reclaimed = week?.takeIf { it.isValid && it.previousMillis != null }?.reclaimedMillis
        ?: return WidgetContent(label, "Building a baseline", "Needs two comparable weeks.")
    return WidgetContent(
        label,
        if (reclaimed == 0L) "No time reclaimed" else formatUsage(reclaimed),
        "Versus your previous comparable week",
    )
}

internal fun heatmapWidget(
    days: List<DailyUsage>,
    today: LocalDate,
    zone: ZoneId,
    access: Boolean,
    settings: IrlSettings,
    cols: Int = 10,
): HeatmapWidgetContent {
    val label = "Screen time heatmap"
    val goalMillis = (settings.dailyGoalMinutes * 60_000L).coerceAtLeast(1L)
    val goalLabel = "Goal ${formatUsage(goalMillis)} · ${cols}w"
    // Align grid columns cleanly Mon -> Sun ending on the week containing today.
    val daysSinceMonday = today.dayOfWeek.value - 1
    val thisMonday = today.minusDays(daysSinceMonday.toLong())
    val gridStart = thisMonday.minusDays(((cols - 1) * 7).toLong())
    val totalCells = cols * 7

    if (!access) {
        val emptyCells = (0 until totalCells).map { offset ->
            val date = gridStart.plusDays(offset.toLong())
            HeatmapCell(date = date, level = 0, isToday = date == today)
        }
        return HeatmapWidgetContent(label, "Usage access needed", goalLabel, emptyCells)
    }

    val byDate = days.filter { it.zoneId == zone.id }.associateBy { LocalDate.parse(it.date) }
    val cells = (0 until totalCells).map { offset ->
        val date = gridStart.plusDays(offset.toLong())
        val usage = if (date.isAfter(today)) null else byDate[date]
        val level = if (usage == null || usage.totalMillis <= 0L) {
            0
        } else {
            val ratio = usage.totalMillis.toDouble() / goalMillis.toDouble()
            when {
                ratio < 0.5 -> 1
                ratio < 1.0 -> 2
                ratio < 1.5 -> 3
                else -> 4
            }
        }
        HeatmapCell(date = date, level = level, isToday = date == today)
    }

    val measured = byDate.values.filter { it.totalMillis > 0L && !LocalDate.parse(it.date).isAfter(today) }
    val summary = if (measured.isEmpty()) {
        "Awaiting records"
    } else {
        val avg = measured.sumOf { it.totalMillis } / measured.size
        "avg ${formatUsage(avg)}"
    }
    return HeatmapWidgetContent(label, summary, goalLabel, cells)
}

internal fun bentoWidget(
    days: List<DailyUsage>,
    today: LocalDate,
    zone: ZoneId,
    access: Boolean,
    settings: IrlSettings,
    tasks: List<Task>,
    now: Long,
    reels: ReelsDailyState,
): BentoWidgetContent {
    val goalMillis = (settings.dailyGoalMinutes * 60_000L).coerceAtLeast(1L)
    val localDays = days.filter { it.zoneId == zone.id }
    val current = localDays.find { it.date == today.toString() }
    val previous = localDays.find { it.date == today.minusDays(1).toString() && it.isComplete }

    val timeText = when {
        !access -> "Access needed"
        current == null -> "—"
        else -> formatUsage(current.totalMillis)
    }
    val goalFraction = if (!access || current == null) {
        0f
    } else {
        (current.eligibleMillis.toDouble() / goalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    }
    val dailyDetail = when {
        !access -> "Tap to enable"
        !settings.monitoringEnabled -> "Monitoring paused"
        !settings.hideComparisons && previous != null -> "Yesterday ${formatUsage(previous.totalMillis)}"
        current != null && !current.isComplete -> "Partial data"
        else -> ""
    }

    val statusOpensReels = settings.reelsCounterEnabled
    val (statusLabel, statusValue) = if (statusOpensReels) {
        val effective = reels.effectiveLimit(settings.reelsDailyLimit)
        val countPart = if (effective != null) "${reels.count}/$effective" else "${reels.count}"
        "REELS" to "$countPart · ${reels.usesRemaining} uses"
    } else {
        "SPACE" to IrlSpace.fromId(settings.activeSpaceId).label
    }

    return BentoWidgetContent(
        timeText = timeText,
        goalText = "of ${formatUsage(goalMillis)} goal",
        dailyDetail = dailyDetail,
        goalFraction = goalFraction,
        statusLabel = statusLabel,
        statusValue = statusValue,
        statusOpensReels = statusOpensReels,
        tasks = taskListWidget(tasks, now).take(2),
    )
}
