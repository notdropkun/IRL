package com.irl.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Floating header layout aligning individual optical liquid-glass controls cleanly above content.
 */
@Composable
internal fun HeaderBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Circular `irl.` branding control using the shared floating liquid-glass material. */
@Composable
internal fun Wordmark(modifier: Modifier = Modifier, size: Int = 48) {
    val colors = irlColors
    val backdrop = LocalGlassBackdrop.current
    LiquidGlassContainer(
        shape = CircleShape,
        cornerRadius = (size / 2).dp,
        backdrop = backdrop,
        modifier = modifier.size(size.dp)
            .shadow(6.dp, CircleShape, clip = false)
            .touchGlareAndElastic(colors.highlight, CircleShape)
            .semantics { contentDescription = "IRL" },
    ) {
        Text(
            "irl.",
            color = colors.accentText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        )
    }
}

/** Labelled pill-shaped +Tasks quick-action control with crisp foreground over Liquid Glass. */
@Composable
internal fun QuickAddPill(label: String = "Tasks", onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val colors = irlColors
    val backdrop = LocalGlassBackdrop.current
    Box(
        Modifier.height(48.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; shape = CircleShape; clip = true }
            .shadow(6.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .border(0.9.dp, liquidGlassEdge(colors), CircleShape)
            .touchGlareAndElastic(colors.highlight, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.CONFIRM)
                    onClick()
                },
            )
            .semantics { contentDescription = "New task" },
    ) {
        LiquidGlassBacking(backdrop = backdrop, cornerRadius = 24.dp)
        Row(
            Modifier.height(48.dp).padding(start = 14.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IrlGlyph(IrlIcon.Plus, colors.accentText, Modifier.size(17.dp))
            Text(label, color = colors.accentText, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Circular floating glass control for Settings/Back/Add actions inside [HeaderBar]. */
@Composable
internal fun HeaderAction(icon: IrlIcon, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val colors = irlColors
    val backdrop = LocalGlassBackdrop.current
    LiquidGlassContainer(
        shape = CircleShape,
        cornerRadius = 24.dp,
        backdrop = backdrop,
        modifier = Modifier.size(48.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; shape = CircleShape; clip = true }
            .shadow(6.dp, CircleShape, clip = false)
            .touchGlareAndElastic(colors.highlight, CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.NAVIGATION)
                    onClick()
                },
            )
            .semantics { contentDescription = description },
    ) {
        IrlGlyph(icon, colors.primaryText, Modifier.size(21.dp))
    }
}

/** Floating glass section title pill for Tasks, Ranked, and Settings headers. */
@Composable
internal fun HeaderTitle(title: String, modifier: Modifier = Modifier, display: Boolean = true) {
    val colors = irlColors
    val backdrop = LocalGlassBackdrop.current
    Box(
        modifier
            .heightIn(min = 48.dp)
            .shadow(6.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .border(0.9.dp, liquidGlassEdge(colors), CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        LiquidGlassBacking(backdrop = backdrop, cornerRadius = 24.dp)
        Text(
            title,
            color = colors.primaryText,
            style = if (display) IrlDisplayTitle.copy(fontSize = 25.sp, lineHeight = 29.sp)
                else MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp).semantics { heading() },
        )
    }
}
