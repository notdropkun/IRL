package com.irl.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.irl.app.data.RioMilestones
import java.time.LocalTime
import kotlinx.coroutines.delay

private const val GREETING_COOLDOWN_MS = 8 * 60 * 60 * 1000L
private const val REACTION_COOLDOWN_MS = 12_000L
private val taskTimerCaptions = setOf(
    "task_created", "task_timer_started", "task_pause", "task_resume", "task_time_extended", "task_near_end", "task_elapsed",
)

internal typealias HomeMascotLayout = @Composable (button: @Composable () -> Unit, caption: @Composable () -> Unit) -> Unit

internal enum class BubbleTailPosition { TopEnd, TopCenter, Right }

private data class MascotInteraction(
    val id: String,
    val route: String,
    val requestedAt: Long,
    val voiced: Boolean = false,
    val customText: String? = null,
)
private data class CompanionSnapshot(
    val tasks: Map<String, UiTask>,
    val recaps: Set<String>,
    val goalWeeks: Int,
)

@Composable
internal fun rememberReturningMascotGreeting(homeVisible: Boolean?, hasEntryRequest: Boolean): MutableState<String?> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("mascot_greetings", Context.MODE_PRIVATE) }
    val greeting = remember { mutableStateOf<String?>(null) }
    var awaitingRoute by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { awaitingRoute = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        awaitingRoute = false
        greeting.value = null
    }
    LaunchedEffect(awaitingRoute, homeVisible, hasEntryRequest) {
        if (homeVisible == false || hasEntryRequest) greeting.value = null
        if (!awaitingRoute || homeVisible == null) return@LaunchedEffect
        awaitingRoute = false
        if (!prefs.getBoolean("returning", false)) {
            prefs.edit().putBoolean("returning", true).apply()
            return@LaunchedEffect
        }
        if (!homeVisible || hasEntryRequest) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val last = prefs.getLong("last_greeting_at", 0L)
        if (now - last in 0 until GREETING_COOLDOWN_MS) return@LaunchedEffect
        val recent = setOfNotNull(prefs.getString("last_greeting_id", null))
        val id = MascotDialogueCatalog.greetingId(LocalTime.now().hour, recent) ?: return@LaunchedEffect
        prefs.edit().putLong("last_greeting_at", now).putString("last_greeting_id", id).apply()
        greeting.value = id
    }
    return greeting
}

