package com.irl.app.ui

import android.graphics.Paint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
 * - 0.00–1.10 s: darken, isolate, levitate source emblem with flowing metallic reflections.
 * - 1.10–3.15 s: soften into cohesive molten liquid metal (`smin` field) and flow completely offscreen,
 *                leaving brief empty dark suspense (~2.82–3.15 s).
 * - 3.15–4.85 s: cohesive liquid metal surges from below and reconstructs into destination geometry
 *                while retaining SOURCE metallic finish.
 * - 4.85–6.35 s: hold reconstructed destination geometry for 1.50 s in SOURCE finish while rotating in 3D.
 * - 6.35–7.75 s: edge-first permanent plating inward along exact emblem silhouette into destination finish.
 * - 7.75–8.60 s: geometry-confined final specular sweep, BlurText destination title reveal, Upgrade sound + haptics.
 * - After 8.60 s: seamless manual 360° 3D inspection (drag, pinch, twist, ripples, gyro, magnetic rest).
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
    var clock by remember(reveal, static) { mutableFloatStateOf(if (static) FORGE_END else 0f) }
    var inspecting by remember(reveal, static) { mutableStateOf(static) }
    var exiting by remember { mutableStateOf(false) }
    var upgradeCuePlayed by remember(reveal) { mutableStateOf(false) }
    val exitProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val source = RankArt.shape(reveal.from)
    val destination = RankArt.shape(reveal.to)

    fun playFinishCue() {
        if (upgradeCuePlayed) return
        upgradeCuePlayed = true
        sounds?.play(IrlSoundCue.RANK_UP)
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            scope.launch {
                delay(140L)
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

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

    LaunchedEffect(reveal, static) {
        if (static) {
            clock = FORGE_END
            inspecting = true
            playFinishCue()
            return@LaunchedEffect
        }
        sounds?.play(IrlSoundCue.CONFIRM)
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
            if (!upgradeCuePlayed && elapsed >= FORGE_COAT_END) {
                playFinishCue()
            }
            if (elapsed >= FORGE_END) {
                inspecting = true
                break
            }
        }
    }

    val exitT = exitProgress.value
    val activeAccent = when {
        inspecting || clock >= FORGE_COAT_END -> Color(destination.color)
        clock >= FORGE_HOLD_END -> lerp(Color(source.color), Color(destination.color), smooth(FORGE_HOLD_END, FORGE_COAT_END, clock))
        else -> Color(source.color)
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exitT
                val s = 1f - 0.18f * exitT
                scaleX = s
                scaleY = s
                translationY = -exitT * 48.dp.toPx()
            }
            .background(Color(0xFF090C11)),
    ) {
        // Restrained dynamic metallic ambient aura behind the emblem (no flashy overlays or particles).
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.085f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.maxDimension * 0.48f,
                ),
            )
        }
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
            ForgeFinalTitle(reveal.to, inspecting, clock)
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
                            playFinishCue()
                        }
                    },
                    filled = inspecting,
                )
                if (!inspecting) {
                    IrlButton("Later", { leaveWithSharedReturn(onLater) })
                }
            }
        }
    }
}

/** Reveals ONLY the destination rank name once plating finishes (7.75–8.60 s) with Blur Text entrance. */
@Composable
private fun ForgeFinalTitle(destinationName: String, inspecting: Boolean, clock: Float) {
    val revealT = if (inspecting) 1f else easeInOut(smooth(FORGE_COAT_END, FORGE_END, clock))
    val visible = inspecting || clock >= FORGE_COAT_END
    val colors = irlColors
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (visible) {
            val sweep = smooth(FORGE_COAT_END, FORGE_END, clock)
            val brush = if (inspecting || sweep <= 0.02f || sweep >= 0.98f) null else Brush.linearGradient(
                listOf(colors.primaryText, Color.White, colors.primaryText),
                start = Offset(-600f + sweep * 1800f, 0f),
                end = Offset(sweep * 1800f, 260f),
            )
            Text(
                destinationName,
                color = if (brush == null) colors.primaryText else Color.Unspecified,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.1).sp,
                ).let { style -> if (brush == null) style else style.copy(brush = brush) },
                modifier = Modifier.graphicsLayer {
                    alpha = revealT
                    translationY = (1f - revealT) * 14.dp.toPx()
                    val s = 0.94f + 0.06f * revealT
                    scaleX = s
                    scaleY = s
                    if (Build.VERSION.SDK_INT >= 31) {
                        val blurPx = ((1f - revealT) * 12.dp.toPx())
                        renderEffect = if (blurPx > 0.5f) {
                            AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.DECAL).asComposeRenderEffect()
                        } else null
                    }
                },
            )
        }
    }
}

