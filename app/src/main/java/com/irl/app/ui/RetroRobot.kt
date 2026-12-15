package com.irl.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Pearl = Color(0xFFF9EDED)
private val Metal = Color(0xFFB8ACAA)
private val DarkMetal = Color(0xFF625D60)
private val Visor = Color(0xFF10191D)
private val Light = Color(0xFFDBFFF8)

internal enum class RioMovement(val label: String, val durationMs: Int, val line: String) {
    SkySweep("Sky Sweep", 2400, "Doing a quick sweep across your sky."),
    OrbitalLoop("Orbital Loop", 2600, "Making a small orbit before checking back in."),
    Peekaboo("Peekaboo", 2800, "Still right here whenever you want a nudge."),
    HappyBounce("Happy Bounce", 1900, "Good energy for taking life offline."),
}

@Stable
internal class RioMotionController(private val scope: CoroutineScope) {
    val normX = Animatable(0f)
    val normY = Animatable(0f)
    val moveTilt = Animatable(0f)
    val gazeOverride = Animatable(0f)
    var activeMovement by mutableStateOf<RioMovement?>(null)
        private set
    var lastMovement by mutableStateOf<RioMovement?>(null)
        private set
    var reactionLine by mutableStateOf<String?>(null)
        private set

    fun triggerRandom(reducedMotion: Boolean, sounds: IrlSounds?): RioMovement {
        val candidates = RioMovement.entries.filter { it != lastMovement }
        val chosen = candidates.random()
        trigger(chosen, reducedMotion, sounds)
        return chosen
    }

    fun trigger(movement: RioMovement, reducedMotion: Boolean, sounds: IrlSounds?) {
        if (activeMovement != null) return
        lastMovement = movement
        reactionLine = movement.line
        sounds?.play(IrlSoundCue.MASCOT)
        if (reducedMotion) return
        activeMovement = movement
        scope.launch {
            try {
                when (movement) {
                    RioMovement.SkySweep -> {
                        launch { normX.animateTo(-0.78f, tween(650, easing = FastOutSlowInEasing)) }
                        normY.animateTo(-0.42f, tween(650, easing = FastOutSlowInEasing))
                        moveTilt.animateTo(-12f, tween(300))
                        launch { gazeOverride.animateTo(2.4f, tween(320)) }
                        launch { moveTilt.animateTo(12f, tween(700)) }
                        normX.animateTo(0.78f, tween(900, easing = FastOutSlowInEasing))
                        launch { gazeOverride.animateTo(0f, tween(450)) }
                        launch { moveTilt.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 280f)) }
                        launch { normX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 240f)) }
                        normY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 240f))
                    }
                    RioMovement.OrbitalLoop -> {
                        val loop = Animatable(0f)
                        loop.animateTo(1f, tween(2400, easing = LinearEasing)) {
                            val theta = value * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                            val envelope = sin(value * PI.toFloat()).coerceIn(0f, 1f)
                            scope.launch {
                                normX.snapTo(cos(theta) * 0.72f * envelope)
                                normY.snapTo(sin(theta) * 0.42f * envelope)
                                moveTilt.snapTo(cos(theta) * 9f * envelope)
                                gazeOverride.snapTo(cos(theta) * 2.2f * envelope)
                            }
                        }
                        launch { normX.animateTo(0f, spring()) }
                        launch { normY.animateTo(0f, spring()) }
                        launch { moveTilt.animateTo(0f, spring()) }
                        gazeOverride.animateTo(0f, spring())
                    }
                    RioMovement.Peekaboo -> {
                        launch { moveTilt.animateTo(-10f, tween(350)) }
                        launch { gazeOverride.animateTo(-2.4f, tween(350)) }
                        normX.animateTo(-0.85f, tween(650, easing = FastOutSlowInEasing))
                        delay(420)
                        launch { moveTilt.animateTo(10f, tween(500)) }
                        launch { gazeOverride.animateTo(2.4f, tween(500)) }
                        normX.animateTo(0.85f, tween(920, easing = FastOutSlowInEasing))
                        delay(280)
                        launch { moveTilt.animateTo(0f, spring()) }
                        launch { gazeOverride.animateTo(0f, spring()) }
                        normX.animateTo(0f, spring(dampingRatio = 0.70f, stiffness = 260f))
                    }
                    RioMovement.HappyBounce -> {
                        val dirs = listOf(-0.32f, 0.32f, 0f)
                        dirs.forEach { targetX ->
                            launch { normX.animateTo(targetX, tween(280, easing = FastOutSlowInEasing)) }
                            launch { moveTilt.animateTo(targetX * 16f, tween(240)) }
                            normY.animateTo(-0.44f, tween(250, easing = FastOutSlowInEasing))
                            normY.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 420f))
                        }
                        launch { moveTilt.animateTo(0f, spring()) }
                        normX.animateTo(0f, spring())
                    }
                }
            } finally {
                normX.snapTo(0f)
                normY.snapTo(0f)
                moveTilt.snapTo(0f)
                gazeOverride.snapTo(0f)
                activeMovement = null
            }
        }
    }
}

