package com.irl.app.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.Instant
import java.time.ZoneId

internal object SettingsStore {
    private val goal = intPreferencesKey("daily_goal_minutes")
    private val unstableGoalDates = stringSetPreferencesKey("unstable_goal_dates")
    private val personality = stringPreferencesKey("notification_personality")
    private val intensity = stringPreferencesKey("chaotic_intensity")
    private val loops = booleanPreferencesKey("loop_awareness")
    private val intention = stringPreferencesKey("phone_intention")
    private val intentionStart = longPreferencesKey("intention_started_at")
    private val monitoring = booleanPreferencesKey("monitoring_enabled")
    private val overall = booleanPreferencesKey("overall_awareness_enabled")
    private val app = booleanPreferencesKey("app_awareness_enabled")
    private val mutedApps = stringSetPreferencesKey("muted_app_packages")
    private val socialApps = stringSetPreferencesKey("social_app_packages")
    private val socialAppsInitialized = booleanPreferencesKey("social_app_selection_initialized")
    private val images = booleanPreferencesKey("notification_images_enabled")
    private val followUps = booleanPreferencesKey("task_follow_ups_enabled")
    private val followUpMinutes = intPreferencesKey("task_follow_up_minutes")
    private val celebrations = booleanPreferencesKey("weekly_celebrations_enabled")
    private val appearance = stringPreferencesKey("appearance")
    private val haptics = booleanPreferencesKey("haptics_enabled")
    private val reducedMotion = booleanPreferencesKey("reduced_motion")
    private val mascotVoiceMuted = booleanPreferencesKey("mascot_voice_muted")
    private val mascotName = stringPreferencesKey("mascot_name")
    private val soundEffects = booleanPreferencesKey("sound_effects")
    private val comparisons = booleanPreferencesKey("hide_comparisons")
    private val onboarding = booleanPreferencesKey("onboarding_complete")
    private val tracking = longPreferencesKey("tracking_since")
    private val glass = booleanPreferencesKey("glass_theme_enabled")
    private val alternateIcon = booleanPreferencesKey("alternate_icon_enabled")
    private val dailyRecapEnabled = booleanPreferencesKey("daily_recap")
    private val momentsEnabled = booleanPreferencesKey("irl_moments")
    private val twilightEnabled = booleanPreferencesKey("twilight_glass")
    private val irisEnabled = booleanPreferencesKey("iris_palette")
    private val duskIconEnabled = booleanPreferencesKey("dusk_icon")
    private val excluded = stringSetPreferencesKey("excluded_packages")
    private val exclusionRevision = longPreferencesKey("exclusion_revision")
    private val changedAt = longPreferencesKey("exclusions_changed_at")

    private val oldReminders = booleanPreferencesKey("reminders_enabled")
    private val oldImages = booleanPreferencesKey("meme_notifications_enabled")
    private val obsolete = setOf(
        oldReminders, oldImages,
        intPreferencesKey("reminder_interval_minutes"),
        intPreferencesKey("continuous_usage_reminder_minutes"),
        booleanPreferencesKey("quiet_hours_enabled"),
        intPreferencesKey("quiet_start_minutes"),
        intPreferencesKey("quiet_end_minutes"),
    )

    val awarenessMigration = object : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
            currentData.asMap().keys.any { it in obsolete }

        override suspend fun migrate(currentData: Preferences): Preferences =
            currentData.toMutablePreferences().apply {
                currentData[oldReminders]?.let { enabled ->
                    if (currentData[overall] == null) this[overall] = enabled
                    if (currentData[app] == null) this[app] = enabled
                }
                currentData[oldImages]?.let { enabled ->
                    if (currentData[images] == null) this[images] = enabled
                }
                obsolete.forEach { remove(it) }
            }.toPreferences()