/** Interactive 3D & cohesive liquid-metal stage. */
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

    val faceShader = remember {
        if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(METALLIC_PAINT_FACE_SHADER) }.getOrNull() else null
    }
    val liquidShader = remember {
        if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(METALLIC_LIQUID_FORGE_SHADER) }.getOrNull() else null
    }
    val blobBuffer = remember { FloatArray(LIQUID_BLOB_COUNT * 4) }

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
        Modifier.fillMaxSize().clipToBounds()
            .semantics {
                contentDescription = "Rank emblem, ${destination.parts.size} piece 3D silhouette"
                if (inspecting) {
                    stateDescription = "Drag to turn all around. Pinch or twist to inspect. Double tap to settle."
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
        val animPhase = if (reducedMotion) 0.75f else clock * 1.25f
        val pose = Pose3D(turn, tilt, twist, scale, unit, extent, lightShift, ripple, animPhase)

        when {
            inspecting -> {
                drawForge3D(destination, source, center, pose, coat = 1f, sweep = 1f, faceShader = faceShader)
            }
            clock < FORGE_ENTER_END -> {
                val levitate = easeInOut(smooth(0f, FORGE_ENTER_END, clock))
                val levCenter = Offset(center.x, center.y - pose.radius * 0.08f * levitate)
                drawForge3D(source, source, levCenter, pose, coat = 1f, sweep = 0f, faceShader = faceShader)
            }
            clock < FORGE_MELT_END -> {
                val melt = smooth(FORGE_ENTER_END, FORGE_MELT_END, clock)
                val levCenter = Offset(center.x, center.y - pose.radius * 0.08f * (1f - smooth(0f, 0.25f, melt)))
                drawMoltenGravityField(
                    source = source,
                    center = levCenter,
                    pose = pose,
                    melt = melt,
                    blobBuffer = blobBuffer,
                    liquidShader = liquidShader,
                    faceShader = faceShader,
                )
            }
            clock < FORGE_RETURN_END -> {
                val rise = smooth(FORGE_MELT_END, FORGE_RETURN_END, clock)
                drawLiquidReconstruction(
                    destination = destination,
                    source = source,
                    center = center,
                    pose = pose,
                    rise = rise,
                    blobBuffer = blobBuffer,
                    liquidShader = liquidShader,
                    faceShader = faceShader,
                )
            }
            else -> {
                val coat = smooth(FORGE_HOLD_END, FORGE_COAT_END, clock)
                val sweep = smooth(FORGE_COAT_END, FORGE_END, clock)
                drawForge3D(destination, source, center, pose, coat = coat, sweep = sweep, faceShader = faceShader)
            }
        }
    }
}

private const val SETTLED_YAW = .38f
private const val LIQUID_BLOB_COUNT = 18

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
    val animPhase: Float,
)

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun rotationAt(clock: Float): Float = when {
    clock < FORGE_ENTER_END -> .14f * easeInOut(smooth(0f, FORGE_ENTER_END, clock))
    clock < FORGE_MELT_END -> .14f
    clock < FORGE_RETURN_END -> .14f + .36f * easeInOut(smooth(FORGE_MELT_END, FORGE_RETURN_END, clock))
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
    val ndl: Float,
    val isMainCap: Boolean = false,
)

