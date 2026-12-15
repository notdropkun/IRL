package com.irl.app.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import android.view.HapticFeedbackConstants
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Gravity Forge: the approved rank-advancement reveal and inspection surface.
 *
 * This is a native approximation of the approved procedural preview, not verified fluid physics.
 * The timeline follows GRAVITY_FORGE.md: levitate, melt and fall, return as droplets, hold the new
 * geometry in the source metal for 1.50 s, coat it edge-first in the destination finish, then a
 * light sweep and a settled inspection pose.
 */

private const val ENTER_END = 1.10f
private const val MELT_END = 3.15f
private const val RETURN_END = 4.85f
private const val HOLD_END = 6.35f
private const val COAT_END = 7.75f
private const val FORGE_END = 8.60f

internal data class RankReveal(val from: String, val to: String)

/** Runtime preferences the forge needs: motion and haptics. */
internal data class ForgeSettings(val reducedMotion: Boolean, val hapticsEnabled: Boolean)

internal val LocalForgeSettings = compositionLocalOf { ForgeSettings(false, true) }

private fun smooth(from: Float, to: Float, value: Float): Float =
    ((value - from) / (to - from)).coerceIn(0f, 1f)

@Composable
internal fun RankForge(
    reveal: RankReveal,
    inspectionOnly: Boolean = false,
    onSeen: () -> Unit,
    onLater: () -> Unit,
) {
    val colors = irlColors
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val settings = LocalForgeSettings.current
    val static = settings.reducedMotion || inspectionOnly
    var clock by remember { mutableFloatStateOf(if (static) FORGE_END else 0f) }
    var inspecting by remember { mutableStateOf(static) }
    var leaving by remember { mutableStateOf(false) }
    val source = RankArt.shape(reveal.from)
    val destination = RankArt.shape(reveal.to)

    LaunchedEffect(reveal) {
        sounds?.play(IrlSoundCue.CONFIRM)
        if (static) {
            inspecting = true
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            clock = (now - start) / 1_000_000_000f
            if (clock >= FORGE_END) {
                inspecting = true
                break
            }
        }
    }
    LaunchedEffect(inspecting) {
        if (!inspecting) return@LaunchedEffect
        sounds?.play(IrlSoundCue.RANK_UP)
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            delay(140)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Box(Modifier.fillMaxSize().background(colors.background.copy(alpha = .97f))) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HeaderAction(if (leaving) IrlIcon.Check else IrlIcon.Expand, "Close reveal") {
                    if (inspecting) onSeen() else onLater()
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                ForgeStage(
                    source = source,
                    destination = destination,
                    clock = clock,
                    inspecting = inspecting,
                    reducedMotion = settings.reducedMotion,
                )
            }
            ForgeCaption(reveal, inspecting, clock)
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IrlButton(
                    if (inspecting) "Continue" else "Skip to the result",
                    {
                        if (inspecting) {
                            onSeen()
                        } else {
                            clock = FORGE_END
                            inspecting = true
                        }
                    },
                    filled = true,
                )
                if (!inspecting) {
                    IrlButton("Later", { onLater() })
                }
            }
        }
    }
}

