package com.irl.app.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shared haptics flag so interactive controls respect Settings -> Haptic feedback uniformly. */
internal val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** Triggers a routine light tactile click when user haptics are enabled. */
internal fun View.performLightClick(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

/**
 * Elastic spring compression/nudge + touch-triggered specular glare on finger contact (never hover).
 * Clipped strictly to [shape] so interactive presses never leak rectangular rendering layers.
 */
internal fun Modifier.touchGlareAndElastic(
    highlight: Color,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
): Modifier = composed {
    val motion = LocalIrlMotion.current
    if (!enabled || !motion) return@composed this.clip(shape)
    val pressAmount = remember { Animatable(0f) }
    val glareAlpha = remember { Animatable(0f) }
    var touchNormX by remember { mutableFloatStateOf(0.5f) }
    var touchNormY by remember { mutableFloatStateOf(0.5f) }

    pointerInput(Unit) {
        coroutineScope {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val active = event.changes.firstOrNull { it.pressed }
                    if (active != null && size.width > 0 && size.height > 0) {
                        touchNormX = (active.position.x / size.width).coerceIn(0f, 1f)
                        touchNormY = (active.position.y / size.height).coerceIn(0f, 1f)
                        if (pressAmount.targetValue != 1f) {
                            launch {
                                pressAmount.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 480f))
                            }
                            launch {
                                glareAlpha.snapTo(0.14f)
                                glareAlpha.animateTo(0.07f, tween(220))
                            }
                        }
                    } else if (pressAmount.targetValue != 0f) {
                        launch {
                            pressAmount.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 360f))
                        }
                        launch {
                            glareAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
                        }
                    }
                }
            }
        }
    }
        .graphicsLayer {
            val p = pressAmount.value
            val offsetX = (touchNormX - 0.5f) * 2f
            val offsetY = (touchNormY - 0.5f) * 2f
            scaleX = 1f + p * 0.012f
            scaleY = 1f - p * 0.014f
            translationX = offsetX * p * 2.5.dp.toPx()
            translationY = offsetY * p * 1.5.dp.toPx()
            this.shape = shape
            clip = true
        }
        .drawWithContent {
            drawContent()
            val alpha = glareAlpha.value
            if (alpha > 0.005f) {
                val cx = size.width * touchNormX
                val cy = size.height * touchNormY
                val radius = size.maxDimension * 0.55f
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(highlight.copy(alpha = alpha), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius.coerceAtLeast(1f),
                    ),
                )
            }
        }
}

/**
 * Magic Bento + Holo Card-inspired reactive hero tilt and holographic sheen on finger touch/drag.
 * Clipped to [shape] inside graphicsLayer and never consumes taps so child buttons remain responsive.
 */
internal fun Modifier.holoBentoSurface(
    accent: Color,
    shape: Shape = RoundedCornerShape(28.dp),
    enabled: Boolean = true,
): Modifier = composed {
    val motion = LocalIrlMotion.current
    if (!enabled || !motion) return@composed this.clip(shape)
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    val sheenAlpha = remember { Animatable(0f) }
    var touchNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }

    pointerInput(Unit) {
        coroutineScope {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val active = event.changes.firstOrNull { it.pressed }
                    if (active != null && size.width > 0 && size.height > 0) {
                        val nx = (active.position.x / size.width).coerceIn(0f, 1f)
                        val ny = (active.position.y / size.height).coerceIn(0f, 1f)
                        touchNorm = Offset(nx, ny)
                        val targetRotY = (nx - 0.5f) * 5.2f
                        val targetRotX = -(ny - 0.5f) * 4.6f
                        launch { tiltX.animateTo(targetRotX, spring(stiffness = Spring.StiffnessMediumLow)) }
                        launch { tiltY.animateTo(targetRotY, spring(stiffness = Spring.StiffnessMediumLow)) }
                        if (sheenAlpha.targetValue != 0.22f) {
                            launch { sheenAlpha.animateTo(0.22f, tween(180)) }
                        }
                    } else if (sheenAlpha.targetValue != 0f) {
                        launch { tiltX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 320f)) }
                        launch { tiltY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 320f)) }
                        launch { sheenAlpha.animateTo(0f, tween(340)) }
                    }
                }
            }
        }
    }
        .graphicsLayer {
            rotationX = tiltX.value
            rotationY = tiltY.value
            cameraDistance = 14f * density
            this.shape = shape
            clip = true
        }
        .drawWithContent {
            drawContent()
            val alpha = sheenAlpha.value
            if (alpha > 0.005f) {
                val center = Offset(size.width * touchNorm.x, size.height * touchNorm.y)
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = alpha), accent.copy(alpha = alpha * 0.45f), Color.Transparent),
                        center = center,
                        radius = size.maxDimension * 0.65f,
                    ),
                )
            }
        }
}

/**
 * Gradual soft atmospheric feather at top/bottom floating-bar boundaries so scrolling items melt
 * beneath the header/dock instead of hard-clipping at the screen edge.
 */
internal fun Modifier.gradualEdgeFade(
    color: Color,
    topHeight: Dp,
    bottomHeight: Dp,
): Modifier = drawWithContent {
    drawContent()
    val topPx = topHeight.toPx()
    if (topPx > 1f) {
        drawRect(
            Brush.verticalGradient(
                0f to color.copy(alpha = 0.84f),
                0.55f to color.copy(alpha = 0.36f),
                1f to Color.Transparent,
                startY = 0f,
                endY = topPx,
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, topPx),
        )
    }
    val bottomPx = bottomHeight.toPx()
    if (bottomPx > 1f) {
        val startY = (size.height - bottomPx).coerceAtLeast(0f)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.45f to color.copy(alpha = 0.36f),
                1f to color.copy(alpha = 0.84f),
                startY = startY,
                endY = size.height,
            ),
            topLeft = Offset(0f, startY),
            size = Size(size.width, bottomPx),
        )
    }
}

