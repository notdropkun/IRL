package com.irl.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.irl.app.platform.AndroidAccess
import java.time.LocalTime
import kotlin.math.roundToInt

private enum class TutorialPage(val title: String, val clip: String, val destination: String? = null) {
    Name("What should I call you?", ""),
    Welcome("More life. Less scrolling.", "welcome_intro"),
    Awareness("See where time goes", "onboarding_awareness", "Home"),
    Tasks("Make time for a task", "onboarding_tasks", "Tasks"),
    Ranked("See your progress", "onboarding_rewards", "Ranked"),
    Settings("Make IRL yours", "onboarding_settings", "Settings"),
    Access("Set up Android access", "onboarding_permissions"),
}

@Composable
internal fun IrlTutorial(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    firstRun: Boolean,
    onFinish: (String?) -> Unit,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var replay by rememberSaveable { mutableIntStateOf(0) }
    var sampleDone by rememberSaveable { mutableStateOf(false) }
    var sampleReaction by rememberSaveable { mutableStateOf(false) }
    var visiting by rememberSaveable { mutableStateOf<String?>(null) }
    var optionalAccess by rememberSaveable { mutableStateOf(false) }
    var focusedPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionOutcome by rememberSaveable { mutableStateOf<String?>(null) }
    var mascotName by rememberSaveable { mutableStateOf(state.settings.mascotName) }
    fun finish(result: String?) {
        val name = mascotName.trim()
        if (name != state.settings.mascotName) {
            onAction(IrlAction.SetMascotName(name.takeIf(String::isNotEmpty)))
        }
        onFinish(result)
    }
    val access = AndroidAccess(LocalContext.current)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val pending = pendingPermission
        if (pending != null) {
            permissionOutcome = when {
                pending == "permission_usage" && !access.hasUsageAccess() -> "permission_usage_declined"
                pending == "permission_notifications" && !access.canNotify() -> "permission_notifications_declined"
                pending == "permission_precise_alarms" && !access.hasExactAlarms() -> "permission_settings_denied"
                else -> "permission_settings_return"
            }
            pendingPermission = null
        }
    }
    fun focusPermission(clip: String) {
        permissionOutcome = null
        focusedPermission = clip
    }
    fun requestAccess(action: IrlAction) {
        pendingPermission = focusedPermission
        onAction(action)
    }
    val pages = TutorialPage.entries
    val page = pages[index]
    val motion = LocalIrlMotion.current
    val glide by animateFloatAsState(index.toFloat() / pages.lastIndex, if (motion) tween(420) else snap(), label = "Tutorial robot glide")
    BackHandler(enabled = visiting != null || index > 0) {
        if (visiting != null) visiting = null else if (focusedPermission != null) {
            focusedPermission = null
            permissionOutcome = null
        } else {
            sampleReaction = false
            index--
        }
    }
    val visit = visiting
    if (visit != null) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("IRL walkthrough", style = MaterialTheme.typography.labelLarge)
                IrlButton("Back to tutorial", { visiting = null }, icon = IrlIcon.Back)
            }
            if (visit == "Settings") {
                Text(mascotCaption("tab_settings", "Change reminders, appearance and voice here."),
                    modifier = Modifier.padding(horizontal = 18.dp), color = irlColors.secondaryText)
            }
            Box(Modifier.weight(1f)) {
                when (visit) {
                    "Home" -> HomeScreen(state, onAction) { visiting = "Settings" }
                    "Tasks" -> TasksScreen(state.tasks, onAction)
                    "Ranked" -> RewardsScreen(state, onAction)
                    "Settings" -> SettingsScreen(state, onAction, null, { visiting = null }, { visiting = null })
                }
            }
        }
        return
    }
    val playback = rememberMascotPlayback(
        id = when {
            page == TutorialPage.Name -> null
            page == TutorialPage.Access -> permissionOutcome ?: focusedPermission ?: page.clip
            page == TutorialPage.Tasks && sampleReaction -> "task_done_b"
            page == TutorialPage.Welcome && !firstRun -> "tutorial_replay"
            page == TutorialPage.Welcome && state.resetCompleted -> "settings_reset"
            else -> page.clip
        },
        request = replay,
        fallbackCaption = page.title,
        muted = state.settings.mascotVoiceMuted || LocalTime.now().hour !in 5..21,
        reducedMotion = !motion,
    )
    Screen {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("irl.", style = MaterialTheme.typography.headlineMedium, color = irlColors.accentText)
                IrlButton(if (firstRun) "Skip tutorial" else "Close tutorial", {
                    finish(if (firstRun) "tutorial_skip" else null)
                })
            }
        }
        item {
            GlassCard {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val robotSize = minOf(138.dp, maxWidth)
                    val travel = maxWidth - robotSize
                    RetroRobot(
                        playback.pose, Modifier.offset { IntOffset((travel.toPx() * glide).roundToInt(), 0) }.size(robotSize),
                        gestureForMs = if (playback.isSpeaking) 0 else playback.gestureUntilMs,
                        request = replay + index,
                    ) { replay++ }
                }
                PageTitle(
                    if (page == TutorialPage.Welcome && mascotName.isNotBlank())
                        "Nice to meet you, ${mascotName.trim()}."
                    else page.title,
                )
                if (page != TutorialPage.Name) {
                    Text(playback.caption, color = irlColors.secondaryText,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (page == TutorialPage.Name) {
                    Text("Optional. Kept on this device, and you can change it by replaying the tutorial.",
                        color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = mascotName,
                        onValueChange = { mascotName = it.take(24) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name or nickname") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    )
                }
                if (page == TutorialPage.Tasks) {
                    if (sampleDone) {
                        Text("Sample task completed", color = irlColors.accentText,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    } else IrlButton("Try marking a task done", {
                        sampleDone = true
                        sampleReaction = true
                    }, icon = IrlIcon.Check)
                }
                page.destination?.let { destination ->
                    IrlButton("Open $destination", { visiting = destination }, icon = IrlIcon.Arrow)
                }
            }
        }
        if (page == TutorialPage.Access) item {
            GlassCard {
                TutorialPermission(
                    "Usage access", "Measure how long apps are on screen. IRL can’t read what’s inside them.",
                    IrlIcon.Usage, state.permissions.usageGranted, "Allow usage access",
                    reviewed = focusedPermission == "permission_usage",
                    explain = { focusPermission("permission_usage") },
                ) { requestAccess(IrlAction.OpenUsageAccess) }
                TutorialPermission(
                    "Notifications", "Show screen-time check-ins and task timers. You can leave these off.",
                    IrlIcon.Notification, state.permissions.notificationsGranted, "Allow notifications",
                    reviewed = focusedPermission == "permission_notifications",
                    explain = { focusPermission("permission_notifications") },
                ) { requestAccess(IrlAction.RequestNotifications) }
                IrlButton(if (optionalAccess) "Hide optional settings" else "Optional Android settings", {
                    optionalAccess = !optionalAccess
                }, icon = if (optionalAccess) IrlIcon.Collapse else IrlIcon.Expand)
                if (optionalAccess) {
                    if (state.permissions.preciseRemindersConfigurable) TutorialPermission(
                        "Precise reminders", "Help task timers notify closer to their scheduled end.",
                        IrlIcon.Time, state.permissions.preciseRemindersAvailable, "Open reminder settings",
                        reviewed = focusedPermission == "permission_precise_alarms",
                        explain = { focusPermission("permission_precise_alarms") },
                    ) { requestAccess(IrlAction.OpenAlarmSettings) }
                    TutorialPermission(
                        "Battery settings", "Review whether Android may delay background reminders.",
                        IrlIcon.Battery, false, "Open battery settings",
                        reviewed = focusedPermission == "permission_battery",
                        explain = { focusPermission("permission_battery") },
                    ) { requestAccess(IrlAction.OpenBatterySettings) }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Step ${index + 1} of ${pages.size}", style = MaterialTheme.typography.labelMedium,
                    color = irlColors.secondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (index > 0) IrlButton("Previous", {
                        sampleReaction = false
                        focusedPermission = null
                        permissionOutcome = null
                        index--
                    }, icon = IrlIcon.Back)
                    if (page != TutorialPage.Access) {
                        IrlButton("Next", {
                            sampleReaction = false
                            index++
                        }, filled = true, icon = IrlIcon.Arrow)
                    } else {
                        val label = when {
                            !firstRun -> "Back to Settings"
                            state.permissions.usageGranted && state.permissions.notificationsGranted -> "Get started"
                            else -> "Continue with current access"
                        }
                        IrlButton(label, { finish(if (firstRun) "onboarding_complete" else null) },
                            filled = true, icon = IrlIcon.Check)
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialPermission(
    title: String, detail: String, icon: IrlIcon, granted: Boolean, button: String,
    reviewed: Boolean, explain: () -> Unit, onClick: () -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IrlGlyph(icon, irlColors.accentText, Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Text(detail, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
        when {
            granted -> Text("Enabled", color = irlColors.accentText)
            reviewed -> IrlButton(button, onClick)
            else -> IrlButton("Review ${title.replaceFirstChar { it.lowercaseChar() }}", explain)
        }
    }
}