@Composable
private fun ForgeCaption(reveal: RankReveal, inspecting: Boolean, clock: Float) {
    val colors = irlColors
    val title = when {
        inspecting -> reveal.to
        clock < ENTER_END -> reveal.from
        clock < MELT_END -> "The old one lets go"
        clock < RETURN_END -> reveal.to
        clock < HOLD_END -> reveal.to
        clock < COAT_END -> reveal.to
        else -> reveal.to
    }
    val sweep = smooth(COAT_END, FORGE_END, clock)
    val brush = if (inspecting || sweep >= 1f) null else Brush.linearGradient(
        listOf(colors.primaryText, Color.White, colors.primaryText),
        start = Offset(-600f + sweep * 1800f, 0f),
        end = Offset(sweep * 1800f, 260f),
    )
    Text(
        title,
        color = if (brush == null) colors.primaryText else Color.Unspecified,
        style = MaterialTheme.typography.headlineLarge.let { style ->
            if (brush == null) style else style.copy(brush = brush)
        },
        modifier = Modifier.padding(top = 6.dp),
    )
    Text(
        if (inspecting) "Drag to turn it. Pinch to look closer. Double tap to settle."
        else "Your rank moved. Nothing here changes your points.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.secondaryText,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Interactive stage: same model, material and pose before and after the reveal. */
@Composable
private fun ForgeStage(
    source: RankShape,
    destination: RankShape,
    clock: Float,
    inspecting: Boolean,
    reducedMotion: Boolean,
) {
    var yaw by remember { mutableFloatStateOf(if (inspecting) SETTLED_YAW else 0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var gyro by remember { mutableStateOf(Offset.Zero) }
    var idleAt by remember { mutableLongStateOf(0L) }
    var momentum by remember { mutableFloatStateOf(0f) }
    var lastDragTime by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var spinJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(inspecting) {
        if (inspecting) {
            yaw = SETTLED_YAW
            idleAt = System.currentTimeMillis() + 4_000
        }
    }

    // Optional gyroscope reflection, bound to this surface only.
    DisposableEffect(inspecting, reducedMotion) {
        if (!inspecting || reducedMotion) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (manager == null || sensor == null) return@DisposableEffect onDispose {}
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                gyro = Offset(
                    (gyro.x + event.values[0] * .02f).coerceIn(-.09f, .09f),
                    (gyro.y + event.values[1] * .02f).coerceIn(-.09f, .09f),
                )
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }

    // Magnetic resting position after a pause, and gentle decay of a thrown emblem.
    LaunchedEffect(inspecting) {
        if (!inspecting) return@LaunchedEffect
        while (isActive) {
            delay(280)
            val settled = abs(yaw - SETTLED_YAW) < .01f && abs(pitch) < .01f && abs(zoom - 1f) < .01f
            if (!settled && System.currentTimeMillis() >= idleAt && momentum == 0f) {
                animate(yaw, SETTLED_YAW, animationSpec = tween(900)) { value, _ -> yaw = value }
                animate(pitch, 0f, animationSpec = tween(900)) { value, _ -> pitch = value }
                animate(zoom, 1f, animationSpec = tween(700)) { value, _ -> zoom = value }
            }
        }
    }

    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f)
            .semantics { contentDescription = "Rank emblem, ${destination.parts.size} piece silhouette" }
            .pointerInput(inspecting, reducedMotion) {
                if (!inspecting) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        spinJob?.cancel()
                        momentum = 0f
                        lastDragTime = 0L
                        idleAt = System.currentTimeMillis() + 4_000
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val now = change.uptimeMillis
                        val turn = drag.x / size.width * 4.4f
                        if (lastDragTime != 0L && now > lastDragTime) {
                            momentum = (turn / ((now - lastDragTime) / 1_000f)).coerceIn(-11f, 11f)
                        }
                        lastDragTime = now
                        yaw += turn
                        pitch = (pitch + drag.y / size.width * 2.6f).coerceIn(-.62f, .62f)
                        idleAt = System.currentTimeMillis() + 4_000
                    },
                    onDragEnd = {
                        val start = momentum
                        spinJob = scope.launch {
                            var velocity = start
                            var last = withFrameNanos { it }
                            while (abs(velocity) > .04f) {
                                val now = withFrameNanos { it }
                                val seconds = (now - last) / 1_000_000_000f
                                last = now
                                yaw += velocity * seconds
                                velocity *= exp(-3.4f * seconds)
                            }
                            momentum = 0f
                        }
                    },
                )
            }
            .pointerInput(inspecting) {
                if (!inspecting) return@pointerInput
                detectTapGestures(
                    onDoubleTap = {
                        scope.launch {
                            animate(yaw, SETTLED_YAW, animationSpec = tween(520)) { v, _ -> yaw = v }
                            animate(pitch, 0f, animationSpec = tween(520)) { v, _ -> pitch = v }
                            animate(zoom, 1f, animationSpec = tween(520)) { v, _ -> zoom = v }
                        }
                    },
                )
            }
            .pointerInput(inspecting) {
                if (!inspecting) return@pointerInput
                detectPinch { factor ->
                    zoom = (zoom * factor).coerceIn(.72f, 2.1f)
                    idleAt = System.currentTimeMillis() + 4_000
                }
            },
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val box = min(size.width, size.height)
        val unit = box * .5f / extentOf(source, destination)
        val turn = if (inspecting) yaw + gyro.x else rotationAt(clock) + gyro.x
        val tilt = if (inspecting) pitch + gyro.y else gyro.y
        val scale = (if (inspecting) zoom else 1f) * box * .5f
        val rotation = Rotation(turn, tilt, scale, unit)

        when {
            inspecting || clock >= RETURN_END -> {
                val coat = if (inspecting) 1f else smooth(HOLD_END, COAT_END, clock)
                val sweep = if (inspecting) 1f else smooth(COAT_END, FORGE_END, clock)
                if (clock < RETURN_END) {
                    val rise = smooth(MELT_END, RETURN_END, clock)
                    drawAssembly(destination, source, center, rotation, coat = 0f, revealFromBottom = rise, droplets = true)
                } else {
                    drawAssembly(destination, source, center, rotation, coat = coat, revealFromBottom = 1f, droplets = false)
                }
                if (sweep > 0f && sweep < 1f) drawSweep(center, scale, sweep)
            }
            clock < MELT_END -> {
                val levitate = smooth(0f, ENTER_END, clock)
                val melt = smooth(ENTER_END, MELT_END, clock)
                drawMelting(source, center, rotation, levitate, melt)
            }
            else -> {
                val rise = smooth(MELT_END, RETURN_END, clock)
                drawAssembly(destination, source, center, rotation, coat = 0f, revealFromBottom = rise, droplets = true)
            }
        }
    }
}

