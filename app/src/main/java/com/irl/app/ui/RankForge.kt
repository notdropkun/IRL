package com.irl.app.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Gravity Forge: the approved V7 + V8 rank-advancement reveal and 3D inspection surface.
 *
 * Timeline (GRAVITY_FORGE.md):
 * - 0.00–1.10 s: darken, isolate, levitate source emblem.
 * - 1.10–3.15 s: soften into cohesive molten metal, stretch and fall completely below viewport,
 *                leaving brief empty suspense at the end (~2.82–3.15 s).
 * - 3.15–4.85 s: return upward as flowing droplets/streams with depth-of-field blur, merging into
 *                destination geometry in SOURCE material.
 * - 4.85–6.35 s: hold reconstructed destination geometry for 1.50 s in SOURCE finish while rotating.
 * - 6.35–7.75 s: edge-first permanent plating into destination finish + dynamic studio lighting.
 * - 7.75–8.60 s: final metallic light sweep, Space Grotesk rank title shine, settled pose & Upgrade cues.
 * - After 8.60 s: seamless manual 360° 3D inspection (drag, pinch, twist, ripples, gyro, magnetic rest)
 *                and shared-element-style return to Ranked.
 */

internal const val FORGE_ENTER_END = 1.10f
internal const val FORGE_MELT_END = 3.15f
internal const val FORGE_RETURN_END = 4.85f
internal const val FORGE_HOLD_END = 6.35f
internal const val FORGE_COAT_END = 7.75f
internal const val FORGE_END = 8.60f

internal data class RankReveal(val from: String, val to: String)

/** Runtime preferences the forge needs: motion and haptics. */
internal data class ForgeSettings(val reducedMotion: Boolean, val hapticsEnabled: Boolean)

internal val LocalForgeSettings = compositionLocalOf { ForgeSettings(false, true) }

private fun smooth(from: Float, to: Float, value: Float): Float =
    ((value - from) / (to - from)).coerceIn(0f, 1f)

private fun easeInOut(t: Float): Float = t * t * (3f - 2f * t)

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
    var exiting by remember { mutableStateOf(false) }
    val exitProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val source = RankArt.shape(reveal.from)
    val destination = RankArt.shape(reveal.to)

    fun leaveWithSharedReturn(after: () -> Unit) {
        if (exiting) return
        if (settings.reducedMotion) {
            after()
            return
        }
        exiting = true
        scope.launch {
            exitProgress.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            after()
        }
    }

    BackHandler {
        if (inspecting) leaveWithSharedReturn(onSeen) else leaveWithSharedReturn(onLater)
    }

    LaunchedEffect(reveal) {
        sounds?.play(IrlSoundCue.CONFIRM)
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        if (static) {
            inspecting = true
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        var meltCuePlayed = false
        var formCuePlayed = false
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = (now - start) / 1_000_000_000f
            clock = elapsed
            if (settings.hapticsEnabled) {
                if (!meltCuePlayed && elapsed >= FORGE_ENTER_END) {
                    meltCuePlayed = true
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                if (!formCuePlayed && elapsed >= FORGE_RETURN_END) {
                    formCuePlayed = true
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                }
            }
            if (elapsed >= FORGE_END) {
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

    val exitT = exitProgress.value
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exitT
                val s = 1f - 0.18f * exitT
                scaleX = s
                scaleY = s
                translationY = -exitT * 48.dp.toPx()
            }
            .background(colors.background.copy(alpha = .97f)),
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HeaderAction(if (exiting) IrlIcon.Check else IrlIcon.Close, "Close reveal") {
                    if (inspecting) leaveWithSharedReturn(onSeen) else leaveWithSharedReturn(onLater)
                }
            }
            Box(
                Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                ForgeStage(
                    source = source,
                    destination = destination,
                    clock = clock,
                    inspecting = inspecting,
                    reducedMotion = settings.reducedMotion,
                    hapticsEnabled = settings.hapticsEnabled,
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
                            leaveWithSharedReturn(onSeen)
                        } else {
                            clock = FORGE_END
                            inspecting = true
                        }
                    },
                    filled = true,
                )
                if (!inspecting) {
                    IrlButton("Later", { leaveWithSharedReturn(onLater) })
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
        clock < FORGE_ENTER_END -> reveal.from
        clock < FORGE_MELT_END -> "The old one lets go"
        else -> reveal.to
    }
    val sweep = smooth(FORGE_COAT_END, FORGE_END, clock)
    val brush = if (inspecting || sweep <= 0f || sweep >= 1f) null else Brush.linearGradient(
        listOf(colors.primaryText, Color.White, colors.primaryText),
        start = Offset(-600f + sweep * 1800f, 0f),
        end = Offset(sweep * 1800f, 260f),
    )
    Text(
        title,
        color = if (brush == null) colors.primaryText else Color.Unspecified,
        style = MaterialTheme.typography.headlineLarge.copy(
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.1).sp,
        ).let { style ->
            if (brush == null) style else style.copy(brush = brush)
        },
        modifier = Modifier.padding(top = 6.dp),
    )
    Text(
        if (inspecting) "Drag to turn all around. Pinch or twist to inspect. Double tap to settle."
        else "Your rank moved. Nothing here changes your points.",
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeFont),
        color = colors.secondaryText,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Interactive 3D stage: same model, material and pose before and after the reveal. */
