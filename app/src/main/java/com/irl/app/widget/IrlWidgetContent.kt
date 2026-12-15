package com.irl.app.widget

import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlSettings
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import com.irl.app.data.WeeklyEvaluation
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
