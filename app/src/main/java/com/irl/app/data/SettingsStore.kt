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
    private val activeSpaceId = stringPreferencesKey("active_space_id")
    private val activeSpaceStartedAt = longPreferencesKey("active_space_started_at")
    private val activeSpaceAnchorId = stringPreferencesKey("active_space_anchor_id")
    private val activeAnchorTaskId = stringPreferencesKey("active_anchor_task_id")
    private val radarHoppingEnabled = booleanPreferencesKey("radar_hopping_enabled")
    private val radarEmptyPickupEnabled = booleanPreferencesKey("radar_empty_pickup_enabled")
    private val radarScrollBoutEnabled = booleanPreferencesKey("radar_scroll_bout_enabled")
    private val radarBedtimeEnabled = booleanPreferencesKey("radar_bedtime_enabled")
    private val bedtimeStartMinutes = intPreferencesKey("bedtime_start_minutes")
    private val bedtimeEndMinutes = intPreferencesKey("bedtime_end_minutes")
    private val unlockedRioMilestones = stringSetPreferencesKey("unlocked_rio_milestones")
    private val selectedRioCosmetic = stringPreferencesKey("selected_rio_cosmetic")
    private val phoneGateEnabled = booleanPreferencesKey("phone_gate_enabled")
    private val reelsCounterEnabled = booleanPreferencesKey("reels_counter_enabled")
    private val reelsDailyLimit = intPreferencesKey("reels_daily_limit")
    private val reelsAppPackages = stringSetPreferencesKey("reels_app_packages")
    private val primaryGoal = stringPreferencesKey("primary_goal")
    private val allFeaturesOnV1Done = booleanPreferencesKey("all_features_on_v1")
    private val polishDefaultsV1Done = booleanPreferencesKey("polish_defaults_v1")

    const val DEFAULT_GOAL_MINUTES = 240
    const val DEFAULT_BEDTIME_START_MINUTES = 23 * 60 + 30
    const val DEFAULT_BEDTIME_END_MINUTES = 6 * 60 + 30
    private const val LEGACY_DEFAULT_GOAL_MINUTES = 180
    private const val LEGACY_DEFAULT_BEDTIME_START_MINUTES = 23 * 60
    private const val LEGACY_DEFAULT_BEDTIME_END_MINUTES = 7 * 60

    private val oldReminders = booleanPreferencesKey("reminders_enabled")
    private val oldImages = booleanPreferencesKey("meme_notifications_enabled")
    private val obsolete = setOf(
        oldReminders, oldImages,
        stringPreferencesKey("phone_intention"),
        longPreferencesKey("intention_started_at"),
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

    /** One-time migration turning every optional IRL feature ON by default for existing installs. */
    val allFeaturesOnV1Migration = object : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
            currentData[allFeaturesOnV1Done] != true

        override suspend fun migrate(currentData: Preferences): Preferences =
            currentData.toMutablePreferences().apply {
                this[loops] = true
                this[images] = true
                this[followUps] = true
                this[dailyRecapEnabled] = true
                this[momentsEnabled] = true
                this[radarHoppingEnabled] = true
                this[radarEmptyPickupEnabled] = true
                this[radarScrollBoutEnabled] = true
                this[overall] = true
                this[app] = true
                this[celebrations] = true
                this[phoneGateEnabled] = true
                this[reelsCounterEnabled] = true
                if (this[bedtimeStartMinutes] == null) this[bedtimeStartMinutes] = DEFAULT_BEDTIME_START_MINUTES
                if (this[bedtimeEndMinutes] == null) this[bedtimeEndMinutes] = DEFAULT_BEDTIME_END_MINUTES
                this[radarBedtimeEnabled] = true
                this[allFeaturesOnV1Done] = true
            }.toPreferences()

        override suspend fun cleanUp() = Unit
    }

    /**
     * One-time migration moving untouched legacy defaults (3h goal and 23:00–07:00 bedtime) to the
     * new 4h goal and 23:30–06:30 bedtime. Customized goals and windows are preserved.
     */
    val polishDefaultsV1Migration = object : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
            currentData[polishDefaultsV1Done] != true

        override suspend fun migrate(currentData: Preferences): Preferences =
            currentData.toMutablePreferences().apply {
                if (currentData[goal] == LEGACY_DEFAULT_GOAL_MINUTES &&
                    currentData[unstableGoalDates].isNullOrEmpty()
                ) {
                    this[goal] = DEFAULT_GOAL_MINUTES
                }
                if (currentData[bedtimeStartMinutes] == LEGACY_DEFAULT_BEDTIME_START_MINUTES &&
                    currentData[bedtimeEndMinutes] == LEGACY_DEFAULT_BEDTIME_END_MINUTES
                ) {
                    this[bedtimeStartMinutes] = DEFAULT_BEDTIME_START_MINUTES
                    this[bedtimeEndMinutes] = DEFAULT_BEDTIME_END_MINUTES
                }
                this[polishDefaultsV1Done] = true
            }.toPreferences()

        override suspend fun cleanUp() = Unit
    }

    fun read(values: Preferences): IrlSettings {
        val bedtimeStart = values[bedtimeStartMinutes]?.coerceIn(0, 1_439) ?: DEFAULT_BEDTIME_START_MINUTES
        val bedtimeEnd = values[bedtimeEndMinutes]?.coerceIn(0, 1_439) ?: DEFAULT_BEDTIME_END_MINUTES
        val hasBedtimeWindow = bedtimeStart != bedtimeEnd
        return IrlSettings(
            dailyGoalMinutes = values[goal] ?: DEFAULT_GOAL_MINUTES,
            unstableGoalDates = values[unstableGoalDates].orEmpty(),
            notificationPersonality = enumOrDefault(values[personality], NotificationPersonality.CASUAL),
            chaoticIntensity = enumOrDefault(values[intensity], ChaoticIntensity.UNHINGED),
            loopAwareness = values[loops] ?: true,
            monitoringEnabled = values[monitoring] ?: true,
            overallAwarenessEnabled = values[overall] ?: true,
            appAwarenessEnabled = values[app] ?: true,
            mutedAppPackages = values[mutedApps].orEmpty(),
            socialAppPackages = values[socialApps].orEmpty(),
            socialAppSelectionInitialized = values[socialAppsInitialized] ?: false,
            notificationImagesEnabled = values[images] ?: true,
            taskFollowUpsEnabled = values[followUps] ?: true,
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
            dailyRecapEnabled = values[dailyRecapEnabled] ?: true,
            momentsEnabled = values[momentsEnabled] ?: true,
            twilightEnabled = values[twilightEnabled] ?: false,
            irisEnabled = values[irisEnabled] ?: false,
            duskIconEnabled = values[duskIconEnabled] ?: false,
            excludedPackages = values[excluded].orEmpty(),
            exclusionRevision = values[exclusionRevision] ?: 0,
            exclusionsChangedAt = values[changedAt],
            activeSpaceId = IrlSpace.fromId(values[activeSpaceId]).id,
            activeSpaceStartedAt = values[activeSpaceStartedAt],
            activeSpaceAnchorId = values[activeSpaceAnchorId],
            activeAnchorTaskId = values[activeAnchorTaskId],
            radarHoppingEnabled = values[radarHoppingEnabled] ?: true,
            radarEmptyPickupEnabled = values[radarEmptyPickupEnabled] ?: true,
            radarScrollBoutEnabled = values[radarScrollBoutEnabled] ?: true,
            radarBedtimeEnabled = hasBedtimeWindow && (values[radarBedtimeEnabled] ?: true),
            bedtimeStartMinutes = bedtimeStart,
            bedtimeEndMinutes = bedtimeEnd,
            unlockedRioMilestones = values[unlockedRioMilestones].orEmpty(),
            selectedRioCosmetic = values[selectedRioCosmetic]?.takeIf { it.isNotBlank() } ?: "classic",
            phoneGateEnabled = values[phoneGateEnabled] ?: true,
            reelsCounterEnabled = values[reelsCounterEnabled] ?: true,
            reelsDailyLimit = (values[reelsDailyLimit] ?: 20).coerceIn(0, 500),
            reelsAppPackages = values[reelsAppPackages] ?: ReelsTargetPackages.toSet(),
            primaryGoal = values[primaryGoal].orEmpty().take(64),
        )
    }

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
        val normalizedSpaceId = IrlSpace.fromId(settings.activeSpaceId).id
        values[activeSpaceId] = normalizedSpaceId
        values.setOptional(activeSpaceStartedAt, settings.activeSpaceStartedAt)
        values.setOptional(activeSpaceAnchorId, settings.activeSpaceAnchorId?.takeIf { it.isNotBlank() })
        values.setOptional(activeAnchorTaskId, settings.activeAnchorTaskId?.takeIf { it.isNotBlank() })
        values[radarHoppingEnabled] = settings.radarHoppingEnabled
        values[radarEmptyPickupEnabled] = settings.radarEmptyPickupEnabled
        values[radarScrollBoutEnabled] = settings.radarScrollBoutEnabled
        val cleanStart = settings.bedtimeStartMinutes?.coerceIn(0, 1_439)
        val cleanEnd = settings.bedtimeEndMinutes?.coerceIn(0, 1_439)
        values.setOptional(bedtimeStartMinutes, cleanStart)
        values.setOptional(bedtimeEndMinutes, cleanEnd)
        values[radarBedtimeEnabled] = cleanStart != null && cleanEnd != null && settings.radarBedtimeEnabled
        values[unlockedRioMilestones] = settings.unlockedRioMilestones
        values[selectedRioCosmetic] = settings.selectedRioCosmetic.trim().ifBlank { "classic" }
        values[phoneGateEnabled] = settings.phoneGateEnabled
        values[reelsCounterEnabled] = settings.reelsCounterEnabled
        values[reelsDailyLimit] = settings.reelsDailyLimit.coerceIn(0, 500)
        values[reelsAppPackages] = settings.reelsAppPackages
        values[primaryGoal] = settings.primaryGoal.trim().take(64)
        values[allFeaturesOnV1Done] = true
        values[polishDefaultsV1Done] = true
    }

    private fun <T> MutablePreferences.setOptional(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