@Composable
private fun ForgeStage(
    source: RankShape,
    destination: RankShape,
    clock: Float,
    inspecting: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
) {
    var yaw by remember { mutableFloatStateOf(if (inspecting) SETTLED_YAW else 0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var roll by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var gyro by remember { mutableStateOf(Offset.Zero) }
    var idleAt by remember { mutableLongStateOf(0L) }
    var momentum by remember { mutableFloatStateOf(0f) }
    var lastDragTime by remember { mutableLongStateOf(0L) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    var rippleProgress by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var spinJob by remember { mutableStateOf<Job?>(null) }
    var rippleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(inspecting) {
        if (inspecting) {
            yaw = SETTLED_YAW
            pitch = 0f
            roll = 0f
            idleAt = System.currentTimeMillis() + 4_000
        }
    }

    // V8 #3: Lifecycle-bound gyroscope reflection (stops immediately when paused/backgrounded).
    LaunchedEffect(inspecting, reducedMotion, lifecycle) {
        if (!inspecting || reducedMotion) {
            gyro = Offset.Zero
            return@LaunchedEffect
        }
        val manager = context.getSystemService(SensorManager::class.java) ?: return@LaunchedEffect
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    gyro = Offset(
                        (gyro.x * 0.92f + event.values[0] * 0.03f).coerceIn(-0.14f, 0.14f),
                        (gyro.y * 0.92f + event.values[1] * 0.03f).coerceIn(-0.14f, 0.14f),
                    )
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                manager.unregisterListener(listener)
                gyro = Offset.Zero
            }
        }
    }

    // V8 #4: Magnetic resting position after 4s idle; any manual touch interrupts immediately.
    LaunchedEffect(inspecting) {
        if (!inspecting) return@LaunchedEffect
        while (isActive) {
            delay(280)
            val settled = abs(yaw - SETTLED_YAW) < .01f && abs(pitch) < .01f && abs(roll) < .01f && abs(zoom - 1f) < .01f
            if (!settled && System.currentTimeMillis() >= idleAt && momentum == 0f) {
                animate(yaw, SETTLED_YAW, animationSpec = tween(900)) { value, _ -> yaw = value }
                animate(pitch, 0f, animationSpec = tween(900)) { value, _ -> pitch = value }
                animate(roll, 0f, animationSpec = tween(700)) { value, _ -> roll = value }
                animate(zoom, 1f, animationSpec = tween(700)) { value, _ -> zoom = value }
            }
        }
    }

    fun triggerRipple(at: Offset, canvasWidth: Float, canvasHeight: Float) {
        if (reducedMotion || canvasWidth <= 0f || canvasHeight <= 0f) return
        rippleOrigin = Offset((at.x / canvasWidth) * 2f - 1f, (at.y / canvasHeight) * 2f - 1f)
        rippleJob?.cancel()
        rippleJob = scope.launch {
            rippleProgress = 0f
            animate(0f, 1f, animationSpec = tween(680, easing = FastOutSlowInEasing)) { value, _ ->
                rippleProgress = value
            }
        }
    }

    fun resetPose() {
        spinJob?.cancel()
        momentum = 0f
        scope.launch {
            launch { animate(yaw, SETTLED_YAW, animationSpec = tween(520)) { v, _ -> yaw = v } }
            launch { animate(pitch, 0f, animationSpec = tween(520)) { v, _ -> pitch = v } }
            launch { animate(roll, 0f, animationSpec = tween(520)) { v, _ -> roll = v } }
            launch { animate(zoom, 1f, animationSpec = tween(520)) { v, _ -> zoom = v } }
        }
    }

    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds()
            .semantics {
                contentDescription = "Rank emblem, ${destination.parts.size} piece 3D silhouette"
                if (inspecting) {
                    customActions = listOf(
                        CustomAccessibilityAction("Turn left") { yaw -= 0.7f; idleAt = System.currentTimeMillis() + 4_000; true },
                        CustomAccessibilityAction("Turn right") { yaw += 0.7f; idleAt = System.currentTimeMillis() + 4_000; true },
                        CustomAccessibilityAction("Reset view") { resetPose(); true },
                    )
                }
            }
            .pointerInput(inspecting, reducedMotion, hapticsEnabled) {
                if (!inspecting) return@pointerInput
                detectTapGestures(
                    onTap = { pos ->
                        view.performLightClick(hapticsEnabled)
                        idleAt = System.currentTimeMillis() + 4_000
                        triggerRipple(pos, size.width.toFloat(), size.height.toFloat())
                    },
                    onDoubleTap = {
                        view.performLightClick(hapticsEnabled)
                        resetPose()
                    },
                )
            }
            .pointerInput(inspecting) {
                if (!inspecting) return@pointerInput
                detectPinchAndTwist { factor, deltaAngle ->
                    spinJob?.cancel()
                    momentum = 0f
                    zoom = (zoom * factor).coerceIn(.72f, 1.85f)
                    roll += deltaAngle
                    idleAt = System.currentTimeMillis() + 4_000
                }
            }
            .pointerInput(inspecting, reducedMotion) {
                if (!inspecting) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        spinJob?.cancel()
                        momentum = 0f
                        lastDragTime = 0L
                        idleAt = System.currentTimeMillis() + 4_000
                        triggerRipple(start, size.width.toFloat(), size.height.toFloat())
                    },
                    onDrag = { change, drag ->
                        if (change.isConsumed) return@detectDragGestures
                        change.consume()
                        val now = change.uptimeMillis
                        val turn = drag.x / size.width * 4.8f
                        if (lastDragTime != 0L && now > lastDragTime) {
                            momentum = (turn / ((now - lastDragTime) / 1_000f)).coerceIn(-12f, 12f)
                        }
                        lastDragTime = now
                        yaw += turn
                        pitch = (pitch + drag.y / size.width * 2.8f).coerceIn(-1.15f, 1.15f)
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
            },
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val box = min(size.width, size.height)
        val extent = extentOf(source, destination)
        val unit = box * .36f / extent
        val turn = if (inspecting) yaw else rotationAt(clock)
        val tilt = if (inspecting) pitch else 0.14f * sin(clock * 1.1f)
        val twist = if (inspecting) roll else 0f
        val scale = (if (inspecting) zoom else 1f) * box * .38f
        val lightShift = if (reducedMotion) Offset.Zero else gyro
        val ripple = if (rippleProgress < 1f) RippleState(rippleOrigin, rippleProgress) else null
        val pose = Pose3D(turn, tilt, twist, scale, unit, extent, lightShift, ripple)

        when {
            inspecting || clock >= FORGE_RETURN_END -> {
                val coat = if (inspecting) 1f else smooth(FORGE_HOLD_END, FORGE_COAT_END, clock)
                val sweep = if (inspecting) 1f else smooth(FORGE_COAT_END, FORGE_END, clock)
                drawForge3D(destination, source, center, pose, coat = coat, revealFromBottom = 1f, droplets = false)
                if (sweep > 0f && sweep < 1f) drawSweep(center, scale * 1.25f, sweep)
            }
            clock < FORGE_MELT_END -> {
                val levitate = smooth(0f, FORGE_ENTER_END, clock)
                val melt = smooth(FORGE_ENTER_END, FORGE_MELT_END, clock)
                drawMelting(source, center, pose, levitate, melt)
            }
            else -> {
                val rise = smooth(FORGE_MELT_END, FORGE_RETURN_END, clock)
                drawForge3D(destination, source, center, pose, coat = 0f, revealFromBottom = rise, droplets = true)
            }
        }
    }
}