private const val SETTLED_YAW = .38f

private data class Rotation(val yaw: Float, val pitch: Float, val radius: Float, val unit: Float)

private fun rotationAt(clock: Float): Float = when {
    clock < MELT_END -> .12f * smooth(0f, ENTER_END, clock)
    clock < RETURN_END -> .12f + .34f * smooth(MELT_END, RETURN_END, clock)
    else -> SETTLED_YAW + .5f * smooth(RETURN_END, FORGE_END, clock)
}

private fun extentOf(vararg shapes: RankShape): Float {
    var extent = 1f
    shapes.forEach { shape ->
        shape.parts.forEach { points -> points.forEach { extent = maxOf(extent, abs(it)) } }
        shape.hole?.forEach { extent = maxOf(extent, abs(it)) }
    }
    return extent
}

/** Orthographic-ish turn: horizontal squash plus a light horizontal shear from tilt. */
private fun project(points: FloatArray, center: Offset, rotation: Rotation, stretchY: Float): List<Offset> {
    val squash = maxOf(.26f, cos(rotation.yaw))
    val shear = sin(rotation.yaw) * .28f
    val cosTilt = maxOf(.55f, cos(rotation.pitch))
    val result = ArrayList<Offset>(points.size / 2)
    var index = 0
    while (index + 1 < points.size) {
        val x = points[index] * rotation.unit * squash
        val y = points[index + 1] * rotation.unit * stretchY * cosTilt
        result += Offset(
            center.x + x + y * shear,
            center.y - y,
        )
        index += 2
    }
    return result
}

private fun wobble(points: FloatArray, amount: Float, phase: Float): FloatArray {
    if (amount <= 0f) return points
    val out = points.copyOf()
    var index = 0
    var vertex = 0
    while (index + 1 < out.size) {
        val ripple = sin(vertex * 1.9f + phase) * amount
        val rippleY = cos(vertex * 1.3f + phase * 1.4f) * amount
        out[index] += ripple
        out[index + 1] += rippleY
        index += 2
        vertex++
    }
    return out
}

private fun pathOf(points: List<Offset>): Path {
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}

private fun silhouette(shape: RankShape, center: Offset, rotation: Rotation, stretchY: Float = 1f, melt: Float = 0f, phase: Float = 0f): List<Path> {
    val wobbly = melt * 7.5f
    val polygons = shape.parts.map { part -> pathOf(project(wobble(part, wobbly, phase), center, rotation, stretchY)) }
    val hole = shape.hole?.let { pathOf(project(wobble(it, wobbly, phase), center, rotation, stretchY)) }
    if (hole == null) return polygons
    return polygons.mapIndexed { index, polygon ->
        if (index != 0) polygon else Path().apply { op(polygon, hole, PathOperation.Difference) }
    }
}

private fun metalBrush(color: Color, rotation: Rotation, size: Size): Brush {
    val lift = .5f + .5f * sin(rotation.yaw * 1.7f)
    return Brush.linearGradient(
        listOf(lerp(color, Color.White, .62f), color, lerp(color, Color.Black, .42f)),
        start = Offset(size.width * (.1f + .3f * lift), 0f),
        end = Offset(size.width * (.9f + .05f * lift), size.height),
    )
}

private fun DrawScope.extrude(paths: List<Path>, depth: Float, side: Color) {
    val steps = 8
    for (step in steps downTo 1) {
        translate(0f, step * depth / steps) { paths.forEach { drawPath(it, side) } }
    }
}