        override suspend fun cleanUp() = Unit
    }

    fun read(values: Preferences): IrlSettings = IrlSettings(
        dailyGoalMinutes = values[goal] ?: 180,
        unstableGoalDates = values[unstableGoalDates].orEmpty(),
        notificationPersonality = enumOrDefault(values[personality], NotificationPersonality.CASUAL),
        chaoticIntensity = enumOrDefault(values[intensity], ChaoticIntensity.UNHINGED),
        loopAwareness = values[loops] ?: false,
        intention = enumOrDefault(values[intention], PhoneIntention.NONE),
        intentionStartedAt = values[intentionStart] ?: 0,
        monitoringEnabled = values[monitoring] ?: true,
        overallAwarenessEnabled = values[overall] ?: true,
        appAwarenessEnabled = values[app] ?: true,
        mutedAppPackages = values[mutedApps].orEmpty(),
        socialAppPackages = values[socialApps].orEmpty(),
        socialAppSelectionInitialized = values[socialAppsInitialized] ?: false,
        notificationImagesEnabled = values[images] ?: false,
        taskFollowUpsEnabled = values[followUps] ?: false,
        taskFollowUpMinutes = values[followUpMinutes]?.coerceIn(5, 1_440) ?: 10,
        weeklyCelebrationsEnabled = values[celebrations] ?: true,
        appearance = enumOrDefault(values[appearance], if (values[onboarding] == true) Appearance.SYSTEM else Appearance.DARK),
        hapticsEnabled = values[haptics] ?: true,
        reducedMotion = values[reducedMotion] ?: false,
        mascotVoiceMuted = values[mascotVoiceMuted] ?: false,
        mascotName = values[mascotName].orEmpty().take(24),
        soundEffectsEnabled = values[soundEffects] ?: true,
        hideComparisons = values[comparisons] ?: false,
        onboardingComplete = values[onboarding] ?: false,
        trackingSince = values[tracking],
        glassThemeEnabled = values[glass] ?: false,
        alternateIconEnabled = values[alternateIcon] ?: false,
        dailyRecapEnabled = values[dailyRecapEnabled] ?: false,
        momentsEnabled = values[momentsEnabled] ?: false,
        twilightEnabled = values[twilightEnabled] ?: false,
        irisEnabled = values[irisEnabled] ?: false,
        duskIconEnabled = values[duskIconEnabled] ?: false,
        excludedPackages = values[excluded].orEmpty(),
        exclusionRevision = values[exclusionRevision] ?: 0,
        exclusionsChangedAt = values[changedAt],
    )

    fun write(values: MutablePreferences, previous: IrlSettings, settings: IrlSettings, now: Long) {
        val updatedGoal = settings.dailyGoalMinutes.coerceIn(1, 1_440)
        values[goal] = updatedGoal
        if (updatedGoal != previous.dailyGoalMinutes) {
            val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toString()
            values[unstableGoalDates] = previous.unstableGoalDates + date
        }
        values[personality] = settings.notificationPersonality.name
        values[intensity] = settings.chaoticIntensity.name
        values[loops] = settings.loopAwareness
        values[intention] = settings.intention.name
        values[intentionStart] = settings.intentionStartedAt
        values[monitoring] = settings.monitoringEnabled
        values[overall] = settings.overallAwarenessEnabled
        values[app] = settings.appAwarenessEnabled
        values[mutedApps] = settings.mutedAppPackages
        values[socialApps] = settings.socialAppPackages
        values[socialAppsInitialized] = settings.socialAppSelectionInitialized
        values[images] = settings.notificationImagesEnabled
        values[followUps] = settings.taskFollowUpsEnabled
        values[followUpMinutes] = settings.taskFollowUpMinutes.coerceIn(5, 1_440)
        values[celebrations] = settings.weeklyCelebrationsEnabled
        values[appearance] = settings.appearance.name
        values[haptics] = settings.hapticsEnabled
        values[reducedMotion] = settings.reducedMotion
        values[mascotVoiceMuted] = settings.mascotVoiceMuted
        values[mascotName] = settings.mascotName.trim().take(24)
        values[soundEffects] = settings.soundEffectsEnabled
        values[comparisons] = settings.hideComparisons
        values[onboarding] = settings.onboardingComplete
        values.setOptional(tracking, settings.trackingSince.takeIf { settings.monitoringEnabled })
        values[glass] = settings.glassThemeEnabled
        values[alternateIcon] = settings.alternateIconEnabled
        values[dailyRecapEnabled] = settings.dailyRecapEnabled
        values[momentsEnabled] = settings.momentsEnabled
        values[twilightEnabled] = settings.twilightEnabled
        values[irisEnabled] = settings.irisEnabled
        values[duskIconEnabled] = settings.duskIconEnabled
        values[excluded] = settings.excludedPackages
        if (previous.excludedPackages != settings.excludedPackages) {
            values[exclusionRevision] = previous.exclusionRevision + 1
            values[changedAt] = now
        }
    }

    private fun <T> MutablePreferences.setOptional(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
