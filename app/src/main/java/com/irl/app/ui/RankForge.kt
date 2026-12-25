package com.irl.app.ui

import android.app.Activity
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
 * Gravity Forge V8: cohesive molten fluid transformation & 3D inspection.
 *
 * Timeline:
 * - 0.00–1.10 s: darken, isolate, levitate source emblem with flowing metallic reflections.
 * - 1.10–3.15 s: soften and liquefy source polygon geometry directly into heavy, stretching molten metal
 *                streams draining completely past the bottom edge of the full-screen viewport (~2.85–3.15 s empty).
 * - 3.15–4.85 s: heavy molten metal rises from the bottom edge of the screen and continuously reconstructs
 *                the destination polygon SDF (`smin` + undulating meniscus) in SOURCE metallic material.
 * - 4.85–6.35 s: hold fully reconstructed destination geometry rotating in 3D for 1.50 s in SOURCE metal.
 * - 6.35–7.75 s: progressive edge-first destination metallic plating moving organically inward from edges.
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

    DisposableEffect(view) {
        var ctx = view.context
        var window: android.view.Window? = null
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                window = ctx.window
                break
            }
            ctx = ctx.baseContext
        }
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (controller != null && prevLightStatus != null && prevLightNav != null) {
                controller.isAppearanceLightStatusBars = prevLightStatus
                controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    val exitT = exitProgress.value
    val activeAccent = when {
        inspecting || clock >= FORGE_COAT_END -> Color(destination.color)
        clock >= FORGE_HOLD_END -> lerp(Color(source.color), Color(destination.color), smooth(FORGE_HOLD_END, FORGE_COAT_END, clock))
        else -> Color(source.color)
    }

    // Full-screen viewport for liquid metal travel; controls remain cleanly layered on top.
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
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.085f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.43f),
                    radius = size.maxDimension * 0.46f,
                ),
            )
        }
        ForgeStage(
            source = source,
            destination = destination,
            clock = clock,
            inspecting = inspecting,
            reducedMotion = settings.reducedMotion,
            hapticsEnabled = settings.hapticsEnabled,
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HeaderAction(if (exiting) IrlIcon.Check else IrlIcon.Close, "Close reveal") {
                    if (inspecting) leaveWithSharedReturn(onSeen) else leaveWithSharedReturn(onLater)
                }
            }
            Spacer(Modifier.weight(1f))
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

/** Full-screen interactive 3D & continuous fluid-metal stage. */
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
    var restJob by remember { mutableStateOf<Job?>(null) }
    var rippleJob by remember { mutableStateOf<Job?>(null) }

    val faceShader = remember {
        if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(METALLIC_PAINT_FACE_SHADER) }.getOrNull() else null
    }
    val liquidShader = remember {
        if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(METALLIC_LIQUID_FORGE_SHADER) }.getOrNull() else null
    }
    val partsBuffer = remember { FloatArray(MAX_SHAPE_PARTS * 8) }
    val holeBuffer = remember { FloatArray(8) }
    val streamBuffer = remember { FloatArray(LIQUID_STREAM_COUNT * 4) }

    LaunchedEffect(inspecting) {
        if (inspecting) {
            yaw = SETTLED_YAW
            pitch = 0f
            roll = 0f
            idleAt = System.currentTimeMillis() + 4_000
        }
    }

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

    LaunchedEffect(inspecting) {
        if (!inspecting) {
            restJob?.cancel()
            return@LaunchedEffect
        }
        while (isActive) {
            delay(280)
            val targetYaw = nearestEquivalentYaw(yaw, SETTLED_YAW)
            val settled = abs(yaw - targetYaw) < .01f && abs(pitch) < .01f && abs(roll) < .01f && abs(zoom - 1f) < .01f
            if (!settled && System.currentTimeMillis() >= idleAt && momentum == 0f && restJob?.isActive != true) {
                restJob = scope.launch {
                    val startYaw = yaw
                    val startPitch = pitch
                    val startRoll = roll
                    val startZoom = zoom
                    animate(0f, 1f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { t, _ ->
                        yaw = startYaw + (targetYaw - startYaw) * t
                        pitch = startPitch * (1f - t)
                        roll = startRoll * (1f - t)
                        zoom = startZoom + (1f - startZoom) * t
                    }
                    yaw = SETTLED_YAW
                }
            }
        }
    }

    fun interruptRest() {
        restJob?.cancel()
        restJob = null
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
        interruptRest()
        spinJob?.cancel()
        momentum = 0f
        val targetYaw = nearestEquivalentYaw(yaw, SETTLED_YAW)
        restJob = scope.launch {
            val startYaw = yaw
            val startPitch = pitch
            val startRoll = roll
            val startZoom = zoom
            animate(0f, 1f, animationSpec = tween(520, easing = FastOutSlowInEasing)) { t, _ ->
                yaw = startYaw + (targetYaw - startYaw) * t
                pitch = startPitch * (1f - t)
                roll = startRoll * (1f - t)
                zoom = startZoom + (1f - startZoom) * t
            }
            yaw = SETTLED_YAW
        }
    }

    Canvas(
        Modifier.fillMaxSize()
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
                        interruptRest()
                        view.performLightClick(hapticsEnabled)
                        idleAt = System.currentTimeMillis() + 4_000
                        triggerRipple(pos, size.width.toFloat(), size.height.toFloat())
                    },
                    onDoubleTap = {
                        interruptRest()
                        view.performLightClick(hapticsEnabled)
                        resetPose()
                    },
                )
            }
            .pointerInput(inspecting) {
                if (!inspecting) return@pointerInput
                detectPinchAndTwist { factor, deltaAngle ->
                    interruptRest()
                    spinJob?.cancel()
                    momentum = 0f
                    zoom = (zoom * factor).coerceIn(.72f, 1.55f)
                    roll += deltaAngle
                    idleAt = System.currentTimeMillis() + 4_000
                }
            }
            .pointerInput(inspecting, reducedMotion) {
                if (!inspecting) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        interruptRest()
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
        val center = Offset(size.width * 0.5f, size.height * 0.43f)
        val box = min(size.width, size.height)
        val extent = extentOf(source, destination)
        val unit = box * .36f / extent
        val turn = if (inspecting) yaw else rotationAt(clock)
        val tilt = if (inspecting) pitch else 0.14f * sin(clock * 1.1f)
        val twist = if (inspecting) roll else 0f
        val scale = (if (inspecting) zoom else 1f) * box * .37f
        val lightShift = if (reducedMotion) Offset.Zero else gyro
        val ripple = if (rippleProgress < 1f) RippleState(rippleOrigin, rippleProgress) else null
        val animPhase = if (reducedMotion) 0.75f else clock * 1.25f
        val pose = Pose3D(turn, tilt, twist, scale, unit, extent, lightShift, ripple, animPhase)

        when {
            inspecting -> {
                drawForge3D(
                    destination, source, center, pose, coat = 1f, sweep = 1f, depthScale = 1f,
                    partsBuffer = partsBuffer, holeBuffer = holeBuffer, faceShader = faceShader,
                )
            }
            clock < FORGE_ENTER_END -> {
                val levitate = easeInOut(smooth(0f, FORGE_ENTER_END, clock))
                val levCenter = Offset(center.x, center.y - pose.radius * 0.08f * levitate)
                drawForge3D(
                    source, source, levCenter, pose, coat = 0f, sweep = 0f, depthScale = 1f,
                    partsBuffer = partsBuffer, holeBuffer = holeBuffer, faceShader = faceShader,
                )
            }
            clock < FORGE_MELT_END -> {
                val melt = smooth(FORGE_ENTER_END, FORGE_MELT_END, clock)
                val levCenter = Offset(center.x, center.y - pose.radius * 0.08f * (1f - smooth(0f, 0.20f, melt)))
                drawMoltenMeltShader(
                    source = source,
                    center = levCenter,
                    pose = pose,
                    melt = melt,
                    partsBuffer = partsBuffer,
                    holeBuffer = holeBuffer,
                    streamBuffer = streamBuffer,
                    liquidShader = liquidShader,
                    faceShader = faceShader,
                )
            }
            clock < FORGE_RETURN_END -> {
                val rise = smooth(FORGE_MELT_END, FORGE_RETURN_END, clock)
                drawLiquidReconstructionShader(
                    destination = destination,
                    source = source,
                    center = center,
                    pose = pose,
                    rise = rise,
                    partsBuffer = partsBuffer,
                    holeBuffer = holeBuffer,
                    streamBuffer = streamBuffer,
                    liquidShader = liquidShader,
                    faceShader = faceShader,
                )
            }
            else -> {
                val coat = smooth(FORGE_HOLD_END, FORGE_COAT_END, clock)
                val sweep = smooth(FORGE_COAT_END, FORGE_END, clock)
                drawForge3D(
                    destination, source, center, pose, coat = coat, sweep = sweep, depthScale = 1f,
                    partsBuffer = partsBuffer, holeBuffer = holeBuffer, faceShader = faceShader,
                )
            }
        }
    }
}

