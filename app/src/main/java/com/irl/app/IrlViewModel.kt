package com.irl.app

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.irl.app.data.Appearance
import com.irl.app.data.IrlSettings
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardCatalog
import com.irl.app.data.RankRules
import com.irl.app.data.RewardState
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import com.irl.app.platform.AndroidAccess
import com.irl.app.ui.IrlAction
import com.irl.app.ui.IrlUiState
import com.irl.app.ui.UiApp
import com.irl.app.ui.UiCosmetic
import com.irl.app.ui.UiInterval
import com.irl.app.ui.UiPermissions
import com.irl.app.ui.UiRewards
import com.irl.app.ui.UiSettings
import com.irl.app.ui.UiTask
import com.irl.app.ui.UiTaskStatus
import com.irl.app.ui.UiToggle
import com.irl.app.ui.UiUsageDay
import com.irl.app.ui.UiWeeklyRecap
import com.irl.app.ui.UiMascotEvent
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IrlViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as IrlApplication
    private val repository = app.repository
    private val platform = app.platform
    private val access = AndroidAccess(app)
    private val screen = MutableStateFlow(IrlUiState(appVersion = BuildConfig.VERSION_NAME))
    private var refreshJob: Job? = null
    private var refreshRequested = false
    var notificationPromptAttempted = false

    init {
        // Events are never replayed; this collector only exposes cues produced while this app
        // process is alive. Compose remains responsible for route, mute and foreground checks.
        viewModelScope.launch {
            platform.mascotEvents.collect { event ->
                if (event.expiresAtMillis <= System.currentTimeMillis()) return@collect
                val uiEvent = UiMascotEvent(event.dialogueId, event.emittedAtMillis, event.expiresAtMillis)
                screen.update { it.copy(latestMascotEvent = uiEvent) }
                viewModelScope.launch {
                    delay((event.expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0L))
                    screen.update {
                        if (it.latestMascotEvent == uiEvent) it.copy(latestMascotEvent = null) else it
                    }
                }
            }
        }
    }

    private val displayConfiguration = VariantFeatures.displayConfiguration(app, repository.settings, repository.rewards)

    val state = combine(
        displayConfiguration, repository.tasks, repository.dailyUsage, screen,
    ) { (settings, rewards), tasks, usage, transient ->
        transient.copy(
            ready = true,
            settings = settings.toUi(rewards),
            tasks = tasks.map(Task::toUi),
            days = usage.mapNotNull {
                val date = LocalDate.parse(it.date)
                if (date == transient.today && it.zoneId != transient.zoneId) return@mapNotNull null
                UiUsageDay(date, it.totalMillis, it.eligibleMillis, it.isComplete, it.zoneId)
            },
            rewards = rewards.toUi(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), screen.value)

    fun refresh() {
        val zone = ZoneId.systemDefault()
        screen.update { it.copy(permissions = currentPermissions(), today = LocalDate.now(zone), zoneId = zone.id) }
        refreshRequested = true
        if (refreshJob?.isActive == true) return
        refreshJob = perform {
            do {
                refreshRequested = false
                platform.reconcile()
            } while (refreshRequested)
        }
    }

    fun accept(action: IrlAction) {
        perform {
            when (action) {
                IrlAction.FinishOnboarding -> {
                    saveSettings { it.copy(onboardingComplete = true) }
                    screen.update { it.copy(resetCompleted = false) }
                }
                IrlAction.LoadEligibleApps -> loadEligibleApps()
                IrlAction.DeleteData -> {
                    platform.resetLocalData()
                    VariantFeatures.reset(app)
                    app.getSharedPreferences("mascot_greetings", android.content.Context.MODE_PRIVATE).edit().clear().apply()
                    app.getSharedPreferences(com.irl.app.ui.RANKED_CELEBRATION_PREFS, android.content.Context.MODE_PRIVATE)
                        .edit().clear().apply()
                    notificationPromptAttempted = false
                    screen.update { it.copy(message = null, eligibleApps = emptyList(), resetCompleted = true) }
                }
                IrlAction.DismissMessage -> screen.update { it.copy(message = null) }
                is IrlAction.CreateTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_CREATED) {
                    repository.createTask(action.title, action.durationMinutes) != null
                }
                is IrlAction.StartDraft -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_STARTED) {
                    repository.startDraft(action.id, action.durationMinutes) != null
                }
                is IrlAction.EditTask -> updateTask {
                    repository.editTask(action.id, action.title, action.durationMinutes) != null
                }
                is IrlAction.ExtendTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_EXTENDED) {
                    repository.extendTask(action.id, action.minutes) != null
                }
                is IrlAction.CompleteTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_COMPLETED) { repository.completeTask(action.id) != null }
                is IrlAction.CancelTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_CANCELLED) { repository.cancelTask(action.id) != null }
                is IrlAction.PauseTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_PAUSED) { repository.pauseTask(action.id) != null }
                is IrlAction.ResumeTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_RESUMED) { repository.resumeTask(action.id) != null }
                is IrlAction.DeleteTask -> updateTask(com.irl.app.platform.MascotDialogueIds.TASK_DELETED) { repository.deleteTask(action.id) }
                is IrlAction.Toggle -> toggle(action.setting, action.enabled)
                is IrlAction.SetInterval -> saveSettings { it.withInterval(action.type, action.minutes) }
                is IrlAction.SetMascotName -> saveSettings { it.copy(mascotName = action.name.orEmpty().trim().take(24)) }
                is IrlAction.SetAppearance -> {
                    val appearance = Appearance.valueOf(action.appearance.uppercase(Locale.ROOT))
                    if (!VariantFeatures.setAppearance(app, appearance)) saveSettings { it.copy(appearance = appearance) }
                }
                is IrlAction.SetPersonality -> {
                    val choice = NotificationPersonality.valueOf(action.personality.uppercase(Locale.ROOT))
                    if (!VariantFeatures.setTone(app, choice)) saveSettings { it.copy(notificationPersonality = choice) }
                }
                is IrlAction.SetIntensity -> if (!VariantFeatures.setIntensity(app, action.intensity)) {
                    saveSettings { it.copy(chaoticIntensity = action.intensity) }
                }
                is IrlAction.SetLoopAwareness -> saveSettings { it.copy(loopAwareness = action.enabled) }
                is IrlAction.SetIntention -> saveSettings {
                    it.copy(intention = action.intention, intentionStartedAt = System.currentTimeMillis())
                }
                is IrlAction.SetExclusion -> saveSettings {
                    val packages = if (action.excluded) it.excludedPackages + action.packageName
                    else it.excludedPackages - action.packageName
                    it.copy(excludedPackages = packages)
                }
                is IrlAction.SetMutedApp -> saveSettings {
                    it.copy(mutedAppPackages = it.mutedAppPackages.withSelection(action.packageName, action.muted))
                }
                is IrlAction.SetSocialApp -> {
                    val suggestions = if (repository.settingsSnapshot().socialAppSelectionInitialized) emptySet()
                    else withContext(Dispatchers.IO) {
                        platform.installedApps().filter { it.suggestedSocial }.mapTo(mutableSetOf()) { it.packageName }
                    }
                    saveSettings {
                        val selected = if (it.socialAppSelectionInitialized) it.socialAppPackages else suggestions
                        it.copy(socialAppPackages = selected.withSelection(action.packageName, action.selected),
                            socialAppSelectionInitialized = true)
                    }
                }
                is IrlAction.UnlockReward -> {
                    val redeemed = VariantFeatures.redeem(app, action.id) ?: repository.redeemReward(action.id)
                    if (redeemed) showMessage("Reward unlocked")
                    else showMessage("This reward is unavailable with your current XP.")
                }
                IrlAction.OpenUsageAccess, IrlAction.RequestNotifications, IrlAction.OpenBatterySettings,
                IrlAction.OpenAlarmSettings, IrlAction.ExportData -> Unit
            }
        }
    }

    fun exportTo(uri: Uri) {
        perform {
            val json = repository.exportJson()
            withContext(Dispatchers.IO) {
                val stream = app.contentResolver.openOutputStream(uri) ?: throw IOException()
                stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
            }
            showMessage("IRL data exported")
        }
    }

    fun showMessage(message: String) {
        screen.update { it.copy(message = message) }
    }

    fun openTasks() {
        screen.update { it.copy(taskNavigationRequest = it.taskNavigationRequest + 1) }
    }

    fun openNewTask() {
        screen.update {
            it.copy(
                taskNavigationRequest = it.taskNavigationRequest + 1,
                newTaskRequest = it.newTaskRequest + 1,
            )
        }
    }

    fun openReclaimedWidget() {
        perform {
            val settings = repository.settingsSnapshot()
            if (!settings.onboardingComplete) return@perform
            val caption = when {
                !access.hasUsageAccess() -> "permission_usage_declined"
                settings.hideComparisons -> null
                repository.widgetWeek(LocalDate.now())?.let {
                    it.isValid && it.previousMillis != null && it.reclaimedMillis != null
                } == true -> "widget_updated"
                else -> "widget_no_baseline"
            }
            screen.update { it.copy(widgetNavigationRequest = it.widgetNavigationRequest + 1, widgetCaption = caption) }
        }
    }

    private fun perform(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (_: IOException) {
            showMessage("IRL could not read or save data. Please try again.")
        } catch (_: SecurityException) {
            screen.update { it.copy(permissions = currentPermissions()) }
            showMessage("Android restricted this action.")
        }
    }

    private fun currentPermissions() = UiPermissions(
        usageGranted = access.hasUsageAccess(),
        notificationsGranted = access.canNotify(),
        batteryRestricted = access.isBatteryRestricted(),
        preciseRemindersAvailable = access.hasExactAlarms(),
        preciseRemindersConfigurable = Build.VERSION.SDK_INT >= 31,
    )

    private suspend fun updateTask(dialogueId: String? = null, mutation: suspend () -> Boolean) {
        if (mutation()) {
            platform.refreshTaskNotifications()
            dialogueId?.let(platform::publishMascotEvent)
        }
        else showMessage("This task could not be updated. Check the title, duration, or current status.")
    }

    private suspend fun saveSettings(transform: (IrlSettings) -> IrlSettings) {
        repository.updateSettings(transform)
        refresh()
    }

    private suspend fun toggle(setting: UiToggle, enabled: Boolean) {
        if (VariantFeatures.setToggle(app, setting, enabled)) return
        saveSettings {
            when (setting) {
                UiToggle.Monitoring -> it.copy(monitoringEnabled = enabled)
                UiToggle.Comparisons -> it.copy(hideComparisons = !enabled)
                UiToggle.OverallAwareness -> it.copy(overallAwarenessEnabled = enabled)
                UiToggle.AppAwareness -> it.copy(appAwarenessEnabled = enabled)
                UiToggle.NotificationImages -> it.copy(notificationImagesEnabled = enabled)
                UiToggle.FollowUps -> it.copy(taskFollowUpsEnabled = enabled)
                UiToggle.WeeklyCelebrations -> it.copy(weeklyCelebrationsEnabled = enabled)
                UiToggle.Haptics -> it.copy(hapticsEnabled = enabled)
                UiToggle.ReducedMotion -> it.copy(reducedMotion = enabled)
                UiToggle.MascotVoice -> it.copy(mascotVoiceMuted = !enabled)
                UiToggle.SoundEffects -> it.copy(soundEffectsEnabled = enabled)
                UiToggle.GlassTheme -> it.copy(glassThemeEnabled = enabled, twilightEnabled = !enabled && it.twilightEnabled)
                UiToggle.AlternateIcon -> it.copy(alternateIconEnabled = enabled, duskIconEnabled = !enabled && it.duskIconEnabled)
                UiToggle.DailyRecap -> it.copy(dailyRecapEnabled = enabled)
                UiToggle.Moments -> it.copy(momentsEnabled = enabled)
                UiToggle.Twilight -> it.copy(twilightEnabled = enabled, glassThemeEnabled = !enabled && it.glassThemeEnabled)
                UiToggle.Iris -> it.copy(irisEnabled = enabled)
                UiToggle.DuskIcon -> it.copy(duskIconEnabled = enabled, alternateIconEnabled = !enabled && it.alternateIconEnabled)
            }
        }
    }

    private suspend fun loadEligibleApps() {
        val installed = withContext(Dispatchers.IO) { platform.installedApps() }
        if (!repository.settingsSnapshot().socialAppSelectionInitialized && installed.isNotEmpty()) {
            repository.updateSettings {
                if (it.socialAppSelectionInitialized) it else it.copy(
                    socialAppPackages = installed.filter { candidate -> candidate.suggestedSocial }
                        .mapTo(mutableSetOf()) { candidate -> candidate.packageName },
                    socialAppSelectionInitialized = true,
                )
            }
        }
        screen.update { it.copy(eligibleApps = installed.map { app -> UiApp(app.packageName, app.label) }) }
    }

}