private const val SETTLED_YAW = .38f

private data class RippleState(val origin: Offset, val progress: Float)

private data class Pose3D(
    val yaw: Float,
    val pitch: Float,
    val roll: Float,
    val radius: Float,
    val unit: Float,
    val extent: Float,
    val lightShift: Offset,
    val ripple: RippleState?,
)

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun rotationAt(clock: Float): Float = when {
    clock < FORGE_MELT_END -> .14f * smooth(0f, FORGE_ENTER_END, clock)
    clock < FORGE_RETURN_END -> .14f + .36f * smooth(FORGE_MELT_END, FORGE_RETURN_END, clock)
    clock < FORGE_HOLD_END -> .50f + 1.15f * smooth(FORGE_RETURN_END, FORGE_HOLD_END, clock)
    else -> {
        val t = easeInOut(smooth(FORGE_HOLD_END, FORGE_END, clock))
        1.65f + (SETTLED_YAW + (2f * PI).toFloat() - 1.65f) * t
    }
}

private fun extentOf(vararg shapes: RankShape): Float {
    var extent = 1f
    shapes.forEach { shape ->
        shape.parts.forEach { points -> points.forEach { extent = maxOf(extent, abs(it)) } }
        shape.hole?.forEach { extent = maxOf(extent, abs(it)) }
    }
    return extent
}