private const val SETTLED_YAW = .38f
private const val MAX_SHAPE_PARTS = 9
private const val LIQUID_STREAM_COUNT = 14

private fun nearestEquivalentYaw(current: Float, target: Float): Float {
    val twoPi = (2.0 * PI).toFloat()
    var delta = (target - current) % twoPi
    if (delta > PI) delta -= twoPi
    if (delta < -PI) delta += twoPi
    return current + delta
}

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

/** Encodes the projected front polygon caps of [shape] into shader uniform buffers. */
private fun packProjectedShape(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
    zPlane: Float,
    partsOut: FloatArray,
    holeOut: FloatArray,
): Pair<Int, Float> {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    partsOut.fill(0f)
    holeOut.fill(0f)
    val count = shape.parts.size.coerceAtMost(MAX_SHAPE_PARTS)
    for (p in 0 until count) {
        val pts = shape.parts[p]
        val base = p * 8
        for (v in 0 until 4) {
            val idx = v * 2
            val x = pts.getOrElse(idx) { 0f }
            val y = pts.getOrElse(idx + 1) { 0f }
            val proj = project3D(rotate3D(x, y, zPlane, pose), center, pose, zoomFactor)
            partsOut[base + idx] = proj.x
            partsOut[base + idx + 1] = proj.y
        }
    }
    val hole = shape.hole
    var hasHole = 0f
    if (hole != null && hole.size >= 8) {
        hasHole = 1f
        for (v in 0 until 4) {
            val idx = v * 2
            val proj = project3D(rotate3D(hole[idx], hole[idx + 1], zPlane, pose), center, pose, zoomFactor)
            holeOut[idx] = proj.x
            holeOut[idx + 1] = proj.y
        }
    }
    return count to hasHole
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
    depthScale: Float = 1f,
): List<DrawFace> {
    val halfDepth = pose.extent * 0.14f * depthScale.coerceIn(0.02f, 1f)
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
        if (depthScale > 0.03f) {
            addSideWalls(part, invertNormal = false)
            if (hole != null) addSideWalls(hole, invertNormal = true)
        }
        addCap(part, halfDepth, isFront = true, holeCoords = hole)
        if (depthScale > 0.03f) {
            addCap(part, -halfDepth, isFront = false, holeCoords = hole)
        }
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

private fun DrawScope.metallicCoatingBrush(
    source: RankShape,
    destination: RankShape,
    coat: Float,
    partCount: Int,
    hasHole: Float,
    partsBuffer: FloatArray,
    holeBuffer: FloatArray,
    center: Offset,
    pose: Pose3D,
    ndl: Float,
    isMainCap: Boolean,
    faceShader: RuntimeShader?,
): Brush {
    val srcColor = Color(source.color)
    val dstColor = Color(destination.color)
    if (Build.VERSION.SDK_INT >= 33 && faceShader != null && size.width > 1f && size.height > 1f) {
        faceShader.setFloatUniform("parts", partsBuffer)
        faceShader.setFloatUniform("hole", holeBuffer)
        faceShader.setFloatUniform("partCount", partCount.toFloat())
        faceShader.setFloatUniform("hasHole", hasHole)
        faceShader.setFloatUniform("coat", easeInOut(coat))
        faceShader.setFloatUniform("center", center.x, center.y)
        faceShader.setFloatUniform("radius", pose.radius.coerceAtLeast(16f))
        faceShader.setFloatUniform("phase", pose.animPhase + pose.yaw * 1.6f + pose.lightShift.x * 2.4f)
        faceShader.setFloatUniform("tilt", pose.pitch * 1.4f + pose.lightShift.y * 2.0f)
        faceShader.setFloatUniform("ndl", ndl)
        faceShader.setFloatUniform("isCap", if (isMainCap) 1f else 0f)
        faceShader.setFloatUniform("srcColor", srcColor.red, srcColor.green, srcColor.blue)
        faceShader.setFloatUniform("dstColor", dstColor.red, dstColor.green, dstColor.blue)
        faceShader.setFloatUniform("isPearlSrc", if (source.name == "IRL Legend") 1f else 0f)
        faceShader.setFloatUniform("isPearlDst", if (destination.name == "IRL Legend") 1f else 0f)
        faceShader.setFloatUniform(
            "ripple",
            center.x + (pose.ripple?.origin?.x ?: 0f) * pose.radius * 0.65f,
            center.y + (pose.ripple?.origin?.y ?: 0f) * pose.radius * 0.65f,
            pose.ripple?.progress ?: 1f,
        )
        return ShaderBrush(faceShader)
    }
    val activeColor = lerp(srcColor, dstColor, coat)
    val valley = lerp(activeColor, Color.Black, 0.74f)
    val midShadow = lerp(activeColor, Color.Black, 0.45f)
    val crest = lerp(activeColor, Color.White, 0.88f)
    val sweep = 0.5f + 0.36f * sin(pose.animPhase + pose.yaw * 1.5f)
    return if (!isMainCap) {
        val sideLit = lerp(valley, lerp(activeColor, Color.White, 0.32f), ((ndl + 1f) * 0.5f).coerceIn(0.15f, 0.92f))
        Brush.linearGradient(
            listOf(valley, sideLit, lerp(sideLit, crest, 0.3f)),
            start = Offset(center.x - pose.radius, center.y - pose.radius),
            end = Offset(center.x + pose.radius, center.y + pose.radius),
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to valley,
                (0.20f * sweep + 0.08f).coerceIn(0.05f, 0.34f) to activeColor,
                (0.45f * sweep + 0.16f).coerceIn(0.28f, 0.60f) to crest,
                (0.62f * sweep + 0.20f).coerceIn(0.46f, 0.76f) to midShadow,
                0.84f to lerp(activeColor, Color.White, 0.52f),
                1.00f to valley,
            ),
            start = Offset(center.x - pose.radius, center.y - pose.radius * 0.9f),
            end = Offset(center.x + pose.radius, center.y + pose.radius),
        )
    }
}

