package com.irl.app

import android.app.Application
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.irl.app.data.Appearance
import com.irl.app.data.DailyXpRules
import com.irl.app.data.HourlyRhythm
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardCatalog
import com.irl.app.data.RankRules
import com.irl.app.data.RewardState
import com.irl.app.data.RioCosmetic
import com.irl.app.data.RioMilestones
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import com.irl.app.data.WorldAnchor
import com.irl.app.platform.AnchorTriggerOutcome
import com.irl.app.platform.AnchorUndoToken
import com.irl.app.platform.AndroidAccess
import com.irl.app.platform.PhoneGateRules
import com.irl.app.platform.PhoneGateStore
import com.irl.app.platform.ReelsQuota
import com.irl.app.platform.ReelsStore
import com.irl.app.ui.IrlAction
import com.irl.app.ui.IrlUiState
import com.irl.app.ui.UiActiveGate
import com.irl.app.ui.UiAnchor
import com.irl.app.ui.UiAnchorUndo
import com.irl.app.ui.UiApp
import com.irl.app.ui.UiCosmetic
import com.irl.app.ui.UiError
import com.irl.app.ui.UiHourlyRhythm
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IrlViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as IrlApplication
    private val repository = app.repository
    private val platform = app.platform
    private val access = AndroidAccess(app)
    private val phoneGateStore = PhoneGateStore(app)
    private val reelsStore = ReelsStore(app)
    private val gateListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> syncGateAndReels() }
    private val reelsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> syncGateAndReels() }
    private val screen = MutableStateFlow(IrlUiState(appVersion = BuildConfig.VERSION_NAME))
    private var refreshJob: Job? = null
    private var refreshRequested = false
    var notificationPromptAttempted = false

    init {
        phoneGateStore.registerListener(gateListener)
        reelsStore.registerListener(reelsListener)
        syncGateAndReels()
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
    private val irl3Streams = combine(repository.anchors, repository.hourlyRhythm, platform.anchorUndo) { anchors, rhythm, undo ->
        Triple(anchors, rhythm, undo)
    }

    val state = combine(
        displayConfiguration, repository.tasks, repository.dailyUsage, irl3Streams, screen,
    ) { (settings, rewards), tasks, usage, (anchors, rhythm, undo), transient ->
        val filteredUsage = usage.filter {
            val date = LocalDate.parse(it.date)
            !(date == transient.today && it.zoneId != transient.zoneId)
        }
        val dailyXp = DailyXpRules.compute(filteredUsage, transient.today)
        transient.copy(
            ready = true,
            settings = settings.toUi(rewards),
            tasks = tasks.map(Task::toUi),
            anchors = anchors.map(WorldAnchor::toUi),
            anchorUndo = undo?.takeIf { it.expiresAtMillis > System.currentTimeMillis() }?.toUi(),
            hourlyRhythm = rhythm.map(HourlyRhythm::toUi),
            days = filteredUsage.map {
                UiUsageDay(LocalDate.parse(it.date), it.totalMillis, it.eligibleMillis, it.isComplete, it.zoneId)
            },
            dailyXp = dailyXp,
            rewards = rewards.toUi(dailyXp.allTimeNetXp),
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(
            screen.value.copy(
                ready = true,
                fatalError = error.toUiError("IRL could not load local data"),
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), screen.value)

    init {
        viewModelScope.launch {
            state.map { it.rewards.rank.tierName }.distinctUntilChanged().collect { tierName ->
                reelsStore.updateRankTier(tierName)
                syncGateAndReels()
            }
        }
    }

    fun refresh() {
        val zone = ZoneId.systemDefault()
        syncGateAndReels()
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
                    phoneGateStore.clear()
                    reelsStore.clear()
                    syncGateAndReels()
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
                is IrlAction.SetSpace -> {
                    saveSettings { current ->
                        val now = System.currentTimeMillis()
                        if (action.space == IrlSpace.DEFAULT) {
                            current.copy(
                                activeSpaceId = IrlSpace.DEFAULT.id,
                                activeSpaceStartedAt = null,
                                activeSpaceAnchorId = null,
                                activeAnchorTaskId = null,
                            )
                        } else {
                            current.copy(
                                activeSpaceId = action.space.id,
                                activeSpaceStartedAt = now,
                                activeSpaceAnchorId = null,
                                activeAnchorTaskId = null,
                            )
                        }
                    }
                    com.irl.app.platform.IrlTileService.requestRefresh(app)
                    val updatedSettings = repository.settingsSnapshot()
                    com.irl.app.platform.RitualShortcuts.sync(
                        app,
                        com.irl.app.data.LauncherStyle.from(updatedSettings),
                        action.space,
                        repository.widgetTask(),
                    )
                }
                is IrlAction.SaveAnchor -> {
                    val id = action.id ?: java.util.UUID.randomUUID().toString()
                    val saved = repository.saveAnchor(
                        WorldAnchor(
                            id = id,
                            label = action.label,
                            triggerKind = action.triggerKind,
                            spaceId = action.space.id,
                            taskTitle = action.taskTitle,
                            durationMinutes = action.durationMinutes,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    if (saved != null) showMessage("Anchor saved")
                    else showMessage("Enter an anchor name to save.")
                }
                is IrlAction.DeleteAnchor -> {
                    if (repository.deleteAnchor(action.id)) {
                        saveSettings { current ->
                            if (current.activeSpaceAnchorId == action.id) {
                                current.copy(activeSpaceAnchorId = null, activeAnchorTaskId = null)
                            } else current
                        }
                        showMessage("Anchor removed")
                    }
                }
                is IrlAction.TriggerAnchor -> {
                    when (val outcome = platform.triggerAnchor(action.id)) {
                        AnchorTriggerOutcome.UnknownAnchor -> showMessage("This anchor is no longer saved.")
                        is AnchorTriggerOutcome.Debounced -> showMessage("Wait a few seconds before scanning again.")
                        is AnchorTriggerOutcome.Activated -> showMessage("${outcome.space.label} active.")
                        is AnchorTriggerOutcome.ToggledOff -> Unit
                    }
                }
                is IrlAction.UndoAnchorToggle -> {
                    val activeToken = platform.anchorUndo.value
                    if (activeToken != null && activeToken.id == action.tokenId) {
                        if (platform.undoAnchorToggle(activeToken)) {
                            showMessage("Anchor restored")
                        } else {
                            showMessage("Undo window expired.")
                        }
                    }
                }
                IrlAction.DismissAnchorUndo -> platform.clearAnchorUndo()
                is IrlAction.SetBedtimeWindow -> {
                    saveSettings { current ->
                        val start = action.startMinutes?.coerceIn(0, 1_439)
                        val end = action.endMinutes?.coerceIn(0, 1_439)
                        val valid = start != null && end != null && start != end
                        current.copy(
                            bedtimeStartMinutes = if (valid) start else null,
                            bedtimeEndMinutes = if (valid) end else null,
                            radarBedtimeEnabled = valid,
                        )
                    }
                }
                is IrlAction.SelectRioCosmetic -> {
                    val cosmetic = RioCosmetic.fromId(action.cosmeticId)
                    if (!VariantFeatures.setRioCosmetic(app, cosmetic.id)) {
                        val current = repository.settingsSnapshot()
                        if (RioMilestones.isUnlocked(cosmetic.id, current.unlockedRioMilestones)) {
                            saveSettings { it.copy(selectedRioCosmetic = cosmetic.id) }
                        } else {
                            showMessage("Locked: ${cosmetic.requirementLabel}.")
                        }
                    }
                }
                is IrlAction.SetReelsApp -> saveSettings {
                    it.copy(reelsAppPackages = it.reelsAppPackages.withSelection(action.packageName, action.selected))
                }
                is IrlAction.SetReelsDailyLimit -> saveSettings {
                    it.copy(reelsDailyLimit = ReelsQuota.normalizeLimit(action.limit))
                }
                is IrlAction.SetPrimaryGoal -> saveSettings {
                    it.copy(primaryGoal = action.goal.trim().take(64))
                }
                IrlAction.ResetReelsCount -> {
                    reelsStore.reset()
                    syncGateAndReels()
                    showMessage("Reels count reset for today")
                }
                IrlAction.EndPhoneGateSession -> {
                    phoneGateStore.clear()
                    syncGateAndReels()
                    showMessage("Phone Gate session ended")
                }
                IrlAction.DismissError -> {
                    screen.update { it.copy(fatalError = null) }
                    refresh()
                }
                IrlAction.OpenUsageAccess, IrlAction.RequestNotifications, IrlAction.OpenBatterySettings,
                IrlAction.OpenAlarmSettings, IrlAction.OpenAccessibilitySettings, IrlAction.OpenOverlaySettings,
                IrlAction.ExportData -> Unit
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

    fun openSpaces() {
        screen.update { it.copy(spaceNavigationRequest = it.spaceNavigationRequest + 1) }
    }

    fun openSettingsReels() {
        screen.update { it.copy(settingsNavigationRequest = it.settingsNavigationRequest + 1) }
    }

    fun openQrScanner() {
        screen.update {
            it.copy(
                spaceNavigationRequest = it.spaceNavigationRequest + 1,
                scanQrRequest = it.scanQrRequest + 1,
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
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: IOException) {
            showMessage("IRL could not read or save data. Please try again.")
        } catch (_: SecurityException) {
            screen.update { it.copy(permissions = currentPermissions()) }
            showMessage("Android restricted this action.")
        } catch (error: Throwable) {
            screen.update {
                it.copy(
                    ready = true,
                    fatalError = error.toUiError("IRL ran into an unexpected error"),
                )
            }
        }
    }

    private fun Throwable.toUiError(title: String): UiError {
        val summary = localizedMessage?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
        val trace = java.io.StringWriter().also { printStackTrace(java.io.PrintWriter(it)) }.toString()
        return UiError(title = title, summary = summary, details = trace.take(6_000))
    }

    override fun onCleared() {
        phoneGateStore.unregisterListener(gateListener)
        reelsStore.unregisterListener(reelsListener)
        super.onCleared()
    }

    private fun syncGateAndReels() {
        val now = System.currentTimeMillis()
        val raw = phoneGateStore.read()
        val ticked = raw?.let { PhoneGateRules.tick(it, now) }
        if (raw != null && ticked != null && ticked != raw) phoneGateStore.save(ticked)
        val gate = ticked?.let {
            UiActiveGate(
                id = it.id,
                topic = it.topic.name,
                topicLabel = it.topic.label,
                reason = it.reason,
                startedAt = it.startedAt,
                endsAt = it.endsAt,
                phase = it.phase.name,
                extraMinutes = it.extraMinutes,
            )
        }
        val reels = reelsStore.read(now)
        screen.update {
            it.copy(
                activeGate = gate,
                todayReels = reels.count,
                todayReelsBonus = reels.bonus,
                todayReelsDegraded = reels.degradedToday,
                reelsUsesRemaining = reels.usesRemaining,
                reelsDailyUsesGrant = reels.dailyUsesGrant,
                today = LocalDate.now(),
            )
        }
    }

    private fun currentPermissions() = UiPermissions(
        usageGranted = access.hasUsageAccess(),
        notificationsGranted = access.canNotify(),
        batteryRestricted = access.isBatteryRestricted(),
        preciseRemindersAvailable = access.hasExactAlarms(),
        preciseRemindersConfigurable = Build.VERSION.SDK_INT >= 31,
        accessibilityGranted = access.isAccessibilityServiceEnabled(),
        overlayGranted = access.hasOverlayAccess(),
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
        if (setting == UiToggle.PhoneGate && !enabled) {
            phoneGateStore.clear()
            syncGateAndReels()
        }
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
                UiToggle.RadarHopping -> it.copy(radarHoppingEnabled = enabled)
                UiToggle.RadarEmptyPickup -> it.copy(radarEmptyPickupEnabled = enabled)
                UiToggle.RadarScrollBout -> it.copy(radarScrollBoutEnabled = enabled)
                UiToggle.RadarBedtime -> {
                    val hasWindow = it.bedtimeStartMinutes != null &&
                        it.bedtimeEndMinutes != null &&
                        it.bedtimeStartMinutes != it.bedtimeEndMinutes
                    it.copy(radarBedtimeEnabled = enabled && hasWindow)
                }
                UiToggle.PhoneGate -> it.copy(phoneGateEnabled = enabled)
                UiToggle.ReelsCounter -> it.copy(reelsCounterEnabled = enabled)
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
    activeSpace = IrlSpace.fromId(activeSpaceId),
    activeSpaceStartedAt = activeSpaceStartedAt,
    activeSpaceAnchorId = activeSpaceAnchorId,
    activeAnchorTaskId = activeAnchorTaskId,
    radarHoppingEnabled = radarHoppingEnabled,
    radarEmptyPickupEnabled = radarEmptyPickupEnabled,
    radarScrollBoutEnabled = radarScrollBoutEnabled,
    radarBedtimeEnabled = radarBedtimeEnabled,
    bedtimeStartMinutes = bedtimeStartMinutes,
    bedtimeEndMinutes = bedtimeEndMinutes,
    unlockedRioMilestones = unlockedRioMilestones,
    selectedRioCosmetic = selectedRioCosmetic,
    phoneGateEnabled = phoneGateEnabled,
    reelsCounterEnabled = reelsCounterEnabled,
    reelsDailyLimit = reelsDailyLimit,
    reelsAppPackages = reelsAppPackages,
    primaryGoal = primaryGoal,
)

private fun WorldAnchor.toUi() = UiAnchor(
    id = id,
    label = label,
    triggerKind = triggerKind,
    space = IrlSpace.fromId(spaceId),
    taskTitle = taskTitle,
    durationMinutes = durationMinutes,
    triggerCount = triggerCount,
    lastTriggeredAt = lastTriggeredAt,
)

private fun AnchorUndoToken.toUi() = UiAnchorUndo(
    id = id,
    anchorLabel = anchorLabel,
    expiresAtMillis = expiresAtMillis,
)

private fun HourlyRhythm.toUi() = UiHourlyRhythm(
    date = date,
    hour = hour,
    zoneId = zoneId,
    activeMillis = activeMillis,
    eligibleMillis = eligibleMillis,
    emptyPickupCount = emptyPickupCount,
    scrollBoutCount = scrollBoutCount,
    hopCount = hopCount,
    longestSocialStreakMillis = longestSocialStreakMillis,
)

private fun RewardState.toUi(dailyXpNet: Int): UiRewards {
    val redeemedIds = unlocked.map { it.id }.toSet()
    val rank = RankRules.summarize(evaluations, dailyXpNet, disciplinePenaltyXp = penaltyXp)
    return UiRewards(
        balance = balanceXp,
        penaltyXp = penaltyXp,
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
