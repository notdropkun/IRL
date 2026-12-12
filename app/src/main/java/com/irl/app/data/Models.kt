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

enum class RewardTransactionType { WEEKLY_AWARD, COSMETIC_UNLOCK }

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

data class RewardState(
    val balanceXp: Int = 0,
    val evaluations: List<WeeklyEvaluation> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val unlocked: List<UnlockedReward> = emptyList(),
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
enum class PhoneIntention(val label: String) {
    NONE("None"), MESSAGES("Replying to messages"), STUDY("Studying"), ENTERTAINMENT("Entertainment"),
    LOOKUP("Looking something up"), TASK("Completing a task"),
}

data class IrlSettings(
    val dailyGoalMinutes: Int = 180,
    val unstableGoalDates: Set<String> = emptySet(),
    val notificationPersonality: NotificationPersonality = NotificationPersonality.CASUAL,
    val chaoticIntensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
    val loopAwareness: Boolean = false,
    val intention: PhoneIntention = PhoneIntention.NONE,
    val intentionStartedAt: Long = 0,
    val monitoringEnabled: Boolean = true,
    val overallAwarenessEnabled: Boolean = true,
    val appAwarenessEnabled: Boolean = true,
    val mutedAppPackages: Set<String> = emptySet(),
    val socialAppPackages: Set<String> = emptySet(),
    val socialAppSelectionInitialized: Boolean = false,
    val notificationImagesEnabled: Boolean = false,
    val taskFollowUpsEnabled: Boolean = false,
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
    val dailyRecapEnabled: Boolean = false,
    val momentsEnabled: Boolean = false,
    val twilightEnabled: Boolean = false,
    val irisEnabled: Boolean = false,
    val duskIconEnabled: Boolean = false,
    val excludedPackages: Set<String> = emptySet(),
    val exclusionRevision: Long = 0,
    val exclusionsChangedAt: Long? = null,
)