private fun rotate3D(x: Float, y: Float, z: Float, pose: Pose3D): Vec3 {
    val cy = cos(pose.yaw)
    val sy = sin(pose.yaw)
    val x1 = x * cy + z * sy
    val z1 = -x * sy + z * cy

    val cx = cos(pose.pitch)
    val sx = sin(pose.pitch)
    val y2 = y * cx - z1 * sx
    val z2 = y * sx + z1 * cx

    val cr = cos(pose.roll)
    val sr = sin(pose.roll)
    val x3 = x1 * cr - y2 * sr
    val y3 = x1 * sr + y2 * cr
    return Vec3(x3, y3, z2)
}

private fun project3D(v: Vec3, center: Offset, pose: Pose3D, zoomFactor: Float = pose.radius / (pose.unit * pose.extent)): Offset {
    val scale = pose.unit * zoomFactor
    val focal = pose.extent * 4.8f
    val persp = focal / (focal - v.z).coerceAtLeast(pose.extent * 1.2f)
    return Offset(
        center.x + v.x * scale * persp,
        center.y - v.y * scale * persp,
    )
}

private fun tintedColor(base: Color, tint: FloatArray): Color = Color(
    red = (base.red * tint[0]).coerceIn(0f, 1f),
    green = (base.green * tint[1]).coerceIn(0f, 1f),
    blue = (base.blue * tint[2]).coerceIn(0f, 1f),
    alpha = 1f,
)

