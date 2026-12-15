package com.irl.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * One shared floating glass surface for every section header, per the approved design lock.
 * Home puts the circular wordmark, quick add, mascot and Settings inside it; the other tabs put
 * a section title and Settings there.
 */
@Composable
internal fun HeaderBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = irlColors
    val backdrop = LocalGlassBackdrop.current
    val shape = RoundedCornerShape(30.dp)
    val edge = Brush.verticalGradient(listOf(colors.highlight.copy(alpha = .74f), colors.rim.copy(alpha = .46f)))
    Box(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .touchGlareAndElastic(colors.highlight)
            .shadow(7.dp, shape).clip(shape).border(1.dp, edge, shape),
    ) {
        Box(Modifier.matchParentSize().then(rememberGlassRefraction(backdrop)))
        Box(Modifier.matchParentSize().background(colors.glass.copy(alpha = if (backdrop == null) 1f else .86f)))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/** Circular `irl.` wordmark, the same diameter as the mascot and Settings controls. */
@Composable
internal fun Wordmark(modifier: Modifier = Modifier, size: Int = 48) {
    Box(
        modifier.size(size.dp).clip(CircleShape).background(irlColors.mutedFill)
            .semantics { contentDescription = "IRL" },
        contentAlignment = Alignment.Center,
    ) {
        Text("irl.", color = irlColors.accentText, style = MaterialTheme.typography.titleMedium)
    }
}

/** Labelled quick add: same height and glass material as the other header controls. */
@Composable
internal fun QuickAddPill(label: String = "Tasks", onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    Row(
        Modifier.height(48.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .glassSurface(irlColors, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.CONFIRM)
                    onClick()
                },
            )
            .semantics { contentDescription = "New task" }
            .padding(start = 13.dp, end = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IrlGlyph(IrlIcon.Plus, irlColors.accentText, Modifier.size(17.dp))
        Text(label, color = irlColors.accentText, style = MaterialTheme.typography.labelLarge)
    }
}

/** Flat icon control for use inside [HeaderBar]; matches the 48 dp header control diameter. */
@Composable
internal fun HeaderAction(icon: IrlIcon, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    Box(
        Modifier.size(48.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }.clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.NAVIGATION)
                    onClick()
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        IrlGlyph(icon, irlColors.primaryText, Modifier.size(22.dp))
    }
}

/** Section title for a header bar; keeps the heading semantics of the old page title. */
@Composable
internal fun HeaderTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        color = irlColors.primaryText,
        style = MaterialTheme.typography.headlineMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 12.dp).semantics { heading() },
    )
}
