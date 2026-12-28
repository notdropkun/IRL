package com.irl.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_usage")
data class DailyUsage(
    @PrimaryKey val date: String,
    val totalMillis: Long,
    val eligibleMillis: Long,
    val isComplete: Boolean,
    val reconciledAt: Long,
    val zoneId: String,
    val goalMinutes: Int? = null,
    val exclusionRevision: Long = 0,
)

enum class TaskStatus { DRAFT, ACTIVE, ELAPSED, COMPLETED, CANCELLED, PAUSED }

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey val id: String,
    val title: String,
    val durationMinutes: Int?,
    val createdAt: Long,
    val startedAt: Long?,
    val dueAt: Long?,
    val status: TaskStatus,
    val completedAt: Long? = null,
    val dismissedAt: Long? = null,
    val followUpSentAt: Long? = null,
    val pausedRemainingMillis: Long? = null,
)

@Entity(tableName = "weekly_evaluations")
data class WeeklyEvaluation(
    @PrimaryKey val periodStart: String,
    val periodEnd: String,
    val previousMillis: Long?,
    val currentMillis: Long?,
    val reductionPercent: Double?,
    val reclaimedMillis: Long?,
    val isValid: Boolean,
    val xpAwarded: Int,
    val achievementId: String?,
    val zoneId: String? = null,
    val exclusionRevision: Long? = null,
    val maintainedGoal: Boolean = false,
    val rankGoalPointAwarded: Boolean? = null,
)

enum class RewardTransactionType { WEEKLY_AWARD, COSMETIC_UNLOCK, DISCIPLINE_PENALTY }

@Entity(tableName = "reward_transactions")
data class RewardTransaction(
    @PrimaryKey val id: String,
    val xpDelta: Int,
    val type: RewardTransactionType,
    val relatedId: String,
    val timestamp: Long,
)

@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey val id: String,
    val unlockedAt: Long,
    val periodStart: String,
)

@Entity(tableName = "unlocked_rewards")
data class UnlockedReward(
    @PrimaryKey val id: String,
    val unlockedAt: Long,
)

enum class AnchorTriggerKind { QR_IRL, NFC_NDEF, SHORTCUT }

@Entity(tableName = "world_anchors")
data class WorldAnchor(
    @PrimaryKey val id: String,
    val label: String,
    val triggerKind: AnchorTriggerKind,
    val spaceId: String,
    val taskTitle: String = "",
    val durationMinutes: Int = 25,
    val createdAt: Long,
    val lastTriggeredAt: Long = 0L,
    val triggerCount: Int = 0,
)

@Entity(
    tableName = "hourly_rhythm",
    primaryKeys = ["date", "hour", "zoneId", "exclusionRevision"],
)
data class HourlyRhythm(
    val date: String,
    val hour: Int,
    val zoneId: String,
    val exclusionRevision: Long,
    val activeMillis: Long,
    val eligibleMillis: Long,
    val emptyPickupCount: Int,
    val scrollBoutCount: Int,
    val hopCount: Int,
    val longestSocialStreakMillis: Long,
    val reconciledAt: Long,
)

@Entity(tableName = "awareness_feedback")
data class AwarenessFeedback(
    @PrimaryKey val id: String,
    val patternKind: String,
    val variantKey: String,
    val helpful: Int,
    val createdAt: Long,
)

enum class IrlSpace(
    val id: String,
    val label: String,
    val defaultDurationMinutes: Int,
) {
    DEFAULT("default", "Default", 15),
    DEEP_FOCUS("deep_focus", "Deep Focus", 30),
    STUDY("study", "Learning", 25),
    WIND_DOWN("wind_down", "Wind Down", 15);

    companion object {
        fun fromId(id: String?): IrlSpace = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

val ReelsTargetPackages: List<String> = listOf(
    "com.instagram.android",
    "com.google.android.youtube",
    "com.facebook.katana",
    "com.snapchat.android",
)

data class RewardState(
    val balanceXp: Int = 0,
    val evaluations: List<WeeklyEvaluation> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val unlocked: List<UnlockedReward> = emptyList(),
    val penaltyXp: Int = 0,
)

enum class Appearance { SYSTEM, LIGHT, DARK }
internal enum class LauncherStyle(val alias: String) {
    MINT("DefaultLauncher"), CHARCOAL("AlternateLauncher"), DUSK("DuskLauncher");
    companion object {
        fun from(settings: IrlSettings) = when {
            settings.duskIconEnabled -> DUSK
            settings.alternateIconEnabled -> CHARCOAL
            else -> MINT
        }
    }
}
enum class NotificationPersonality { CHAOTIC, CASUAL, MINIMAL, COZY }
enum class ChaoticIntensity(val label: String) { MILD("Mild"), UNHINGED("Unhinged"), MENACE("Menace") }

data class IrlSettings(
    val dailyGoalMinutes: Int = 240,
    val unstableGoalDates: Set<String> = emptySet(),
    val notificationPersonality: NotificationPersonality = NotificationPersonality.CASUAL,
    val chaoticIntensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
    val loopAwareness: Boolean = true,
    val monitoringEnabled: Boolean = true,
    val overallAwarenessEnabled: Boolean = true,
    val appAwarenessEnabled: Boolean = true,
    val mutedAppPackages: Set<String> = emptySet(),
    val socialAppPackages: Set<String> = emptySet(),
    val socialAppSelectionInitialized: Boolean = false,
    val notificationImagesEnabled: Boolean = true,
    val taskFollowUpsEnabled: Boolean = true,
    val taskFollowUpMinutes: Int = 10,
    val weeklyCelebrationsEnabled: Boolean = true,
    val appearance: Appearance = Appearance.DARK,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val mascotVoiceMuted: Boolean = false,
    val mascotName: String = "",
    val soundEffectsEnabled: Boolean = true,
    val hideComparisons: Boolean = false,
    val onboardingComplete: Boolean = false,
    val trackingSince: Long? = null,
    val glassThemeEnabled: Boolean = false,
    val alternateIconEnabled: Boolean = false,
    val dailyRecapEnabled: Boolean = true,
    val momentsEnabled: Boolean = true,
    val twilightEnabled: Boolean = false,
    val irisEnabled: Boolean = false,
    val duskIconEnabled: Boolean = false,
    val excludedPackages: Set<String> = emptySet(),
    val exclusionRevision: Long = 0,
    val exclusionsChangedAt: Long? = null,
    val activeSpaceId: String = IrlSpace.DEFAULT.id,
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