private fun pathOf(points: List<Offset>): Path {
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}

private data class DrawFace(
    val depth: Float,
    val path: Path,
    val fill: Color,
    val stroke: Color? = null,
    val isMainCap: Boolean = false,
)

private fun buildExtrudedFaces(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
    baseColor: Color,
    tint: FloatArray,
    zoomFactor: Float,
): List<DrawFace> {
    val halfDepth = pose.extent * 0.14f
    val keyLight = Vec3(
        -0.42f + pose.lightShift.x * 1.4f,
        0.58f + pose.lightShift.y * 1.4f,
        0.70f,
    )
    val lightLen = sqrt(keyLight.x * keyLight.x + keyLight.y * keyLight.y + keyLight.z * keyLight.z)
    val lx = keyLight.x / lightLen
    val ly = keyLight.y / lightLen
    val lz = keyLight.z / lightLen

    val tinted = tintedColor(baseColor, tint)
    val faces = ArrayList<DrawFace>(32)

    fun addSideWalls(coords: FloatArray, invertNormal: Boolean) {
        val n = coords.size / 2
        for (i in 0 until n) {
            val j = (i + 1) % n
            val x0 = coords[i * 2]
            val y0 = coords[i * 2 + 1]
            val x1 = coords[j * 2]
            val y1 = coords[j * 2 + 1]
            val f0 = rotate3D(x0, y0, halfDepth, pose)
            val f1 = rotate3D(x1, y1, halfDepth, pose)
            val b1 = rotate3D(x1, y1, -halfDepth, pose)
            val b0 = rotate3D(x0, y0, -halfDepth, pose)
            val dx = f1.x - f0.x
            val dy = f1.y - f0.y
            val dz = f1.z - f0.z
            val ex = b0.x - f0.x
            val ey = b0.y - f0.y
            val ez = b0.z - f0.z
            var nx = dy * ez - dz * ey
            var ny = dz * ex - dx * ez
            var nz = dx * ey - dy * ex
            if (invertNormal) {
                nx = -nx; ny = -ny; nz = -nz
            }
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
            val ndl = ((nx * lx + ny * ly + nz * lz) / nLen).coerceIn(-1f, 1f)
            val shade = (0.38f + 0.48f * ((ndl + 1f) * 0.5f)).coerceIn(0.18f, 0.95f)
            val color = lerp(lerp(tinted, Color.Black, 0.62f), lerp(tinted, Color.White, 0.28f), shade)
            val path = pathOf(
                listOf(
                    project3D(f0, center, pose, zoomFactor),
                    project3D(f1, center, pose, zoomFactor),
                    project3D(b1, center, pose, zoomFactor),
                    project3D(b0, center, pose, zoomFactor),
                ),
            )
            val depth = (f0.z + f1.z + b1.z + b0.z) * 0.25f
            faces += DrawFace(depth = depth, path = path, fill = color)
        }
    }

    fun addCap(coords: FloatArray, z: Float, isFront: Boolean, holeCoords: FloatArray?) {
        val verts = ArrayList<Vec3>(coords.size / 2)
        for (i in coords.indices step 2) {
            verts += rotate3D(coords[i], coords[i + 1], z, pose)
        }
        val avgZ = verts.sumOf { it.z.toDouble() }.toFloat() / verts.size
        val normal = rotate3D(0f, 0f, if (isFront) 1f else -1f, pose)
        val facingCamera = normal.z >= -0.25f
        val ndl = (normal.x * lx + normal.y * ly + normal.z * lz).coerceIn(-1f, 1f)
        val specular = ((ndl + 0.15f).coerceIn(0f, 1f)).let { it * it }
        val baseCapColor = lerp(
            lerp(tinted, Color.Black, 0.35f),
            lerp(tinted, Color.White, 0.52f),
            (0.45f + 0.55f * ((ndl + 1f) * 0.5f)).coerceIn(0f, 1f),
        )
        val lit = lerp(baseCapColor, Color.White, specular * 0.25f)
        val outerPath = pathOf(verts.map { project3D(it, center, pose, zoomFactor) })
        val capPath = if (holeCoords == null) outerPath else {
            val holeVerts = ArrayList<Vec3>(holeCoords.size / 2)
            for (i in holeCoords.indices step 2) {
                holeVerts += rotate3D(holeCoords[i], holeCoords[i + 1], z, pose)
            }
            val holePath = pathOf(holeVerts.map { project3D(it, center, pose, zoomFactor) })
            Path().apply { op(outerPath, holePath, PathOperation.Difference) }
        }
        if (facingCamera || holeCoords != null) {
            faces += DrawFace(
                depth = avgZ,
                path = capPath,
                fill = lit,
                stroke = lerp(tinted, Color.White, 0.42f),
                isMainCap = true,
            )
        }
    }

    shape.parts.forEachIndexed { index, part ->
        val hole = if (index == 0) shape.hole else null
        addSideWalls(part, invertNormal = false)
        if (hole != null) addSideWalls(hole, invertNormal = true)
        addCap(part, halfDepth, isFront = true, holeCoords = hole)
        addCap(part, -halfDepth, isFront = false, holeCoords = hole)
    }
    return faces.sortedBy { it.depth }
}