private fun buildExtrudedFaces(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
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

    val faces = ArrayList<DrawFace>(40)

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
            val path = pathOf(
                listOf(
                    project3D(f0, center, pose, zoomFactor),
                    project3D(f1, center, pose, zoomFactor),
                    project3D(b1, center, pose, zoomFactor),
                    project3D(b0, center, pose, zoomFactor),
                ),
            )
            val depth = (f0.z + f1.z + b1.z + b0.z) * 0.25f
            faces += DrawFace(depth = depth, path = path, ndl = ndl, isMainCap = false)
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
            faces += DrawFace(depth = avgZ, path = capPath, ndl = ndl, isMainCap = true)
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

private fun unionPaths(faces: List<DrawFace>): Path {
    val result = Path()
    faces.forEachIndexed { idx, face ->
        if (idx == 0) result.addPath(face.path)
        else result.op(result, face.path, PathOperation.Union)
    }
    return result
}

private fun DrawScope.metallicBrushForMetal(
    metal: RankShape,
    center: Offset,
    pose: Pose3D,
    ndl: Float,
    isMainCap: Boolean,
    faceShader: RuntimeShader?,
): Brush {
    val baseColor = Color(metal.color)
    if (Build.VERSION.SDK_INT >= 33 && faceShader != null && size.width > 1f && size.height > 1f) {
        faceShader.setFloatUniform("center", center.x, center.y)
        faceShader.setFloatUniform("radius", pose.radius.coerceAtLeast(16f))
        faceShader.setFloatUniform("phase", pose.animPhase + pose.yaw * 1.6f + pose.lightShift.x * 2.4f)
        faceShader.setFloatUniform("tilt", pose.pitch * 1.4f + pose.lightShift.y * 2.0f)
        faceShader.setFloatUniform("ndl", ndl)
        faceShader.setFloatUniform("isCap", if (isMainCap) 1f else 0f)
        faceShader.setFloatUniform("isPearl", if (metal.name == "IRL Legend") 1f else 0f)
        faceShader.setFloatUniform("baseColor", baseColor.red, baseColor.green, baseColor.blue)
        faceShader.setFloatUniform(
            "ripple",
            center.x + (pose.ripple?.origin?.x ?: 0f) * pose.radius * 0.65f,
            center.y + (pose.ripple?.origin?.y ?: 0f) * pose.radius * 0.65f,
            pose.ripple?.progress ?: 1f,
        )
        return ShaderBrush(faceShader)
    }
    val valley = lerp(baseColor, Color.Black, 0.74f)
    val midShadow = lerp(baseColor, Color.Black, 0.45f)
    val crest = lerp(baseColor, Color.White, 0.88f)
    val sweep = 0.5f + 0.36f * sin(pose.animPhase + pose.yaw * 1.5f)
    return if (!isMainCap) {
        val sideLit = lerp(valley, lerp(baseColor, Color.White, 0.32f), ((ndl + 1f) * 0.5f).coerceIn(0.15f, 0.92f))
        Brush.linearGradient(
            listOf(valley, sideLit, lerp(sideLit, crest, 0.3f)),
            start = Offset(center.x - pose.radius, center.y - pose.radius),
            end = Offset(center.x + pose.radius, center.y + pose.radius),
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to valley,
                (0.20f * sweep + 0.08f).coerceIn(0.05f, 0.34f) to baseColor,
                (0.45f * sweep + 0.16f).coerceIn(0.28f, 0.60f) to crest,
                (0.62f * sweep + 0.20f).coerceIn(0.46f, 0.76f) to midShadow,
                0.84f to lerp(baseColor, Color.White, 0.52f),
                1.00f to valley,
            ),
            start = Offset(center.x - pose.radius, center.y - pose.radius * 0.9f),
            end = Offset(center.x + pose.radius, center.y + pose.radius),
        )
    }
}

