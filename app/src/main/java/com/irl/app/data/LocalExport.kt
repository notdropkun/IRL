package com.irl.app.data

import org.json.JSONArray
import org.json.JSONObject

internal object LocalExport {
    fun encode(
        now: Long,
        settings: IrlSettings,
        usage: List<DailyUsage>,
        tasks: List<Task>,
        rewards: RewardState,
        transactions: List<RewardTransaction>,
    ): String = json(
        "schemaVersion" to 2,
        "exportedAt" to now,
        "settings" to settingsJson(settings),
        "dailyUsage" to JSONArray(usage.map { day ->
            json(
                "date" to day.date, "totalMillis" to day.totalMillis, "eligibleMillis" to day.eligibleMillis,
                "complete" to day.isComplete, "reconciledAt" to day.reconciledAt, "zoneId" to day.zoneId,
                "goalMinutes" to day.goalMinutes, "exclusionRevision" to day.exclusionRevision,
            )
        }),
        "tasks" to JSONArray(tasks.map { task ->
            json(
                "id" to task.id, "title" to task.title, "durationMinutes" to task.durationMinutes,
                "createdAt" to task.createdAt, "startedAt" to task.startedAt, "dueAt" to task.dueAt,
                "status" to task.status.name, "completedAt" to task.completedAt,
                "pausedRemainingMillis" to task.pausedRemainingMillis,
                "dismissedAt" to task.dismissedAt, "followUpSentAt" to task.followUpSentAt,
            )
        }),
        "balanceXp" to rewards.balanceXp,
        "weeklyEvaluations" to JSONArray(rewards.evaluations.map { week ->
            json(
                "periodStart" to week.periodStart, "periodEnd" to week.periodEnd,
                "previousMillis" to week.previousMillis, "currentMillis" to week.currentMillis,
                "reductionPercent" to week.reductionPercent, "reclaimedMillis" to week.reclaimedMillis,
                "valid" to week.isValid, "xpAwarded" to week.xpAwarded, "achievementId" to week.achievementId,
                "zoneId" to week.zoneId, "exclusionRevision" to week.exclusionRevision, "maintainedGoal" to week.maintainedGoal,
                "rankGoalPointAwarded" to week.rankGoalPointAwarded,
            )
        }),
        "rewardTransactions" to JSONArray(transactions.map { tx ->
            json(
                "id" to tx.id, "xpDelta" to tx.xpDelta, "type" to tx.type.name,
                "relatedId" to tx.relatedId, "timestamp" to tx.timestamp,
            )
        }),
        "achievements" to JSONArray(rewards.achievements.map { achievement ->
            json("id" to achievement.id, "unlockedAt" to achievement.unlockedAt, "periodStart" to achievement.periodStart)
        }),
        "unlockedRewards" to JSONArray(rewards.unlocked.map { unlocked ->
            json("id" to unlocked.id, "unlockedAt" to unlocked.unlockedAt)
        }),
    ).toString(2)

    private fun settingsJson(settings: IrlSettings) = json(
        "dailyGoalMinutes" to settings.dailyGoalMinutes,
        "notificationPersonality" to settings.notificationPersonality.name,
        "chaoticIntensity" to settings.chaoticIntensity.name,
        "loopAwareness" to settings.loopAwareness,
        "intention" to settings.intention.name,
        "intentionStartedAt" to settings.intentionStartedAt,
        "monitoringEnabled" to settings.monitoringEnabled,
        "overallAwarenessEnabled" to settings.overallAwarenessEnabled,
        "appAwarenessEnabled" to settings.appAwarenessEnabled,
        "notificationImagesEnabled" to settings.notificationImagesEnabled,
        "taskFollowUpsEnabled" to settings.taskFollowUpsEnabled,
        "taskFollowUpMinutes" to settings.taskFollowUpMinutes,
        "weeklyCelebrationsEnabled" to settings.weeklyCelebrationsEnabled,
        "appearance" to settings.appearance.name,
        "hapticsEnabled" to settings.hapticsEnabled,
        "reducedMotion" to settings.reducedMotion,
        "mascotVoiceMuted" to settings.mascotVoiceMuted,
        "soundEffectsEnabled" to settings.soundEffectsEnabled,
        "mutedAppPackages" to settings.mutedAppPackages.sorted(),
        "socialAppPackages" to settings.socialAppPackages.sorted(),
        "hideComparisons" to settings.hideComparisons,
        "onboardingComplete" to settings.onboardingComplete,
        "trackingSince" to settings.trackingSince,
        "glassThemeEnabled" to settings.glassThemeEnabled,
        "alternateIconEnabled" to settings.alternateIconEnabled,
        "dailyRecapEnabled" to settings.dailyRecapEnabled,
        "momentsEnabled" to settings.momentsEnabled,
        "twilightEnabled" to settings.twilightEnabled,
        "irisEnabled" to settings.irisEnabled,
        "duskIconEnabled" to settings.duskIconEnabled,
        "excludedPackages" to JSONArray(settings.excludedPackages.sorted()),
        "exclusionRevision" to settings.exclusionRevision,
        "exclusionsChangedAt" to settings.exclusionsChangedAt,
    )

    private fun json(vararg fields: Pair<String, Any?>): JSONObject = JSONObject().apply {
        fields.forEach { (name, value) -> put(name, value ?: JSONObject.NULL) }
    }
}
