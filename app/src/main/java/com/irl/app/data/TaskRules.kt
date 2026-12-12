package com.irl.app.data

import java.time.Duration

internal object TaskRules {
    const val NOTIFICATION_RESTORE_DELAY = 5_000L
    private const val MAX_MINUTES = 24 * 60
    private const val MAX_TITLE_POINTS = 120
    private val presets = setOf(5, 15, 30)
    private val separators = Regex("[\\p{Z}\\s]+")
    private val directionControls = Regex("[\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")
    private val controls = Regex("\\p{Cc}")

    fun draft(title: String, id: String, now: Long): Task? =
        cleanedTitle(title)?.let { Task(id, it, null, now, null, null, TaskStatus.DRAFT) }

    fun newTask(title: String, id: String, minutes: Int, now: Long): Task? =
        draft(title, id, now)?.takeIf { minutes in 1..MAX_MINUTES }?.let { start(it, minutes, now) }

    fun startDraft(task: Task, minutes: Int, now: Long): Task? =
        task.takeIf { it.status == TaskStatus.DRAFT && minutes in presets }?.let { start(it, minutes, now) }

    fun edit(task: Task, rawTitle: String, minutes: Int?, now: Long): Task? {
        val title = cleanedTitle(rawTitle) ?: return null
        if (minutes != null && minutes !in 1..MAX_MINUTES) return null
        val oldMinutes = task.durationMinutes
        if (minutes == null || minutes == oldMinutes || !isUnfinished(task) || oldMinutes == null) {
            return task.copy(title = title)
        }
        val change = durationMillis(minutes - oldMinutes)
        if (task.status == TaskStatus.PAUSED) {
            val remaining = (task.pausedRemainingMillis ?: return null) + change
            if (remaining > 0) return task.copy(title = title, durationMinutes = minutes, pausedRemainingMillis = remaining)
            return task.copy(title = title, durationMinutes = minutes, dueAt = now, status = TaskStatus.ELAPSED, pausedRemainingMillis = null)
        }
        val due = (task.dueAt ?: return null) + change
        return task.copy(
            title = title,
            durationMinutes = minutes,
            dueAt = due,
            status = if (due <= now) TaskStatus.ELAPSED else TaskStatus.ACTIVE,
            dismissedAt = null,
            followUpSentAt = null,
        )
    }

    fun extend(task: Task, minutes: Int, now: Long): Task? {
        val currentDuration = task.durationMinutes ?: return null
        if (!isUnfinished(task) || minutes !in 1..(MAX_MINUTES - currentDuration)) return null
        if (task.status == TaskStatus.PAUSED) {
            val remaining = task.pausedRemainingMillis ?: return null
            return task.copy(durationMinutes = currentDuration + minutes, pausedRemainingMillis = remaining + durationMillis(minutes))
        }
        val due = task.dueAt ?: return null
        return task.copy(
            durationMinutes = currentDuration + minutes,
            dueAt = maxOf(now, due) + durationMillis(minutes),
            status = TaskStatus.ACTIVE,
            dismissedAt = null,
            followUpSentAt = null,
        )
    }

    fun complete(task: Task, now: Long): Task? =
        task.takeIf(::isUnfinished)?.copy(status = TaskStatus.COMPLETED, completedAt = now, pausedRemainingMillis = null)

    fun cancel(task: Task): Task? =
        task.takeIf { it.status == TaskStatus.DRAFT || isUnfinished(it) }?.copy(status = TaskStatus.CANCELLED, pausedRemainingMillis = null)

    fun pause(task: Task, now: Long): Task? {
        val due = task.dueAt ?: return null
        if (task.status != TaskStatus.ACTIVE) return null
        if (due <= now) return expire(task, now)
        return task.copy(status = TaskStatus.PAUSED, dueAt = null, pausedRemainingMillis = due - now,
            dismissedAt = null, followUpSentAt = null)
    }

    fun resume(task: Task, now: Long): Task? {
        val remaining = task.pausedRemainingMillis ?: return null
        if (task.status != TaskStatus.PAUSED || remaining <= 0L) return null
        return task.copy(status = TaskStatus.ACTIVE, dueAt = now + remaining, pausedRemainingMillis = null)
    }

    fun expire(task: Task, now: Long): Task? {
        val due = task.dueAt ?: return null
        if (task.status != TaskStatus.ACTIVE || now < due) return null
        val activeDismissal = task.dismissedAt?.let { it < due } == true
        return task.copy(
            status = TaskStatus.ELAPSED,
            dismissedAt = task.dismissedAt.takeUnless { activeDismissal },
            followUpSentAt = task.followUpSentAt.takeUnless { activeDismissal },
        )
    }

    fun dismiss(task: Task, now: Long, activeCard: Boolean = false): Task? {
        val current = expire(task, now) ?: task
        if ((activeCard && task.status != TaskStatus.ACTIVE) || !hasTimerCard(current) || current.dismissedAt != null) return null
        return current.copy(dismissedAt = now)
    }

    fun restoreActiveNotice(task: Task, now: Long): Task? {
        val dismissed = task.dismissedAt ?: return null
        val due = task.dueAt ?: return null
        if (task.status != TaskStatus.ACTIVE || now >= due || now < dismissed + NOTIFICATION_RESTORE_DELAY) return null
        return task.copy(dismissedAt = null, followUpSentAt = null)
    }

    fun markFollowUpSent(task: Task, now: Long): Task? =
        task.takeIf { hasTimerCard(it) && it.dismissedAt != null && it.followUpSentAt == null }
            ?.copy(followUpSentAt = now)

    private fun isUnfinished(task: Task): Boolean = task.status == TaskStatus.PAUSED || hasTimerCard(task)

    private fun hasTimerCard(task: Task): Boolean =
        task.status == TaskStatus.ACTIVE || task.status == TaskStatus.ELAPSED

    private fun start(task: Task, minutes: Int, now: Long): Task = task.copy(
        durationMinutes = minutes,
        startedAt = now,
        dueAt = now + durationMillis(minutes),
        status = TaskStatus.ACTIVE,
    )

    private fun durationMillis(minutes: Int): Long = Duration.ofMinutes(minutes.toLong()).toMillis()

    private fun cleanedTitle(rawTitle: String): String? {
        val clean = rawTitle.replace(separators, " ").replace(controls, "").replace(directionControls, "").trim()
        val length = clean.codePointCount(0, clean.length)
        return clean.substring(0, clean.offsetByCodePoints(0, minOf(length, MAX_TITLE_POINTS)))
            .trimEnd()
            .takeIf { it.codePoints().anyMatch(::canDisplay) }
    }

    private fun canDisplay(codePoint: Int): Boolean {
        if (Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)) return false
        return when (Character.getType(codePoint)) {
            Character.FORMAT.toInt(), Character.NON_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(), Character.UNASSIGNED.toInt(),
            Character.SURROGATE.toInt() -> false
            else -> true
        }
    }
}