private fun DrawScope.drawAssembly(
    destination: RankShape,
    source: RankShape,
    center: Offset,
    rotation: Rotation,
    coat: Float,
    revealFromBottom: Float,
    droplets: Boolean,
) {
    val depth = rotation.unit * .30f
    val destinationColor = Color(destination.color)
    val sourceColor = Color(source.color)
    val side = lerp(sourceColor, Color.Black, .55f)
    val edge = lerp(sourceColor, Color.White, .30f)
    val front = metalBrush(lerp(sourceColor, destinationColor, coat), rotation, size)
    val shapes = silhouette(destination, center, rotation)
    clipRect(top = size.height * (1f - revealFromBottom)) {
        extrude(shapes, depth, side)
        shapes.forEach { drawPath(it, front) }
        val outline = Stroke(width = 1.2.dp.toPx() * rotation.unit / 62f + .6f, join = StrokeJoin.Round)
        shapes.forEach { drawPath(it, edge, style = outline) }
        if (coat in 0.001f..0.999f) {
            val ring = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    (1f - coat) * .82f to Color.Transparent,
                    (1f - coat) * .82f + .001f to destinationColor.copy(alpha = .95f),
                    1f to lerp(destinationColor, Color.White, .35f),
                ),
                center = Offset(center.x, center.y),
                radius = rotation.radius * 1.05f,
            )
            shapes.forEach { drawPath(it, ring) }
        }
    }
    if (droplets && revealFromBottom < 1f) {
        // Droplets and streams that carry the metal back up into the geometry.
        val tint = lerp(sourceColor, Color.White, .25f)
        val line = size.height * (1f - revealFromBottom)
        for (index in 0..6) {
            val fraction = index / 6f
            val radius = rotation.unit * (.055f + .035f * ((index % 3) / 3f))
            val x = center.x + (fraction - .5f) * rotation.radius * 1.5f + sin(revealFromBottom * 6f + index) * 6f
            val y = line + size.height * .06f * (1f - revealFromBottom) * (1f + fraction)
            drawCircle(tint, radius, Offset(x, y))
        }
    }
}

private fun DrawScope.drawSweep(center: Offset, scale: Float, sweep: Float) {
    val band = scale * 1.5f
    val x = center.x - scale + sweep * scale * 2f
    clipRect(left = x, top = center.y - scale, right = x + band, bottom = center.y + scale) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = .38f), Color.Transparent),
                startX = x,
                endX = x + band,
            ),
            topLeft = Offset(x, center.y - scale),
            size = Size(band, scale * 2f),
        )
    }
}

private fun DrawScope.drawMelting(source: RankShape, center: Offset, rotation: Rotation, levitate: Float, melt: Float) {
    val color = Color(source.color)
    val molten = lerp(color, Color(0xFFFFE6BE), .55f + .35f * melt)
    val lift = -rotation.unit * .18f * levitate
    val drop = rotation.radius * .7f * melt * melt
    val stretch = 1f + melt * .55f
    val squash = 1f - melt * .12f
    val moved = rotation.copy(yaw = rotation.yaw, pitch = rotation.pitch, radius = rotation.radius * squash, unit = rotation.unit)
    val shapes = silhouette(source, Offset(center.x, center.y + lift + drop), moved, stretchY = stretch, melt = melt, phase = melt * 6f)
    extrude(shapes, rotation.unit * .26f, lerp(molten, Color.Black, .5f))
    shapes.forEach { drawPath(it, metalBrush(molten, rotation, size)) }
    shapes.forEach { drawPath(it, lerp(molten, Color.White, .4f), style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)) }
    if (melt > .35f) {
        val strands = ((melt - .35f) / .65f)
        for (index in 0..4) {
            val offset = (index - 2) * rotation.unit * .42f
            val length = rotation.radius * .5f * strands
            translate(0f, drop * .55f) {
                drawLine(
                    molten,
                    Offset(center.x + offset, center.y + lift + rotation.unit * .3f),
                    Offset(center.x + offset * 1.2f, center.y + lift + rotation.unit * .3f + length),
                    strokeWidth = rotation.unit * (.07f - index * .006f),
                )
            }
        }
    }
}

/** Pinch handling independent from single-finger drag, so both can live on one surface. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectPinch(onZoom: (Float) -> Unit) {
    awaitPointerEventScope {
        var previousSpan = 0f
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size < 2) {
                previousSpan = 0f
                continue
            }
            val span = (pressed[0].position - pressed[1].position).getDistance()
            if (previousSpan > 0f && span > 0f) onZoom(span / previousSpan)
            previousSpan = span
            pressed.forEach { it.consume() }
        }
    }
}
