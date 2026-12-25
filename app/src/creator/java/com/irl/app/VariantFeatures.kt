package com.irl.app

import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationPicture

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.irl.app.data.Appearance
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.IrlSettings
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardCatalog
import com.irl.app.data.RewardState
import com.irl.app.data.RioCosmetic
import com.irl.app.data.UnlockedReward
import com.irl.app.ui.UiToggle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.creatorPreferences by preferencesDataStore(name = "irl_creator_testing")

internal object VariantFeatures {
    private val enabled = booleanPreferencesKey("enabled")
    private val unlocked = booleanPreferencesKey("unlock_all")
    private val lockedPreview = booleanPreferencesKey("preview_locked")
    private val xp = intPreferencesKey("test_xp")
    private val purchases = stringSetPreferencesKey("test_purchases")
    private val glass = booleanPreferencesKey("test_glass")
    private val icon = booleanPreferencesKey("test_icon")
    private val dusk = booleanPreferencesKey("test_dusk")
    private val twilight = booleanPreferencesKey("test_twilight")
    private val iris = booleanPreferencesKey("test_iris")
    private val images = booleanPreferencesKey("test_images")
    private val appearance = stringPreferencesKey("test_appearance")
    private val tone = stringPreferencesKey("test_tone")
    private val intensity = stringPreferencesKey("test_chaotic_intensity")
    private val rioUnlocked = booleanPreferencesKey("test_rio_unlocked")
    private val rioStyle = stringPreferencesKey("test_rio_style")

    private fun store(context: Context) = context.applicationContext.creatorPreferences

    fun overrides(context: Context) = store(context).data.map(::snapshot)

    fun displayConfiguration(context: Context, settings: Flow<IrlSettings>, rewards: Flow<RewardState>) =
        combine(settings, rewards, overrides(context)) { saved, history, preview ->
            val displayed = if (!preview.enabled) history else {
                val genuine = if (preview.hideGenuineUnlocks) emptyList() else history.unlocked
                val simulated = preview.unlockedIds.map { UnlockedReward(it, 0L) }
                history.copy(balanceXp = preview.balance, unlocked = (genuine + simulated).distinctBy { it.id })
            }
            preview.applyTo(saved) to displayed
        }

    fun launcherIconState(context: Context, settings: Flow<IrlSettings>) =
        combine(settings, overrides(context)) { saved, preview -> com.irl.app.data.LauncherStyle.from(preview.applyTo(saved)) }

    suspend fun notificationSettings(context: Context, settings: IrlSettings): IrlSettings =
        overrides(context).first().applyTo(settings)

    suspend fun allCosmeticsAvailable(context: Context): Boolean =
        overrides(context).first().let { it.enabled && "meme_pack" in it.unlockedIds }

    suspend fun importedPicture(context: Context, event: MessageEvent, index: Int, recent: Set<String>): NotificationPicture? =
        if (overrides(context).first().enabled) CreatorMemePack.picture(context, event, index, recent) else null

    fun settingsContent(app: IrlApplication, model: IrlViewModel): @Composable () -> Unit =
        { CreatorTools(app, model) }

    private fun snapshot(preferences: Preferences): CosmeticOverrides {
        val showLocked = preferences[lockedPreview] == true
        val active = preferences[enabled] == true
        val catalogue = RewardCatalog.items
        val allIds = if (preferences[unlocked] == true && !showLocked) catalogue.mapTo(mutableSetOf()) { it.id }
        else preferences[purchases].orEmpty()
        return CosmeticOverrides(
            enabled = active,
            unlockedIds = allIds,
            hideGenuineUnlocks = showLocked,
            balance = preferences[xp] ?: 0,
            glass = preferences[glass],
            alternateIcon = preferences[icon],
            dusk = preferences[dusk],
            twilight = preferences[twilight],
            iris = preferences[iris],
            appearance = Appearance.entries.firstOrNull { it.name == preferences[appearance] },
            tone = NotificationPersonality.entries.firstOrNull { it.name == preferences[tone] },
            intensity = ChaoticIntensity.entries.firstOrNull { it.name == preferences[intensity] },
            images = preferences[images],
            rioUnlockedIds = if (active && preferences[rioUnlocked] == true && !showLocked) {
                RioCosmetic.entries.mapTo(mutableSetOf()) { it.id }
            } else null,
            selectedRioCosmetic = if (active) preferences[rioStyle] else null,
        )
    }