private fun DrawScope.drawForge3D(
    destination: RankShape,
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    coat: Float,
    revealFromBottom: Float,
    droplets: Boolean,
) {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val sourceColor = Color(source.color)
    val destinationColor = Color(destination.color)
    val studioTint = FloatArray(3) { i -> source.tint[i] + (destination.tint[i] - source.tint[i]) * coat }
    val activeColor = lerp(sourceColor, destinationColor, coat)

    val faces = buildExtrudedFaces(destination, center, pose, activeColor, studioTint, zoomFactor)
    val outline = Stroke(width = (1.3.dp.toPx() * zoomFactor).coerceIn(0.8f, 3.2f), join = StrokeJoin.Round)

    fun drawMetallicFace(face: DrawFace, baseMetal: Color, outlineAlpha: Float) {
        if (!face.isMainCap) {
            drawPath(face.path, face.fill)
        } else {
            val valley = lerp(baseMetal, Color.Black, 0.66f)
            val crest = lerp(baseMetal, Color.White, 0.86f)
            val phase = pose.yaw * 1.4f + pose.lightShift.x * 2.2f
            val shift = (0.5f + 0.34f * sin(phase)).coerceIn(0.16f, 0.84f)
            val metallicBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to valley,
                    (shift - 0.18f).coerceIn(0.04f, 0.60f) to face.fill,
                    shift to crest,
                    (shift + 0.16f).coerceIn(0.30f, 0.92f) to lerp(face.fill, valley, 0.58f),
                    1.00f to lerp(baseMetal, Color.White, 0.44f),
                ),
                start = Offset(center.x - pose.radius, center.y - pose.radius * (0.85f - pose.pitch * 0.45f)),
                end = Offset(center.x + pose.radius, center.y + pose.radius),
            )
            drawPath(face.path, metallicBrush)
        }
        face.stroke?.let { drawPath(face.path, it.copy(alpha = outlineAlpha), style = outline) }
    }

    clipRect(top = size.height * (1f - revealFromBottom)) {
        if (coat in 0.001f..0.999f) {
            // Render SOURCE finish below and edge-first permanent DESTINATION coating moving inward.
            val sourceFaces = buildExtrudedFaces(destination, center, pose, sourceColor, source.tint, zoomFactor)
            sourceFaces.forEach { face -> drawMetallicFace(face, sourceColor, 0.45f) }
            val destFaces = buildExtrudedFaces(destination, center, pose, destinationColor, destination.tint, zoomFactor)
            val edgeRadius = pose.radius * 1.18f * (1f - easeInOut(coat))
            val outerRing = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                if (edgeRadius > 2f) {
                    val hole = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                center.x - edgeRadius,
                                center.y - edgeRadius,
                                center.x + edgeRadius,
                                center.y + edgeRadius,
                            ),
                        )
                    }
                    op(this, hole, PathOperation.Difference)
                }
            }
            clipPath(outerRing) {
                destFaces.forEach { face -> drawMetallicFace(face, destinationColor, 0.65f) }
            }
            if (edgeRadius > 2f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.Transparent, lerp(destinationColor, Color.White, 0.6f).copy(alpha = 0.85f), Color.Transparent),
                        center = center,
                        radius = edgeRadius + 24f,
                    ),
                    radius = edgeRadius + 16f,
                    center = center,
                    style = Stroke(width = 12f),
                )
            }
        } else {
            val metalColor = if (coat >= 0.999f) destinationColor else sourceColor
            faces.forEach { face -> drawMetallicFace(face, metalColor, 0.62f) }
        }

        // V8 #2: Localized touch ripple affecting reflective specular normals (no permanent deformation).
        val ripple = pose.ripple
        if (ripple != null) {
            val rx = center.x + ripple.origin.x * pose.radius * 0.65f
            val ry = center.y + ripple.origin.y * pose.radius * 0.65f
            val rRadius = pose.radius * (0.15f + 1.15f * ripple.progress)
            val rAlpha = (1f - ripple.progress) * 0.52f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = rAlpha), Color.Transparent),
                    center = Offset(rx, ry),
                    radius = (rRadius + 18f).coerceAtLeast(1f),
                ),
                radius = rRadius,
                center = Offset(rx, ry),
                style = Stroke(width = (10f * (1f - ripple.progress * 0.5f)).coerceAtLeast(1f)),
                blendMode = BlendMode.Screen,
            )
        }
    }

    if (droplets && revealFromBottom < 1f) {
        // V8 #5: Flowing cohesive droplets with cinematic depth of field (far/near soft, focal sharp).
        val dropletMetal = tintedColor(sourceColor, source.tint)
        val lineY = size.height * (1f - revealFromBottom)
        for (index in 0..17) {
            val depthLayer = index % 3 // 0 = far, 1 = focal, 2 = near
            val fraction = index / 17f
            val streamX = center.x + (fraction - 0.5f) * pose.radius * 1.75f + sin(revealFromBottom * 8f + index * 1.3f) * 10f
            val streamY = (lineY + size.height * 0.04f + (index % 5) * size.height * 0.045f * (1f - revealFromBottom))
                .coerceAtMost(size.height + 24f)
            val baseRadius = pose.radius * (0.032f + 0.025f * ((index % 4) / 4f))
            when (depthLayer) {
                1 -> {
                    // Sharp focal-plane droplet.
                    drawCircle(
                        Brush.radialGradient(
                            listOf(lerp(dropletMetal, Color.White, 0.65f), dropletMetal),
                            center = Offset(streamX - baseRadius * 0.25f, streamY - baseRadius * 0.25f),
                            radius = baseRadius * 1.3f,
                        ),
                        radius = baseRadius,
                        center = Offset(streamX, streamY),
                    )
                }
                else -> {
                    // Out-of-focus near/far droplet with soft radial blur halo.
                    val blurRadius = baseRadius * (if (depthLayer == 2) 2.1f else 1.65f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                lerp(dropletMetal, Color.White, 0.4f).copy(alpha = 0.52f),
                                dropletMetal.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset(streamX, streamY),
                            radius = blurRadius,
                        ),
                        radius = blurRadius,
                        center = Offset(streamX, streamY),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSweep(center: Offset, scale: Float, sweep: Float) {
    val band = scale * 1.5f
    val x = center.x - scale + sweep * scale * 2f
    clipRect(left = x, top = center.y - scale, right = x + band, bottom = center.y + scale) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = .42f), Color.Transparent),
                startX = x,
                endX = x + band,
            ),
            topLeft = Offset(x, center.y - scale),
            size = Size(band, scale * 2f),
        )
    }
}