@Composable
internal fun rememberRioMotionController(): RioMotionController {
    val scope = rememberCoroutineScope()
    return remember(scope) { RioMotionController(scope) }
}

/**
 * Rio — the official IRL retro-robot companion. Strictly preserves the original Canvas artwork
 * while supporting reactive look-at gaze and onboarding interactive choreography.
 */
@Composable
internal fun RetroRobot(
    pose: MascotPose,
    modifier: Modifier = Modifier,
    gestureForMs: Int = 0,
    request: Int = 0,
    lookOffset: Offset = Offset.Zero,
    extraTilt: Float = 0f,
    extraGazeX: Float = 0f,
    onTap: (() -> Unit)? = null,
) {
    val motion = LocalIrlMotion.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var blinking by remember { mutableStateOf(false) }
    val hover = remember { Animatable(0f) }
    val gaze = remember { Animatable(0f) }
    var cueGesture by remember { mutableStateOf("none") }
    LaunchedEffect(pose.gesture, gestureForMs, request, motion) {
        cueGesture = if (motion) pose.gesture else "none"
        if (gestureForMs > 0) {
            delay(gestureForMs.toLong())
            cueGesture = "none"
        }
    }
    LaunchedEffect(motion, lifecycle) {
        blinking = false
        hover.snapTo(0f)
        gaze.snapTo(0f)
        if (motion) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                while (true) {
                    delay(4200)
                    blinking = true
                    delay(115)
                    blinking = false
                    gaze.animateTo(1.8f, tween(180))
                    delay(520)
                    gaze.animateTo(0f, tween(260))
                    hover.animateTo(2.4f, tween(280))
                    hover.animateTo(0f, tween(450))
                }
            } finally {
                blinking = false
            }
        }
    }
    val lookX by animateFloatAsState(if (motion) lookOffset.x else 0f, spring(stiffness = 380f), label = "Rio gazeX")
    val lookY by animateFloatAsState(if (motion) lookOffset.y else 0f, spring(stiffness = 380f), label = "Rio gazeY")
    val tilt by animateFloatAsState(
        (if (motion) when (cueGesture) {
            "nod" -> 5f
            "tilt" -> -9f
            "shrug" -> -4f
            else -> -3f
        } else -3f) + extraTilt,
        if (motion) spring(dampingRatio = Spring.DampingRatioNoBouncy) else snap(),
        label = "Rio head tilt",
    )
    val touch = if (onTap == null) Modifier else Modifier
        .clip(CircleShape)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClickLabel = "Talk to Rio",
            role = Role.Button,
            onClick = onTap,
        )
        .semantics { contentDescription = "Rio mascot" }
    Canvas(modifier.then(touch).size(144.dp)) {
        val unit = minOf(size.width, size.height) / 144f
        scale(unit, unit, Offset.Zero) {
            drawOval(Color.Black.copy(alpha = .20f), Offset(37f, 133f), Size(74f, 6f))
            translate(top = -hover.value) {
                drawRobot(pose.copy(gesture = cueGesture), blinking, tilt, gaze.value + lookX + extraGazeX, lookY)
            }
        }
    }
}

