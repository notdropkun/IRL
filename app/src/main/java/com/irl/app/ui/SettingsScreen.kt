package com.irl.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.irl.app.BuildConfig
import com.irl.app.IrlDeveloperInfo
import com.irl.app.R
import com.irl.app.data.RankRules
import com.irl.app.data.RioCosmetic
import com.irl.app.data.RioMilestones
import com.irl.app.data.SettingsStore
import com.irl.app.platform.AppUpdater
import com.irl.app.platform.InstallLaunchResult
import com.irl.app.platform.PhoneGateRules
import com.irl.app.platform.ReelsApp
import com.irl.app.platform.ReelsMood
import com.irl.app.platform.ReelsQuota
import com.irl.app.platform.UpdateCheckOutcome
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class SettingsPanel(val title: String, val icon: IrlIcon, val summary: String? = null) {
    Monitoring("Screen time", IrlIcon.Usage, "Goal, awareness, radar and timers"),
    Notifications("Notifications", IrlIcon.Notification, "App reminders, images and follow-ups"),
    Home("Home preferences", IrlIcon.Home, "Recap and activity suggestions"),
    Appearance("Appearance", IrlIcon.Spark, "Theme, motion and icons"),
    PhoneGate("Phone Gate", IrlIcon.Time, "Unlock check-in and floating timer"),
    Reels("Reels", IrlIcon.Play),
    Ranks("Ranks and unlocks", IrlIcon.Reward, "How ranks work, earlier unlocks and answers"),
    Android("Android access", IrlIcon.Battery, "Permissions and battery"),
    Privacy("Privacy and data", IrlIcon.Check, "Export or delete local data"),
    About("About IRL", IrlIcon.Settings, "Version, updates and developer contact"),
    Creator("Testing", IrlIcon.Settings, "Inspect glass, Forge, Rio, audio and widgets"),
    EssentialUse("Essential use", IrlIcon.Task),
    MutedApps("Muted apps", IrlIcon.Notification),
    SocialApps("Social apps", IrlIcon.Notification),
    ImagePacks("Image Packs", IrlIcon.Spark);

    fun parent(): SettingsPanel? = when (this) {
        EssentialUse -> Monitoring
        ImagePacks, MutedApps, SocialApps -> Notifications
        else -> null
    }
}

