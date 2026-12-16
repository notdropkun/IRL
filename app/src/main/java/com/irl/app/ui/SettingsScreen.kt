package com.irl.app.ui

import android.content.ActivityNotFoundException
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.irl.app.BuildConfig
import com.irl.app.data.PhoneIntention
import com.irl.app.data.RankRules

private enum class SettingsPanel(val title: String, val icon: IrlIcon, val summary: String? = null) {
    Monitoring("Screen time", IrlIcon.Usage, "Goal, awareness and intentions"),
    Notifications("Notifications", IrlIcon.Notification, "App reminders, images and follow-ups"),
    Home("Home preferences", IrlIcon.Home, "Recap and activity suggestions"),
    Appearance("Appearance", IrlIcon.Spark, "Theme, motion and icons"),
    Ranks("Ranks and unlocks", IrlIcon.Reward, "How ranks work, earlier unlocks and answers"),
    Android("Android access", IrlIcon.Battery, "Permissions and battery"),
    Privacy("Privacy and data", IrlIcon.Check, "Export or delete local data"),
    About("About IRL", IrlIcon.Settings),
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
    onTutorial: (() -> Unit)?,
    onBack: () -> Unit,
) {
    val settings = state.settings
    val permissions = state.permissions
    val scrollState = rememberLazyListState()
    var interval by rememberSaveable { mutableStateOf<UiInterval?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<SettingsPanel?>(null) }
    var previewing by rememberSaveable { mutableStateOf(false) }
    var choosingIntention by rememberSaveable { mutableStateOf(false) }
    var updateMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showCosmetics by rememberSaveable { mutableStateOf(false) }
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
    if (choosingIntention) {
        IrlDialog("Phone intention", "Get one check-in at an overall usage milestone after ten minutes. Expires after two hours.", { choosingIntention = false }) {
            Presets(PhoneIntention.entries, settings.intention, { it.label }) {
                onAction(IrlAction.SetIntention(it))
                choosingIntention = false
            }
            IrlButton("Close", { choosingIntention = false })
        }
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
                        SettingsHeader(current?.title ?: "Settings") {
                            if (current == null) onBack() else panel = current.parent()
                        }
                    },
                ) {
                    if (current == null) {
                        item {
                            GlassCard(spacing = 0.dp) {
                                listOf(SettingsPanel.Monitoring, SettingsPanel.Notifications, SettingsPanel.Home, SettingsPanel.Appearance, SettingsPanel.Ranks)
                                    .forEachIndexed { index, destination ->
                                        AnimatedListEntry(index) {
                                            SettingLink(destination.title, destination.summary, destination.icon) { panel = destination }
                                        }
                                    }
                            }
                        }
                        item {
                            SectionLabel("Support")
                        }
                        item {
                            GlassCard(spacing = 0.dp) {
                                if (onTutorial != null) {
                                    SettingLink("Replay tutorial", "A quick tour of IRL", IrlIcon.Time, onClick = onTutorial)
                                }
                                listOf(SettingsPanel.Android, SettingsPanel.Privacy, SettingsPanel.About)
                                    .forEachIndexed { index, destination ->
                                        AnimatedListEntry(index + 5) {
                                            SettingLink(destination.title, destination.summary, destination.icon) { panel = destination }
                                        }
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
                            SettingLink("Phone intention", settings.intention.label) { choosingIntention = true }
                            SettingsDivider()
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
                                        for (option in cosmetics) ToggleRow(option.label, null, option.checked) {
                                            onAction(IrlAction.Toggle(option.toggle, it))
                                        }
                                    }
                                }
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
                    if (current == SettingsPanel.About) item(key = "about") {
                        GlassCard {
                            Text("irl. · In Real Life", style = MaterialTheme.typography.titleMedium)
                            Text("More life. Less scrolling.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                            if (state.appVersion.isNotBlank()) {
                                Text("Version ${state.appVersion}", style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                            }
                            IrlButton("Check for updates", {
                                val url = BuildConfig.GITHUB_RELEASE_URL
                                if (url.isBlank()) {
                                    updateMessage = "This build has no GitHub release page configured yet."
                                } else {
                                    try {
                                        uriHandler.openUri(url)
                                    } catch (_: ActivityNotFoundException) {
                                        updateMessage = "Open this address in a browser.\n$url"
                                    } catch (_: IllegalArgumentException) {
                                        updateMessage = "Open this address in a browser.\n$url"
                                    } catch (_: SecurityException) {
                                        updateMessage = "Open this address in a browser.\n$url"
                                    }
                                }
                            })
                            updateMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText) }
                        }
                    }
                    if (current == SettingsPanel.Ranks) {
                        item(key = "ranks") {
                            GlassCard {
                                SectionLabel("How ranks work")
                                Text(
                                    "A rank point needs a complete comparable week where you also met one stable personal goal. A sustainable improvement of 5% or more over your comparable week earns one more point. Points never go down.",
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
internal fun SettingsHeader(title: String, onBack: () -> Unit) {
    HeaderBar {
        HeaderAction(IrlIcon.Back, "Back", onBack)
        HeaderTitle(title, Modifier.weight(1f))
    }
}

@Composable
private fun AppSelectionScreen(panel: SettingsPanel, state: IrlUiState, onAction: (IrlAction) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val visible = state.eligibleApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    Screen(header = { SettingsHeader(panel.title, onBack) }) {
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
        items(visible, key = { it.packageName }) { app ->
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
private fun SettingsDivider() = HorizontalDivider(color = irlColors.rim)

private data class CosmeticOption(val label: String, val toggle: UiToggle, val checked: Boolean)

@Composable
internal fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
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
        if (icon != null) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(irlColors.mutedFill),
                contentAlignment = Alignment.Center) {
                IrlGlyph(icon, irlColors.accentText, Modifier.size(19.dp))
            }
        }
        RowLabel(title, subtitle, Modifier.weight(1f))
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