private fun DrawScope.drawMetalFaces(
    faces: List<DrawFace>,
    metal: RankShape,
    center: Offset,
    pose: Pose3D,
    outlineAlpha: Float,
    alphaMul: Float = 1f,
    faceShader: RuntimeShader?,
) {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val outline = Stroke(width = (1.35.dp.toPx() * zoomFactor).coerceIn(0.8f, 3.2f), join = StrokeJoin.Round)
    val baseColor = Color(metal.color)
    val bevelBrush = Brush.linearGradient(
        listOf(
            lerp(baseColor, Color.White, 0.85f).copy(alpha = outlineAlpha * alphaMul),
            baseColor.copy(alpha = outlineAlpha * 0.65f * alphaMul),
            lerp(baseColor, Color.Black, 0.72f).copy(alpha = outlineAlpha * alphaMul),
        ),
        start = Offset(center.x - pose.radius, center.y - pose.radius),
        end = Offset(center.x + pose.radius, center.y + pose.radius),
    )
    faces.forEach { face ->
        val fillBrush = metallicBrushForMetal(metal, center, pose, face.ndl, face.isMainCap, faceShader)
        drawPath(face.path, fillBrush, alpha = alphaMul)
        if (face.isMainCap) {
            drawPath(face.path, bevelBrush, style = outline)
        }
    }
}

private fun DrawScope.drawForge3D(
    destination: RankShape,
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    coat: Float,
    sweep: Float,
    faceShader: RuntimeShader?,
) {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val faces = buildExtrudedFaces(destination, center, pose, zoomFactor)

    if (coat in 0.001f..0.999f) {
        val silhouette = unionPaths(faces)
        // 6.35–7.75 s: Edge-first plating strictly confined inside the destination emblem silhouette.
        drawMetalFaces(faces, source, center, pose, outlineAlpha = 0.55f, faceShader = faceShader)
        val capPerimeter = unionPaths(faces.filter { it.isMainCap })
        val progress = easeInOut(coat)
        val coatStrokeWidth = (pose.radius * 2.5f * progress).coerceAtLeast(1.5f)
        val sheenColor = lerp(Color(destination.color), Color.White, 0.72f).toArgb()

        clipPath(silhouette) {
            drawIntoCanvas { canvas ->
                val bounds = Rect(0f, 0f, size.width, size.height)
                val maskPaint = androidx.compose.ui.graphics.Paint()
                canvas.saveLayer(bounds, maskPaint)
                // Edge-inward mask formed by growing stroke along exact outer & core-hole perimeter.
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = coatStrokeWidth
                    color = android.graphics.Color.WHITE
                }
                canvas.nativeCanvas.drawPath(capPerimeter.asAndroidPath(), strokePaint)

                val srcInPaint = androidx.compose.ui.graphics.Paint().apply {
                    blendMode = BlendMode.SrcIn
                }
                canvas.saveLayer(bounds, srcInPaint)
                drawMetalFaces(faces, destination, center, pose, outlineAlpha = 0.85f, faceShader = faceShader)
                canvas.restore()
                canvas.restore()

                // Luminous edge-front confined inside emblem silhouette (no circle overlay!).
                if (progress < 0.94f) {
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeJoin = Paint.Join.ROUND
                        strokeWidth = coatStrokeWidth + 6.dp.toPx()
                        color = sheenColor
                        alpha = ((1f - progress) * 95f).toInt().coerceIn(0, 120)
                    }
                    canvas.nativeCanvas.drawPath(capPerimeter.asAndroidPath(), glowPaint)
                }
            }
        }
        if (sweep in 0.001f..0.999f) {
            drawSweepConfined(silhouette, center, pose.radius * 1.35f, sweep)
        }
    } else {
        val metal = if (coat >= 0.999f) destination else source
        drawMetalFaces(faces, metal, center, pose, outlineAlpha = 0.78f, faceShader = faceShader)
        if (sweep in 0.001f..0.999f) {
            drawSweepConfined(unionPaths(faces), center, pose.radius * 1.35f, sweep)
        }
    }
}

private fun DrawScope.drawSweepConfined(
    silhouette: Path,
    center: Offset,
    extent: Float,
    sweep: Float,
) {
    val width = extent * 0.72f
    val travel = (sweep * 2f - 1f) * extent * 1.45f
    val beamStart = Offset(center.x + travel - width, center.y - extent)
    val beamEnd = Offset(center.x + travel + width, center.y + extent)
    clipPath(silhouette) {
        drawPath(
            path = silhouette,
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.35f to Color.White.copy(alpha = 0.22f),
                    0.50f to Color.White.copy(alpha = 0.78f),
                    0.65f to Color.White.copy(alpha = 0.22f),
                    1.00f to Color.Transparent,
                ),
                start = beamStart,
                end = beamEnd,
            ),
            blendMode = BlendMode.Screen,
        )
    }
}