/** Count-Up animation on first display or meaningful value changes (never loops endlessly). */
@Composable
internal fun CountUpText(
    target: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    format: (Int) -> String = { it.toString() },
) {
    val motion = LocalIrlMotion.current
    val animated = remember { Animatable(if (motion) 0f else target.toFloat()) }
    LaunchedEffect(target, motion) {
        if (!motion) animated.snapTo(target.toFloat())
        else animated.animateTo(target.toFloat(), tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }
    Text(format(if (motion) animated.value.roundToInt() else target), modifier = modifier, style = style, color = color)
}

/** Count-Up for long values such as total weekly screen-time milliseconds. */
@Composable
internal fun CountUpMillisText(
    targetMillis: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    format: (Long) -> String,
) {
    val motion = LocalIrlMotion.current
    val animated = remember { Animatable(if (motion) 0f else targetMillis.toFloat()) }
    LaunchedEffect(targetMillis, motion) {
        if (!motion) {
            animated.snapTo(targetMillis.toFloat())
        } else {
            animated.animateTo(targetMillis.toFloat(), tween(540, easing = FastOutSlowInEasing))
        }
    }
    val shown = if (!motion) targetMillis else animated.value.toLong()
    Text(format(shown), modifier = modifier, style = style, color = color)
}

/**
 * Split-Flap-inspired main time display: animates tokens on first display or meaningful change
 * with tabular numerals and a vertical flip settle, without continuous looping.
 */
@Composable
internal fun SplitFlapTime(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val motion = LocalIrlMotion.current
    val flapStyle = remember(style) { style.copy(fontFeatureSettings = "tnum", letterSpacing = (-1.5).sp) }
    if (!motion) {
        Text(
            text,
            color = color,
            style = style,
            modifier = modifier.semantics { contentDescription = text },
        )
        return
    }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(text) { settled = true }
    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = text
            this.text = AnnotatedString(text)
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        text.forEachIndexed { index, ch ->
            val target = if (settled) ch else ' '
            AnimatedContent(
                targetState = target,
                transitionSpec = {
                    val delay = (index * 26).coerceAtMost(130)
                    (slideInVertically(tween(220, delayMillis = delay, easing = FastOutSlowInEasing)) { -it / 2 } +
                        fadeIn(tween(180, delayMillis = delay))) togetherWith
                        (slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(110)))
                },
                label = "SplitFlapChar_$index",
            ) { digit ->
                Text(if (digit == ' ' && target == ' ') ch.toString() else digit.toString(), color = color, style = flapStyle)
            }
        }
    }
}

/**
 * Blur Text reveal for mascot captions: animates from soft blur + slight settle into crisp focus
 * on new captions only (API 31+ RenderEffect blur, alpha/settle fallback on API 29-30).
 */
@Composable
internal fun BlurRevealText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val motion = LocalIrlMotion.current
    val blur = remember(text) { Animatable(if (motion) 10f else 0f) }
    val alpha = remember(text) { Animatable(if (motion) 0.25f else 1f) }
    LaunchedEffect(text, motion) {
        if (!motion) {
            blur.snapTo(0f)
            alpha.snapTo(1f)
            return@LaunchedEffect
        }
        coroutineScope {
            launch { blur.animateTo(0f, tween(340, easing = FastOutSlowInEasing)) }
            launch { alpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        }
    }
    Text(
        text = text,
        color = color,
        style = style,
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            val radius = blur.value
            if (Build.VERSION.SDK_INT >= 31 && radius > 0.3f) {
                renderEffect = RenderEffect.createBlurEffect(radius, radius * 0.6f, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        },
    )
}

/** Staggered entrance for Settings/FAQ items on initial reveal, obeying reduced motion. */
@Composable
internal fun AnimatedListEntry(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = LocalIrlMotion.current
    var visible by remember { mutableStateOf(!motion) }
    LaunchedEffect(Unit) {
        if (motion) {
            delay((index * 36L).coerceAtMost(216L))
            visible = true
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (motion) tween(220, easing = FastOutSlowInEasing) else snap(),
        label = "ListEntry_$index",
    )
    Box(
        modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 8.dp.toPx()
        },
    ) {
        content()
    }
}

/** Restrained Click Spark burst triggered on meaningful completion (e.g. task Mark done). */
@Composable
internal fun ClickSparkBurst(
    trigger: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val motion = LocalIrlMotion.current
    if (!motion || trigger <= 0) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0.001f || p >= 0.999f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.5f
        val alpha = (1f - p).coerceIn(0f, 1f)
        for (i in 0 until 8) {
            val angle = (i * PI / 4.0).toFloat()
            val inner = maxRadius * (0.22f + 0.56f * p)
            val outer = inner + maxRadius * 0.24f * (1f - p)
            drawLine(
                color = color.copy(alpha = alpha * 0.9f),
                start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
                end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer),
                strokeWidth = 2.2.dp.toPx() * (1f - 0.4f * p),
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Subtle Star Border shimmer for celebration cards without overriding Gravity Forge. */
internal fun Modifier.starBorderShimmer(
    accent: Color,
    cornerRadius: Dp = 24.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val motion = LocalIrlMotion.current
    if (!enabled || !motion) return@composed this
    val transition = rememberInfiniteTransition(label = "StarBorder")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "StarBorderPhase",
    )
    drawBehind {
        val r = cornerRadius.toPx()
        val gx = size.width * (0.5f + 0.5f * cos(phase))
        val gy = size.height * (0.5f + 0.5f * sin(phase))
        drawRoundRect(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(gx, gy),
                radius = size.maxDimension * 0.52f,
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}
