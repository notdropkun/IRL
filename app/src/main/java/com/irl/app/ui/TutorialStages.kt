package com.irl.app.ui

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irl.app.data.IrlSpace
import com.irl.app.data.RankRules
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Animated segmented progress track displayed across onboarding steps. */
@Composable
internal fun TutorialProgressBar(
    currentIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (step in 0 until totalSteps) {
            val target = when {
                step < currentIndex -> 1f
                step == currentIndex -> 1f
                else -> 0f
            }
            val fill by animateFloatAsState(
                targetValue = target,
                animationSpec = if (motion) tween(320, easing = FastOutSlowInEasing) else snap(),
                label = "StepBar_$step",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(colors.rim.copy(alpha = 0.34f)),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = fill
                            alpha = if (step == currentIndex) 1f else if (step < currentIndex) 0.65f else 0f
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .clip(CircleShape)
                        .background(colors.accentText),
                )
            }
        }
    }
}

/** Shared optical stage container for animated tutorial feature previews. */
@Composable
private fun StageFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = irlColors
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.heroStart.copy(alpha = 0.72f),
                        colors.heroEnd.copy(alpha = 0.90f),
                    ),
                ),
            )
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    listOf(colors.highlight.copy(alpha = 0.24f), colors.rim.copy(alpha = 0.32f)),
                ),
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Step 3 (Welcome): optical lens ring resolving into the 4-tab navigation dock preview. */
@Composable
internal fun WelcomeStage() {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val reveal = remember { Animatable(if (motion) 0f else 1f) }
    val sweep = rememberInfiniteTransition(label = "WelcomeSweep")
    val phase by sweep.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "WelcomeSweepPhase",
    )
    LaunchedEffect(motion) {
        if (motion) reveal.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
    }
    val tabs = remember { listOf("Home", "Tasks", "Spaces", "Ranked") }
    StageFrame {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(58.dp)
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.44f
                        val ringStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        onDrawBehind {
                            val p = if (motion) reveal.value else 1f
                            drawCircle(
                                color = colors.accentText.copy(alpha = 0.22f * p),
                                radius = r * (1.24f - 0.24f * p),
                                center = center,
                                style = ringStroke,
                            )
                            drawArc(
                                color = colors.accentText.copy(alpha = 0.85f * p),
                                startAngle = if (motion) phase * 360f - 90f else -90f,
                                sweepAngle = 110f * p,
                                useCenter = false,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = ringStroke,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "irl.",
                    color = colors.heroInk,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.graphicsLayer {
                        val p = if (motion) reveal.value else 1f
                        alpha = p
                        scaleX = 0.90f + 0.10f * p
                        scaleY = 0.90f + 0.10f * p
                    },
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.mutedFill.copy(alpha = 0.82f))
                    .border(0.75.dp, colors.rim.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = if (motion) ((phase * 4f).toInt() % 4 == idx) else idx == 0
                    val highlight by animateFloatAsState(
                        targetValue = if (active) 1f else 0f,
                        animationSpec = if (motion) tween(260, easing = FastOutSlowInEasing) else snap(),
                        label = "TabHighlight_$idx",
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentText,
                        modifier = Modifier
                            .graphicsLayer { alpha = 0.50f + 0.50f * highlight }
                            .clip(CircleShape)
                            .background(colors.action.copy(alpha = 0.16f * highlight))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/** Step 4 (Home / Awareness): sweeping goal ring + staggered 7-day bars + Daily XP chip. */
@Composable
internal fun AwarenessStage() {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val progress = remember { Animatable(if (motion) 0f else 1f) }
    val barHeights = remember { listOf(0.76f, 0.92f, 0.64f, 0.82f, 0.54f, 0.46f, 0.36f) }
    LaunchedEffect(motion) {
        if (motion) progress.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
    }
    StageFrame {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(86.dp)
                    .drawWithCache {
                        val stroke = 6.dp.toPx()
                        val arcTopLeft = Offset(stroke / 2f, stroke / 2f)
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val arcStroke = Stroke(width = stroke, cap = StrokeCap.Round)
                        onDrawBehind {
                            val p = if (motion) progress.value else 1f
                            drawArc(
                                color = colors.heroTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = arcStroke,
                            )
                            drawArc(
                                color = colors.heroProgress,
                                startAngle = -90f,
                                sweepAngle = 224f * p,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = arcStroke,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "2h 14m",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.heroInk,
                    )
                    Text(
                        "of 3h goal",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.heroSecondary,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    barHeights.forEachIndexed { i, h ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(h)
                                .graphicsLayer {
                                    val p = if (motion) {
                                        ((progress.value - i * 0.08f) / 0.44f).coerceIn(0f, 1f)
                                    } else 1f
                                    scaleY = p
                                    alpha = 0.25f + 0.75f * p
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                }
                                .clip(CircleShape)
                                .background(
                                    if (i == barHeights.lastIndex) colors.action
                                    else colors.accentText.copy(alpha = 0.46f),
                                ),
                        )
                    }
                }
                Row(
                    Modifier
                        .graphicsLayer {
                            val p = if (motion) ((progress.value - 0.35f) / 0.65f).coerceIn(0f, 1f) else 1f
                            alpha = p
                            translationY = (1f - p) * 6.dp.toPx()
                        }
                        .clip(CircleShape)
                        .background(colors.mutedFill)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "+40 XP gained",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.accentText,
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    Text(
                        "-10 XP lost",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.secondaryText,
                    )
                }
            }
        }
    }
}

/** Step 5 (Tasks): live mini task card with spark celebration when user completes the sample task. */
@Composable
internal fun TasksStage(done: Boolean) {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    var sparkTrigger by remember { mutableIntStateOf(0) }
    val fill by animateFloatAsState(
        targetValue = if (done) 1f else 0.36f,
        animationSpec = if (motion) spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "TaskStageFill",
    )
    LaunchedEffect(done) {
        if (done) sparkTrigger++
    }
    StageFrame {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.mutedFill.copy(alpha = 0.72f))
                    .border(
                        width = 0.85.dp,
                        color = if (done) colors.accentText.copy(alpha = 0.68f) else colors.rim.copy(alpha = 0.38f),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (done) colors.action else Color.Transparent)
                            .border(1.4.dp, colors.accentText, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            IrlGlyph(IrlIcon.Check, colors.onAction, Modifier.size(15.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (done) "Walk outside · Done" else "Walk outside · 20 min",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText,
                        )
                        Text(
                            if (done) "Checked off · follow-ups paused" else "Timer active · gentle follow-up in 10m",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.heroTrack.copy(alpha = 0.55f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = fill
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .clip(CircleShape)
                            .background(colors.accentText),
                    )
                }
            }
            if (sparkTrigger > 0) {
                ClickSparkBurst(
                    trigger = sparkTrigger,
                    color = colors.accentText,
                    modifier = Modifier.size(96.dp),
                )
            }
        }
    }
}

/** Step 6 (Spaces): animated QR/NFC reticle scan line + cycling Space badge preview. */
@Composable
internal fun SpacesStage() {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val spaces = remember { listOf(IrlSpace.DEEP_FOCUS, IrlSpace.STUDY, IrlSpace.WIND_DOWN) }
    var activeIdx by remember { mutableIntStateOf(0) }
    val scan = rememberInfiniteTransition(label = "QrScan")
    val scanY by scan.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "QrScanY",
    )
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        while (true) {
            delay(1900)
            activeIdx = (activeIdx + 1) % spaces.size
        }
    }
    StageFrame {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Minimal geometric QR card with moving scan beam
            Box(
                Modifier
                    .size(78.dp)
                    .drawWithCache {
                        val corner = 10.dp.toPx()
                        val cornerLen = 14.dp.toPx()
                        val finderStroke = Stroke(width = 1.6.dp.toPx())
                        onDrawBehind {
                            drawRoundRect(
                                color = colors.mutedFill.copy(alpha = 0.88f),
                                cornerRadius = CornerRadius(corner, corner),
                            )
                            val w = size.width
                            val h = size.height
                            val pad = 7.dp.toPx()
                            // Corner brackets
                            val c = colors.accentText.copy(alpha = 0.9f)
                            drawLine(c, Offset(pad, pad + cornerLen), Offset(pad, pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(pad, pad), Offset(pad + cornerLen, pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(w - pad - cornerLen, pad), Offset(w - pad, pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(w - pad, pad), Offset(w - pad, pad + cornerLen), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(pad, h - pad - cornerLen), Offset(pad, h - pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(pad, h - pad), Offset(pad + cornerLen, h - pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(w - pad - cornerLen, h - pad), Offset(w - pad, h - pad), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(w - pad, h - pad), Offset(w - pad, h - pad - cornerLen), 2.dp.toPx(), StrokeCap.Round)
                            // Finder dots inside card
                            val d = 14.dp.toPx()
                            drawRoundRect(colors.accentText.copy(alpha = 0.45f), Offset(18.dp.toPx(), 18.dp.toPx()), Size(d, d), CornerRadius(3.dp.toPx()), style = finderStroke)
                            drawRoundRect(colors.accentText.copy(alpha = 0.45f), Offset(w - 18.dp.toPx() - d, 18.dp.toPx()), Size(d, d), CornerRadius(3.dp.toPx()), style = finderStroke)
                            drawRoundRect(colors.accentText.copy(alpha = 0.45f), Offset(18.dp.toPx(), h - 18.dp.toPx() - d), Size(d, d), CornerRadius(3.dp.toPx()), style = finderStroke)
                            drawCircle(colors.accentText.copy(alpha = 0.5f), radius = 3.dp.toPx(), center = Offset(w * 0.62f, h * 0.62f))
                            // Laser scan line
                            val y = h * (if (motion) scanY else 0.50f)
                            drawLine(
                                color = colors.accentText,
                                start = Offset(pad + 4.dp.toPx(), y),
                                end = Offset(w - pad - 4.dp.toPx(), y),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("IRL Anchor card · NFC or QR", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                AnimatedContent(
                    targetState = spaces[activeIdx],
                    transitionSpec = {
                        if (motion) {
                            (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(tween(160)) { -it / 2 } + fadeOut(tween(140)))
                        } else EnterTransition.None togetherWith ExitTransition.None
                    },
                    label = "SpaceCycle",
                ) { space ->
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(colors.action)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IrlGlyph(IrlIcon.Space, colors.onAction, Modifier.size(15.dp))
                        Text(space.label, style = MaterialTheme.typography.labelLarge, color = colors.onAction)
                    }
                }
                Text(
                    "Scan once to enter. Scan again to exit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

/** Step 7 (Guards): live Dynamic Island pill + Reels counter & stackable daily uses preview. */
@Composable
internal fun GuardsStage() {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val pulse = rememberInfiniteTransition(label = "GuardPulse")
    val reelPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ReelPhase",
    )
    val count = if (motion) (16 + (reelPhase * 4.5f).toInt()).coerceAtMost(20) else 18
    val ringFraction = count / 20f
    StageFrame {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Mini floating Dynamic Island pill
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0A0F16).copy(alpha = 0.88f))
                    .border(0.9.dp, colors.highlight.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .drawWithCache {
                            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            onDrawBehind {
                                drawCircle(colors.heroTrack.copy(alpha = 0.55f), style = stroke)
                                drawArc(
                                    color = colors.accentText,
                                    startAngle = -90f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    style = stroke,
                                )
                            }
                        },
                )
                Text(
                    "MSG · 2:41",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colors.primaryText,
                )
                Text(
                    "IG $count/20",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.secondaryText,
                )
            }
            // Mini Reels progress + stackable daily uses badge
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.mutedFill.copy(alpha = 0.68f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Daily Reels limit",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                    )
                    Text(
                        "$count / 20",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (count >= 20) Color(0xFFFF8F85) else colors.accentText,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(colors.heroTrack.copy(alpha = 0.55f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = ringFraction
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .clip(CircleShape)
                            .background(if (count >= 20) Color(0xFFFF6B5E) else colors.accentText),
                    )
                }
                Text(
                    "+5 extra uses/day · stacks forever (+10 at Immortal)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText,
                )
            }
        }
    }
}

/** Step 8 (Ranked): live tier emblem shimmer + Today-vs-Yesterday XP bar. */
@Composable
internal fun RankedStage() {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val tiers = remember { listOf("Bronze", "Silver", "Gold", "Immortal", "IRL Legend") }
    var tierIndex by remember { mutableIntStateOf(0) }
    val meter = remember { Animatable(if (motion) 0f else 0.72f) }
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        meter.animateTo(0.72f, tween(700, easing = FastOutSlowInEasing))
        while (true) {
            delay(1700)
            tierIndex = (tierIndex + 1) % tiers.size
        }
    }
    val currentTierName = tiers[tierIndex]
    val currentTierColor = remember(currentTierName) {
        RankRules.tiers.firstOrNull { it.name == currentTierName }?.color ?: 0xFFD4A289
    }
    StageFrame {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedContent(
                targetState = currentTierName to currentTierColor,
                transitionSpec = {
                    if (motion) {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 4 }) togetherWith fadeOut(tween(140))
                    } else EnterTransition.None togetherWith ExitTransition.None
                },
                label = "RankPreviewEmblem",
            ) { (name, hex) ->
                RankEmblem(name = name, label = "", color = hex, diameter = 78.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    currentTierName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.heroInk,
                )
                Text(
                    "Less screen time than yesterday earns +10 XP/hr.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.heroTrack.copy(alpha = 0.55f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = if (motion) meter.value else 0.72f
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .clip(CircleShape)
                            .background(Color(currentTierColor)),
                    )
                }
                Text(
                    "50 net XP = 1 rank point",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText,
                )
            }
        }
    }
}

/** Subtle focus pulse ring behind Rio on the Name step when typing. */
@Composable
internal fun FocusHalo(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val pulse = rememberInfiniteTransition(label = "NameHalo")
    val phase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "NameHaloPhase",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.45f,
        animationSpec = if (motion) tween(260) else snap(),
        label = "NameHaloAlpha",
    )
    Spacer(
        modifier.drawWithCache {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.48f
            val brush = Brush.radialGradient(
                listOf(colors.accentText.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = maxR,
            )
            onDrawBehind {
                val breath = if (motion) 0.90f + 0.10f * sin(phase) else 1f
                drawCircle(
                    brush = brush,
                    radius = maxR * breath,
                    center = center,
                    alpha = glowAlpha,
                )
            }
        },
    )
}