@Composable
internal fun MascotCompanion(
    route: String,
    state: IrlUiState,
    sounds: IrlSounds?,
    entryDialogueId: String?,
    entryVoiced: Boolean = false,
    homeLayout: HomeMascotLayout? = null,
    onEntryCaptionDelivered: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("mascot_greetings", Context.MODE_PRIVATE) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var interaction by remember { mutableStateOf<MascotInteraction?>(null) }
    var previous by remember { mutableStateOf<CompanionSnapshot?>(null) }
    var previousRioMilestones by remember { mutableStateOf<Set<String>?>(null) }
    var lastEventAt by remember { mutableStateOf(0L) }
    var resumedAt by remember { mutableStateOf(Long.MAX_VALUE) }
    var hour by remember { mutableStateOf(LocalTime.now().hour) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hour = LocalTime.now().hour
        resumedAt = System.currentTimeMillis()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        resumedAt = Long.MAX_VALUE
        interaction = null
        previous = null
    }
    LaunchedEffect(route, entryDialogueId, entryVoiced) {
        if (entryDialogueId != null && (route == "home" || interaction?.voiced != true)) {
            val now = System.currentTimeMillis()
            interaction = MascotInteraction(entryDialogueId, route, now, voiced = entryVoiced)
            lastEventAt = now
            onEntryCaptionDelivered()
        }
    }
    LaunchedEffect(route, state.tasks, state.rewards.recaps, state.rewards.rank.goalWeeks) {
        val next = CompanionSnapshot(
            tasks = state.tasks.associateBy(UiTask::id),
            recaps = state.rewards.recaps.filter { it.valid }.map { it.weekStart.toString() }.toSet(),
            goalWeeks = state.rewards.rank.goalWeeks,
        )
        val before = previous
        previous = next
        val now = System.currentTimeMillis()
        if (before == null || interaction?.voiced == true || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            return@LaunchedEffect
        }
        val clip = when (route) {
            "home", "tasks" -> taskReaction(before.tasks, next.tasks)
            "rewards" -> when {
                entryDialogueId != null || !state.settings.weeklyCelebrationEnabled -> null
                next.goalWeeks > before.goalWeeks -> if (next.goalWeeks == 1) "achievement_goal" else "achievement_consistency"
                (next.recaps - before.recaps).isNotEmpty() -> weeklyDialogue(state.rewards, before.recaps)
                else -> null
            }
            else -> null
        }
        val replacesTimerCaption = clip == "task_done_a" && interaction?.takeIf { it.route == route }?.id in taskTimerCaptions
        if (clip != null && (replacesTimerCaption || now - lastEventAt !in 0 until REACTION_COOLDOWN_MS)) {
            when {
                clip == "task_done_a" -> sounds?.play(IrlSoundCue.TASK_COMPLETE)
                clip.startsWith("achievement_") -> sounds?.play(IrlSoundCue.ACHIEVEMENT)
            }
            interaction = MascotInteraction(clip, route, now)
            lastEventAt = now
        }
    }
    LaunchedEffect(route, state.settings.unlockedRioMilestones) {
        val currentSet = state.settings.unlockedRioMilestones
        val prior = previousRioMilestones
        previousRioMilestones = currentSet
        val newly = if (prior != null) RioMilestones.newlyUnlocked(prior, currentSet).lastOrNull() else null
        if (newly != null && interaction?.voiced != true && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            val now = System.currentTimeMillis()
            interaction = MascotInteraction(
                id = "rio_milestone_${newly.id}",
                route = route,
                requestedAt = now,
                voiced = false,
                customText = "Unlocked Rio style: ${newly.title}.",
            )
            lastEventAt = now
            sounds?.play(IrlSoundCue.ACHIEVEMENT)
        }
    }
    LaunchedEffect(route) {
        if (interaction?.route != route) interaction = null
    }
    LaunchedEffect(state.latestMascotEvent) {
        val event = state.latestMascotEvent ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        val routeAccepts = route == "home" ||
            (route == "tasks" && event.dialogueId.startsWith("task_")) ||
            (route == "rewards" && event.dialogueId.startsWith("rank_"))
        if (routeAccepts && event.emittedAtMillis >= resumedAt && now < event.expiresAtMillis &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && interaction?.voiced != true &&
            now - lastEventAt !in 0 until REACTION_COOLDOWN_MS) {
            interaction = MascotInteraction(event.dialogueId, route, now)
            lastEventAt = now
            when {
                event.dialogueId == "task_done_a" -> sounds?.play(IrlSoundCue.TASK_COMPLETE)
                event.dialogueId == "rank_achievement" || event.dialogueId.startsWith("achievement_") ->
                    sounds?.play(IrlSoundCue.ACHIEVEMENT)
                event.dialogueId.startsWith("rank_") -> sounds?.play(IrlSoundCue.RANK_UP)
            }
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
    val quietHours = hour !in 5..21 || current?.id?.startsWith("return_night_") == true
    val playback = rememberMascotPlayback(
        id = current?.id, request = current?.requestedAt?.hashCode() ?: 0,
        muted = current?.voiced != true || state.settings.mascotVoiceMuted || quietHours,
        reducedMotion = !LocalIrlMotion.current,
    )
    val tapMascot = {
        val now = System.currentTimeMillis()
        if (!playback.isSpeaking && (current == null || now - current.requestedAt >= 1800)) {
            hour = LocalTime.now().hour
            val last = prefs.getString("last_tap_id", null)
            val id = when {
                hour !in 5..21 -> MascotDialogueCatalog.greetingId(hour, setOfNotNull(last)) ?: "return_night_a"
                route == "tasks" -> if (state.tasks.any { it.status == UiTaskStatus.Draft } && last != "task_stale")
                    "task_stale" else "tab_tasks"
                route == "rewards" -> "tab_ranked"
                else -> homeDialogue(state).firstOrNull { it != last } ?: "tab_home"
            }
            prefs.edit().putString("last_tap_id", id).apply()
            interaction = MascotInteraction(id, route, now, voiced = true)
            lastEventAt = now
            sounds?.play(IrlSoundCue.MASCOT)
        }
    }
    var lastCaption by remember { mutableStateOf("") }
    val caption = current?.customText ?: playback.caption.ifBlank { current?.id?.let { mascotCaption(it, "") }.orEmpty() }
    SideEffect { if (caption.isNotBlank()) lastCaption = caption }
    val motion = LocalIrlMotion.current
    val backdrop = LocalGlassBackdrop.current

    val reaction: @Composable () -> Unit = {
        val inline = homeLayout != null
        val displayText = caption.ifBlank { lastCaption }
        if (inline) {
            AnimatedVisibility(
                visible = current != null && displayText.isNotBlank(),
                enter = if (!motion) EnterTransition.None
                else fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Top),
                exit = if (!motion) ExitTransition.None
                else fadeOut(tween(130)) + shrinkVertically(tween(170), shrinkTowards = Alignment.Top),
                label = "Rio anchored home bubble",
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.TopEnd) {
                    AnchoredSpeechBubble(
                        text = displayText,
                        tail = BubbleTailPosition.TopEnd,
                        backdrop = backdrop,
                        modifier = Modifier.padding(end = 6.dp).widthIn(max = 264.dp),
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(
                    visible = current != null && displayText.isNotBlank(),
                    enter = if (!motion) EnterTransition.None else fadeIn(tween(180)) + scaleIn(tween(220), initialScale = .92f),
                    exit = if (!motion) ExitTransition.None else fadeOut(tween(150)) + scaleOut(tween(150), targetScale = .94f),
                    label = "Rio side bubble",
                ) {
                    AnchoredSpeechBubble(
                        text = displayText,
                        tail = BubbleTailPosition.Right,
                        backdrop = backdrop,
                        modifier = Modifier.widthIn(max = 220.dp),
                    )
                }
                FloatingRioControl(
                    pose = playback.pose,
                    speaking = playback.isSpeaking,
                    gestureUntilMs = playback.gestureUntilMs,
                    request = current?.requestedAt?.hashCode() ?: 0,
                    backdrop = backdrop,
                    onTap = tapMascot,
                )
            }
        }
    }
    if (homeLayout != null) {
        homeLayout({
            FloatingRioControl(
                pose = playback.pose,
                speaking = playback.isSpeaking,
                gestureUntilMs = playback.gestureUntilMs,
                request = 0,
                backdrop = backdrop,
                onTap = tapMascot,
            )
        }, reaction)
    } else {
        reaction()
    }
}

@Composable
private fun FloatingRioControl(
    pose: MascotPose,
    speaking: Boolean,
    gestureUntilMs: Int,
    request: Int,
    backdrop: GlassBackdrop?,
    onTap: (() -> Unit)?,
) {
    val colors = irlColors
    LiquidGlassContainer(
        shape = CircleShape,
        cornerRadius = 24.dp,
        backdrop = backdrop,
        modifier = Modifier.size(48.dp)
            .shadow(6.dp, CircleShape, clip = false)
            .touchGlareAndElastic(colors.highlight, CircleShape),
    ) {
        RetroRobot(
            pose,
            Modifier.size(44.dp),
            gestureForMs = if (speaking) 0 else gestureUntilMs,
            request = request,
            onTap = onTap,
        )
    }
}

/**
 * Anchored Liquid Glass speech bubble that points visually toward Rio without duplicating Rio's
 * icon inside the card. Tail is cleanly integrated along the edge without a bottom seam line.
 */
@Composable
internal fun AnchoredSpeechBubble(
    text: String,
    tail: BubbleTailPosition,
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier,
) {
    val colors = irlColors
    val dark = colors.background.luminance() < 0.5f
    val bubbleShape = RoundedCornerShape(20.dp)
    val tailFill = if (backdrop == null) colors.glass.copy(alpha = if (dark) 0.72f else 0.84f)
    else if (dark) Color(0x36141C24) else Color(0x52F5F8FC)
    val rimColor = colors.highlight.copy(alpha = 0.56f)

    if (tail == BubbleTailPosition.Right) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.widthIn(max = 210.dp)
                    .shadow(6.dp, bubbleShape, clip = false)
                    .clip(bubbleShape)
                    .border(0.9.dp, liquidGlassEdge(colors), bubbleShape),
            ) {
                LiquidGlassBacking(backdrop = backdrop, cornerRadius = 20.dp)
                BlurRevealText(
                    text = text,
                    color = colors.primaryText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Canvas(Modifier.width(9.dp).height(16.dp)) {
                val p = Path().apply {
                    moveTo(-1f, 0f)
                    lineTo(size.width, size.height * 0.5f)
                    lineTo(-1f, size.height)
                    close()
                }
                drawPath(p, tailFill)
                val edge = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, size.height * 0.5f)
                    lineTo(0f, size.height)
                }
                drawPath(edge, rimColor, style = Stroke(width = 1.dp.toPx()))
            }
        }
    } else {
        Column(modifier) {
            Box(
                Modifier.fillMaxWidth().padding(
                    end = if (tail == BubbleTailPosition.TopEnd) 70.dp else 0.dp,
                ),
                contentAlignment = if (tail == BubbleTailPosition.TopEnd) Alignment.BottomEnd else Alignment.BottomCenter,
            ) {
                Canvas(Modifier.width(16.dp).height(8.dp)) {
                    val p = Path().apply {
                        moveTo(0f, size.height + 1.5f)
                        lineTo(size.width * 0.5f, 0f)
                        lineTo(size.width, size.height + 1.5f)
                        close()
                    }
                    drawPath(p, tailFill)
                    val edge = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(size.width * 0.5f, 0f)
                        lineTo(size.width, size.height)
                    }
                    drawPath(edge, rimColor, style = Stroke(width = 1.dp.toPx()))
                }
            }
            Box(
                Modifier
                    .shadow(6.dp, bubbleShape, clip = false)
                    .clip(bubbleShape)
                    .border(0.9.dp, liquidGlassEdge(colors), bubbleShape),
            ) {
                LiquidGlassBacking(backdrop = backdrop, cornerRadius = 20.dp)
                BlurRevealText(
                    text = text,
                    color = colors.primaryText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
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
            if (status == UiTaskStatus.Active && old.dueAtMillis != null &&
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