private fun DrawScope.drawForge3D(
    shape: RankShape,
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    coat: Float,
    sweep: Float,
    depthScale: Float,
    partsBuffer: FloatArray,
    holeBuffer: FloatArray,
    faceShader: RuntimeShader?,
) {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val halfDepth = pose.extent * 0.14f * depthScale.coerceIn(0.02f, 1f)
    val frontZ = rotate3D(0f, 0f, 1f, pose).z
    val capZ = if (frontZ >= 0f) halfDepth else -halfDepth
    val (partCount, hasHole) = packProjectedShape(shape, center, pose, capZ, partsBuffer, holeBuffer)
    val faces = buildExtrudedFaces(shape, center, pose, zoomFactor, depthScale)
    val outline = Stroke(width = (1.35.dp.toPx() * zoomFactor).coerceIn(0.8f, 3.2f), join = StrokeJoin.Round)
    val outlineColor = lerp(Color(source.color), Color(shape.color), coat)
    val bevelBrush = Brush.linearGradient(
        listOf(
            lerp(outlineColor, Color.White, 0.85f).copy(alpha = 0.75f),
            outlineColor.copy(alpha = 0.45f),
            lerp(outlineColor, Color.Black, 0.72f).copy(alpha = 0.75f),
        ),
        start = Offset(center.x - pose.radius, center.y - pose.radius),
        end = Offset(center.x + pose.radius, center.y + pose.radius),
    )

    faces.forEach { face ->
        val fillBrush = metallicCoatingBrush(
            source = source,
            destination = shape,
            coat = coat,
            partCount = partCount,
            hasHole = hasHole,
            partsBuffer = partsBuffer,
            holeBuffer = holeBuffer,
            center = center,
            pose = pose,
            ndl = face.ndl,
            isMainCap = face.isMainCap,
            faceShader = faceShader,
        )
        drawPath(face.path, fillBrush)
        if (face.isMainCap) {
            drawPath(face.path, bevelBrush, style = outline)
        }
    }

    if (sweep in 0.001f..0.999f) {
        drawSweepConfined(unionPaths(faces), center, pose.radius * 1.35f, sweep)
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

private data class StreamAnchor(val x: Float, val y: Float, val r: Float, val yNorm: Float)

private fun sampleLiquidStreamAnchors(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
    zPlane: Float,
): List<StreamAnchor> {
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val anchors = ArrayList<StreamAnchor>(LIQUID_STREAM_COUNT)
    val parts = shape.parts
    if (parts.isEmpty()) return anchors
    for (pIdx in parts.indices) {
        val pts = parts[pIdx]
        val vCount = pts.size / 2
        if (vCount < 3) continue
        var minY = Float.MAX_VALUE
        var minYIdx = 0
        var cx = 0f; var cy = 0f
        for (i in 0 until vCount) {
            val px = pts[i * 2]; val py = pts[i * 2 + 1]
            cx += px; cy += py
            if (py < minY) {
                minY = py; minYIdx = i
            }
        }
        cx /= vCount; cy /= vCount
        val midProj = project3D(rotate3D(cx, cy, zPlane, pose), center, pose, zoomFactor)
        anchors += StreamAnchor(
            x = midProj.x,
            y = midProj.y,
            r = pose.radius * (if (pIdx == 0) 0.13f else 0.105f),
            yNorm = ((midProj.y - (center.y - pose.radius)) / (pose.radius * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f),
        )
        val tipX = cx * 0.25f + pts[minYIdx * 2] * 0.75f
        val tipY = cy * 0.25f + pts[minYIdx * 2 + 1] * 0.75f
        val tipProj = project3D(rotate3D(tipX, tipY, zPlane, pose), center, pose, zoomFactor)
        anchors += StreamAnchor(
            x = tipProj.x,
            y = tipProj.y,
            r = pose.radius * 0.085f,
            yNorm = ((tipProj.y - (center.y - pose.radius)) / (pose.radius * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f),
        )
    }
    var idx = 0
    while (anchors.size < LIQUID_STREAM_COUNT && anchors.isNotEmpty()) {
        val pts = parts[idx % parts.size]
        val vCount = (pts.size / 2).coerceAtLeast(1)
        var cx = 0f; var cy = 0f
        for (i in 0 until vCount) {
            cx += pts[i * 2]; cy += pts[i * 2 + 1]
        }
        cx /= vCount; cy /= vCount
        val vIdx = (idx / parts.size) % vCount
        val px = cx * 0.48f + pts[vIdx * 2] * 0.52f
        val py = cy * 0.48f + pts[vIdx * 2 + 1] * 0.52f
        val proj = project3D(rotate3D(px, py, zPlane, pose), center, pose, zoomFactor)
        anchors += StreamAnchor(
            x = proj.x,
            y = proj.y,
            r = pose.radius * 0.115f,
            yNorm = ((proj.y - (center.y - pose.radius)) / (pose.radius * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f),
        )
        idx++
    }
    return anchors.take(LIQUID_STREAM_COUNT)
}

private fun DrawScope.drawCapBevel(
    shape: RankShape,
    center: Offset,
    pose: Pose3D,
    depthScale: Float,
    alphaMul: Float,
) {
    if (alphaMul <= 0.01f) return
    val zoomFactor = pose.radius / (pose.unit * pose.extent)
    val outlineColor = Color(shape.color)
    val outline = Stroke(width = (1.35.dp.toPx() * zoomFactor).coerceIn(0.8f, 3.2f), join = StrokeJoin.Round)
    val bevelBrush = Brush.linearGradient(
        listOf(
            lerp(outlineColor, Color.White, 0.85f).copy(alpha = 0.75f * alphaMul),
            outlineColor.copy(alpha = 0.45f * alphaMul),
            lerp(outlineColor, Color.Black, 0.72f).copy(alpha = 0.75f * alphaMul),
        ),
        start = Offset(center.x - pose.radius, center.y - pose.radius),
        end = Offset(center.x + pose.radius, center.y + pose.radius),
    )
    buildExtrudedFaces(shape, center, pose, zoomFactor, depthScale)
        .filter { it.isMainCap }
        .forEach { drawPath(it.path, bevelBrush, style = outline) }
}

private fun DrawScope.drawLiquidShaderStage(
    liquidShader: RuntimeShader,
    metal: RankShape,
    partCount: Int,
    hasHole: Float,
    partsBuffer: FloatArray,
    holeBuffer: FloatArray,
    streamBuffer: FloatArray,
    mode: Float,
    tPhase: Float,
    warpSpan: Float,
    screenBottom: Float,
    smoothK: Float,
    center: Offset,
    pose: Pose3D,
) {
    if (Build.VERSION.SDK_INT < 33) return
    val baseColor = Color(metal.color)
    liquidShader.setFloatUniform("parts", partsBuffer)
    liquidShader.setFloatUniform("hole", holeBuffer)
    liquidShader.setFloatUniform("partCount", partCount.toFloat())
    liquidShader.setFloatUniform("hasHole", hasHole)
    liquidShader.setFloatUniform("blobs", streamBuffer)
    liquidShader.setFloatUniform("mode", mode)
    liquidShader.setFloatUniform("tPhase", tPhase)
    liquidShader.setFloatUniform("warpSpan", warpSpan)
    liquidShader.setFloatUniform("screenBottom", screenBottom)
    liquidShader.setFloatUniform("smoothK", smoothK.coerceAtLeast(1.5f))
    liquidShader.setFloatUniform("center", center.x, center.y)
    liquidShader.setFloatUniform("radius", pose.radius.coerceAtLeast(16f))
    liquidShader.setFloatUniform("phase", pose.animPhase + pose.yaw * 1.5f)
    liquidShader.setFloatUniform("baseColor", baseColor.red, baseColor.green, baseColor.blue)
    liquidShader.setFloatUniform("isPearl", if (metal.name == "IRL Legend") 1f else 0f)
    drawRect(ShaderBrush(liquidShader))
}

/** Phase 1 (1.10–3.15 s): continuous polygon-to-liquid melting draining past the actual screen bottom edge. */
private fun DrawScope.drawMoltenMeltShader(
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    melt: Float,
    partsBuffer: FloatArray,
    holeBuffer: FloatArray,
    streamBuffer: FloatArray,
    liquidShader: RuntimeShader?,
    faceShader: RuntimeShader?,
) {
    val exitT = (melt / 0.87f).coerceIn(0f, 1f)
    if (melt >= 0.87f) return // Brief empty suspense (2.88–3.15 s) after draining off screen bottom.

    val depthScale = 1f - easeInOut(smooth(0f, 0.26f, melt))
    val halfDepth = pose.extent * 0.14f * depthScale.coerceAtLeast(0.02f)
    val (partCount, hasHole) = packProjectedShape(source, center, pose, halfDepth, partsBuffer, holeBuffer)
    val anchors = sampleLiquidStreamAnchors(source, center, pose, halfDepth)
    val dropPastBottom = (size.height - center.y) + pose.radius * 1.45f
    val streamGrow = easeInOut(smooth(0.02f, 0.28f, exitT))

    for (i in 0 until LIQUID_STREAM_COUNT) {
        val a = anchors.getOrNull(i) ?: StreamAnchor(center.x, center.y, pose.radius * 0.12f, 0.5f)
        val stagger = a.yNorm * 0.18f
        val localT = ((exitT - (0.18f - stagger)) / 0.82f).coerceIn(0f, 1f)
        val gravity = localT * localT
        val neckPull = 1f - 0.36f * localT
        val sway = sin(melt * 7.5f + i * 1.4f) * pose.radius * 0.04f * streamGrow
        val bx = center.x + (a.x - center.x) * neckPull + sway
        val by = a.y + dropPastBottom * 1.15f * gravity
        val br = (a.r * 1.38f) * (0.35f + 0.65f * streamGrow) * (1f - 0.18f * localT)
        val sy = 1.0f + 2.85f * gravity
        streamBuffer[i * 4] = bx
        streamBuffer[i * 4 + 1] = by
        streamBuffer[i * 4 + 2] = br.coerceAtLeast(1.5f)
        streamBuffer[i * 4 + 3] = sy
    }

    val smoothK = pose.radius * (0.012f + 0.17f * easeInOut(smooth(0.02f, 0.42f, exitT)))
    if (Build.VERSION.SDK_INT >= 33 && liquidShader != null && size.width > 1f && size.height > 1f) {
        // Softly retract 3D side walls during initial liquefaction so 1.10s transition is seamless.
        if (depthScale > 0.03f) {
            val zoomFactor = pose.radius / (pose.unit * pose.extent)
            val faces = buildExtrudedFaces(source, center, pose, zoomFactor, depthScale).filter { !it.isMainCap }
            faces.forEach { face ->
                val fillBrush = metallicCoatingBrush(
                    source, source, coat = 0f, partCount, hasHole, partsBuffer, holeBuffer,
                    center, pose, face.ndl, isMainCap = false, faceShader = faceShader,
                )
                drawPath(face.path, fillBrush)
            }
        }
        drawLiquidShaderStage(
            liquidShader = liquidShader,
            metal = source,
            partCount = partCount,
            hasHole = hasHole,
            partsBuffer = partsBuffer,
            holeBuffer = holeBuffer,
            streamBuffer = streamBuffer,
            mode = 0f,
            tPhase = exitT,
            warpSpan = dropPastBottom,
            screenBottom = size.height + pose.radius * 0.25f,
            smoothK = smoothK,
            center = center,
            pose = pose,
        )
        if (melt < 0.16f) {
            drawCapBevel(source, center, pose, depthScale, alphaMul = 1f - easeInOut(smooth(0f, 0.16f, melt)))
        }
    } else {
        drawLiquidStreamFallback(source, center, pose, streamBuffer, alpha = 1f - exitT * 0.4f)
        if (melt < 0.25f) {
            drawForge3D(source, source, center, pose, 0f, 0f, depthScale, partsBuffer, holeBuffer, faceShader)
        }
    }
}

/** Phase 2 (3.15–4.85 s): liquid rises from screen bottom edge & continuously forms destination geometry in SOURCE metal. */
private fun DrawScope.drawLiquidReconstructionShader(
    destination: RankShape,
    source: RankShape,
    center: Offset,
    pose: Pose3D,
    rise: Float,
    partsBuffer: FloatArray,
    holeBuffer: FloatArray,
    streamBuffer: FloatArray,
    liquidShader: RuntimeShader?,
    faceShader: RuntimeShader?,
) {
    val depthScale = easeInOut(smooth(0.70f, 1.00f, rise))
    val halfDepth = pose.extent * 0.14f * depthScale.coerceAtLeast(0.02f)
    val (partCount, hasHole) = packProjectedShape(destination, center, pose, halfDepth, partsBuffer, holeBuffer)
    val anchors = sampleLiquidStreamAnchors(destination, center, pose, halfDepth)
    val screenBottom = size.height + pose.radius * 0.25f

    for (i in 0 until LIQUID_STREAM_COUNT) {
        val a = anchors.getOrNull(i) ?: StreamAnchor(center.x, center.y, pose.radius * 0.12f, 0.5f)
        val heightOrder = 1f - a.yNorm
        val delayStart = heightOrder * 0.14f
        val localRise = easeInOut(((rise - delayStart) / (0.78f - delayStart)).coerceIn(0f, 1f))
        val startY = screenBottom + pose.radius * (0.08f + 0.16f * heightOrder)
        val sway = (1f - localRise) * sin(rise * 8.5f + i * 1.5f) * pose.radius * 0.075f
        val bx = center.x + (a.x - center.x) * (0.38f + 0.62f * localRise) + sway
        val by = startY + (a.y - startY) * localRise
        val br = (a.r * 1.30f) * (0.76f + 0.24f * localRise) * (1f - 0.78f * easeInOut(smooth(0.56f, 0.90f, rise)))
        val sy = 1f + 2.65f * (1f - localRise)
        streamBuffer[i * 4] = bx
        streamBuffer[i * 4 + 1] = by
        streamBuffer[i * 4 + 2] = br.coerceAtLeast(1.5f)
        streamBuffer[i * 4 + 3] = sy
    }

    val smoothK = pose.radius * (0.16f * (1f - easeInOut(smooth(0.15f, 0.88f, rise))) + 0.008f)
    if (Build.VERSION.SDK_INT >= 33 && liquidShader != null && size.width > 1f && size.height > 1f) {
        // Extrude 3D side walls organically from depthScale once geometry crystallizes (0.72..1.00).
        if (rise >= 0.72f) {
            val zoomFactor = pose.radius / (pose.unit * pose.extent)
            val faces = buildExtrudedFaces(destination, center, pose, zoomFactor, depthScale).filter { !it.isMainCap }
            faces.forEach { face ->
                val fillBrush = metallicCoatingBrush(
                    source, destination, coat = 0f, partCount, hasHole, partsBuffer, holeBuffer,
                    center, pose, face.ndl, isMainCap = false, faceShader = faceShader,
                )
                drawPath(face.path, fillBrush)
            }
        }
        drawLiquidShaderStage(
            liquidShader = liquidShader,
            metal = source,
            partCount = partCount,
            hasHole = hasHole,
            partsBuffer = partsBuffer,
            holeBuffer = holeBuffer,
            streamBuffer = streamBuffer,
            mode = 1f,
            tPhase = rise,
            warpSpan = screenBottom,
            screenBottom = screenBottom,
            smoothK = smoothK,
            center = center,
            pose = pose,
        )
        if (rise >= 0.85f) {
            drawCapBevel(destination, center, pose, depthScale, alphaMul = easeInOut(smooth(0.85f, 1.00f, rise)))
        }
    } else {
        drawLiquidStreamFallback(source, center, pose, streamBuffer, alpha = 1f)
        if (rise >= 0.72f) {
            drawForge3D(destination, source, center, pose, 0f, 0f, depthScale, partsBuffer, holeBuffer, faceShader)
        }
    }
}

private fun DrawScope.drawLiquidStreamFallback(
    metal: RankShape,
    center: Offset,
    pose: Pose3D,
    blobs: FloatArray,
    alpha: Float,
) {
    val baseColor = Color(metal.color)
    val highlight = lerp(baseColor, Color.White, 0.85f).copy(alpha = alpha)
    val shadow = lerp(baseColor, Color.Black, 0.70f).copy(alpha = alpha)
    for (i in 0 until LIQUID_STREAM_COUNT) {
        val bx = blobs[i * 4]
        val by = blobs[i * 4 + 1]
        val br = blobs[i * 4 + 2]
        val sy = blobs[i * 4 + 3]
        drawLine(
            brush = Brush.verticalGradient(
                listOf(shadow, baseColor.copy(alpha = alpha), highlight),
                startY = by - br * sy,
                endY = by + br * sy,
            ),
            start = Offset(bx, by - br * sy * 0.85f),
            end = Offset(bx, by + br * sy * 0.85f),
            strokeWidth = (br * 1.6f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
        )
    }
}

private const val AGSL_EMBLEM_SDF_FUNCS = """
    float sdQuad4(float2 p, float2 v0, float2 v1, float2 v2, float2 v3) {
        float d2 = dot(p - v0, p - v0);
        float s = 1.0;

        float2 e0 = v1 - v0; float2 w0 = p - v0;
        float2 pq0 = w0 - e0 * clamp(dot(w0, e0) / max(dot(e0, e0), 1e-4), 0.0, 1.0);
        d2 = min(d2, dot(pq0, pq0));
        if ((p.y >= v0.y && p.y < v1.y && e0.x * w0.y > e0.y * w0.x) ||
            (p.y < v0.y && p.y >= v1.y && e0.x * w0.y <= e0.y * w0.x)) s *= -1.0;

        float2 e1 = v2 - v1; float2 w1 = p - v1;
        float2 pq1 = w1 - e1 * clamp(dot(w1, e1) / max(dot(e1, e1), 1e-4), 0.0, 1.0);
        d2 = min(d2, dot(pq1, pq1));
        if ((p.y >= v1.y && p.y < v2.y && e1.x * w1.y > e1.y * w1.x) ||
            (p.y < v1.y && p.y >= v2.y && e1.x * w1.y <= e1.y * w1.x)) s *= -1.0;

        float2 e2 = v3 - v2; float2 w2 = p - v2;
        float2 pq2 = w2 - e2 * clamp(dot(w2, e2) / max(dot(e2, e2), 1e-4), 0.0, 1.0);
        d2 = min(d2, dot(pq2, pq2));
        if ((p.y >= v2.y && p.y < v3.y && e2.x * w2.y > e2.y * w2.x) ||
            (p.y < v2.y && p.y >= v3.y && e2.x * w2.y <= e2.y * w2.x)) s *= -1.0;

        float2 e3 = v0 - v3; float2 w3 = p - v3;
        float2 pq3 = w3 - e3 * clamp(dot(w3, e3) / max(dot(e3, e3), 1e-4), 0.0, 1.0);
        d2 = min(d2, dot(pq3, pq3));
        if ((p.y >= v3.y && p.y < v0.y && e3.x * w3.y > e3.y * w3.x) ||
            (p.y < v3.y && p.y >= v0.y && e3.x * w3.y <= e3.y * w3.x)) s *= -1.0;

        return s * sqrt(d2);
    }

    float sdEmblem(float2 p) {
        float d = 1e5;
        if (partCount > 0.5) {
            float qd = sdQuad4(p, float2(parts[0], parts[1]), float2(parts[2], parts[3]), float2(parts[4], parts[5]), float2(parts[6], parts[7]));
            if (hasHole > 0.5) {
                qd = max(qd, -sdQuad4(p, float2(hole[0], hole[1]), float2(hole[2], hole[3]), float2(hole[4], hole[5]), float2(hole[6], hole[7])));
            }
            d = min(d, qd);
        }
        if (partCount > 1.5) d = min(d, sdQuad4(p, float2(parts[8], parts[9]), float2(parts[10], parts[11]), float2(parts[12], parts[13]), float2(parts[14], parts[15])));
        if (partCount > 2.5) d = min(d, sdQuad4(p, float2(parts[16], parts[17]), float2(parts[18], parts[19]), float2(parts[20], parts[21]), float2(parts[22], parts[23])));
        if (partCount > 3.5) d = min(d, sdQuad4(p, float2(parts[24], parts[25]), float2(parts[26], parts[27]), float2(parts[28], parts[29]), float2(parts[30], parts[31])));
        if (partCount > 4.5) d = min(d, sdQuad4(p, float2(parts[32], parts[33]), float2(parts[34], parts[35]), float2(parts[36], parts[37]), float2(parts[38], parts[39])));
        if (partCount > 5.5) d = min(d, sdQuad4(p, float2(parts[40], parts[41]), float2(parts[42], parts[43]), float2(parts[44], parts[45]), float2(parts[46], parts[47])));
        if (partCount > 6.5) d = min(d, sdQuad4(p, float2(parts[48], parts[49]), float2(parts[50], parts[51]), float2(parts[52], parts[53]), float2(parts[54], parts[55])));
        if (partCount > 7.5) d = min(d, sdQuad4(p, float2(parts[56], parts[57]), float2(parts[58], parts[59]), float2(parts[60], parts[61]), float2(parts[62], parts[63])));
        if (partCount > 8.5) d = min(d, sdQuad4(p, float2(parts[64], parts[65]), float2(parts[66], parts[67]), float2(parts[68], parts[69]), float2(parts[70], parts[71])));
        return d;
    }
"""

/** High-contrast flowing metallic-paint + progressive edge-first plating polygon shader. */
internal const val METALLIC_PAINT_FACE_SHADER = """
    uniform float parts[72];
    uniform float hole[8];
    uniform float partCount;
    uniform float hasHole;
    uniform float coat;
    uniform float2 center;
    uniform float radius;
    uniform float phase;
    uniform float tilt;
    uniform float ndl;
    uniform float isCap;
    uniform float3 srcColor;
    uniform float3 dstColor;
    uniform float isPearlSrc;
    uniform float isPearlDst;
    uniform float3 ripple;
""" + AGSL_EMBLEM_SDF_FUNCS + """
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

        float destWeight = clamp(coat, 0.0, 1.0);
        float frontier = 0.0;
        if (coat > 0.001 && coat < 0.999) {
            // Exact edge-first progression inward along wing & inner-hole geometry.
            float edgeDepth = clamp(-sdEmblem(pixel) / max(radius * 0.30, 6.0), 0.0, 1.0);
            float waveEdge = 0.075 * sin(u.x * 5.2 - u.y * 4.4 + phase * 1.8);
            float front = mix(-0.14, 1.20, coat);
            destWeight = 1.0 - smoothstep(front - 0.09, front + 0.02, edgeDepth + waveEdge);
            float frontierEnv = smoothstep(0.0, 0.08, coat) * (1.0 - smoothstep(0.88, 1.0, coat));
            frontier = exp(-pow((edgeDepth + waveEdge - front) * 14.0, 2.0)) * frontierEnv;
        }

        half3 srcRgb = metalRamp(coord + 0.35, half3(srcColor), isPearlSrc);
        half3 dstRgb = metalRamp(coord + 0.35, half3(dstColor), isPearlDst);
        half3 rgb = mix(srcRgb, dstRgb, half(destWeight));
        rgb += mix(half3(dstColor), half3(1.0), half(0.75)) * half(frontier * 0.42);
        float lightMul = isCap > 0.5 ? (0.72 + 0.36 * clamp(ndl * 0.5 + 0.5, 0.0, 1.0)) : (0.50 + 0.55 * clamp(ndl * 0.5 + 0.5, 0.0, 1.0));
        rgb = clamp(rgb * half(lightMul), half3(0.0), half3(1.0));
        return half4(rgb, half(1.0));
    }
"""

/** Exact polygon-to-liquid melt (mode 0) & bottom-up liquid-to-polygon reconstruction (mode 1) shader. */
internal const val METALLIC_LIQUID_FORGE_SHADER = """
    uniform float parts[72];
    uniform float hole[8];
    uniform float partCount;
    uniform float hasHole;
    uniform float blobs[56];
    uniform float mode;
    uniform float tPhase;
    uniform float warpSpan;
    uniform float screenBottom;
    uniform float smoothK;
    uniform float2 center;
    uniform float radius;
    uniform float phase;
    uniform float3 baseColor;
    uniform float isPearl;

    float smin(float a, float b, float k) {
        float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
        return mix(b, a, h) - k * h * (1.0 - h);
    }
""" + AGSL_EMBLEM_SDF_FUNCS + """
    float liquidStreams(float2 p) {
        float d = 1e5;
        for (int i = 0; i < 14; i++) {
            float2 c = float2(blobs[i * 4], blobs[i * 4 + 1]);
            float r = blobs[i * 4 + 2];
            float sy = blobs[i * 4 + 3];
            float2 q = p - c;
            float yy = q.y / sy;
            float bd = sqrt(q.x * q.x + yy * yy + 24.0) - sqrt(r * r + 24.0);
            d = i == 0 ? bd : smin(d, bd, smoothK);
        }
        return d;
    }

    float evalScene(float2 p) {
        float streams = liquidStreams(p);
        if (mode < 0.5) {
            // Melt: soften solid polygon directly into cohesive stretching molten metal draining off screen bottom.
            float heat = smoothstep(0.0, 0.32, tPhase);
            float localSag = smoothstep(center.y - radius, center.y + radius * 2.4, p.y) * 1.35;
            float drop = warpSpan * (tPhase * tPhase);
            float2 wp = p;
            wp.y -= drop * (1.0 + 0.45 * localSag);
            wp.x = center.x + (wp.x - center.x) * (1.0 + 0.42 * heat * tPhase) + sin(p.y * 0.032 - phase * 2.8) * 8.0 * heat;
            float dShape = sdEmblem(wp) - radius * 0.022 * heat * (1.0 - tPhase);
            return smin(dShape, streams, smoothK);
        } else {
            // Reconstruct: rising metal surges from bottom edge through undulating meniscus into destination geometry.
            float solidify = smoothstep(0.76, 0.98, tPhase);
            float dShape = sdEmblem(p);
            if (solidify >= 0.99) {
                return dShape;
            }
            float botY = screenBottom;
            float topY = center.y - radius * 1.25;
            float uX = (p.x - center.x) / max(radius, 1.0);
            float frontY = mix(botY, topY, smoothstep(0.22, 0.88, tPhase)) + sin(uX * 5.0 + tPhase * 10.0) * radius * 0.065 * (1.0 - solidify);
            float dFill = max(dShape, frontY - p.y);
            return smin(dFill, streams, smoothK);
        }
    }

    half4 main(float2 pixel) {
        float d = evalScene(pixel);
        float solidBlend = mode < 0.5 ? (1.0 - smoothstep(0.0, 0.30, tPhase)) : smoothstep(0.76, 0.98, tPhase);
        // Cinematic depth of field: softer edges on distant/fast liquid streams, crisp forming geometry.
        float edgeWidth = mix(3.4, 1.4, solidBlend);
        float edgeMask = 1.0 - smoothstep(-1.4, edgeWidth, d);
        if (edgeMask <= 0.002) {
            return half4(0.0);
        }

        float eps = 4.5;
        float dx = evalScene(pixel + float2(eps, 0.0)) - evalScene(pixel - float2(eps, 0.0));
        float dy = evalScene(pixel + float2(0.0, eps)) - evalScene(pixel - float2(0.0, eps));
        float depth = clamp(-d / max(radius * 0.20, 6.0), 0.0, 1.0);
        float3 n = normalize(float3(-dx, -dy, max(eps * 2.2 * (0.42 + depth), 2.2)));
        float3 lightDir = normalize(float3(-0.45, -0.60, 0.72));
        float diff = clamp(dot(n, lightDir), 0.0, 1.0);
        float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
        float spec = pow(clamp(dot(n, halfVec), 0.0, 1.0), 30.0);
        float rim = pow(clamp(1.0 - n.z, 0.0, 1.0), 2.3);

        float2 u = (pixel - center) / max(radius, 1.0);
        float w1 = sin(u.x * 3.4 + u.y * 2.5 + phase * 0.72 + 0.55 * sin(u.y * 2.6 - phase * 0.5));
        float w2 = cos(u.x * 2.0 - u.y * 3.8 - phase * 0.55);
        float coord = (u.x * 0.52 - u.y * 0.44) + 0.22 * w1 + 0.14 * w2 + 0.12;
        float flowBand = fract(mix(0.45 * diff + 0.24 * w1 + 0.18 * n.y + 0.20, coord + 0.35, solidBlend));

        half3 base = half3(baseColor);
        half3 obsidian = base * half(0.18);
        half3 valley = base * half(0.46);
        half3 rich = clamp(base * half(1.06), half3(0.0), half3(1.0));
        half3 crest = mix(rich, half3(1.0), half(0.90));
        half3 sec = mix(rich, half3(0.92, 0.96, 1.0), half(0.55));

        half3 metallic = obsidian;
        metallic = mix(metallic, rich, half(smoothstep(0.05, 0.28, flowBand)));
        metallic = mix(metallic, crest, half(smoothstep(0.28, 0.44, flowBand)));
        metallic = mix(metallic, valley, half(smoothstep(0.45, 0.62, flowBand)));
        metallic = mix(metallic, sec, half(smoothstep(0.65, 0.80, flowBand)));
        metallic = mix(metallic, obsidian, half(smoothstep(0.82, 0.98, flowBand)));
        if (isPearl > 0.5) {
            half3 irid = half3(
                0.5 + 0.5 * sin(flowBand * 6.283 + 0.0),
                0.5 + 0.5 * sin(flowBand * 6.283 + 2.1),
                0.5 + 0.5 * sin(flowBand * 6.283 + 4.2)
            );
            metallic = mix(metallic, clamp(metallic + irid * half(0.16), half3(0.0), half3(1.0)), half(0.42));
        }

        half3 liquidLit = metallic * half(0.70 + 0.42 * diff) + crest * half(spec * 0.74 + rim * 0.24);
        half3 solidLit = metallic * half(1.026);
        half3 rgb = clamp(mix(liquidLit, solidLit, half(solidBlend)), half3(0.0), half3(1.0));
        half a = half(edgeMask);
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
