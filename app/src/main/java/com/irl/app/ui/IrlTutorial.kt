package com.irl.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.irl.app.platform.AndroidAccess
import java.time.LocalTime
import kotlin.math.roundToInt

private const val PREFS_INTERESTS = "irl_interests"
private const val KEY_INTERESTS = "selected"

internal data class OnboardingInterest(
    val id: String,
    val label: String,
    val tintHex: Long,
)

internal val OnboardingInterests = listOf(
    OnboardingInterest("music", "Music", 0xFFBC9DFF),
    OnboardingInterest("hobbies", "Hobbies", 0xFFFFBE79),
    OnboardingInterest("family_friends", "Family & friends", 0xFFFFA0BE),
    OnboardingInterest("learning", "Learning", 0xFF87C1FF),
    OnboardingInterest("outdoors", "Outdoors", 0xFF82DDB5),
    OnboardingInterest("anything_else", "Anything else", 0xFFD2DCE6),
)

private enum class TutorialPage(
    val title: String,
    val clip: String,
) {
    Name("What should I call you?", ""),
    Interests("Make time for life.", ""),
    Welcome("More life. Less scrolling.", "welcome_intro"),
    Awareness("See where time goes", "onboarding_awareness"),
    Tasks("Make time for a task", "onboarding_tasks"),
    Spaces("Switch context with Spaces", "onboarding_spaces"),
    Guards("Phone Gate & Reels", "onboarding_awareness"),
    Ranked("Daily XP & Ranked", "onboarding_rewards"),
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
    Usage(
        "Usage access",
        "Measure how long apps are on screen. IRL can’t read what’s inside them.",
        IrlIcon.Usage,
        "Allow usage access",
        "permission_usage",
        IrlAction.OpenUsageAccess,
    ),
    Notifications(
        "Notifications",
        "Show screen-time check-ins and task timers. You can leave these off.",
        IrlIcon.Notification,
        "Allow notifications",
        "permission_notifications",
        IrlAction.RequestNotifications,
    ),
    Precise(
        "Precise reminders",
        "Help task timers notify closer to their scheduled end.",
        IrlIcon.Time,
        "Open reminder settings",
        "permission_precise_alarms",
        IrlAction.OpenAlarmSettings,
    ),
    Battery(
        "Battery settings",
        "Review whether Android may delay background reminders.",
        IrlIcon.Battery,
        "Open battery settings",
        "permission_battery",
        IrlAction.OpenBatterySettings,
    ),
    Accessibility(
        "Phone Gate & Reels service",
        "Lets IRL notice unlocks and Reels/Shorts viewer names only, never text or media.",
        IrlIcon.Check,
        "Open accessibility settings",
        "permission_accessibility",
        IrlAction.OpenAccessibilitySettings,
    ),
    Overlay(
        "Display over other apps",
        "Keeps the movable Dynamic Island pill visible above other apps.",
        IrlIcon.Spark,
        "Open overlay settings",
        "permission_overlay",
        IrlAction.OpenOverlaySettings,
    ),
}