private fun DrawScope.drawRobot(
    pose: MascotPose,
    blinking: Boolean,
    tilt: Float,
    gazeX: Float,
    gazeY: Float,
) {
    fun metal(x: Float, y: Float, w: Float, h: Float, radius: Float) {
        drawRoundRect(
            Brush.linearGradient(listOf(Pearl, Metal, DarkMetal), Offset(x, y), Offset(x + w, y + h)),
            Offset(x, y), Size(w, h), CornerRadius(radius),
        )
    }
    val point = pose.gesture == "point"
    val armY = if (pose.gesture == "shrug") 100f else 108f
    metal(45f, 91f, 58f, 38f, 18f)
    drawRoundRect(Visor, Offset(67f, 120f), Size(15f, 2f), CornerRadius(1f))
    metal(38f, armY, 16f, 18f, 8f)
    if (point) {
        drawLine(DarkMetal, Offset(100f, 114f), Offset(116f, 104f), 10f, StrokeCap.Round)
        metal(111f, 96f, 17f, 16f, 8f)
        drawLine(Pearl, Offset(121f, 101f), Offset(134f, 94f), 5f, StrokeCap.Round)
    } else metal(96f, armY, 16f, 18f, 8f)

    rotate(tilt, Offset(75f, 85f)) {
        drawLine(Metal, Offset(49f, 36f), Offset(37f, 16f), 4.5f, StrokeCap.Round)
        drawCircle(Brush.radialGradient(listOf(Pearl, DarkMetal), Offset(34f, 11f), 12f), 8f, Offset(36f, 13f))
        metal(23f, 29f, 108f, 74f, 27f)
        metal(13f, 48f, 24f, 48f, 12f)
        drawOval(Metal, Offset(17f, 54f), Size(14f, 36f))
        drawOval(Light.copy(alpha = .72f), Offset(17f, 55f), Size(14f, 34f), style = Stroke(1.5f))
        drawRoundRect(Pearl.copy(alpha = .75f), Offset(38f, 36f), Size(87f, 60f), CornerRadius(22f))
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF243239), Visor, Color(0xFF060B0E)), 38f, 94f),
            Offset(40f, 38f), Size(83f, 56f), CornerRadius(20f),
        )
        drawArc(Color.White.copy(alpha = .20f), 208f, 102f, false, Offset(44f, 40f),
            Size(75f, 35f), style = Stroke(1.2f, cap = StrokeCap.Round))
        val eyeHeight = when {
            blinking || pose.eyes == "blink" -> 1.8f
            pose.eyes == "squint" -> 4f
            pose.eyes == "wide" -> 11f
            else -> 8f
        }
        val clampedX = gazeX.coerceIn(-4f, 4f)
        val clampedY = gazeY.coerceIn(-3f, 4f)
        for (x in listOf(64f, 101f)) {
            drawCircle(
                Brush.radialGradient(listOf(Light.copy(alpha = .25f), Color.Transparent), Offset(x + clampedX, 64f + clampedY), 14f),
                14f,
                Offset(x + clampedX, 64f + clampedY),
            )
            if (pose.eyes == "smile" && !blinking) {
                drawArc(
                    Light, 194f, 152f, false, Offset(x - 6f + clampedX, 61f + clampedY), Size(12f, 8f),
                    style = Stroke(2.4f, cap = StrokeCap.Round),
                )
            } else {
                drawOval(Light, Offset(x - 5f + clampedX, 64f + clampedY - eyeHeight / 2f), Size(10f, eyeHeight))
            }
        }
        val mouth = when (pose.mouth) {
            "wide" -> Size(14f, 8f)
            "open" -> Size(10f, 6f)
            "round" -> Size(6f, 7f)
            "teeth" -> Size(12f, 3.5f)
            else -> Size.Zero
        }
        if (mouth == Size.Zero) {
            drawArc(Light, 23f, 132f, false, Offset(77f, 75f + clampedY * 0.4f), Size(11f, 5f),
                style = Stroke(1.3f, cap = StrokeCap.Round))
        } else {
            drawOval(Light, Offset(82.5f - mouth.width / 2f, 78f + clampedY * 0.4f - mouth.height / 2f), mouth)
        }
    }
}