@Composable
internal fun SettingsScreen(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    creatorSettings: (@Composable () -> Unit)?,
    onBack: () -> Unit,
    initialPanel: SettingsPanel? = null,
) {
    val settings = state.settings
    val permissions = state.permissions
    val scrollState = rememberLazyListState()
    var interval by rememberSaveable { mutableStateOf<UiInterval?>(null) }
    var editingPrimaryGoal by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf(initialPanel) }
    var previewing by rememberSaveable { mutableStateOf(false) }
    var editingBedtime by rememberSaveable { mutableStateOf(false) }
    var editingReelsLimit by rememberSaveable { mutableStateOf(false) }
    var updateMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var pendingApkPath by rememberSaveable { mutableStateOf<String?>(null) }
    var contactMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showAwareness by rememberSaveable { mutableStateOf(false) }
    var showRadar by rememberSaveable { mutableStateOf(false) }
    var showComparisons by rememberSaveable { mutableStateOf(false) }
    var showCosmetics by rememberSaveable { mutableStateOf(false) }
    var showRioStyle by rememberSaveable { mutableStateOf(false) }
    var previewRioId by rememberSaveable(settings.selectedRioCosmetic) { mutableStateOf(settings.selectedRioCosmetic) }
    var followUpsWereEnabled by remember { mutableStateOf(settings.followUpEnabled) }
    var showFollowUpsOff by remember { mutableStateOf(false) }
    var voiceWasMuted by remember { mutableStateOf(settings.mascotVoiceMuted) }
    var showVoiceRestored by remember { mutableStateOf(false) }
    LaunchedEffect(settings.followUpEnabled) {
        showFollowUpsOff = followUpsWereEnabled && !settings.followUpEnabled
        followUpsWereEnabled = settings.followUpEnabled
    }
    LaunchedEffect(settings.mascotVoiceMuted) {
        showVoiceRestored = voiceWasMuted && !settings.mascotVoiceMuted
        voiceWasMuted = settings.mascotVoiceMuted
    }
    val uriHandler = LocalUriHandler.current
    val extendedPackUnlocked = state.rewards.cosmetics.any { it.id == "meme_pack" && it.unlocked }
    BackHandler(enabled = panel != null) { panel = panel?.parent() }
    if (editingPrimaryGoal) {
        PrimaryGoalDialog(
            initial = settings.primaryGoal,
            onDismiss = { editingPrimaryGoal = false },
            onSave = {
                onAction(IrlAction.SetPrimaryGoal(it))
                editingPrimaryGoal = false
            },
        )
    }
    if (editingBedtime) {
        BedtimeWindowDialog(
            initialStart = settings.bedtimeStartMinutes,
            initialEnd = settings.bedtimeEndMinutes,
            onDismiss = { editingBedtime = false },
            onSave = { start, end -> onAction(IrlAction.SetBedtimeWindow(start, end)) },
            onClear = { onAction(IrlAction.SetBedtimeWindow(null, null)) },
        )
    }
    if (editingReelsLimit) {
        ReelsLimitDialog(
            initial = settings.reelsDailyLimit,
            onDismiss = { editingReelsLimit = false },
            onSave = {
                onAction(IrlAction.SetReelsDailyLimit(it))
                editingReelsLimit = false
            },
        )
    }
    val motion = LocalIrlMotion.current
    AnimatedContent(
        targetState = panel,
        transitionSpec = {
            (fadeIn(tween(if (motion) 175 else 0)) togetherWith fadeOut(tween(if (motion) 105 else 0))).using(null)
        },
        label = "Settings pages",
    ) { current ->
        when (current) {
            SettingsPanel.EssentialUse, SettingsPanel.MutedApps, SettingsPanel.SocialApps ->
                AppSelectionScreen(current, state, onAction) { panel = current.parent() }
            SettingsPanel.ImagePacks -> ImagePacksScreen(extendedPackUnlocked) { panel = current.parent() }
            else -> {
                val pageScroll = if (current == null) scrollState else rememberLazyListState()
                Screen(
                    pageScroll,
                    header = {
                        SettingsHeader(current?.title ?: "Settings", root = current == null) {
                            if (current == null) onBack() else panel = current.parent()
                        }
                    },
                ) {
                    if (current == null) {
                        item(key = "daily_controls") {
                            val gateStatus = when {
                                !settings.phoneGateEnabled -> "Off"
                                !permissions.accessibilityGranted -> "Setup needed"
                                else -> "On"
                            }
                            val reelsStatus = when {
                                !settings.reelsCounterEnabled -> "Off"
                                !permissions.accessibilityGranted -> "Setup needed"
                                settings.reelsAppPackages.isEmpty() -> "No apps selected"
                                settings.reelsDailyLimit <= 0 -> "${state.todayReels} today"
                                else -> "${state.todayReels} / ${settings.reelsDailyLimit + state.todayReelsBonus.coerceAtLeast(0)}"
                            }
                            val goal = formatUsage(settings.goalMinutes * 60_000L)
                            RootSettingsGroup(
                                SettingsPanel.Monitoring to "$goal goal",
                                SettingsPanel.PhoneGate to gateStatus,
                                SettingsPanel.Reels to reelsStatus,
                            ) { panel = it }
                        }
                        item(key = "preferences") {
                            RootSettingsGroup(
                                SettingsPanel.Notifications to null,
                                SettingsPanel.Home to null,
                                SettingsPanel.Appearance to null,
                                SettingsPanel.Ranks to null,
                            ) { panel = it }
                        }
                        item { SectionLabel("Support") }
                        item {
                            GlassCard(spacing = 0.dp) {
                                listOf(SettingsPanel.Android, SettingsPanel.Privacy, SettingsPanel.About)
                                    .forEach { destination ->
                                        SettingLink(destination.title, destination.summary, destination.icon) { panel = destination }
                                    }
                            }
                        }
                        if (BuildConfig.CREATOR_EDITION && creatorSettings != null) item {
                            GlassCard {
                                SettingLink(SettingsPanel.Creator.title, null, SettingsPanel.Creator.icon) { panel = SettingsPanel.Creator }
                            }
                        }
                    }
                    if (current == SettingsPanel.Monitoring) item(key = "monitoring") {
                        GlassCard {
                            val status = when {
                                !settings.monitorEnabled -> "Paused"
                                !permissions.usageGranted -> "Usage access needed"
                                permissions.batteryRestricted -> "Android is limiting background activity"
                                else -> "Active"
                            }
                            ToggleRow("Monitor screen time", status, settings.monitorEnabled) {
                                onAction(IrlAction.Toggle(UiToggle.Monitoring, it))
                            }
                            SettingsDivider()
                            SettingLink("Daily screen-time goal", formatUsage(settings.goalMinutes * 60_000L)) { interval = UiInterval.Goal }
                            SettingLink(
                                "What you are working for",
                                settings.primaryGoal.ifBlank { "Set your main focus (e.g. Exam, Project)" },
                            ) { editingPrimaryGoal = true }
                            SettingsDivider()
                            SettingLink(
                                "Awareness",
                                "Daily card, app awareness and scrolling loops",
                                expanded = showAwareness,
                            ) { showAwareness = !showAwareness }
                            AnimatedVisibility(
                                visible = showAwareness,
                                enter = if (motion) fadeIn(tween(150)) + expandVertically(tween(180)) else EnterTransition.None,
                                exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                            ) {
                                Column {
                                    ToggleRow(
                                        "Overall awareness",
                                        "Daily card updates every five active minutes.",
                                        settings.overallAwarenessEnabled,
                                    ) { onAction(IrlAction.Toggle(UiToggle.OverallAwareness, it)) }
                                    ToggleRow(
                                        "Individual app awareness",
                                        "Show time in the current app after five active minutes.",
                                        settings.appAwarenessEnabled,
                                    ) { onAction(IrlAction.Toggle(UiToggle.AppAwareness, it)) }
                                    ToggleRow("Scrolling loops", "Flag repeated visits on the app awareness card.", settings.loopAwareness) {
                                        onAction(IrlAction.SetLoopAwareness(it))
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingLink(
                                "Behavior radar",
                                "App hopping, pickups, scroll bouts and bedtime",
                                expanded = showRadar,
                            ) { showRadar = !showRadar }
                            AnimatedVisibility(
                                visible = showRadar,
                                enter = if (motion) fadeIn(tween(150)) + expandVertically(tween(180)) else EnterTransition.None,
                                exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                            ) {
                                Column {
                                    ToggleRow(
                                        "App hopping",
                                        "Quietly notice rapid switching between social apps.",
                                        settings.radarHoppingEnabled,
                                    ) { onAction(IrlAction.Toggle(UiToggle.RadarHopping, it)) }
                                    ToggleRow(
                                        "Empty pickups",
                                        "Flag repeated brief unlocks where no app stays open.",
                                        settings.radarEmptyPickupEnabled,
                                    ) { onAction(IrlAction.Toggle(UiToggle.RadarEmptyPickup, it)) }
                                    ToggleRow(
                                        "Scroll bouts",
                                        "Count unbroken social sessions of five minutes or more.",
                                        settings.radarScrollBoutEnabled,
                                    ) { onAction(IrlAction.Toggle(UiToggle.RadarScrollBout, it)) }
                                    val hasBedtimeWindow = settings.bedtimeStartMinutes != null &&
                                        settings.bedtimeEndMinutes != null &&
                                        settings.bedtimeStartMinutes != settings.bedtimeEndMinutes
                                    ToggleRow(
                                        "Bedtime nudge",
                                        if (hasBedtimeWindow) "Notice active use inside your saved sleep hours."
                                        else "Set bedtime hours below before turning this on.",
                                        settings.radarBedtimeEnabled,
                                    ) { enabled ->
                                        if (enabled && !hasBedtimeWindow) editingBedtime = true
                                        else onAction(IrlAction.Toggle(UiToggle.RadarBedtime, enabled))
                                    }
                                    SettingLink(
                                        "Bedtime hours",
                                        formatBedtimeWindow(settings.bedtimeStartMinutes, settings.bedtimeEndMinutes),
                                    ) { editingBedtime = true }
                                }
                            }
                            SettingsDivider()
                            SettingLink(
                                "Comparisons and exclusions",
                                "Weekly comparisons and essential-use apps",
                                expanded = showComparisons,
                            ) { showComparisons = !showComparisons }
                            AnimatedVisibility(
                                visible = showComparisons,
                                enter = if (motion) fadeIn(tween(150)) + expandVertically(tween(180)) else EnterTransition.None,
                                exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                            ) {
                                Column {
                                    ToggleRow("Show weekly comparisons", null, settings.comparisonsEnabled) {
                                        onAction(IrlAction.Toggle(UiToggle.Comparisons, it))
                                    }
                                    SettingsDivider()
                                    SettingLink(
                                        "Essential-use exclusions",
                                        when (val count = settings.excludedPackages.size) {
                                            0 -> "Choose apps to leave out of your goal"
                                            1 -> "1 app excluded"
                                            else -> "$count apps excluded"
                                        },
                                    ) {
                                        onAction(IrlAction.LoadEligibleApps)
                                        panel = SettingsPanel.EssentialUse
                                    }
                                }
                            }
                        }
                    }
                    if (current == SettingsPanel.Android) item(key = "android-access") {
                        GlassCard {
                            SettingLink("Usage access", if (permissions.usageGranted) "Enabled" else "Needed for screen time") {
                                onAction(IrlAction.OpenUsageAccess)
                            }
                            SettingLink("Notification access", if (permissions.notificationsGranted) "Enabled"
                                else mascotCaption("notification_control", "Android controls notification access.")) {
                                onAction(IrlAction.RequestNotifications)
                            }
                            SettingLink(
                                "Accessibility service",
                                if (permissions.accessibilityGranted) "Enabled" else "Needed for Phone Gate and Reels",
                            ) { onAction(IrlAction.OpenAccessibilitySettings) }
                            SettingLink(
                                "Display over other apps",
                                if (permissions.overlayGranted) "Enabled" else "Needed for floating timers and the Reels pause",
                            ) { onAction(IrlAction.OpenOverlaySettings) }
                            SettingLink(
                                "Battery settings",
                                if (permissions.batteryRestricted) "Android is limiting background activity." else "Manage background activity.",
                            ) { onAction(IrlAction.OpenBatterySettings) }
                            if (permissions.preciseRemindersConfigurable) {
                                SettingLink(
                                    "Precise task reminders",
                                    if (permissions.preciseRemindersAvailable) "Enabled" else "Android may delay reminders",
                                ) { onAction(IrlAction.OpenAlarmSettings) }
                            }
                        }
                    }
                    if (current == SettingsPanel.Notifications) item(key = "notifications") {
                        GlassCard {
                            Text(mascotCaption("settings_notifications", "Choose which notifications IRL can show."),
                                style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                            SettingLink("Muted apps", "Counts screen time quietly", IrlIcon.Notification) {
                                onAction(IrlAction.LoadEligibleApps)
                                panel = SettingsPanel.MutedApps
                            }
                            SettingLink("Social apps", "Choose which apps get individual check-ins", IrlIcon.Usage) {
                                onAction(IrlAction.LoadEligibleApps)
                                panel = SettingsPanel.SocialApps
                            }
                            ToggleRow(
                                "Notification Images",
                                "Show art with reminder messages.",
                                settings.notificationImagesEnabled,
                            ) { onAction(IrlAction.Toggle(UiToggle.NotificationImages, it)) }
                            SettingLink("Image Packs", "Browse the bundled images") { panel = SettingsPanel.ImagePacks }
                            SettingLink("Preview notification", null) { previewing = true }
                            SettingsDivider()
                            ToggleRow(
                                "Task follow-ups",
                                when {
                                    settings.followUpEnabled -> mascotCaption("settings_followups", "A dismissed reminder can stay dismissed.")
                                    showFollowUpsOff -> mascotCaption("task_reminder_off", "Follow-up reminders are off.")
                                    else -> "Remind me once after I dismiss an unfinished task."
                                },
                                settings.followUpEnabled,
                            ) { onAction(IrlAction.Toggle(UiToggle.FollowUps, it)) }
                            SettingLink("Task follow-up delay", formatUsage(settings.followUpMinutes * 60_000L)) {
                                interval = UiInterval.FollowUp
                            }
                            ToggleRow("Weekly celebrations", null, settings.weeklyCelebrationEnabled) {
                                onAction(IrlAction.Toggle(UiToggle.WeeklyCelebrations, it))
                            }
                        }
                    }
                    if (current == SettingsPanel.Home) item(key = "home_preferences") {
                        GlassCard {
                            ToggleRow("Daily recap", "Show yesterday’s time and progress.", settings.dailyRecapEnabled) {
                                onAction(IrlAction.Toggle(UiToggle.DailyRecap, it))
                            }
                            ToggleRow("IRL Moments", "Show an offline activity idea on Home.", settings.momentsEnabled) {
                                onAction(IrlAction.Toggle(UiToggle.Moments, it))
                            }
                        }
                    }
                    if (current == SettingsPanel.Appearance) item(key = "appearance") {
                        GlassCard {
                            Text("Current theme", style = MaterialTheme.typography.titleMedium)
                            Presets(listOf("System", "Light", "Dark"), settings.appearance, { it }) { onAction(IrlAction.SetAppearance(it)) }
                            ToggleRow("Haptic feedback", null, settings.hapticsEnabled) { onAction(IrlAction.Toggle(UiToggle.Haptics, it)) }
                            ToggleRow("Mascot voice",
                                when {
                                    settings.mascotVoiceMuted -> mascotCaption("settings_voice_mute", "Subtitles stay visible.")
                                    showVoiceRestored -> mascotCaption("settings_voice_unmute", "Mascot voice is enabled.")
                                    else -> "Play approved dialogue when available."
                                },
                                !settings.mascotVoiceMuted) {
                                onAction(IrlAction.Toggle(UiToggle.MascotVoice, it))
                            }
                            ToggleRow("Sound effects", null, settings.soundEffectsEnabled) {
                                onAction(IrlAction.Toggle(UiToggle.SoundEffects, it))
                            }
                            ToggleRow("Reduce motion", if (settings.reducedMotion)
                                mascotCaption("settings_reduced_motion", "Use fewer animations.") else "Use fewer animations.",
                                settings.reducedMotion) {
                                onAction(IrlAction.Toggle(UiToggle.ReducedMotion, it))
                            }
                            val cosmetics = listOf(
                                CosmeticOption("Soft Glass", UiToggle.GlassTheme, settings.cosmeticThemeEnabled),
                                CosmeticOption("Alternate app icon", UiToggle.AlternateIcon, settings.alternateIconEnabled),
                                CosmeticOption("Twilight glass", UiToggle.Twilight, settings.twilightEnabled),
                                CosmeticOption("Iris accents", UiToggle.Iris, settings.irisEnabled),
                                CosmeticOption("Dusk app icon", UiToggle.DuskIcon, settings.duskIconEnabled),
                            )
                            run {
                                SettingsDivider()
                                SettingLink(
                                    "Glass finishes and icons",
                                    when {
                                        settings.twilightEnabled -> "Twilight glass"
                                        settings.cosmeticThemeEnabled -> "Soft Glass"
                                        else -> "Midnight Glass"
                                    }, IrlIcon.Spark,
                                    expanded = showCosmetics,
                                ) { showCosmetics = !showCosmetics }
                                AnimatedVisibility(
                                    visible = showCosmetics,
                                    enter = if (motion) fadeIn(tween(150)) + expandVertically(tween(180)) else EnterTransition.None,
                                    exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                                ) {
                                    Column {
                                        for (option in cosmetics) {
                                            val hasPreview = option.toggle == UiToggle.GlassTheme ||
                                                option.toggle == UiToggle.AlternateIcon ||
                                                option.toggle == UiToggle.DuskIcon
                                            ToggleRow(
                                                option.label,
                                                null,
                                                option.checked,
                                                leading = if (hasPreview) {
                                                    { CosmeticPreview(option.toggle) }
                                                } else null,
                                            ) {
                                                onAction(IrlAction.Toggle(option.toggle, it))
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            val equippedRio = RioCosmetic.fromId(settings.selectedRioCosmetic)
                            SettingLink(
                                "Rio style",
                                "Equipped: ${equippedRio.title}",
                                IrlIcon.Spark,
                                expanded = showRioStyle,
                            ) { showRioStyle = !showRioStyle }
                            AnimatedVisibility(
                                visible = showRioStyle,
                                enter = if (motion) fadeIn(tween(150)) + expandVertically(tween(180)) else EnterTransition.None,
                                exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                            ) {
                                RioStyleGallery(
                                    selectedId = previewRioId,
                                    equippedId = equippedRio.id,
                                    unlockedMilestones = settings.unlockedRioMilestones,
                                    onPreview = { previewRioId = it.id },
                                    onEquip = { onAction(IrlAction.SelectRioCosmetic(it.id)) },
                                )
                            }
                        }
                    }
                    if (current == SettingsPanel.PhoneGate) {
                        item(key = "phone_gate") {
                            GlassCard {
                                ToggleRow(
                                    "Phone Gate",
                                    "Ask why you opened your phone whenever you unlock without an active timer, then keep a floating timer pill on screen.",
                                    settings.phoneGateEnabled,
                                ) { onAction(IrlAction.Toggle(UiToggle.PhoneGate, it)) }
                                SettingsDivider()
                                SectionLabel("Permissions")
                                Text(
                                    "The accessibility service lets IRL notice unlocks and show the floating pill. \"Display over other apps\" keeps the pill visible above other apps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = irlColors.secondaryText,
                                )
                                SettingLink(
                                    "Accessibility service",
                                    if (permissions.accessibilityGranted) "Enabled" else "Needed for the Phone Gate",
                                    IrlIcon.Check,
                                ) { onAction(IrlAction.OpenAccessibilitySettings) }
                                SettingLink(
                                    "Display over other apps",
                                    if (permissions.overlayGranted) "Enabled" else "Recommended for floating timers",
                                    IrlIcon.Spark,
                                ) { onAction(IrlAction.OpenOverlaySettings) }
                            }
                        }
                        item(key = "phone_gate_how") {
                            GlassCard {
                                SectionLabel("How it works")
                                Text(
                                    "Unlock your phone and a full-screen question asks why you opened it.\n" +
                                        "Tap Calling (5 min), Messages (3 min), Urgent (10 min) or Entertainment (2 min) to start immediately. Choose Something else to type your own reason (5 min).\n" +
                                        "A translucent pill counts down over any app. If you lock the phone the pill hides, the timer keeps running, and the pill returns when you unlock.\n" +
                                        "When time is up, Yes turns the screen off or returns you to Home if locking is unavailable. No adds 5 minutes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = irlColors.secondaryText,
                                )
                            }
                        }
                        val gate = state.activeGate
                        if (settings.phoneGateEnabled && gate != null) item(key = "phone_gate_active") {
                            PhoneGateActiveCard(gate) { onAction(IrlAction.EndPhoneGateSession) }
                        }
                    }
                    if (current == SettingsPanel.Reels) {
                        item(key = "reels") {
                            GlassCard {
                                ToggleRow(
                                    "Reels counter",
                                    "Count reels and Shorts while you scroll and show the count inside the app.",
                                    settings.reelsCounterEnabled,
                                ) { onAction(IrlAction.Toggle(UiToggle.ReelsCounter, it)) }
                                SettingsDivider()
                                SectionLabel("Permissions")
                                Text(
                                    "The accessibility service lets IRL notice the Reels or Shorts viewer. It reads only view names, never the text or content on your screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = irlColors.secondaryText,
                                )
                                SettingLink(
                                    "Accessibility service",
                                    if (permissions.accessibilityGranted) "Enabled" else "Needed for the Reels counter",
                                    IrlIcon.Check,
                                ) { onAction(IrlAction.OpenAccessibilitySettings) }
                                SettingLink(
                                    "Display over other apps",
                                    if (permissions.overlayGranted) "Enabled" else "Recommended for the floating count",
                                    IrlIcon.Spark,
                                ) { onAction(IrlAction.OpenOverlaySettings) }
                            }
                        }
                        item(key = "reels_today") {
                            GlassCard {
                                SectionLabel("Today")
                                val limit = settings.reelsDailyLimit
                                val effectiveLimit = if (limit <= 0) null else limit + state.todayReelsBonus.coerceAtLeast(0)
                                val limitSummary = when {
                                    effectiveLimit == null -> "Off"
                                    state.todayReelsBonus > 0 -> "$effectiveLimit reels ($limit + ${state.todayReelsBonus} extended)"
                                    else -> "$limit reels"
                                }
                                Text("${state.todayReels} reels counted today", style = MaterialTheme.typography.titleLarge)
                                val mood = ReelsMood.fromCount(state.todayReels, state.todayReelsDegraded)
                                val moodText = "Rio status: ${mood.label} (${
                                    when (mood) {
                                        ReelsMood.BURNT_OUT -> if (state.todayReelsDegraded) "degraded today" else "30+"
                                        ReelsMood.STRAINED -> "15–29"
                                        ReelsMood.TIRED -> "5–14"
                                        ReelsMood.FRESH -> "0–4"
                                    }
                                })"
                                Text(moodText, style = MaterialTheme.typography.bodyMedium, color = irlColors.accentText)
                                Text(
                                    if (effectiveLimit == null) {
                                        "Confrontation cap is off. Rio inside the floating pill reacts visually as your count climbs."
                                    } else {
                                        "Daily cap: $limitSummary. Reaching it pauses playing media and reminds you of your goal; continuing deducts 50 XP and degrades Rio."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = irlColors.secondaryText,
                                )
                                SettingLink("Daily reel cap", limitSummary) { editingReelsLimit = true }
                                IrlButton("Reset today's count", { onAction(IrlAction.ResetReelsCount) })
                            }
                        }
                        item(key = "reels_apps") {
                            GlassCard {
                                SectionLabel("Count in these apps")
                                ReelsApp.entries.forEach { reelsApp ->
                                    ToggleRow(
                                        reelsApp.label,
                                        reelsApp.packageName,
                                        reelsApp.packageName in settings.reelsAppPackages,
                                    ) { checked ->
                                        onAction(IrlAction.SetReelsApp(reelsApp.packageName, checked))
                                    }
                                }
                                Text(
                                    "Only the dedicated Reels, Shorts and Spotlight feeds are counted. Scrolling the home feed is ignored.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = irlColors.secondaryText,
                                )
                            }
                        }
                    }
                    if (current == SettingsPanel.Privacy) item(key = "privacy") {
                        GlassCard {
                            Text(
                                mascotCaption("settings_privacy", "Screen time, tasks, settings and rewards stay on this device."),
                                color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium,
                            )
                            SettingLink("Export local data", "Save a copy of your records.") { onAction(IrlAction.ExportData) }
                            SettingLink("Delete all local data", "Clear history, rewards and preferences.") { deleting = true }
                        }
                    }
                    if (current == SettingsPanel.About) {
                        item(key = "about") {
                            val context = LocalContext.current
                            val scope = rememberCoroutineScope()
                            GlassCard {
                                Text("irl. · In Real Life", style = MaterialTheme.typography.titleMedium)
                                Text("More life. Less scrolling.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                                if (state.appVersion.isNotBlank()) {
                                    Text("Version ${state.appVersion}", style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IrlButton(
                                        if (checkingUpdate) "Downloading..." else "Check for updates",
                                        {
                                            if (checkingUpdate) return@IrlButton
                                            checkingUpdate = true
                                            updateProgress = 0f
                                            pendingApkPath = null
                                            updateMessage = "Checking GitHub releases..."
                                            scope.launch {
                                                when (val outcome = AppUpdater.checkAndDownloadLatest(context) { p -> updateProgress = p }) {
                                                    is UpdateCheckOutcome.UpToDate -> {
                                                        updateMessage = "You are up to date (v${outcome.version})."
                                                    }
                                                    is UpdateCheckOutcome.ReadyToInstall -> {
                                                        pendingApkPath = outcome.apkFile.absolutePath
                                                        updateMessage = when (val launched = AppUpdater.launchInstaller(context, outcome.apkFile)) {
                                                            InstallLaunchResult.Launched -> "Downloaded v${outcome.version}. Confirm install on your phone."
                                                            InstallLaunchResult.NeedsUnknownSourcePermission -> "Allow IRL to install apps in Settings, then tap Install update."
                                                            is InstallLaunchResult.Failed -> launched.message
                                                        }
                                                    }
                                                    is UpdateCheckOutcome.Error -> {
                                                        updateMessage = outcome.message
                                                    }
                                                }
                                                checkingUpdate = false
                                            }
                                        },
                                        filled = true,
                                        enabled = !checkingUpdate,
                                    )
                                    val readyApk = pendingApkPath?.let(::File)?.takeIf { it.isFile }
                                    if (readyApk != null && !checkingUpdate) {
                                        IrlButton("Install update", {
                                            updateMessage = when (val launched = AppUpdater.launchInstaller(context, readyApk)) {
                                                InstallLaunchResult.Launched -> "Opening Android installer..."
                                                InstallLaunchResult.NeedsUnknownSourcePermission -> "Allow IRL to install apps in Settings, then tap Install update again."
                                                is InstallLaunchResult.Failed -> launched.message
                                            }
                                        })
                                    }
                                }
                                if (checkingUpdate && updateProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { updateProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                updateMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText) }
                            }
                        }
                        item(key = "about_developer") {
                            GlassCard {
                                SectionLabel("Developer")
                                Text("Built by ${IrlDeveloperInfo.DEVELOPER_NAME}", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "IRL is open source and 100% offline. No analytics, telemetry, or crash reports leave your phone.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = irlColors.secondaryText,
                                )
                                SettingLink("Contact developer", IrlDeveloperInfo.DEVELOPER_NAME, IrlIcon.Share) {
                                    try {
                                        uriHandler.openUri(IrlDeveloperInfo.DEVELOPER_URL)
                                    } catch (_: Exception) {
                                        contactMessage = "Open this link in your browser: ${IrlDeveloperInfo.DEVELOPER_URL}"
                                    }
                                }
                                SettingLink("GitHub repository", IrlDeveloperInfo.REPO_URL, IrlIcon.Share) {
                                    try {
                                        uriHandler.openUri(IrlDeveloperInfo.REPO_URL)
                                    } catch (_: Exception) {
                                        contactMessage = "Open this link in your browser: ${IrlDeveloperInfo.REPO_URL}"
                                    }
                                }
                                SettingLink("Report a bug or idea", IrlDeveloperInfo.ISSUES_URL, IrlIcon.Notification) {
                                    try {
                                        uriHandler.openUri(IrlDeveloperInfo.ISSUES_URL)
                                    } catch (_: Exception) {
                                        contactMessage = "Open this link in your browser: ${IrlDeveloperInfo.ISSUES_URL}"
                                    }
                                }
                                contactMessage?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = irlColors.accentText)
                                }
                            }
                        }
                    }
                    if (current == SettingsPanel.Ranks) {
                        item(key = "ranks") {
                            GlassCard {
                                SectionLabel("How ranks work")
                                Text(
                                    "Every day after midnight, IRL compares today's complete screen time with yesterday's. Using less time earns +10 XP per hour saved; using more loses -10 XP per hour added (capped at +/-100 XP/day). Every 50 net XP counts as 1 rank point. Complete comparable weeks with a stable goal or 5%+ reduction also add rank points.",
                                    style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText,
                                )
                                RankRules.tiers.forEach { tier ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tier.name, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            "${tier.threshold} points",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = irlColors.secondaryText,
                                        )
                                    }
                                }
                                Text(
                                    "IRL Legend is held without point loss. These are the real progression thresholds.",
                                    style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText,
                                )
                            }
                        }
                        item(key = "unlocks") {
                            GlassCard {
                                SectionLabel("Earlier unlocks")
                                val unlocks = state.rewards.cosmetics.filter { it.unlocked }
                                if (unlocks.isEmpty()) {
                                    Text(
                                        "Nothing unlocked yet. Unlocks never expire.",
                                        style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText,
                                    )
                                } else unlocks.forEach { unlock ->
                                    Achievement(unlock.name)
                                    Text(unlock.description, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                                }
                                val history = state.rewards.achievements
                                if (history.isNotEmpty()) {
                                    SettingsDivider()
                                    SectionLabel("Achievements")
                                    history.forEach { Achievement(it) }
                                }
                            }
                        }
                        item(key = "faq") { FaqCard() }
                    }
                    if (current == SettingsPanel.Creator && creatorSettings != null) {
                        item(key = "settings-extension") { creatorSettings() }
                    }
                }
            }
        }
    }
    interval?.let { kind ->
        val current = when (kind) {
            UiInterval.Goal -> settings.goalMinutes
            UiInterval.FollowUp -> settings.followUpMinutes
        }
        IntervalEditor(kind, current, onDismiss = { interval = null }) {
            onAction(IrlAction.SetInterval(kind, it))
            interval = null
        }
    }
    if (previewing) {
        NotificationPreview(settings, extendedPackUnlocked) { previewing = false }
    }
    if (deleting) {
        ConfirmationDialog(
            "Delete all local IRL data?",
            "Your tracked time, tasks, settings, XP, and unlocks will be permanently removed.",
            "Delete data",
            { deleting = false },
        ) {
            onAction(IrlAction.DeleteData)
            deleting = false
        }
    }
}

@Composable
private fun RootSettingsGroup(
    vararg links: Pair<SettingsPanel, String?>,
    onOpen: (SettingsPanel) -> Unit,
) {
    Column(Modifier.fillMaxWidth().glassSurface(irlColors).padding(horizontal = 16.dp, vertical = 4.dp)) {
        links.forEachIndexed { index, (destination, status) ->
            if (index > 0) SettingsDivider()
            SettingLink(destination.title, null, destination.icon, status = status, compact = true) {
                onOpen(destination)
            }
        }
    }
}

@Composable
internal fun SettingsHeader(title: String, root: Boolean = false, onBack: () -> Unit) {
    HeaderBar {
        HeaderAction(IrlIcon.Back, "Back", onBack)
        if (root) {
            Text(title, style = IrlDisplayTitle, color = irlColors.primaryText,
                modifier = Modifier.weight(1f).semantics { heading() })
        } else {
            HeaderTitle(title, Modifier.weight(1f), display = false)
        }
    }
}

@Composable
private fun AppSelectionScreen(panel: SettingsPanel, state: IrlUiState, onAction: (IrlAction) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val visible = state.eligibleApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    Screen(header = { SettingsHeader(panel.title, onBack = onBack) }) {
        item {
            Text(
                when (panel) {
                    SettingsPanel.MutedApps -> mascotCaption("settings_muted_apps", "Muted apps still count toward screen time.")
                    SettingsPanel.SocialApps -> mascotCaption("settings_social_apps", "Choose which social apps get app-specific reminders.")
                    else -> "Leave essential apps out of your screen-time goal and weekly comparisons. Total screen time still includes them."
                },
                color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Find an app") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        if (visible.isEmpty()) {
            item { Text("No matching apps are available.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText) }
        }
        items(visible, key = { it.packageName }, contentType = { "app_row" }) { app ->
            val packages = when (panel) {
                SettingsPanel.MutedApps -> state.settings.mutedAppPackages
                SettingsPanel.SocialApps -> state.settings.socialAppPackages
                else -> state.settings.excludedPackages
            }
            GlassCard {
                val detail = if (app.packageName in state.settings.mutedAppPackages && panel != SettingsPanel.EssentialUse)
                    mascotCaption("usage_app_mute", "Muted") else null
                ToggleRow(app.label, detail, app.packageName in packages) { checked ->
                    val action = when (panel) {
                        SettingsPanel.MutedApps -> IrlAction.SetMutedApp(app.packageName, checked)
                        SettingsPanel.SocialApps -> IrlAction.SetSocialApp(app.packageName, checked)
                        else -> IrlAction.SetExclusion(app.packageName, checked)
                    }
                    onAction(action)
                }
            }
        }
    }
}

@Composable
internal fun SectionLabel(label: String) {
    Text(label, color = irlColors.primaryText, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun SettingsDivider() = HorizontalDivider(color = irlColors.rim)

private data class CosmeticOption(val label: String, val toggle: UiToggle, val checked: Boolean)

@Composable
private fun CosmeticPreview(toggle: UiToggle) {
    when (toggle) {
        UiToggle.GlassTheme -> SoftGlassPreview()
        UiToggle.AlternateIcon -> LauncherIconPreview(
            R.color.irl_launcher_charcoal,
            "Alternate app icon preview",
        )
        UiToggle.DuskIcon -> LauncherIconPreview(
            R.color.irl_launcher_dusk,
            "Dusk app icon preview",
        )
        else -> Unit
    }
}

@Composable
private fun SoftGlassPreview() {
    val colors = softGlassColors(dark = irlColors.background.luminance() < 0.5f)
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(42.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(colors.ambient, colors.background)))
            .border(
                0.8.dp,
                Brush.verticalGradient(listOf(colors.highlight.copy(alpha = 0.7f), colors.rim.copy(alpha = 0.3f))),
                shape,
            )
            .semantics { contentDescription = "Soft Glass preview" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(24.dp, 18.dp).clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(colors.heroStart, colors.heroEnd)))
                .border(0.75.dp, colors.rim, RoundedCornerShape(6.dp)),
        )
    }
}

@Composable
private fun LauncherIconPreview(backgroundRes: Int, description: String) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(42.dp).clip(shape)
            .background(colorResource(backgroundRes))
            .border(0.8.dp, irlColors.rim.copy(alpha = 0.45f), shape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.irl_launcher_inverse),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    leading: (@Composable () -> Unit)? = null,
    onChange: (Boolean) -> Unit,
) {
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = { value ->
            view.performLightClick(haptics)
            sounds?.play(if (value) IrlSoundCue.TOGGLE_ON else IrlSoundCue.TOGGLE_OFF)
            onChange(value)
        })
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (leading != null) leading()
        RowLabel(title, subtitle, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun SettingLink(
    title: String,
    subtitle: String?,
    icon: IrlIcon? = null,
    expanded: Boolean? = null,
    status: String? = null,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val trailing = when (expanded) {
        true -> IrlIcon.Collapse
        false -> IrlIcon.Expand
        null -> IrlIcon.Arrow
    }
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val sounds = LocalIrlSounds.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(role = Role.Button, onClick = {
            view.performLightClick(haptics)
            sounds?.play(IrlSoundCue.NAVIGATION)
            onClick()
        })
            .semantics {
                if (expanded != null) stateDescription = if (expanded) "Expanded" else "Collapsed"
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null && compact) {
            IrlGlyph(icon, irlColors.accentText, Modifier.size(20.dp))
        } else if (icon != null) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(irlColors.mutedFill),
                contentAlignment = Alignment.Center) {
                IrlGlyph(icon, irlColors.accentText, Modifier.size(19.dp))
            }
        }
        val stackStatus = status != null && (LocalDensity.current.fontScale > 1.1f ||
            LocalWindowInfo.current.containerSize.width < with(LocalDensity.current) { 380.dp.roundToPx() } ||
            status.length > 11)
        RowLabel(title, if (stackStatus) status else subtitle, Modifier.weight(1f))
        if (status != null && !stackStatus) {
            Text(status, style = MaterialTheme.typography.labelLarge, color = irlColors.secondaryText)
        }
        IrlGlyph(trailing, irlColors.accentText, Modifier.size(18.dp))
    }
}

@Composable
private fun RowLabel(title: String, subtitle: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle != null) Text(subtitle, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
    }
}

private data class Faq(val question: String, val answer: String)

private val frequentQuestions = listOf(
    Faq(
        "What counts as screen time?",
        "Only foreground time in apps you can actually see. IRL leaves out its own screen, the launcher, the lock screen and time while the screen is off, and splits records at midnight in your local time zone.",
    ),
    Faq(
        "Why does a day say partial?",
        "Android activity records can have gaps and take time to settle. IRL labels a day partial rather than inventing time you did not spend.",
    ),
    Faq(
        "How do ranks move?",
        "One point for a complete comparable week where you also met one stable personal goal, and one more for a sustainable improvement of at least 5%. Rank points never go down, and there are no leaderboards.",
    ),
    Faq(
        "When is reclaimed time shown?",
        "Only after two comparable weeks with the same exclusions and time zone. Until then IRL says it is still building a baseline instead of showing a friendly fiction.",
    ),
    Faq(
        "What happens if I refuse a permission?",
        "IRL keeps working with what it can see. Usage access can be granted later, and every screen explains the consequence instead of blocking you.",
    ),
    Faq(
        "Why might a reminder not appear?",
        "Android decides. Notification permission, Do Not Disturb, channel settings and battery restrictions all apply, and IRL never overrides a dismissal you made.",
    ),
    Faq(
        "What do muted and social apps change?",
        "Muted apps still count toward screen time but stay quiet while in the foreground. Social apps are the only ones that get app-specific check-ins.",
    ),
    Faq(
        "Where does my data live?",
        "On this device. No account, no ads, no analytics and no runtime network dependency. You can export or delete everything from Privacy and data.",
    ),
)

@Composable
private fun FaqCard() {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val motion = LocalIrlMotion.current
    GlassCard {
        SectionLabel("Questions")
        frequentQuestions.forEachIndexed { index, faq ->
            AnimatedListEntry(index) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            open = if (open == index) null else index
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(faq.question, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IrlGlyph(
                            if (open == index) IrlIcon.Collapse else IrlIcon.Expand,
                            irlColors.accentText, Modifier.size(17.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = open == index,
                        enter = if (motion) fadeIn(tween(140)) + expandVertically(tween(180)) else EnterTransition.None,
                        exit = if (motion) fadeOut(tween(100)) + shrinkVertically(tween(150)) else ExitTransition.None,
                    ) {
                        Text(
                            faq.answer, style = MaterialTheme.typography.bodyMedium,
                            color = irlColors.secondaryText, modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatBedtimeWindow(startMinutes: Int?, endMinutes: Int?): String {
    if (startMinutes == null || endMinutes == null || startMinutes == endMinutes) return "Not set"
    val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    val start = LocalTime.of(startMinutes / 60, startMinutes % 60).format(formatter)
    val end = LocalTime.of(endMinutes / 60, endMinutes % 60).format(formatter)
    return "$start to $end"
}

private fun shiftClockMinutes(minutes: Int, delta: Int): Int {
    val total = (minutes + delta) % 1_440
    return if (total < 0) total + 1_440 else total
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BedtimeWindowDialog(
    initialStart: Int?,
    initialEnd: Int?,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
    onClear: () -> Unit,
) {
    val hasExisting = initialStart != null && initialEnd != null && initialStart != initialEnd
    var startMinutes by rememberSaveable { mutableIntStateOf(initialStart ?: SettingsStore.DEFAULT_BEDTIME_START_MINUTES) }
    var endMinutes by rememberSaveable { mutableIntStateOf(initialEnd ?: SettingsStore.DEFAULT_BEDTIME_END_MINUTES) }
    val formatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val startLabel = LocalTime.of(startMinutes / 60, startMinutes % 60).format(formatter)
    val endLabel = LocalTime.of(endMinutes / 60, endMinutes % 60).format(formatter)

    IrlDialog(
        "Bedtime hours",
        "Show a calm reminder when you stay active during these hours.",
        onDismiss,
    ) {
        Text("Common schedules", style = MaterialTheme.typography.titleMedium)
        val commonWindows = remember {
            listOf(
                Pair(22 * 60 + 30, 6 * 60 + 30),
                Pair(SettingsStore.DEFAULT_BEDTIME_START_MINUTES, SettingsStore.DEFAULT_BEDTIME_END_MINUTES),
                Pair(0, 8 * 60),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            commonWindows.forEach { preset ->
                val label = formatBedtimeWindow(preset.first, preset.second)
                val selected = startMinutes == preset.first && endMinutes == preset.second
                IrlButton(label, {
                    startMinutes = preset.first
                    endMinutes = preset.second
                }, filled = selected)
            }
        }
        Text("Bedtime starts: $startLabel", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            IrlButton("-30m", { startMinutes = shiftClockMinutes(startMinutes, -30) }, Modifier.weight(1f))
            IrlButton("+30m", { startMinutes = shiftClockMinutes(startMinutes, 30) }, Modifier.weight(1f))
        }
        Text("Wake up: $endLabel", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            IrlButton("-30m", { endMinutes = shiftClockMinutes(endMinutes, -30) }, Modifier.weight(1f))
            IrlButton("+30m", { endMinutes = shiftClockMinutes(endMinutes, 30) }, Modifier.weight(1f))
        }
        if (startMinutes == endMinutes) {
            Text(
                "Pick different bedtime and wake up times.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (hasExisting) {
            IrlButton("Clear bedtime hours", {
                onClear()
                onDismiss()
            }, Modifier.fillMaxWidth())
        }
        DialogActions("Save hours", onDismiss, enabled = startMinutes != endMinutes) {
            onSave(startMinutes, endMinutes)
            onDismiss()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RioStyleGallery(
    selectedId: String,
    equippedId: String,
    unlockedMilestones: Set<String>,
    onPreview: (RioCosmetic) -> Unit,
    onEquip: (RioCosmetic) -> Unit,
) {
    val preview = RioCosmetic.fromId(selectedId)
    val unlocked = RioMilestones.isUnlocked(preview.id, unlockedMilestones)
    val equipped = preview.id == equippedId
    val colors = irlColors

    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RetroRobot(
                pose = MascotPose(eyes = "smile", gesture = "nod"),
                modifier = Modifier.size(84.dp),
                cosmetic = preview.id,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(preview.title, style = MaterialTheme.typography.titleMedium)
                Text(preview.description, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                Text(
                    when {
                        equipped -> "Equipped · shown everywhere Rio appears"
                        unlocked -> "Preview only · tap Apply to equip"
                        else -> "Locked preview · ${preview.requirementLabel}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unlocked) colors.accentText else colors.secondaryText,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RioCosmetic.entries.forEach { option ->
                val activePreview = option == preview
                val optionUnlocked = RioMilestones.isUnlocked(option.id, unlockedMilestones)
                val optionLabel = if (optionUnlocked) option.title else "${option.title} (Locked)"
                IrlButton(
                    label = optionLabel,
                    onClick = { onPreview(option) },
                    filled = activePreview,
                )
            }
        }
        IrlButton(
            label = when {
                equipped -> "Currently equipped"
                else -> "Apply ${preview.title}"
            },
            onClick = { onEquip(preview) },
            filled = unlocked && !equipped,
            enabled = unlocked && !equipped,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PhoneGateActiveCard(gate: UiActiveGate, onEnd: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(gate.id, gate.phase, gate.endsAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    GlassCard {
        SectionLabel("Active Phone Gate")
        Text("${gate.topicLabel} · ${gate.reason}", style = MaterialTheme.typography.titleMedium)
        Text(
            when (gate.phase) {
                "ACTIVE" -> "Time left: ${PhoneGateRules.formatRemaining((gate.endsAt - now).coerceAtLeast(0L))}"
                "ASKING" -> "Timer ended. Answer Yes or No on the floating pill."
                else -> "Task done. Close the phone or keep going on the floating pill."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = irlColors.accentText,
        )
        if (gate.extraMinutes > 0) {
            Text(
                "Extra time granted: ${gate.extraMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = irlColors.secondaryText,
            )
        }
        IrlButton("End Phone Gate session", onEnd)
    }
}

@Composable
internal fun PrimaryGoalDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable(initial) { mutableStateOf(initial) }
    IrlDialog(
        "What you are working for",
        "IRL shows this reminder when a timer ends or you hit your Reels cap.",
        onDismiss,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(64) },
            label = { Text("Main goal (e.g. Engineering Exam)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        DialogActions("Save", onDismiss) {
            onSave(text.trim())
        }
    }
}

@Composable
private fun ReelsLimitDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable(initial) { mutableStateOf(initial.coerceAtLeast(0).toString()) }
    val parsed = text.trim().toIntOrNull()
    val valid = parsed != null && parsed in ReelsQuota.MIN_LIMIT..ReelsQuota.MAX_LIMIT
    IrlDialog(
        "Daily reel cap",
        "Set the daily count (default 20, or 0 for off) where IRL pauses media and reminds you of your goal.",
        onDismiss,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.filter { ch -> ch.isDigit() }.take(3) },
            label = { Text("Reels per day") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        if (!valid) {
            Text(
                "Enter a number from ${ReelsQuota.MIN_LIMIT} to ${ReelsQuota.MAX_LIMIT}.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        DialogActions("Save cap", onDismiss, enabled = valid) {
            parsed?.let(onSave)
        }
    }
}
