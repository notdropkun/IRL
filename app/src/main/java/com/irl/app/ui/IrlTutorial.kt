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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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

private enum class TutorialPage(
    val title: String,
    val clip: String,
    val destination: String? = null,
    val guideClip: String? = null,
) {
    Name("What should I call you?", ""),
    Welcome("More life. Less scrolling.", "welcome_intro"),
    Awareness("See where time goes", "onboarding_awareness", "Home", "tab_home"),
    Tasks("Make time for a task", "onboarding_tasks", "Tasks", "tab_tasks"),
    Ranked("See your progress", "onboarding_rewards", "Ranked", "tab_ranked"),
    Settings("Make IRL yours", "onboarding_settings", "Settings", "tab_settings"),
    Access("Set up Android access", "onboarding_permissions"),
}

private enum class TutorialAccess(
    val title: String,
    val detail: String,
    val icon: IrlIcon,
    val button: String,
    val clip: String,
    val action: IrlAction,
) {
    Usage("Usage access", "Measure how long apps are on screen. IRL can’t read what’s inside them.",
        IrlIcon.Usage, "Allow usage access", "permission_usage", IrlAction.OpenUsageAccess),
    Notifications("Notifications", "Show screen-time check-ins and task timers. You can leave these off.",
        IrlIcon.Notification, "Allow notifications", "permission_notifications", IrlAction.RequestNotifications),
    Precise("Precise reminders", "Help task timers notify closer to their scheduled end.",
        IrlIcon.Time, "Open reminder settings", "permission_precise_alarms", IrlAction.OpenAlarmSettings),
    Battery("Battery settings", "Review whether Android may delay background reminders.",
        IrlIcon.Battery, "Open battery settings", "permission_battery", IrlAction.OpenBatterySettings),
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
    var reviewingAccess by rememberSaveable { mutableStateOf<TutorialAccess?>(null) }
    var optionalAccess by rememberSaveable { mutableStateOf(false) }
    var focusedPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionOutcome by rememberSaveable { mutableStateOf<String?>(null) }
    var mascotName by rememberSaveable { mutableStateOf(state.settings.mascotName) }
    var robotEntered by rememberSaveable { mutableStateOf(false) }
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
                pending == TutorialAccess.Notifications.clip ->
                    if (access.canNotify()) null else "permission_notifications_declined"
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
    fun requestAccess(permission: TutorialAccess) {
        pendingPermission = permission.clip
        permissionOutcome = null
        onAction(permission.action)
    }
    fun endVisit() {
        visiting = null
        permissionOutcome = null
    }
    val pages = TutorialPage.entries
    val page = pages[index]
    val motion = LocalIrlMotion.current
    val muted = state.settings.mascotVoiceMuted || LocalTime.now().hour !in 5..21
    LaunchedEffect(Unit) { robotEntered = true }
    val entrance by animateFloatAsState(if (motion && !robotEntered) -1f else 0f,
        if (motion) tween(330) else snap(), label = "Tutorial robot entrance")
    val glide by animateFloatAsState(index.toFloat() / pages.lastIndex, if (motion) tween(420) else snap(), label = "Tutorial robot glide")
    BackHandler(enabled = visiting != null || index > 0) {
        if (visiting != null) endVisit() else if (focusedPermission != null) {
            focusedPermission = null
            permissionOutcome = null
        } else {
            sampleReaction = false
            index--
        }
    }
    val visit = visiting?.let { destination -> pages.firstOrNull { it.destination == destination } }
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
        muted = muted || visit != null,
        reducedMotion = !motion,
    )
    if (visit != null) {
        val permission = reviewingAccess
        val guide = rememberMascotPlayback(
            id = permissionOutcome ?: visit.guideClip,
            request = replay,
            muted = muted || permission != null,
            reducedMotion = !motion,
        )
        val visitAction: (IrlAction) -> Unit = { action ->
            val explanation = TutorialAccess.entries.firstOrNull { it.action == action }
            if (explanation == null) onAction(action) else reviewingAccess = explanation
        }
        Column(Modifier.fillMaxSize()) {
            GlassCard(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IrlButton("Back to tutorial", ::endVisit, icon = IrlIcon.Back)
                    Text("IRL walkthrough", Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.labelLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TutorialRobot(guide, Modifier.size(54.dp), index)
                    TutorialCaption(guide.caption)
                }
            }
            Box(Modifier.weight(1f)) {
                when (visit) {
                    TutorialPage.Awareness -> HomeScreen(state, visitAction) {
                        permissionOutcome = null
                        visiting = TutorialPage.Settings.destination
                    }
                    TutorialPage.Tasks -> TasksScreen(state.tasks, visitAction)
                    TutorialPage.Ranked -> RewardsScreen(state, visitAction)
                    TutorialPage.Settings -> SettingsScreen(state, visitAction, null, onTutorial = null, onBack = ::endVisit)
                    else -> Unit
                }
            }
        }
        if (permission != null) {
            val explanation = rememberMascotPlayback(permission.clip, request = replay, fallbackCaption = permission.detail,
                muted = muted, reducedMotion = !motion)
            IrlDialog(permission.title, null, onDismiss = { reviewingAccess = null }) {
                TutorialRobot(explanation, Modifier.size(72.dp), index)
                TutorialCaption(explanation.caption)
                DialogActions(permission.button, onDismiss = { reviewingAccess = null }) {
                    reviewingAccess = null
                    requestAccess(permission)
                }
            }
        }
        return
    }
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
                BoxWithConstraints(Modifier.fillMaxWidth().clipToBounds()) {
                    val robotSize = minOf(138.dp, maxWidth)
                    val travel = maxWidth - robotSize
                    TutorialRobot(
                        playback,
                        Modifier.offset { IntOffset((travel.toPx() * glide + robotSize.toPx() * entrance).roundToInt(), 0) }
                            .size(robotSize),
                        request = replay + index,
                    ) { replay++ }
                }
                PageTitle(
                    if (page == TutorialPage.Welcome && mascotName.isNotBlank())
                        "Nice to meet you, ${mascotName.trim()}."
                    else page.title,
                )
                if (page != TutorialPage.Name) {
                    TutorialCaption(playback.caption)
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
                    TutorialAccess.Usage, state.permissions.usageGranted, focusedPermission, ::focusPermission, ::requestAccess,
                )
                TutorialPermission(
                    TutorialAccess.Notifications, state.permissions.notificationsGranted, focusedPermission, ::focusPermission, ::requestAccess,
                )
                IrlButton(if (optionalAccess) "Hide optional settings" else "Optional Android settings", {
                    optionalAccess = !optionalAccess
                }, icon = if (optionalAccess) IrlIcon.Collapse else IrlIcon.Expand)
                if (optionalAccess) {
                    if (state.permissions.preciseRemindersConfigurable) TutorialPermission(
                        TutorialAccess.Precise, state.permissions.preciseRemindersAvailable, focusedPermission, ::focusPermission, ::requestAccess,
                    )
                    TutorialPermission(
                        TutorialAccess.Battery, false, focusedPermission, ::focusPermission, ::requestAccess,
                    )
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
private fun TutorialRobot(playback: MascotPlayback, modifier: Modifier, request: Int, onTap: (() -> Unit)? = null) {
    RetroRobot(playback.pose, modifier,
        gestureForMs = if (playback.isSpeaking) 0 else playback.gestureUntilMs,
        request = request, onTap = onTap)
}

@Composable
private fun TutorialCaption(caption: String) {
    Text(caption, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun TutorialPermission(
    permission: TutorialAccess,
    granted: Boolean,
    focused: String?,
    explain: (String) -> Unit,
    request: (TutorialAccess) -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IrlGlyph(permission.icon, irlColors.accentText, Modifier.size(20.dp))
            Text(permission.title, style = MaterialTheme.typography.titleMedium)
        }
        Text(permission.detail, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
        when {
            granted -> Text("Enabled", color = irlColors.accentText)
            focused == permission.clip -> IrlButton(permission.button, { request(permission) })
            else -> IrlButton("Review ${permission.title.replaceFirstChar { it.lowercaseChar() }}", { explain(permission.clip) })
        }
    }
}