private data class LiquidAnchor(val x: Float, val y: Float, val r: Float, val yNorm: Float)

private fun sampleLiquidAnchors(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
): List<LiquidAnchor> {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val raw = ArrayList<LiquidAnchor>(LIQUID_BLOB_COUNT)
    val parts = shape.parts
    if (parts.isEmpty()) return raw

    val perPart = (LIQUID_BLOB_COUNT / parts.size).coerceAtLeast(2)
    for (pIdx in parts.indices) {
        val pts = parts[pIdx]
        val vCount = pts.size / 2
        if (vCount < 3) continue
        var cx = 0f; var cy = 0f
        for (i in 0 until vCount) {
            cx += pts[i * 2]; cy += pts[i * 2 + 1]
        }
        cx /= vCount; cy /= vCount
        val centerProj = project3D(rotate3D(cx, cy, 0f, pose), center, pose, zoomFactor)
        raw += LiquidAnchor(
            x = centerProj.x,
            y = centerProj.y,
            r = pose.radius * (if (pIdx == 0) 0.28f else 0.21f),
            yNorm = (centerProj.y - (center.y - pose.radius)) / (pose.radius * 2f).coerceAtLeast(1f),
        )
        for (k in 0 until (perPart - 1)) {
            if (raw.size >= LIQUID_BLOB_COUNT) break
            val vi = (k * vCount) / (perPart - 1).coerceAtLeast(1)
            val mx = cx * 0.35f + pts[vi * 2] * 0.65f
            val my = cy * 0.35f + pts[vi * 2 + 1] * 0.65f
            val proj = project3D(rotate3D(mx, my, 0f, pose), center, pose, zoomFactor)
            raw += LiquidAnchor(
                x = proj.x,
                y = proj.y,
                r = pose.radius * 0.17f,
                yNorm = (proj.y - (center.y - pose.radius)) / (pose.radius * 2f).coerceAtLeast(1f),
            )
        }
    }
    var fillIdx = 0
    while (raw.size < LIQUID_BLOB_COUNT && raw.isNotEmpty()) {
        val base = raw[fillIdx % raw.size]
        raw += LiquidAnchor(
            x = base.x + ((fillIdx % 3) - 1) * pose.radius * 0.07f,
            y = base.y + pose.radius * 0.06f,
            r = base.r * 0.85f,
            yNorm = base.yNorm,
        )
        fillIdx++
    }
    return raw.take(LIQUID_BLOB_COUNT)
}

private fun DrawScope.drawMoltenGravityField(
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    melt: Float,
    blobBuffer: FloatArray,
    liquidShader: RuntimeShader?,
    faceShader: RuntimeShader?,
) {
    val exitT = (melt / 0.85f).coerceIn(0f, 1f)
    if (melt >= 0.85f) return

    val solidFade = 1f - easeInOut(smooth(0f, 0.26f, melt))
    if (solidFade > 0.01f) {
        val zoomFactor = pose.radius / (pose.unit * pose.extent)
        val stretchPose = pose.copy(animPhase = pose.animPhase + melt * 2.2f)
        val faces = buildExtrudedFaces(source, center, stretchPose, zoomFactor)
        drawMetalFaces(faces, source, center, stretchPose, outlineAlpha = 0.65f, alphaMul = solidFade, faceShader = faceShader)
    }

    val liquidAlpha = easeInOut(smooth(0.04f, 0.24f, melt))
    if (liquidAlpha <= 0.01f) return

    val anchors = sampleLiquidAnchors(source, center, pose)
    val heat = easeInOut(smooth(0f, 0.34f, melt))
    val maxDrop = size.height * 0.56f + pose.radius * 1.55f

    for (i in 0 until LIQUID_BLOB_COUNT) {
        val a = anchors.getOrNull(i) ?: LiquidAnchor(center.x, center.y, pose.radius * 0.18f, 0.5f)
        val stagger = a.yNorm.coerceIn(0f, 1f) * 0.14f
        val localT = ((exitT - (0.14f - stagger)) / 0.86f).coerceIn(0f, 1f)
        val gravity = localT * localT
        val neckPull = (1f - 0.36f * localT)
        val bx = center.x + (a.x - center.x) * neckPull + sin(melt * 7f + i * 1.1f) * pose.radius * 0.03f * heat
        val by = a.y + maxDrop * gravity
        val br = a.r * (0.85f + 0.35f * heat) * (1f - 0.18f * localT)
        val bsy = 1f + 1.55f * gravity
        blobBuffer[i * 4] = bx
        blobBuffer[i * 4 + 1] = by
        blobBuffer[i * 4 + 2] = br.coerceAtLeast(2f)
        blobBuffer[i * 4 + 3] = bsy
    }

    val smoothK = pose.radius * (0.14f + 0.28f * heat)
    drawLiquidField(source, center, pose, blobBuffer, smoothK, liquidAlpha, liquidShader)
}

