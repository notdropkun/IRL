package com.irl.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irl.app.platform.PhoneGateTopic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val GateCardShape = RoundedCornerShape(30.dp)
private val GateTileShape = RoundedCornerShape(20.dp)

/**
 * Centered, translucent liquid-glass unlock gate.
 * Sits over the live blurred screen/app behind it, with compact abbreviation badges (CAL, MSG,
 * URG, ENT, CST) and choreographed spring transitions inspired by Liquid Glass / Prismal optics.
 */
@Composable
internal fun PhoneGateScreen(
    onStart: (PhoneGateTopic, String) -> Unit,
    blurActive: Boolean = false,
) {
    val colors = irlColors
    val motion = LocalIrlMotion.current
    val haptics = LocalHapticsEnabled.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var selected by rememberSaveable { mutableStateOf<PhoneGateTopic?>(null) }
    var customReason by rememberSaveable { mutableStateOf("") }
    var exiting by remember { mutableStateOf(false) }

    val cardProgress = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion) {
        if (motion) {
            cardProgress.animateTo(
                1f,
                spring(dampingRatio = 0.78f, stiffness = 360f),
            )
        } else {
            cardProgress.snapTo(1f)
        }
    }

    // The gate can be left with Home, but not dismissed with Back.
    BackHandler(enabled = true) {}

    val accentColor by animateColorAsState(
        targetValue = selected?.let { Color(it.accentArgb) } ?: LunarSilver,
        animationSpec = if (motion) tween(320, easing = FastOutSlowInEasing) else snap(),
        label = "Gate ambient accent",
    )

    val scrimAlpha = if (blurActive) 0.28f else 0.56f
    val glassTopAlpha = if (blurActive) 0.44f else 0.70f
    val glassBottomAlpha = if (blurActive) 0.34f else 0.58f

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = cardProgress.value.coerceIn(0f, 1f) }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A0F15).copy(alpha = scrimAlpha * 0.72f),
                        Color(0xFF06090E).copy(alpha = scrimAlpha * 1.18f),
                    ),
                    radius = 1600f,
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 372.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = cardProgress.value
                        alpha = p.coerceIn(0f, 1f)
                        val s = if (motion) 0.90f + 0.10f * p else 1f
                        scaleX = s
                        scaleY = s
                        translationY = if (motion) (1f - p) * 28.dp.toPx() else 0f
                    }
                    .clip(GateCardShape)
                    .drawWithCache {
                        val radius = 30.dp.toPx()
                        val bodyBrush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A222E).copy(alpha = glassTopAlpha),
                                Color(0xFF10151E).copy(alpha = (glassTopAlpha + glassBottomAlpha) * 0.5f),
                                Color(0xFF0C1018).copy(alpha = glassBottomAlpha),
                            ),
                        )
                        val ambientGlow = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.06f),
                            radius = size.maxDimension * 0.72f,
                        )
                        val meniscusSheen = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.02f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.32f,
                        )
                        // Prismal-inspired multi-stop Fresnel specular border with subtle chromatic shift.
                        val rimBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.52f),
                                Color(0xFFB8DCFF).copy(alpha = 0.28f),
                                accentColor.copy(alpha = 0.30f),
                                Color(0xFFD6C4FB).copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.22f),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        )
                        val innerRim = Stroke(width = 1.1.dp.toPx())
                        onDrawBehind {
                            drawRoundRect(bodyBrush, cornerRadius = CornerRadius(radius))
                            drawRoundRect(ambientGlow, cornerRadius = CornerRadius(radius))
                            drawRoundRect(meniscusSheen, cornerRadius = CornerRadius(radius))
                            drawRoundRect(
                                brush = rimBrush,
                                topLeft = Offset(0.55.dp.toPx(), 0.55.dp.toPx()),
                                size = Size(size.width - 1.1.dp.toPx(), size.height - 1.1.dp.toPx()),
                                cornerRadius = CornerRadius(radius),
                                style = innerRim,
                            )
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "irl.",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = LunarSilver,
                    )
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                        Text(
                            selected?.code ?: "GATE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = colors.primaryText.copy(alpha = 0.90f),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Why did you open your phone?",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = Color(0xFFF5F8FC),
                    )
                    Text(
                        "Pick a quick timer. It floats softly until you finish.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC2CDD9),
                    )
                }

                val quickTopics = remember {
                    PhoneGateTopic.entries.filter { it != PhoneGateTopic.CUSTOM }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    quickTopics.chunked(2).forEachIndexed { rowIndex, row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEachIndexed { colIndex, topic ->
                                val order = rowIndex * 2 + colIndex
                                GateTopicTile(
                                    topic = topic,
                                    selected = selected == topic,
                                    motion = motion,
                                    staggerIndex = order,
                                    compact = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        view.performLightClick(haptics)
                                        selected = topic
                                    },
                                )
                            }
                        }
                    }
                    GateTopicTile(
                        topic = PhoneGateTopic.CUSTOM,
                        selected = selected == PhoneGateTopic.CUSTOM,
                        motion = motion,
                        staggerIndex = 4,
                        compact = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            view.performLightClick(haptics)
                            selected = PhoneGateTopic.CUSTOM
                        },
                    )
                }

                AnimatedVisibility(
                    visible = selected == PhoneGateTopic.CUSTOM,
                    enter = if (motion) fadeIn(tween(180)) + expandVertically(tween(220)) else EnterTransition.None,
                    exit = if (motion) fadeOut(tween(130)) + shrinkVertically(tween(180)) else ExitTransition.None,
                ) {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it.take(120) },
                        label = { Text("What do you need it for?") },
                        placeholder = { Text("Check a train time, pay a bill...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                            focusedContainerColor = Color.White.copy(alpha = 0.06f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                            focusedTextColor = Color(0xFFF5F8FC),
                            unfocusedTextColor = Color(0xFFF5F8FC),
                            focusedLabelColor = accentColor,
                            unfocusedLabelColor = Color(0xFFB8C4D0),
                            cursorColor = accentColor,
                        ),
                    )
                }

                val choice = selected
                val ctaEnabled = !exiting && choice != null &&
                    (choice != PhoneGateTopic.CUSTOM || customReason.isNotBlank())
                val ctaFill by animateColorAsState(
                    targetValue = if (ctaEnabled && choice != null) {
                        Color(choice.accentArgb).copy(alpha = 0.90f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    },
                    animationSpec = if (motion) tween(200) else snap(),
                    label = "Gate CTA color",
                )
                val ctaContentColor = if (ctaEnabled) Color(0xFF0A0F14) else Color(0xFFAAB6C4)
                val ctaLabel = if (choice == null) "Pick a reason to continue" else "Start ${choice.minutes} min timer"

                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaPressed by ctaInteraction.collectIsPressedAsState()
                val ctaScale by animateFloatAsState(
                    targetValue = if (ctaPressed && motion && ctaEnabled) 0.96f else 1f,
                    animationSpec = if (motion) spring(dampingRatio = 0.62f, stiffness = 540f) else snap(),
                    label = "Gate CTA scale",
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                        .clip(CircleShape)
                        .background(ctaFill)
                        .border(
                            width = 0.85.dp,
                            color = if (ctaEnabled) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.12f),
                            shape = CircleShape,
                        )
                        .clickable(
                            interactionSource = ctaInteraction,
                            indication = null,
                            enabled = ctaEnabled,
                            role = Role.Button,
                            onClick = {
                                val chosen = choice ?: return@clickable
                                val reason = if (chosen == PhoneGateTopic.CUSTOM) customReason.trim() else chosen.label
                                view.performLightClick(haptics)
                                if (!motion) {
                                    onStart(chosen, reason)
                                } else {
                                    exiting = true
                                    scope.launch {
                                        cardProgress.animateTo(
                                            0f,
                                            tween(160, easing = FastOutSlowInEasing),
                                        )
                                        onStart(chosen, reason)
                                    }
                                }
                            },
                        )
                        .padding(horizontal = 20.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = ctaLabel,
                        transitionSpec = {
                            if (motion) fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                            else EnterTransition.None togetherWith ExitTransition.None
                        },
                        label = "Gate CTA label",
                    ) { text ->
                        Text(
                            text,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = ctaContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GateTopicTile(
    topic: PhoneGateTopic,
    selected: Boolean,
    motion: Boolean,
    staggerIndex: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = Color(topic.accentArgb)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val reveal = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion, staggerIndex) {
        if (motion) {
            delay(staggerIndex * 38L)
            reveal.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 420f))
        } else {
            reveal.snapTo(1f)
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && motion) 0.94f else 1f,
        animationSpec = if (motion) spring(dampingRatio = 0.62f, stiffness = 560f) else snap(),
        label = "Topic press scale",
    )
    val fill by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.065f),
        animationSpec = if (motion) tween(180) else snap(),
        label = "Topic fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.16f),
        animationSpec = if (motion) tween(180) else snap(),
        label = "Topic border",
    )

    Box(
        modifier
            .graphicsLayer {
                val r = reveal.value
                alpha = r.coerceIn(0f, 1f)
                translationY = if (motion) (1f - r) * 14.dp.toPx() else 0f
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(GateTileShape)
            .background(fill)
            .border(if (selected) 1.35.dp else 0.8.dp, borderColor, GateTileShape)
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { stateDescription = if (selected) "Selected" else "Not selected" }
            .padding(horizontal = 13.dp, vertical = if (compact) 12.dp else 11.dp),
    ) {
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AbbreviationBadge(topic.code, accent, selected)
                    Text(
                        "${topic.minutes}m",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (selected) accent else Color(0xFFB8C4D0),
                    )
                }
                Text(
                    topic.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFF3F6FA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AbbreviationBadge(topic.code, accent, selected)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        topic.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF3F6FA),
                        maxLines = 1,
                    )
                    Text(
                        "Type your own reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB6C2CE),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.size(2.dp))
                Text(
                    "${topic.minutes}m",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (selected) accent else Color(0xFFB8C4D0),
                )
            }
        }
    }
}

@Composable
private fun AbbreviationBadge(code: String, accent: Color, selected: Boolean) {
    Box(
        Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = if (selected) 0.30f else 0.16f))
            .border(0.75.dp, accent.copy(alpha = if (selected) 0.72f else 0.38f), RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                fontSize = 10.sp,
            ),
            color = if (selected) Color.White else accent,
        )
    }
}
