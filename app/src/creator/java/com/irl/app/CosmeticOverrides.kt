package com.irl.app

import com.irl.app.data.Appearance
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.IrlSettings
import com.irl.app.data.NotificationPersonality

internal data class CosmeticOverrides(
    val enabled: Boolean = false,
    val unlockedIds: Set<String> = emptySet(),
    val hideGenuineUnlocks: Boolean = false,
    val balance: Int = 0,
    val glass: Boolean? = null,
    val alternateIcon: Boolean? = null,
    val dusk: Boolean? = null,
    val twilight: Boolean? = null,
    val iris: Boolean? = null,
    val appearance: Appearance? = null,
    val tone: NotificationPersonality? = null,
    val intensity: ChaoticIntensity? = null,
    val images: Boolean? = null,
) {
    fun applyTo(settings: IrlSettings): IrlSettings = if (!enabled) settings else settings.copy(
        glassThemeEnabled = !previewLocks("glass_theme") && (glass ?: settings.glassThemeEnabled),
        alternateIconEnabled = !previewLocks("alternate_icon") && (alternateIcon ?: settings.alternateIconEnabled),
        duskIconEnabled = !previewLocks("dusk_icon") && (dusk ?: settings.duskIconEnabled),
        twilightEnabled = !previewLocks("twilight_glass") && (twilight ?: settings.twilightEnabled),
        irisEnabled = !previewLocks("iris_palette") && (iris ?: settings.irisEnabled),
        appearance = appearance ?: settings.appearance,
        notificationPersonality = (tone ?: settings.notificationPersonality).let {
            if (it == NotificationPersonality.COZY && previewLocks("cozy_personality")) NotificationPersonality.CASUAL else it
        },
        notificationImagesEnabled = images ?: settings.notificationImagesEnabled,
        chaoticIntensity = intensity ?: settings.chaoticIntensity,
    )

    private fun previewLocks(id: String) = hideGenuineUnlocks && id !in unlockedIds
}