    suspend fun activate(context: Context, value: Boolean) {
        store(context).edit { preferences ->
            if (value && preferences[enabled] != true) {
                preferences[unlocked] = true
                preferences[lockedPreview] = false
                preferences[xp] = maxOf(preferences[xp] ?: 0, RewardCatalog.items.sumOf { it.priceXp } + 500)
            }
            preferences[enabled] = value
        }
        if (!value) CreatorPreviews.clear(context)
    }

    suspend fun unlockAll(context: Context) = whenEnabled(context) {
        this[unlocked] = true
        this[lockedPreview] = false
    }

    suspend fun setLockedPreview(context: Context, value: Boolean) =
        whenEnabled(context) { this[lockedPreview] = value }

    suspend fun grantXp(context: Context, amount: Int) = whenEnabled(context) {
        this[xp] = ((this[xp] ?: 0).toLong() + amount.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    suspend fun resetXp(context: Context) = whenEnabled(context) { this[xp] = 0 }

    suspend fun setToggle(context: Context, type: UiToggle, value: Boolean): Boolean {
        val key = when (type) {
            UiToggle.GlassTheme -> glass
            UiToggle.AlternateIcon -> icon
            UiToggle.DuskIcon -> dusk
            UiToggle.Twilight -> twilight
            UiToggle.Iris -> iris
            UiToggle.NotificationImages -> images
            else -> return false
        }
        return whenEnabled(context) {
            this[key] = value
            if (value) when (key) {
                icon -> this[dusk] = false
                dusk -> this[icon] = false
                glass -> this[twilight] = false
                twilight -> this[glass] = false
            }
        }
    }

    suspend fun setAppearance(context: Context, value: Appearance): Boolean =
        whenEnabled(context) { this[appearance] = value.name }

    suspend fun setTone(context: Context, value: NotificationPersonality): Boolean =
        whenEnabled(context) { this[tone] = value.name }

    suspend fun setIntensity(context: Context, value: ChaoticIntensity): Boolean =
        whenEnabled(context) { this[intensity] = value.name }

    suspend fun setRioCosmetic(context: Context, cosmeticId: String): Boolean =
        whenEnabled(context) {
            this[rioUnlocked] = true
            this[rioStyle] = RioCosmetic.fromId(cosmeticId).id
        }

    suspend fun unlockAllRio(context: Context) =
        whenEnabled(context) { this[rioUnlocked] = true }

    suspend fun redeem(context: Context, id: String): Boolean? {
        var result: Boolean? = null
        store(context).edit { preferences ->
            val preview = snapshot(preferences)
            if (preview.enabled) {
                val reward = RewardCatalog.items.firstOrNull { it.id == id }
                result = reward != null && id !in preview.unlockedIds && preview.balance >= reward.priceXp
                if (result == true && reward != null) {
                    preferences[xp] = preview.balance - reward.priceXp
                    preferences[purchases] = preferences[purchases].orEmpty() + id
                }
            }
        }
        return result
    }

    suspend fun reset(context: Context) {
        store(context).edit { it.clear() }
        CreatorMemePack.clear(context)
        CreatorPreviews.clear(context)
    }

    private suspend fun whenEnabled(context: Context, change: MutablePreferences.() -> Unit): Boolean {
        var handled = false
        store(context).edit {
            if (it[enabled] == true) {
                it.change()
                handled = true
            }
        }
        return handled
    }
}