private fun Set<String>.withSelection(packageName: String, enabled: Boolean): Set<String> =
    if (enabled) this + packageName else this - packageName

private fun Task.toUi() = UiTask(
    id, title, durationMinutes ?: 15, dueAt,
    when (status) {
        TaskStatus.DRAFT -> UiTaskStatus.Draft
        TaskStatus.ACTIVE -> UiTaskStatus.Active
        TaskStatus.ELAPSED -> UiTaskStatus.Elapsed
        TaskStatus.COMPLETED -> UiTaskStatus.Completed
        TaskStatus.CANCELLED -> UiTaskStatus.Cancelled
        TaskStatus.PAUSED -> UiTaskStatus.Paused
    },
    completedAt, pausedRemainingMillis,
)

private fun IrlSettings.withInterval(type: UiInterval, minutes: Int) = when (type) {
    UiInterval.Goal -> copy(dailyGoalMinutes = minutes)
    UiInterval.FollowUp -> copy(taskFollowUpMinutes = minutes)
}

private fun IrlSettings.toUi(rewards: RewardState) = UiSettings(
    onboarded = onboardingComplete,
    goalMinutes = dailyGoalMinutes,
    monitorEnabled = monitoringEnabled,
    comparisonsEnabled = !hideComparisons,
    overallAwarenessEnabled = overallAwarenessEnabled,
    appAwarenessEnabled = appAwarenessEnabled,
    personality = notificationPersonality.name.titleCase(),
    chaoticIntensity = chaoticIntensity,
    loopAwareness = loopAwareness,
    intention = intention.takeIf { System.currentTimeMillis() - intentionStartedAt in 0..7_200_000L }
        ?: com.irl.app.data.PhoneIntention.NONE,
    personalities = listOf("Chaotic", "Casual", "Minimal") +
        if (rewards.unlocked.any { it.id == "cozy_personality" }) listOf("Cozy") else emptyList(),
    notificationImagesEnabled = notificationImagesEnabled,
    followUpEnabled = taskFollowUpsEnabled,
    followUpMinutes = taskFollowUpMinutes,
    weeklyCelebrationEnabled = weeklyCelebrationsEnabled,
    appearance = appearance.name.titleCase(),
    hapticsEnabled = hapticsEnabled,
    reducedMotion = reducedMotion,
    mascotVoiceMuted = mascotVoiceMuted,
    mascotName = mascotName,
    soundEffectsEnabled = soundEffectsEnabled,
    cosmeticThemeEnabled = glassThemeEnabled,
    alternateIconEnabled = alternateIconEnabled,
    dailyRecapEnabled = dailyRecapEnabled,
    momentsEnabled = momentsEnabled,
    twilightEnabled = twilightEnabled,
    irisEnabled = irisEnabled,
    duskIconEnabled = duskIconEnabled,
    excludedPackages = excludedPackages,
    mutedAppPackages = mutedAppPackages,
    socialAppPackages = socialAppPackages,
)

