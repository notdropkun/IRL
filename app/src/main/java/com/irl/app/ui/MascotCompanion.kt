package com.irl.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.LocalTime
import kotlinx.coroutines.delay

private const val GREETING_COOLDOWN_MS = 8 * 60 * 60 * 1000L
private const val REACTION_COOLDOWN_MS = 12_000L

private data class MascotInteraction(val id: String, val route: String, val requestedAt: Long, val voiced: Boolean = false)
private data class CompanionSnapshot(
    val tasks: Map<String, UiTask>,
    val recaps: Set<String>,
    val achievements: Set<String>,
    val rank: String,
    val goalWeeks: Int,
)

@Composable
internal fun MascotCompanion(
    route: String,
    state: IrlUiState,
    sounds: IrlSounds?,
    entryCaption: String?,
    onEntryCaptionDelivered: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val prefs = remember(context) { context.getSharedPreferences("mascot_greetings", Context.MODE_PRIVATE) }
    var interaction by remember { mutableStateOf<MascotInteraction?>(null) }
    var previous by remember { mutableStateOf<CompanionSnapshot?>(null) }
    var lastEventAt by remember { mutableStateOf(0L) }
    var resumedAt by remember { mutableStateOf(Long.MAX_VALUE) }
    var hour by remember { mutableStateOf(LocalTime.now().hour) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hour = LocalTime.now().hour
        val now = System.currentTimeMillis()
        resumedAt = now
        val last = prefs.getLong("last_greeting_at", 0L)
        if (route == "home" && entryCaption == null && prefs.getBoolean("returning", false) &&
            (now - last >= GREETING_COOLDOWN_MS || now < last)) {
            val recent = setOfNotNull(prefs.getString("last_greeting_id", null))
            val id = MascotDialogueCatalog.greetingId(hour, recent, state.settings.mascotVoiceMuted)
            if (id != null) {
                prefs.edit().putLong("last_greeting_at", now).putString("last_greeting_id", id).apply()
                interaction = MascotInteraction(id, route, now, voiced = true)
                lastEventAt = now
            }
        }
        if (!prefs.getBoolean("returning", false)) prefs.edit().putBoolean("returning", true).apply()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        resumedAt = Long.MAX_VALUE
        interaction = null
        previous = null
    }

    LaunchedEffect(route, entryCaption) {
        if (route == "home" && entryCaption != null) {
            val now = System.currentTimeMillis()
            interaction = MascotInteraction(entryCaption, route, now)
            lastEventAt = now
            onEntryCaptionDelivered()
        }
    }
    LaunchedEffect(route, state.tasks, state.rewards.recaps, state.rewards.achievements, state.rewards.rank) {
        val next = CompanionSnapshot(
            tasks = state.tasks.associateBy(UiTask::id),
            recaps = state.rewards.recaps.filter { it.valid }.map { it.weekStart.toString() }.toSet(),
            achievements = state.rewards.achievements.toSet(),
            rank = state.rewards.rank.tierName,
            goalWeeks = state.rewards.rank.goalWeeks,
        )
        val before = previous
        previous = next
        val now = System.currentTimeMillis()
        if (before == null || interaction?.voiced == true || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            now - lastEventAt in 0 until REACTION_COOLDOWN_MS) return@LaunchedEffect
        val clip = when (route) {
            "home", "tasks" -> taskReaction(before.tasks, next.tasks)
            "rewards" -> when {
                next.rank != before.rank -> if (next.rank == "IRL Legend") "rank_legend"
                    else "rank_${next.rank.lowercase(java.util.Locale.ROOT)}"
                next.goalWeeks > before.goalWeeks -> if (next.goalWeeks == 1) "achievement_goal" else "achievement_consistency"
                "Steady Pace" in next.achievements - before.achievements -> "rank_steady"
                (next.achievements - before.achievements).isNotEmpty() -> "rank_achievement"
                (next.recaps - before.recaps).isNotEmpty() -> weeklyDialogue(state.rewards, before.recaps)
                else -> null
            }
            else -> null
        }
        if (clip != null) {
            if (clip == "task_done_a" || clip == "rank_achievement") sounds?.completion()
            interaction = MascotInteraction(clip, route, now)
            lastEventAt = now
        }
    }
    LaunchedEffect(route) {
        if (interaction?.route != route) interaction = null
    }
    LaunchedEffect(state.latestMascotEvent) {
        val event = state.latestMascotEvent ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        val routeAccepts = route == "home" || (route == "tasks" && event.dialogueId.startsWith("task_"))
        if (routeAccepts && event.emittedAtMillis >= resumedAt && now < event.expiresAtMillis &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && interaction?.voiced != true &&
            now - lastEventAt !in 0 until REACTION_COOLDOWN_MS) {
            interaction = MascotInteraction(event.dialogueId, route, now)
            lastEventAt = now
            if (event.dialogueId == "task_done_a") sounds?.completion()
        }
    }
    LaunchedEffect(interaction) {
        val current = interaction ?: return@LaunchedEffect
        delay(13_000L)
        if (interaction == current) interaction = null
    }
    val nextDeadline = state.tasks.asSequence().filter { it.status == UiTaskStatus.Active }
        .mapNotNull(UiTask::dueAtMillis).filter { it > System.currentTimeMillis() }.minOrNull()
    LaunchedEffect(route, nextDeadline, resumedAt) {
        if (route !in setOf("home", "tasks") || nextDeadline == null || resumedAt == Long.MAX_VALUE) return@LaunchedEffect
        val remaining = nextDeadline - System.currentTimeMillis()
        if (remaining < 50_000L) return@LaunchedEffect
        delay((remaining - 60_000L).coerceAtLeast(0L))
        val now = System.currentTimeMillis()
        if (nextDeadline - now in 50_000L..70_000L && interaction == null &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            now - lastEventAt !in 0 until REACTION_COOLDOWN_MS) {
            interaction = MascotInteraction("task_near_end", route, now)
            lastEventAt = now
        }
    }
    val current = interaction?.takeIf { it.route == route }
    val playback = rememberMascotPlayback(
        id = current?.id, request = current?.requestedAt?.hashCode() ?: 0,
        muted = current?.voiced != true || state.settings.mascotVoiceMuted || hour !in 5..21,
        reducedMotion = !LocalIrlMotion.current,
    )
    if (route == "home" || current != null) {
        Row(
            Modifier.widthIn(max = 430.dp).fillMaxWidth().padding(horizontal = 22.dp)
                .glassSurface(irlColors, RoundedCornerShape(21.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            RetroRobot(
                playback.pose, Modifier.size(52.dp),
                gestureForMs = if (playback.isSpeaking) 0 else playback.gestureUntilMs,
                request = current?.requestedAt?.hashCode() ?: 0,
            ) {
                val now = System.currentTimeMillis()
                if (!playback.isSpeaking && (current == null || now - current.requestedAt >= 1800)) {
                    hour = LocalTime.now().hour
                    val last = prefs.getString("last_tap_id", null)
                    val id = when {
                        hour !in 5..21 -> if (last == "return_night_a") "return_night_b" else "return_night_a"
                        route == "tasks" -> if (state.tasks.any { it.status == UiTaskStatus.Draft } && last != "task_stale")
                            "task_stale" else "tab_tasks"
                        route == "rewards" -> "tab_ranked"
                        else -> homeDialogue(state).firstOrNull { it != last } ?: "tab_home"
                    }
                    prefs.edit().putString("last_tap_id", id).apply()
                    interaction = MascotInteraction(id, route, now, voiced = true)
                    lastEventAt = now
                }
            }
            Text(
                playback.caption.ifBlank { "Talk to IRL" }, color = irlColors.secondaryText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

private fun weeklyDialogue(rewards: UiRewards, previousWeeks: Set<String>): String {
    val recap = rewards.recaps.filter { it.valid && it.weekStart.toString() !in previousWeeks }.maxByOrNull { it.weekStart }
        ?: return "rank_new_week"
    return when {
        previousWeeks.isEmpty() -> "week_first_baseline"
        recap.improvementPercent?.let { it < 0 } == true -> "rank_busier_week"
        recap.improvementPercent?.let { it >= 5 } == true -> "rank_improvement"
        recap.xpAwarded > 0 -> "rank_xp"
        else -> "rank_new_week"
    }
}

private fun homeDialogue(state: IrlUiState): List<String> {
    val today = state.days.firstOrNull { it.date == state.today && it.zoneId == state.zoneId }
    val goal = state.settings.goalMinutes * 60_000L
    val recap = state.rewards.recaps.firstOrNull { it.valid }
    val relevant = when {
        !state.permissions.usageGranted -> "permission_usage_declined"
        today == null -> "usage_data_missing"
        today.eligibleMillis >= goal -> "usage_goal_reached"
        today.eligibleMillis >= goal * .8 -> "usage_goal_near"
        state.settings.comparisonsEnabled && recap?.reclaimedMillis?.let { it > 0 } == true -> "rank_reclaimed"
        state.tasks.isEmpty() -> "task_empty"
        else -> "usage_checkin"
    }
    return listOf(relevant, "tab_home", "return_generic")
}

private fun taskReaction(before: Map<String, UiTask>, after: Map<String, UiTask>): String? {
    // One reaction per update, even if Android delivers several task changes together.
    for ((id, task) in after) {
        val old = before[id]
        val previous = old?.status
        val status = task.status
        if (previous == status) {
            if (status == UiTaskStatus.Active && old?.dueAtMillis != null &&
                task.dueAtMillis?.let { it > old.dueAtMillis } == true) return "task_time_extended"
            continue
        }
        val clip = when (status) {
            UiTaskStatus.Draft -> if (previous == null) "task_created" else null
            UiTaskStatus.Active -> if (previous == UiTaskStatus.Paused) "task_resume" else "task_timer_started"
            UiTaskStatus.Elapsed -> if (previous == UiTaskStatus.Active) "task_elapsed" else null
            UiTaskStatus.Completed -> if (previous != null) "task_done_a" else null
            UiTaskStatus.Cancelled -> if (previous != null) "task_cancelled" else null
            UiTaskStatus.Paused -> if (previous == UiTaskStatus.Active) "task_pause" else null
        }
        if (clip != null) return clip
    }
    return if ((before.keys - after.keys).isNotEmpty()) "task_deleted" else null
}
