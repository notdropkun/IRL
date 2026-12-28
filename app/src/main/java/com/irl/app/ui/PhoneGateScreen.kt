package com.irl.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irl.app.platform.PhoneGateTopic

private val GateCardShape = RoundedCornerShape(30.dp)
private val GateTileShape = RoundedCornerShape(20.dp)

@Composable
internal fun PhoneGateScreen(
    onStart: (PhoneGateTopic, String) -> Unit,
    blurActive: Boolean = false,
) {
    val motion = LocalIrlMotion.current
    val haptics = LocalHapticsEnabled.current
    val view = LocalView.current
    var custom by rememberSaveable { mutableStateOf(false) }
    var customReason by rememberSaveable { mutableStateOf("") }
    var started by remember { mutableStateOf(false) }

    fun start(topic: PhoneGateTopic) {
        val reason = if (topic == PhoneGateTopic.CUSTOM) customReason.trim() else topic.label
        if (started || reason.isBlank()) return
        started = true
        view.performLightClick(haptics)
        onStart(topic, reason)
    }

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

    // Back returns to the choices. Home remains available to leave the gate.
    BackHandler { custom = false }
    val accentColor = LunarSilver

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
                .windowInsetsPadding(WindowInsets.safeDrawing)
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
                if (custom) {
                    HeaderAction(IrlIcon.Back, "Back") { custom = false }
                } else {
                    Text("irl.", style = MaterialTheme.typography.titleLarge, color = LunarSilver)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (custom) "Something else" else "What’s it for?",
                        style = IrlDisplayTitle,
                        color = Color(0xFFF5F8FC),
                        modifier = Modifier.semantics { heading() },
                    )
                    if (!custom) Text(
                        "Tap a reason to start its timer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFC2CDD9),
                    )
                }
                if (custom) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it.take(120) },
                        label = { Text("What do you need it for?") },
                        placeholder = { Text("Check a train time, pay a bill...") },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { start(PhoneGateTopic.CUSTOM) }),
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
                    IrlButton(
                        "Start ${PhoneGateTopic.CUSTOM.minutes} min timer",
                        onClick = { start(PhoneGateTopic.CUSTOM) },
                        modifier = Modifier.fillMaxWidth(),
                        filled = true,
                        enabled = !started && customReason.isNotBlank(),
                    )
                } else {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val compact = maxWidth >= 256.dp && LocalDensity.current.fontScale <= 1.15f
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val presets = PhoneGateTopic.entries.filterNot { it == PhoneGateTopic.CUSTOM }
                            presets.chunked(if (compact) 2 else 1).forEach { topics ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    topics.forEach { topic ->
                                        GateTopicTile(topic, Modifier.weight(1f), compact, !started) { start(topic) }
                                    }
                                }
                            }
                            GateTopicTile(PhoneGateTopic.CUSTOM, Modifier.fillMaxWidth(), false, !started) {
                                view.performLightClick(haptics)
                                custom = true
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GateTopicTile(
    topic: PhoneGateTopic,
    modifier: Modifier,
    compact: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val scale by pressScale(interactions)
    val icon = when (topic) {
        PhoneGateTopic.CALLING -> IrlIcon.Call
        PhoneGateTopic.MESSAGES -> IrlIcon.Message
        PhoneGateTopic.URGENT -> IrlIcon.Bolt
        PhoneGateTopic.ENTERTAINMENT -> IrlIcon.Play
        PhoneGateTopic.CUSTOM -> IrlIcon.Edit
    }
    val tile = modifier
        .heightIn(min = 52.dp)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(GateTileShape)
        .background(Color.White.copy(alpha = .065f))
        .border(.8.dp, Color.White.copy(alpha = .16f), GateTileShape)
        .clickable(
            interactionSource = interactions, indication = null, enabled = enabled,
            role = Role.Button, onClick = onClick,
        )
        .padding(12.dp)
    val tint = lerp(Color(topic.accentArgb), Color.White, .4f)
    val label = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, lineHeight = 19.sp)
    val duration = "${topic.minutes} min"
    val primary = Color(0xFFF3F6FA)
    val secondary = Color(0xFFCFDAE7)
    if (compact) {
        Column(tile, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IrlGlyph(icon, tint, Modifier.size(20.dp))
                Text(duration, color = secondary, style = MaterialTheme.typography.labelMedium)
            }
            Text(topic.label, style = label, color = primary)
        }
    } else {
        Row(tile, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IrlGlyph(icon, tint, Modifier.size(20.dp))
            if (LocalDensity.current.fontScale > 1.15f) {
                Column(Modifier.weight(1f)) {
                    Text(topic.label, style = label, color = primary)
                    Text(duration, color = secondary, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Text(topic.label, style = label, color = primary, modifier = Modifier.weight(1f))
                Text(duration, color = secondary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
