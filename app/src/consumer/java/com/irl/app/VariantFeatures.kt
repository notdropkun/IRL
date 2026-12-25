package com.irl.app

import android.content.Context
import androidx.compose.runtime.Composable
import com.irl.app.data.Appearance
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.IrlSettings
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardState
import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationPicture
import com.irl.app.ui.UiToggle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Suppress("UNUSED_PARAMETER")
internal object VariantFeatures {
    fun displayConfiguration(context: Context, settings: Flow<IrlSettings>, rewards: Flow<RewardState>) =
        combine(settings, rewards) { saved, history -> saved to history }
    fun launcherIconState(context: Context, settings: Flow<IrlSettings>) = settings.map { com.irl.app.data.LauncherStyle.from(it) }
    suspend fun notificationSettings(context: Context, settings: IrlSettings) = settings
    suspend fun allCosmeticsAvailable(context: Context) = false
    suspend fun importedPicture(context: Context, event: MessageEvent, index: Int, recent: Set<String>): NotificationPicture? = null
    suspend fun setToggle(context: Context, type: UiToggle, value: Boolean) = false
    suspend fun setAppearance(context: Context, value: Appearance) = false
    suspend fun setTone(context: Context, value: NotificationPersonality) = false
    suspend fun setIntensity(context: Context, value: ChaoticIntensity) = false
    suspend fun setRioCosmetic(context: Context, cosmeticId: String) = false
    suspend fun redeem(context: Context, id: String): Boolean? = null
    suspend fun reset(context: Context) = Unit
    fun settingsContent(app: IrlApplication, model: IrlViewModel): (@Composable () -> Unit)? = null
}
