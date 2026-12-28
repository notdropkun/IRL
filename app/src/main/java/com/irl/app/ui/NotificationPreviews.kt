package com.irl.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.irl.app.data.NotificationPersonality
import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationArt
import com.irl.app.platform.NotificationCopy
import com.irl.app.platform.NotificationImage
import com.irl.app.platform.NotificationImagePack
import com.irl.app.platform.NotificationValues

@Composable
internal fun ImagePacksScreen(extendedUnlocked: Boolean, onBack: () -> Unit) {
    val packs = NotificationArt.packs
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    Screen(header = { SettingsHeader("Image Packs", onBack = onBack) }) {
        item {
            Text(
                "These packs come with IRL and work offline. Images are chosen to fit each reminder.",
                color = irlColors.secondaryText,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(packs, key = { it.id }) { pack ->
            val available = !pack.requiresReward || extendedUnlocked
            GlassCard {
                SettingLink(
                    pack.title,
                    "${pack.images.size} images · ${if (available) "Included" else "Unlock in Rewards"}",
                ) { previewId = pack.id }
            }
        }
    }
    packs.firstOrNull { it.id == previewId }?.let { pack ->
        PackPreview(pack, available = !pack.requiresReward || extendedUnlocked) { previewId = null }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackPreview(pack: NotificationImagePack, available: Boolean, onDismiss: () -> Unit) {
    val images = if (available) pack.images else pack.images.take(3)
    var page by rememberSaveable(pack.id) { mutableIntStateOf(0) }
    val index = page.coerceIn(0, images.lastIndex.coerceAtLeast(0))
    val image = images.getOrNull(index)
    IrlDialog(
        pack.title,
        if (available) "Included and ready offline." else "Unlock the full pack in Rewards.",
        onDismiss,
    ) {
        if (image != null) {
            PreviewImage(image)
            Text(
                "${image.title} · ${index + 1} of ${images.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = irlColors.secondaryText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (image.licenseUrl != null) {
                Text(
                    "${image.author} · ${image.license} · Cropped and resized",
                    style = MaterialTheme.typography.bodySmall,
                    color = irlColors.secondaryText,
                )
                val links = LocalUriHandler.current
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IrlButton("Image source", { links.openUri(image.source) })
                    IrlButton("License", { links.openUri(image.licenseUrl) })
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (images.size > 1) {
                IrlButton("Previous image", { page = index - 1 }, enabled = index > 0)
                IrlButton("Next image", { page = index + 1 }, enabled = index < images.lastIndex)
            }
            IrlButton("Close", onDismiss)
        }
    }
}

@Composable
internal fun NotificationPreview(
    settings: UiSettings,
    extendedUnlocked: Boolean,
    onDismiss: () -> Unit,
) {
    val tone = NotificationPersonality.CHAOTIC
    val event = MessageEvent.SCREEN
    val message = NotificationCopy.message(event, tone, 0, values = NotificationValues(totalMinutes = 25),
        intensity = settings.chaoticIntensity)
    val image = if (settings.notificationImagesEnabled) {
        NotificationArt.select(event, tone, 0, extendedUnlocked)
    } else null
    IrlDialog("Notification preview", "Sample usage", onDismiss) {
        Text("25 minutes online", style = MaterialTheme.typography.titleLarge)
        Text(message, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
        image?.let { PreviewImage(it) }
        IrlButton("Close", onDismiss)
    }
}

@Composable
private fun PreviewImage(image: NotificationImage) {
    Image(
        painter = painterResource(image.drawableId),
        contentDescription = image.title,
        modifier = Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop,
    )
}
