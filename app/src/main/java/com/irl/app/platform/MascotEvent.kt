package com.irl.app.platform

/** A short-lived cue for the currently visible mascot route. It carries no user text or history. */
data class MascotEvent(
    val dialogueId: String,
    val emittedAtMillis: Long,
    val expiresAtMillis: Long,
)

internal object MascotDialogueIds {
    const val USAGE_CHECKIN = "usage_checkin"
    const val USAGE_EXTENDED = "usage_long_session"
    const val APP_USAGE = "usage_app_time"
    const val APP_RETURN = "usage_return"
    const val TASK_CREATED = "task_created"
    const val TASK_STARTED = "task_timer_started"
    const val TASK_PAUSED = "task_pause"
    const val TASK_RESUMED = "task_resume"
    const val TASK_EXTENDED = "task_time_extended"
    const val TASK_COMPLETED = "task_done_a"
    const val TASK_CANCELLED = "task_cancelled"
    const val TASK_DELETED = "task_deleted"
    const val TASK_ELAPSED = "task_elapsed"
    const val TASK_FOLLOWUP = "task_followup"
}