private fun DrawScope.drawMelting(
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    levitate: Float,
    melt: Float,
) {
    // Drop completely below the viewport by melt = 0.84f, leaving 0.84..1.00 as brief empty suspense.
    val exitProgress = (melt / 0.84f).coerceIn(0f, 1f)
    if (melt >= 0.84f) return

    val sourceColor = tintedColor(Color(source.color), source.tint)
    val molten = lerp(sourceColor, Color(0xFFFFE6BE), 0.35f + 0.5f * exitProgress)
    val lift = -pose.radius * 0.14f * levitate
    val drop = (size.height * 0.5f + pose.radius * 1.45f) * exitProgress * exitProgress
    val stretchY = 1f + exitProgress * 0.72f
    val wobbleAmp = exitProgress * 9.5f

    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val wobbledShape = RankShape(
        name = source.name,
        color = source.color,
        tint = source.tint,
        parts = source.parts.map { part ->
            val out = part.copyOf()
            var i = 0
            var v = 0
            while (i + 1 < out.size) {
                out[i] += sin(v * 1.9f + melt * 7f) * wobbleAmp
                out[i + 1] = out[i + 1] * stretchY + cos(v * 1.3f + melt * 9f) * wobbleAmp
                i += 2
                v++
            }
            out
        },
        hole = source.hole,
    )
    val moltenCenter = Offset(center.x, center.y + lift + drop)
    val faces = buildExtrudedFaces(wobbledShape, moltenCenter, pose, molten, source.tint, zoomFactor)
    val outline = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
    faces.forEach { face ->
        drawPath(face.path, face.fill)
        face.stroke?.let { drawPath(face.path, lerp(it, Color.White, 0.35f), style = outline) }
    }

    if (exitProgress > 0.25f) {
        val tail = ((exitProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
        for (index in 0..4) {
            val offset = (index - 2) * pose.radius * 0.28f
            val length = pose.radius * 0.65f * tail
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, molten, lerp(molten, Color.White, 0.35f)),
                    startY = moltenCenter.y - length,
                    endY = moltenCenter.y,
                ),
                start = Offset(moltenCenter.x + offset * 0.7f, moltenCenter.y - length),
                end = Offset(moltenCenter.x + offset, moltenCenter.y - pose.radius * 0.15f),
                strokeWidth = pose.radius * (0.045f - index * 0.004f),
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Multi-touch pinch + twist angle handler independent from single-finger drag. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectPinchAndTwist(
    onTransform: (zoomFactor: Float, deltaAngleRad: Float) -> Unit,
) {
    awaitPointerEventScope {
        var previousSpan = 0f
        var previousAngle = 0f
        var hadTwoPointers = false
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size < 2) {
                previousSpan = 0f
                hadTwoPointers = false
                continue
            }
            val p0 = pressed[0].position
            val p1 = pressed[1].position
            val dx = p1.x - p0.x
            val dy = p1.y - p0.y
            val span = hypot(dx, dy)
            val angle = atan2(dy, dx)
            if (hadTwoPointers && previousSpan > 0f && span > 0f) {
                var deltaAngle = angle - previousAngle
                while (deltaAngle > PI) deltaAngle -= (2.0 * PI).toFloat()
                while (deltaAngle < -PI) deltaAngle += (2.0 * PI).toFloat()
                onTransform(span / previousSpan, deltaAngle)
            }
            previousSpan = span
            previousAngle = angle
            hadTwoPointers = true
            pressed.forEach { it.consume() }
        }
    }
}