@Composable
internal fun IrlTutorial(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    firstRun: Boolean,
    onFinish: (String?) -> Unit,
) {
    val context = LocalContext.current
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val interestPrefs = remember(context) { context.getSharedPreferences(PREFS_INTERESTS, Context.MODE_PRIVATE) }

    var index by rememberSaveable { mutableIntStateOf(0) }
    var slideDirection by rememberSaveable { mutableIntStateOf(1) }
    var replay by rememberSaveable { mutableIntStateOf(0) }
    var sampleDone by rememberSaveable { mutableStateOf(false) }
    var sampleReaction by rememberSaveable { mutableStateOf(false) }
    var optionalAccess by rememberSaveable { mutableStateOf(false) }
    var focusedPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPermission by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionOutcome by rememberSaveable { mutableStateOf<String?>(null) }
    var mascotName by rememberSaveable { mutableStateOf(state.settings.mascotName) }
    var nameFieldFocused by remember { mutableStateOf(false) }
    var selectedInterests by remember {
        mutableStateOf(interestPrefs.getStringSet(KEY_INTERESTS, emptySet()).orEmpty())
    }
    var robotEntered by rememberSaveable { mutableStateOf(false) }

    fun finish(result: String?) {
        val name = mascotName.trim()
        if (name != state.settings.mascotName) {
            onAction(IrlAction.SetMascotName(name.takeIf(String::isNotEmpty)))
        }
        onFinish(result)
    }

    val access = AndroidAccess(context)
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

    val pages = TutorialPage.entries
    val page = pages[index]
    val motion = LocalIrlMotion.current
    val muted = state.settings.mascotVoiceMuted || LocalTime.now().hour !in 5..21
    LaunchedEffect(Unit) { robotEntered = true }
    val entrance by animateFloatAsState(
        if (motion && !robotEntered) -1f else 0f,
        if (motion) tween(330) else snap(),
        label = "Tutorial Rio entrance",
    )
    val rioController = rememberRioMotionController()

    BackHandler(enabled = index > 0) {
        if (focusedPermission != null) {
            focusedPermission = null
            permissionOutcome = null
        } else {
            sampleReaction = false
            slideDirection = -1
            index--
        }
    }

    val playback = rememberMascotPlayback(
        id = when {
            page == TutorialPage.Name || page == TutorialPage.Interests -> null
            page == TutorialPage.Access -> permissionOutcome ?: focusedPermission ?: page.clip
            page == TutorialPage.Tasks && sampleReaction -> "task_done_b"
            page == TutorialPage.Welcome && !firstRun -> "tutorial_replay"
            page == TutorialPage.Welcome && state.resetCompleted -> "settings_reset"
            else -> page.clip
        },
        request = replay,
        fallbackCaption = page.title,
        muted = muted,
        reducedMotion = !motion,
    )

    val effectivePose = when {
        rioController.activeMovement != null -> MascotPose(eyes = "wide", mouth = "wide", gesture = "none")
        page == TutorialPage.Name && nameFieldFocused -> MascotPose(eyes = "neutral", mouth = "none", gesture = "tilt")
        else -> playback.pose
    }
    val lookOffset = if (page == TutorialPage.Name && nameFieldFocused) Offset(0f, 2.8f) else Offset.Zero

    Screen(header = {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderBar {
                Wordmark()
                Spacer(Modifier.weight(1f))
                IrlButton(if (firstRun) "Skip tutorial" else "Close tutorial", {
                    finish(if (firstRun) "tutorial_skip" else null)
                })
            }
            TutorialProgressBar(currentIndex = index, totalSteps = pages.size)
        }
    }) {
        item {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (!motion) EnterTransition.None togetherWith ExitTransition.None
                    else {
                        val dir = if (slideDirection >= 0) 1 else -1
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 * dir }) togetherWith
                            (fadeOut(tween(150)) +
                                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 8 * dir })
                    }
                },
                label = "TutorialStepTransition",
            ) { activePage ->
                GlassCard {
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().height(if (activePage == TutorialPage.Name || activePage == TutorialPage.Welcome) 118.dp else 94.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (activePage == TutorialPage.Name) {
                            FocusHalo(
                                active = nameFieldFocused,
                                modifier = Modifier.size(136.dp),
                            )
                        }
                        val baseSize = if (activePage == TutorialPage.Name || activePage == TutorialPage.Welcome) 108.dp else 86.dp
                        val robotSize = minOf(baseSize, maxWidth * 0.36f)
                        val safeTravelX = (maxWidth - robotSize) * 0.46f
                        val safeTravelY = 18.dp
                        Box(
                            Modifier.offset {
                                IntOffset(
                                    (safeTravelX.toPx() * rioController.normX.value + robotSize.toPx() * entrance).roundToInt(),
                                    (safeTravelY.toPx() * rioController.normY.value).roundToInt(),
                                )
                            },
                        ) {
                            RetroRobot(
                                pose = effectivePose,
                                modifier = Modifier.size(robotSize),
                                gestureForMs = if (playback.isSpeaking) 0 else playback.gestureUntilMs,
                                request = replay + index,
                                lookOffset = if (nameFieldFocused && activePage == TutorialPage.Name) Offset(0f, 2.8f) else lookOffset,
                                extraTilt = rioController.moveTilt.value,
                                extraGazeX = rioController.gazeOverride.value,
                            ) {
                                view.performLightClick(haptics)
                                rioController.triggerRandom(!motion, sounds)
                                replay++
                            }
                        }
                    }
                    val bubbleText = when {
                        rioController.reactionLine != null && rioController.activeMovement != null -> rioController.reactionLine!!
                        activePage == TutorialPage.Name && nameFieldFocused ->
                            if (mascotName.isBlank()) "I’m Rio — tell me what to call you." else "Nice ring to that, ${mascotName.trim()}."
                        activePage == TutorialPage.Name -> "Hi, I’m Rio. Tap me anytime."
                        activePage == TutorialPage.Interests -> when (selectedInterests.size) {
                            0 -> "Pick anything you’d enjoy spending more time on — completely optional."
                            else -> "${selectedInterests.size} picked. Everything stays only on your phone."
                        }
                        activePage == TutorialPage.Guards -> "Unlock with intent, and watch Rio react inside the floating pill as reels add up."
                        activePage == TutorialPage.Ranked -> "Less screen time than yesterday earns +10 XP per hour saved."
                        activePage == page -> playback.caption
                        else -> activePage.title
                    }
                    if (bubbleText.isNotBlank()) {
                        AnchoredSpeechBubble(
                            text = bubbleText,
                            tail = BubbleTailPosition.TopCenter,
                            backdrop = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PageTitle(
                        when {
                            activePage == TutorialPage.Welcome && mascotName.isNotBlank() ->
                                "Nice to meet you, ${mascotName.trim()}."
                            else -> activePage.title
                        },
                    )
                    when (activePage) {
                        TutorialPage.Welcome -> WelcomeStage()
                        TutorialPage.Awareness -> AwarenessStage()
                        TutorialPage.Tasks -> TasksStage(done = sampleDone)
                        TutorialPage.Spaces -> SpacesStage()
                        TutorialPage.Guards -> GuardsStage()
                        TutorialPage.Ranked -> RankedStage()
                        else -> Unit
                    }
                    if (activePage == TutorialPage.Name) {
                        Text(
                            "Optional. Kept on this device, and you can change it by replaying the tutorial.",
                            color = irlColors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedTextField(
                            value = mascotName,
                            onValueChange = { mascotName = it.take(24) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { nameFieldFocused = it.isFocused },
                            label = { Text("Name or nickname") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        )
                    }
                    if (activePage == TutorialPage.Interests) {
                        Text(
                            "Pick what you want more room for. Optional and kept locally.",
                            color = irlColors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        InterestsGrid(
                            selectedIds = selectedInterests,
                            onToggle = { id ->
                                view.performLightClick(haptics)
                                sounds?.play(IrlSoundCue.CONFIRM)
                                selectedInterests = if (id in selectedInterests) selectedInterests - id else selectedInterests + id
                                interestPrefs.edit().putStringSet(KEY_INTERESTS, selectedInterests).apply()
                            },
                        )
                    }
                    if (activePage == TutorialPage.Guards) {
                        Text(
                            "Phone Gate asks why you unlocked and keeps a movable Dynamic Island pill above apps. Reels counts IG, YT, FB, and SC feeds with no daily cap — Rio tires visually the more you scroll.",
                            color = irlColors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (activePage == TutorialPage.Tasks) {
                        if (sampleDone) {
                            Text(
                                "Sample task completed",
                                color = irlColors.accentText,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        } else {
                            IrlButton("Try marking a task done", {
                                view.performLightClick(haptics)
                                sounds?.play(IrlSoundCue.CONFIRM)
                                sampleDone = true
                                sampleReaction = true
                            }, icon = IrlIcon.Check)
                        }
                    }
                }
            }
        }
        if (page == TutorialPage.Access) item {
            GlassCard {
                Text(
                    "Habit Radar, Bedtime (11 PM to 7 AM), Daily Recap, and IRL Moments start ON by default. Turn any feature off anytime in Settings.",
                    color = irlColors.secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                )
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
                    TutorialPermission(
                        TutorialAccess.Accessibility, state.permissions.accessibilityGranted, focusedPermission, ::focusPermission, ::requestAccess,
                    )
                    TutorialPermission(
                        TutorialAccess.Overlay, state.permissions.overlayGranted, focusedPermission, ::focusPermission, ::requestAccess,
                    )
                    if (state.permissions.preciseRemindersConfigurable) TutorialPermission(
                        TutorialAccess.Precise, state.permissions.preciseRemindersAvailable, focusedPermission, ::focusPermission, ::requestAccess,
                    )
                    TutorialPermission(
                        TutorialAccess.Battery, false, focusedPermission, ::focusPermission, ::requestAccess,
                    )
                    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Camera and NFC (optional)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Requested only when you scan an anchor QR card or write an NFC sticker. No photos or network access.",
                            color = irlColors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Text(
                    "Tune reminders, behavior radar, and Rio anytime in Settings.",
                    color = irlColors.secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Step ${index + 1} of ${pages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = irlColors.secondaryText,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (index > 0) IrlButton("Previous", {
                        sampleReaction = false
                        focusedPermission = null
                        permissionOutcome = null
                        slideDirection = -1
                        index--
                    }, icon = IrlIcon.Back)
                    if (page != TutorialPage.Access) {
                        IrlButton(
                            label = "Next",
                            onClick = {
                                sampleReaction = false
                                slideDirection = 1
                                index++
                            },
                            filled = true,
                            icon = IrlIcon.Arrow,
                        )
                    } else {
                        val label = when {
                            !firstRun -> "Back to Settings"
                            state.permissions.usageGranted && state.permissions.notificationsGranted -> "Get started"
                            else -> "Continue with current access"
                        }
                        IrlButton(
                            label,
                            { finish(if (firstRun) "onboarding_complete" else null) },
                            filled = true,
                            icon = IrlIcon.Check,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InterestsGrid(
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
) {
    val rows = OnboardingInterests.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { interest ->
                    InterestGlassTile(
                        interest = interest,
                        isSelected = interest.id in selectedIds,
                        onClick = { onToggle(interest.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun InterestGlassTile(
    interest: OnboardingInterest,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = irlColors
    val dark = colors.background.luminance() < 0.5f
    val tint = Color(interest.tintHex)
    val tileShape = RoundedCornerShape(22.dp)
    val bgAlpha = if (isSelected) (if (dark) 0.24f else 0.34f) else (if (dark) 0.11f else 0.16f)
    val rimAlpha = if (isSelected) 0.88f else 0.44f
    val interactions = remember { MutableInteractionSource() }
    val scale = pressScale(interactions)
    Box(
        modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; shape = tileShape; clip = true }
            .shadow(if (isSelected) 6.dp else 3.dp, tileShape, clip = false)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = bgAlpha * 1.25f),
                        tint.copy(alpha = bgAlpha * 0.72f),
                    ),
                ),
            )
            .border(
                width = if (isSelected) 1.4.dp else 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(tint.copy(alpha = rimAlpha), colors.rim.copy(alpha = rimAlpha * 0.5f)),
                ),
                shape = tileShape,
            )
            .touchGlareAndElastic(tint, tileShape)
            .clip(tileShape)
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .semantics { selected = isSelected }
            .padding(horizontal = 11.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            InterestGlyph(interest.id, if (isSelected) tint else tint.copy(alpha = 0.85f), Modifier.size(16.dp))
            Text(
                interest.label,
                color = colors.primaryText,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(120)),
            ) {
                IrlGlyph(IrlIcon.Check, tint, Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun InterestGlyph(id: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (id) {
            "music" -> {
                drawCircle(color, 3.2f * u, Offset(7.5f * u, 17.5f * u), style = stroke)
                drawLine(color, Offset(10.7f * u, 17.5f * u), Offset(10.7f * u, 5.5f * u), 1.7f * u, StrokeCap.Round)
                drawLine(color, Offset(10.7f * u, 5.5f * u), Offset(18.5f * u, 7.5f * u), 1.7f * u, StrokeCap.Round)
            }
            "hobbies" -> {
                drawCircle(color, 8.5f * u, Offset(12f * u, 12f * u), style = stroke)
                drawCircle(color, 2.2f * u, Offset(9.5f * u, 10f * u), style = stroke)
                drawCircle(color, 2.2f * u, Offset(14.5f * u, 14f * u), style = stroke)
            }
            "family_friends" -> {
                drawCircle(color, 3.3f * u, Offset(8.5f * u, 8.5f * u), style = stroke)
                drawCircle(color, 3.3f * u, Offset(15.5f * u, 8.5f * u), style = stroke)
                drawArc(color, 180f, 180f, false, Offset(4f * u, 13.5f * u), Size(9f * u, 6f * u), style = stroke)
                drawArc(color, 180f, 180f, false, Offset(11f * u, 13.5f * u), Size(9f * u, 6f * u), style = stroke)
            }
            "learning" -> {
                drawRoundRect(color, Offset(4.5f * u, 5f * u), Size(15f * u, 14f * u), CornerRadius(2.5f * u), style = stroke)
                drawLine(color, Offset(12f * u, 5.5f * u), Offset(12f * u, 18.5f * u), 1.5f * u, StrokeCap.Round)
            }
            "outdoors" -> {
                drawCircle(color, 4.5f * u, Offset(12f * u, 10f * u), style = stroke)
                drawLine(color, Offset(12f * u, 14.5f * u), Offset(12f * u, 20f * u), 1.7f * u, StrokeCap.Round)
            }
            else -> {
                drawCircle(color, 2.2f * u, Offset(6f * u, 12f * u), style = stroke)
                drawCircle(color, 2.2f * u, Offset(12f * u, 12f * u), style = stroke)
                drawCircle(color, 2.2f * u, Offset(18f * u, 12f * u), style = stroke)
            }
        }
    }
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