private fun RewardState.toUi(): UiRewards {
    val redeemedIds = unlocked.map { it.id }.toSet()
    val rank = RankRules.summarize(evaluations)
    return UiRewards(
        balance = balanceXp,
        rank = com.irl.app.ui.UiRankProgress(
            points = rank.points,
            goalWeeks = rank.goalWeeks,
            improvementWeeks = rank.improvementWeeks,
            tierName = rank.tier.name,
            emblem = rank.tier.emblem,
            tierColor = rank.tier.color,
            nextTierName = rank.nextTier?.name,
            pointsToNext = rank.pointsToNext,
        ),
        recaps = evaluations.map {
            UiWeeklyRecap(
                LocalDate.parse(it.periodStart), it.isValid, it.reclaimedMillis ?: 0L,
                it.reductionPercent, it.xpAwarded, it.achievementId?.let(RewardCatalog::achievementTitle),
            )
        },
        achievements = achievements.map { RewardCatalog.achievementTitle(it.id) },
        cosmetics = RewardCatalog.items.map {
            val description = when (it.id) {
                "meme_pack" -> "Add more reaction art to reminders."
                "glass_theme" -> "Add a new mint glass finish."
                "alternate_icon" -> "Switch to a charcoal launcher icon."
                "cozy_personality" -> "A warmer voice for reminders."
                "twilight_glass" -> "Tint glass surfaces with evening violet."
                "iris_palette" -> "Use iris accents on controls and progress rings."
                "dusk_icon" -> "Give the launcher icon a twilight finish."
                else -> ""
            }
            UiCosmetic(it.id, it.title, description, it.priceXp, it.id in redeemedIds)
        },
    )
}

private fun String.titleCase() = lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