private fun DrawScope.drawLiquidReconstruction(
    destination: RankShape,
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    rise: Float,
    blobBuffer: FloatArray,
    liquidShader: RuntimeShader?,
    faceShader: RuntimeShader?,
) {
    val anchors = sampleLiquidAnchors(destination, center, pose)
    val entryY = size.height * 0.54f + pose.radius * 1.45f
    val riseEase = easeInOut(rise)

    for (i in 0 until LIQUID_BLOB_COUNT) {
        val a = anchors.getOrNull(i) ?: LiquidAnchor(center.x, center.y, pose.radius * 0.18f, 0.5f)
        // Bottom anchors arrive first; wing tips surge smoothly up afterward into a cohesive form.
        val heightOrder = (1f - a.yNorm.coerceIn(0f, 1f))
        val delayStart = heightOrder * 0.26f
        val localRise = easeInOut(((rise - delayStart) / (0.84f - delayStart)).coerceIn(0f, 1f))
        val streamSway = (1f - localRise) * sin(rise * 9f + i * 1.4f) * pose.radius * 0.08f
        val bx = center.x + (a.x - center.x) * (0.45f + 0.55f * localRise) + streamSway
        val by = a.y + entryY * (1f - localRise)
        val br = a.r * (0.72f + 0.28f * localRise)
        val bsy = 1f + 1.65f * (1f - localRise)
        blobBuffer[i * 4] = bx
        blobBuffer[i * 4 + 1] = by
        blobBuffer[i * 4 + 2] = br.coerceAtLeast(2f)
        blobBuffer[i * 4 + 3] = bsy
    }

    val solidify = easeInOut(smooth(0.74f, 0.96f, rise))
    val smoothK = pose.radius * (0.34f * (1f - riseEase) + 0.08f)
    val liquidAlpha = 1f - easeInOut(smooth(0.84f, 1.00f, rise))

    if (liquidAlpha > 0.01f) {
        // Reconstruct in SOURCE metallic finish cleanly using the smooth-min liquid field.
        drawLiquidField(source, center, pose, blobBuffer, smoothK, liquidAlpha, liquidShader)
    }
    if (solidify > 0.01f) {
        val zoomFactor = pose.radius / (pose.unit * pose.extent)
        val faces = buildExtrudedFaces(destination, center, pose, zoomFactor)
        drawMetalFaces(faces, source, center, pose, outlineAlpha = 0.72f, alphaMul = solidify, faceShader = faceShader)
    }
}

