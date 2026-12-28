package com.irl.app.ui

import java.time.LocalDate
import java.time.ZoneId
import com.irl.app.data.AnchorTriggerKind
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.DailyXpSummary
import com.irl.app.data.IrlSpace
import com.irl.app.data.ReelsTargetPackages

data class IrlUiState(
    val ready: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val zoneId: String = ZoneId.systemDefault().id,
    val days: List<UiUsageDay> = emptyList(),
    val tasks: List<UiTask> = emptyList(),
    val anchors: List<UiAnchor> = emptyList(),
    val anchorUndo: UiAnchorUndo? = null,
    val hourlyRhythm: List<UiHourlyRhythm> = emptyList(),
    val settings: UiSettings = UiSettings(),
    val permissions: UiPermissions = UiPermissions(),
    val rewards: UiRewards = UiRewards(),
    val eligibleApps: List<UiApp> = emptyList(),
    val todayReels: Int = 0,
    val todayReelsBonus: Int = 0,
    val todayReelsDegraded: Boolean = false,
    val reelsUsesRemaining: Int = 5,
    val reelsDailyUsesGrant: Int = 5,
    val dailyXp: DailyXpSummary = DailyXpSummary(),
    val activeGate: UiActiveGate? = null,
    val appVersion: String = "",
    val message: String? = null,
    val taskNavigationRequest: Int = 0,
    val newTaskRequest: Int = 0,
    val spaceNavigationRequest: Int = 0,
    val scanQrRequest: Int = 0,
    val widgetNavigationRequest: Int = 0,
    val widgetCaption: String? = null,
    val settingsNavigationRequest: Int = 0,
    val resetCompleted: Boolean = false,
    val fatalError: UiError? = null,
    /** Latest optional foreground mascot cue; ignore it after [MascotEvent.expiresAtMillis]. */
    val latestMascotEvent: UiMascotEvent? = null,
)

data class UiError(
    val title: String,
    val summary: String,
    val details: String = "",
)

data class UiAnchor(
    val id: String,
    val label: String,
    val triggerKind: AnchorTriggerKind,
    val space: IrlSpace,
    val taskTitle: String,
    val durationMinutes: Int,
    val triggerCount: Int,
    val lastTriggeredAt: Long,
)

data class UiAnchorUndo(
    val id: String,
    val anchorLabel: String,
    val expiresAtMillis: Long,
)

data class UiHourlyRhythm(
    val date: String,
    val hour: Int,
    val zoneId: String,
    val activeMillis: Long,
    val eligibleMillis: Long,
    val emptyPickupCount: Int,
    val scrollBoutCount: Int,
    val hopCount: Int,
    val longestSocialStreakMillis: Long,
)

data class UiMascotEvent(val dialogueId: String, val emittedAtMillis: Long, val expiresAtMillis: Long)

data class UiActiveGate(
    val id: Long,
    val topic: String,
    val topicLabel: String,
    val reason: String,
    val startedAt: Long,
    val endsAt: Long,
    val phase: String,
    val extraMinutes: Int,
)

data class UiUsageDay(
    val date: LocalDate,
    val totalMillis: Long,
    val eligibleMillis: Long,
    val complete: Boolean,
    val zoneId: String? = null,
)

enum class UiTaskStatus { Draft, Active, Elapsed, Completed, Cancelled, Paused }

data class UiTask(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val dueAtMillis: Long?,
    val status: UiTaskStatus,
    val finishedAtMillis: Long? = null,
    val pausedRemainingMillis: Long? = null,
)

data class UiSettings(
    val onboarded: Boolean = false,
    val goalMinutes: Int = 240,
    val monitorEnabled: Boolean = true,
    val comparisonsEnabled: Boolean = true,
    val overallAwarenessEnabled: Boolean = true,
    val appAwarenessEnabled: Boolean = true,
    val personality: String = "Casual",
    val chaoticIntensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
    val loopAwareness: Boolean = true,
    val personalities: List<String> = listOf("Chaotic", "Casual", "Minimal"),
    val notificationImagesEnabled: Boolean = true,
    val followUpEnabled: Boolean = true,
    val followUpMinutes: Int = 10,
    val weeklyCelebrationEnabled: Boolean = true,
    val appearance: String = "Dark",
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val mascotVoiceMuted: Boolean = false,
    val mascotName: String = "",
    val soundEffectsEnabled: Boolean = true,
    val cosmeticThemeEnabled: Boolean = false,
    val alternateIconEnabled: Boolean = false,
    val dailyRecapEnabled: Boolean = true,
    val momentsEnabled: Boolean = true,
    val twilightEnabled: Boolean = false,
    val irisEnabled: Boolean = false,
    val duskIconEnabled: Boolean = false,
    val excludedPackages: Set<String> = emptySet(),
    val mutedAppPackages: Set<String> = emptySet(),
    val socialAppPackages: Set<String> = emptySet(),
    val activeSpace: IrlSpace = IrlSpace.DEFAULT,
    val activeSpaceStartedAt: Long? = null,
    val activeSpaceAnchorId: String? = null,
    val activeAnchorTaskId: String? = null,
    val radarHoppingEnabled: Boolean = true,
    val radarEmptyPickupEnabled: Boolean = true,
    val radarScrollBoutEnabled: Boolean = true,
    val radarBedtimeEnabled: Boolean = true,
    val bedtimeStartMinutes: Int? = 23 * 60 + 30,
    val bedtimeEndMinutes: Int? = 6 * 60 + 30,
    val unlockedRioMilestones: Set<String> = emptySet(),
    val selectedRioCosmetic: String = "classic",
    val phoneGateEnabled: Boolean = true,
    val reelsCounterEnabled: Boolean = true,
    val reelsDailyLimit: Int = 20,
    val reelsAppPackages: Set<String> = ReelsTargetPackages.toSet(),
    val primaryGoal: String = "",
)

