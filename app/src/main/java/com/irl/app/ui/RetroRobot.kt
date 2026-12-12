package com.irl.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.delay

private val Pearl = Color(0xFFF9EDED)
private val Metal = Color(0xFFB8ACAA)
private val DarkMetal = Color(0xFF625D60)
private val Visor = Color(0xFF10191D)
private val Light = Color(0xFFDBFFF8)

@Composable
internal fun RetroRobot(
    pose: MascotPose,
    modifier: Modifier = Modifier,
    gestureForMs: Int = 0,
    request: Int = 0,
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
    val tilt by animateFloatAsState(
        if (motion) when (cueGesture) {
            "nod" -> 5f
            "tilt" -> -9f
            "shrug" -> -4f
            else -> -3f
        } else -3f,
        if (motion) spring(dampingRatio = Spring.DampingRatioNoBouncy) else snap(),
        label = "Robot head tilt",
    )
    val touch = if (onTap == null) Modifier else Modifier
        .clickable(onClickLabel = "Talk to IRL", role = Role.Button, onClick = onTap)
        .semantics { contentDescription = "IRL mascot" }
    Canvas(modifier.then(touch).size(144.dp)) {
        val unit = minOf(size.width, size.height) / 144f
        scale(unit, unit, Offset.Zero) {
            drawOval(Color.Black.copy(alpha = .20f), Offset(37f, 133f), Size(74f, 6f))
            translate(top = -hover.value) {
                drawRobot(pose.copy(gesture = cueGesture), blinking, tilt, gaze.value)
            }
        }
    }
}

private fun DrawScope.drawRobot(pose: MascotPose, blinking: Boolean, tilt: Float, gaze: Float) {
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
        for (x in listOf(64f, 101f)) {
            drawCircle(Brush.radialGradient(listOf(Light.copy(alpha = .25f), Color.Transparent),
                Offset(x + gaze, 64f), 14f), 14f, Offset(x + gaze, 64f))
            if (pose.eyes == "smile" && !blinking) {
                drawArc(Light, 194f, 152f, false, Offset(x - 6f + gaze, 61f), Size(12f, 8f),
                    style = Stroke(2.4f, cap = StrokeCap.Round))
            } else {
                drawOval(Light, Offset(x - 5f + gaze, 64f - eyeHeight / 2f), Size(10f, eyeHeight))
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
            drawArc(Light, 23f, 132f, false, Offset(77f, 75f), Size(11f, 5f),
                style = Stroke(1.3f, cap = StrokeCap.Round))
        } else {
            drawOval(Light, Offset(82.5f - mouth.width / 2f, 78f - mouth.height / 2f), mouth)
        }
    }
}