private fun DrawScope.drawLiquidField(
    metal: RankShape,
    center: Offset,
    pose: Pose3D,
    blobs: FloatArray,
    smoothK: Float,
    alpha: Float,
    liquidShader: RuntimeShader?,
) {
    val baseColor = Color(metal.color)
    if (Build.VERSION.SDK_INT >= 33 && liquidShader != null && size.width > 1f && size.height > 1f) {
        liquidShader.setFloatUniform("blobs", blobs)
        liquidShader.setFloatUniform("smoothK", smoothK.coerceAtLeast(4f))
        liquidShader.setFloatUniform("center", center.x, center.y)
        liquidShader.setFloatUniform("radius", pose.radius.coerceAtLeast(16f))
        liquidShader.setFloatUniform("phase", pose.animPhase + pose.yaw * 1.4f)
        liquidShader.setFloatUniform("baseColor", baseColor.red, baseColor.green, baseColor.blue)
        liquidShader.setFloatUniform("isPearl", if (metal.name == "IRL Legend") 1f else 0f)
        liquidShader.setFloatUniform("fieldAlpha", alpha.coerceIn(0f, 1f))
        drawRect(ShaderBrush(liquidShader))
        return
    }
    // Smooth metaball teardrop fallback (< API 33): overlapping gradients without sharp cut lines.
    val highlight = lerp(baseColor, Color.White, 0.82f).copy(alpha = alpha)
    val shadow = lerp(baseColor, Color.Black, 0.65f).copy(alpha = alpha)
    for (i in 0 until LIQUID_BLOB_COUNT) {
        val bx = blobs[i * 4]
        val by = blobs[i * 4 + 1]
        val br = blobs[i * 4 + 2]
        val sy = blobs[i * 4 + 3]
        drawOval(
            brush = Brush.radialGradient(
                listOf(highlight, baseColor.copy(alpha = alpha), shadow, Color.Transparent),
                center = Offset(bx - br * 0.25f, by - br * sy * 0.25f),
                radius = (br * sy * 1.15f).coerceAtLeast(4f),
            ),
            topLeft = Offset(bx - br, by - br * sy),
            size = Size(br * 2f, br * sy * 2f),
        )
    }
}

/** High-contrast flowing metallic-paint polygon shader (React Bits Metallic Paint reference). */
private const val METALLIC_PAINT_FACE_SHADER = """
    uniform float2 center;
    uniform float radius;
    uniform float phase;
    uniform float tilt;
    uniform float ndl;
    uniform float isCap;
    uniform float isPearl;
    uniform float3 baseColor;
    uniform float3 ripple;

    half3 metalRamp(float x, half3 base, float pearl) {
        float t = fract(x);
        half3 obsidian = base * half(0.18);
        half3 valley = base * half(0.46);
        half3 rich = clamp(base * half(1.06), half3(0.0), half3(1.0));
        half3 crest = mix(rich, half3(1.0), half(0.90));
        half3 sec = mix(rich, half3(0.92, 0.96, 1.0), half(0.55));

        half3 c = obsidian;
        c = mix(c, rich, half(smoothstep(0.05, 0.28, t)));
        c = mix(c, crest, half(smoothstep(0.28, 0.44, t)));
        c = mix(c, valley, half(smoothstep(0.45, 0.62, t)));
        c = mix(c, sec, half(smoothstep(0.65, 0.80, t)));
        c = mix(c, obsidian, half(smoothstep(0.82, 0.98, t)));

        if (pearl > 0.5) {
            half3 irid = half3(
                0.5 + 0.5 * sin(t * 6.283 + 0.0),
                0.5 + 0.5 * sin(t * 6.283 + 2.1),
                0.5 + 0.5 * sin(t * 6.283 + 4.2)
            );
            c = mix(c, clamp(c + irid * half(0.16), half3(0.0), half3(1.0)), half(0.42));
        }
        return c;
    }

    half4 main(float2 pixel) {
        float2 u = (pixel - center) / max(radius, 1.0);
        float rippleMod = 0.0;
        if (ripple.z < 0.995) {
            float dRip = length(pixel - ripple.xy) / max(radius, 1.0);
            float waveR = dRip - ripple.z * 1.15;
            rippleMod = sin(waveR * 22.0) * exp(-abs(waveR) * 7.0) * (1.0 - ripple.z) * 0.24;
        }
        float w1 = sin(u.x * 3.4 + u.y * 2.5 + phase * 0.72 + 0.55 * sin(u.y * 2.6 - phase * 0.5));
        float w2 = cos(u.x * 2.0 - u.y * 3.8 - phase * 0.55 + tilt * 1.2);
        float coord = (u.x * 0.52 - u.y * 0.44) + 0.22 * w1 + 0.14 * w2 + 0.18 * ndl + rippleMod;
        if (isCap < 0.5) {
            coord = coord * 0.75 + 0.30 * ndl;
        }
        half3 rgb = metalRamp(coord + 0.35, half3(baseColor), isPearl);
        float lightMul = isCap > 0.5 ? (0.72 + 0.36 * clamp(ndl * 0.5 + 0.5, 0.0, 1.0)) : (0.50 + 0.55 * clamp(ndl * 0.5 + 0.5, 0.0, 1.0));
        rgb = clamp(rgb * half(lightMul), half3(0.0), half3(1.0));
        return half4(rgb, half(1.0));
    }
"""