data class UiPermissions(
    val usageGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val batteryRestricted: Boolean = false,
    val preciseRemindersAvailable: Boolean = false,
    val preciseRemindersConfigurable: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val overlayGranted: Boolean = false,
)

data class UiApp(val packageName: String, val label: String)

data class UiWeeklyRecap(
    val weekStart: LocalDate,
    val valid: Boolean,
    val reclaimedMillis: Long = 0L,
    val improvementPercent: Double? = null,
    val xpAwarded: Int = 0,
    val achievement: String? = null,
)

data class UiRankProgress(
    val points: Int = 0,
    val goalWeeks: Int = 0,
    val improvementWeeks: Int = 0,
    val tierName: String = "Bronze",
    val emblem: String = "I",
    val tierColor: Long = 0xFFD4A289,
    val nextTierName: String? = "Silver",
    val pointsToNext: Int = 5,
)

data class UiCosmetic(
    val id: String,
    val name: String,
    val description: String,
    val cost: Int,
    val unlocked: Boolean,
)

data class UiRewards(
    val balance: Int = 0,
    val penaltyXp: Int = 0,
    val rank: UiRankProgress = UiRankProgress(),
    val recaps: List<UiWeeklyRecap> = emptyList(),
    val achievements: List<String> = emptyList(),
    val cosmetics: List<UiCosmetic> = emptyList(),
)

enum class UiToggle {
    Monitoring,
    Comparisons,
    OverallAwareness,
    AppAwareness,
    NotificationImages,
    FollowUps,
    WeeklyCelebrations,
    Haptics,
    ReducedMotion,
    MascotVoice,
    SoundEffects,
    GlassTheme,
    AlternateIcon,
    DailyRecap,
    Moments,
    Twilight,
    Iris,
    DuskIcon,
    RadarHopping,
    RadarEmptyPickup,
    RadarScrollBout,
    RadarBedtime,
    PhoneGate,
    ReelsCounter,
}

enum class UiInterval { Goal, FollowUp }

sealed interface IrlAction {
    data object FinishOnboarding : IrlAction
    data object OpenUsageAccess : IrlAction
    data object RequestNotifications : IrlAction
    data object OpenBatterySettings : IrlAction
    data object OpenAlarmSettings : IrlAction
    data object OpenAccessibilitySettings : IrlAction
    data object OpenOverlaySettings : IrlAction
    data object LoadEligibleApps : IrlAction
    data object ExportData : IrlAction
    data object DeleteData : IrlAction
    data object DismissMessage : IrlAction
    data class CreateTask(val title: String, val durationMinutes: Int) : IrlAction
    data class StartDraft(val id: String, val durationMinutes: Int) : IrlAction
    data class EditTask(val id: String, val title: String, val durationMinutes: Int) : IrlAction
    data class ExtendTask(val id: String, val minutes: Int) : IrlAction
    data class CompleteTask(val id: String) : IrlAction
    data class PauseTask(val id: String) : IrlAction
    data class ResumeTask(val id: String) : IrlAction
    data class CancelTask(val id: String) : IrlAction
    data class DeleteTask(val id: String) : IrlAction
    data class Toggle(val setting: UiToggle, val enabled: Boolean) : IrlAction
    data class SetInterval(val type: UiInterval, val minutes: Int) : IrlAction
    data class SetMascotName(val name: String?) : IrlAction
    data class SetAppearance(val appearance: String) : IrlAction
    data class SetPersonality(val personality: String) : IrlAction
    data class SetIntensity(val intensity: ChaoticIntensity) : IrlAction
    data class SetLoopAwareness(val enabled: Boolean) : IrlAction
    data class SetExclusion(val packageName: String, val excluded: Boolean) : IrlAction
    data class SetMutedApp(val packageName: String, val muted: Boolean) : IrlAction
    data class SetSocialApp(val packageName: String, val selected: Boolean) : IrlAction
    data class UnlockReward(val id: String) : IrlAction
    data class SetSpace(val space: IrlSpace) : IrlAction
    data class SaveAnchor(
        val id: String? = null,
        val label: String,
        val triggerKind: AnchorTriggerKind,
        val space: IrlSpace,
        val taskTitle: String,
        val durationMinutes: Int,
    ) : IrlAction
    data class DeleteAnchor(val id: String) : IrlAction
    data class TriggerAnchor(val id: String) : IrlAction
    data class UndoAnchorToggle(val tokenId: String) : IrlAction
    data object DismissAnchorUndo : IrlAction
    data class SetBedtimeWindow(val startMinutes: Int?, val endMinutes: Int?) : IrlAction
    data class SelectRioCosmetic(val cosmeticId: String) : IrlAction
    data class SetReelsApp(val packageName: String, val selected: Boolean) : IrlAction
    data class SetReelsDailyLimit(val limit: Int) : IrlAction
    data class SetPrimaryGoal(val goal: String) : IrlAction
    data object ResetReelsCount : IrlAction
    data object EndPhoneGateSession : IrlAction
    data object DismissError : IrlAction
}