/** Cohesive 18-blob smooth-minimum liquid-metal field shader with volumetric specular normals. */
private const val METALLIC_LIQUID_FORGE_SHADER = """
    uniform float blobs[72];
    uniform float smoothK;
    uniform float2 center;
    uniform float radius;
    uniform float phase;
    uniform float3 baseColor;
    uniform float isPearl;
    uniform float fieldAlpha;

    float smin(float a, float b, float k) {
        float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
        return mix(b, a, h) - k * h * (1.0 - h);
    }

    float liquidField(float2 p) {
        float d = 1e5;
        for (int i = 0; i < 18; i++) {
            float2 c = float2(blobs[i * 4], blobs[i * 4 + 1]);
            float r = blobs[i * 4 + 2];
            float sy = blobs[i * 4 + 3];
            float2 q = p - c;
            float yy = q.y / sy;
            float bd = sqrt(q.x * q.x + yy * yy + 36.0) - sqrt(r * r + 36.0);
            d = i == 0 ? bd : smin(d, bd, smoothK);
        }
        return d;
    }

    half4 main(float2 pixel) {
        float d = liquidField(pixel);
        float edgeMask = 1.0 - smoothstep(-1.5, 1.8, d);
        if (edgeMask <= 0.002) {
            return half4(0.0);
        }
        float eps = 5.5;
        float dx = liquidField(pixel + float2(eps, 0.0)) - liquidField(pixel - float2(eps, 0.0));
        float dy = liquidField(pixel + float2(0.0, eps)) - liquidField(pixel - float2(0.0, eps));
        float depth = clamp(-d / max(radius * 0.24, 6.0), 0.0, 1.0);
        float3 n = normalize(float3(-dx, -dy, max(eps * 2.2 * (0.45 + depth), 2.5)));
        float3 lightDir = normalize(float3(-0.45, -0.60, 0.72));
        float diff = clamp(dot(n, lightDir), 0.0, 1.0);
        float3 viewDir = float3(0.0, 0.0, 1.0);
        float3 halfVec = normalize(lightDir + viewDir);
        float spec = pow(clamp(dot(n, halfVec), 0.0, 1.0), 28.0);
        float rim = pow(clamp(1.0 - n.z, 0.0, 1.0), 2.2);

        float2 u = (pixel - center) / max(radius, 1.0);
        float flow = sin(u.x * 3.0 + u.y * 2.4 + n.x * 2.4 - phase * 1.4);
        float band = fract(0.55 * diff + 0.22 * flow + n.y * 0.25);

        half3 base = half3(baseColor);
        half3 valley = base * half(0.20);
        half3 crest = mix(base, half3(1.0), half(0.92));
        half3 metallic = mix(valley, base * half(1.08), half(smoothstep(0.10, 0.48, band)));
        metallic = mix(metallic, crest, half(smoothstep(0.52, 0.80, band)));
        metallic = mix(metallic, valley, half(smoothstep(0.84, 0.99, band)));

        if (isPearl > 0.5) {
            metallic = mix(metallic, crest, half(0.22 * rim));
        }
        half3 rgb = metallic * half(0.65 + 0.45 * diff) + crest * half(spec * 0.85 + rim * 0.30);
        rgb = clamp(rgb, half3(0.0), half3(1.0));
        half a = half(edgeMask * fieldAlpha);
        return half4(rgb * a, a);
    }
"""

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
