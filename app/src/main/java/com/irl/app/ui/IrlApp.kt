package com.irl.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private enum class Tab(val route: String, val title: String, val icon: IrlIcon) {
    Home("home", "Home", IrlIcon.Home),
    Tasks("tasks", "Tasks", IrlIcon.Task),
    Ranked("rewards", "Ranked", IrlIcon.Reward),
}

internal const val SETTINGS_ROUTE = "settings"

private val LocalDockClearance = staticCompositionLocalOf { 0.dp }
internal val LocalIrlSounds = staticCompositionLocalOf<IrlSounds?> { null }

/** A full-screen moment (the rank forge) hides the dock and mascot so nothing sits above it. */
internal val LocalFullScreenMoment = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
fun IrlApp(state: IrlUiState, onAction: (IrlAction) -> Unit) {
    IrlApp(state, onAction, creatorSettings = null)
}

@Composable
fun IrlApp(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    creatorSettings: (@Composable () -> Unit)?,
) {
    val snackbar = remember { SnackbarHostState() }
    val sounds = rememberIrlSounds(state.settings.soundEffectsEnabled)
    var tutorialExit by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onAction(IrlAction.DismissMessage)
        }
    }
    CompositionLocalProvider(
        LocalIrlSounds provides sounds,
        LocalHapticsEnabled provides state.settings.hapticsEnabled,
    ) {
        IrlTheme(state.settings) {
            IrlBackdrop {
                Column(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            !state.ready -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = irlColors.action)
                            !state.settings.onboarded -> IrlTutorial(state, onAction, firstRun = true) { result ->
                                tutorialExit = result
                                onAction(IrlAction.FinishOnboarding)
                            }
                            else -> MainNavigation(state, onAction, creatorSettings, tutorialExit) { tutorialExit = null }
                        }
                    }
                    SnackbarHost(snackbar, Modifier.widthIn(max = 590.dp).fillMaxWidth().padding(horizontal = 18.dp))
                }
            }
        }
    }
}

@Composable
private fun MainNavigation(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    creatorSettings: (@Composable () -> Unit)?,
    tutorialExit: String?,
    onTutorialDelivered: () -> Unit,
) {
    val nav = rememberNavController()
    val sounds = LocalIrlSounds.current
    val currentSounds by rememberUpdatedState(sounds)
    val entry by nav.currentBackStackEntryAsState()
    val view = LocalView.current
    val currentState by rememberUpdatedState(state)
    val motion by rememberUpdatedState(LocalIrlMotion.current)
    val currentAction by rememberUpdatedState(onAction)
    val currentExtension by rememberUpdatedState(creatorSettings)
    val dispatch = remember { { action: IrlAction -> currentAction(action) } }
    val layoutSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val travel = with(LocalDensity.current) { 10.dp.roundToPx() } * layoutSign
    val destination = entry?.destination
    val currentRoute by rememberUpdatedState(destination?.route)
    val showTabs = Tab.entries.any { it.route == destination?.route }
    val celebration by rememberRankedCelebration(state, destination?.route == Tab.Ranked.route)
    fun selectTab(tab: Tab): Boolean {
        if (nav.currentDestination?.route == tab.route) return false
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        return true
    }
    val openSettings: () -> Unit = { nav.navigate(SETTINGS_ROUTE) { launchSingleTop = true } }
    var fullScreenMoment by remember { mutableStateOf(false) }
    var handledTaskRequest by rememberSaveable { mutableIntStateOf(0) }
    var handledWidgetRequest by rememberSaveable { mutableIntStateOf(0) }
    val taskRequested = state.taskNavigationRequest > 0 && state.taskNavigationRequest != handledTaskRequest
    val widgetRequested = state.widgetNavigationRequest > 0 && state.widgetNavigationRequest != handledWidgetRequest
    LaunchedEffect(widgetRequested, state.widgetNavigationRequest) {
        if (widgetRequested) {
            selectTab(Tab.Home)
            if (state.widgetCaption == null) handledWidgetRequest = state.widgetNavigationRequest
        }
    }
    LaunchedEffect(taskRequested, state.taskNavigationRequest) {
        if (taskRequested) {
            selectTab(Tab.Tasks)
            handledTaskRequest = state.taskNavigationRequest
        }
    }
    val backdrop = rememberGlassBackdrop()
    // Observe the activity here, outside the tab-specific navigation lifecycles.
    val greeting = rememberReturningMascotGreeting(
        homeVisible = destination?.let { it.route == Tab.Home.route },
        hasEntryRequest = tutorialExit != null || widgetRequested || taskRequested,
    )
    val requestedCaption = tutorialExit ?: state.widgetCaption.takeIf { widgetRequested }
    val entryCaption by rememberUpdatedState(requestedCaption ?: greeting.value)
    val entryVoiced by rememberUpdatedState(requestedCaption == null && greeting.value != null)
    val captionDelivered by rememberUpdatedState({
        greeting.value = null
        if (tutorialExit != null) onTutorialDelivered()
        else if (widgetRequested) handledWidgetRequest = state.widgetNavigationRequest
    })
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        CompositionLocalProvider(
            LocalDockClearance provides (if (showTabs) 92.dp else 0.dp),
            LocalFullScreenMoment provides { active -> fullScreenMoment = active },
        ) {
            Box(Modifier.fillMaxSize().then(backdrop?.takeIf { showTabs }?.capture() ?: Modifier)) {
                IrlBackdrop {
                    NavHost(
                        navController = nav,
                        startDestination = Tab.Home.route,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            val direction = tabDirection(initialState.destination.route, targetState.destination.route)
                            when {
                                !motion -> EnterTransition.None
                                direction == 0 -> fadeIn(tween(155))
                                else -> fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { travel * direction }
                            }
                        },
                        exitTransition = {
                            val direction = tabDirection(initialState.destination.route, targetState.destination.route)
                            when {
                                !motion -> ExitTransition.None
                                direction == 0 -> fadeOut(tween(110))
                                else -> fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -travel * direction / 2 }
                            }
                        },
                    ) {
                        composable(Tab.Home.route) {
                            HomeScreen(currentState, dispatch, mascot = { header ->
                                if (currentRoute == Tab.Home.route) {
                                    MascotCompanion(
                                        Tab.Home.route, currentState, currentSounds, entryCaption, entryVoiced,
                                        homeLayout = header, onEntryCaptionDelivered = captionDelivered,
                                    )
                                } else header({ Box(Modifier.size(48.dp)) }, {})
                            }) { openSettings() }
                        }
                        composable(Tab.Tasks.route) { TasksScreen(currentState.tasks, dispatch) { openSettings() } }
                        composable(Tab.Ranked.route) { RewardsScreen(currentState, dispatch, celebration) { openSettings() } }
                        composable(SETTINGS_ROUTE) {
                            SettingsScreen(
                                currentState, dispatch, creatorSettings = currentExtension,
                                onTutorial = { nav.navigate("tutorial") { launchSingleTop = true } },
                                onBack = { if (!nav.popBackStack()) selectTab(Tab.Home) },
                            )
                        }
                        composable("tutorial") {
                            IrlTutorial(currentState, dispatch, firstRun = false) { nav.popBackStack() }
                        }
                    }
                }
            }
        }
        if (showTabs && !fullScreenMoment) {
            val current = Tab.entries.firstOrNull { tab -> destination?.hierarchy?.any { it.route == tab.route } == true }
            FloatingTabs(current ?: Tab.Home, !motion, backdrop) { tab ->
                if (selectTab(tab)) {
                    if (state.settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    sounds?.play(IrlSoundCue.DOCK)
                }
            }
            if (current == Tab.Tasks || current == Tab.Ranked) {
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 100.dp)) {
                    MascotCompanion(current.route, currentState, sounds, celebration?.dialogueId.takeIf { current == Tab.Ranked }) {}
                }
            }
        }
    }
}

private fun tabDirection(from: String?, to: String?): Int {
    val first = Tab.entries.firstOrNull { it.route == from } ?: return 0
    val second = Tab.entries.firstOrNull { it.route == to } ?: return 0
    return second.ordinal.compareTo(first.ordinal)
}

@Composable
private fun FloatingTabs(selected: Tab, reducedMotion: Boolean, backdrop: GlassBackdrop?, onSelect: (Tab) -> Unit) {
    val colors = irlColors
    val indicator = animateFloatAsState(
        selected.ordinal.toFloat(),
        if (reducedMotion) snap() else spring(dampingRatio = .78f, stiffness = 460f),
        label = "Selected tab indicator",
    )
    val edge = Brush.verticalGradient(listOf(colors.highlight.copy(alpha = .74f), colors.rim.copy(alpha = .46f)))
    Box(
        Modifier.widthIn(max = 470.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .touchGlareAndElastic(colors.highlight)
            .shadow(9.dp, CircleShape).clip(CircleShape).border(1.dp, edge, CircleShape),
    ) {
        Box(Modifier.matchParentSize().then(rememberGlassRefraction(backdrop)))
        Box(Modifier.matchParentSize().background(colors.glass.copy(alpha = if (backdrop == null) 1f else .76f)))
        BoxWithConstraints(Modifier.matchParentSize().padding(5.dp)) {
            val cell = maxWidth / Tab.entries.size
            Box(
                Modifier.offset { IntOffset((cell.toPx() * indicator.value).roundToInt(), 0) }
                    .width(cell).fillMaxHeight().clip(CircleShape)
                    .border(1.dp, edge, CircleShape),
            ) {
                Box(Modifier.matchParentSize().then(rememberGlassRefraction(backdrop, selection = true)))
                Box(Modifier.matchParentSize().background(colors.mutedFill.copy(alpha = if (backdrop == null) 1f else .70f)))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(5.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                val interactions = remember { MutableInteractionSource() }
                val pressed by interactions.collectIsPressedAsState()
                val scale = animateFloatAsState(
                    if (pressed && !reducedMotion) .9f else 1f,
                    if (reducedMotion) snap() else spring(dampingRatio = .63f, stiffness = 550f),
                    label = "Dock press scale",
                )
                val ink = if (active) colors.accentText else colors.secondaryText
                Box(
                    Modifier.weight(1f).heightIn(min = 64.dp).clip(CircleShape)
                        .selectable(active, interactions, LocalIndication.current, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        IrlGlyph(tab.icon, ink, Modifier.size(23.dp))
                        Text(tab.title, color = ink, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Screen(
    state: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
    headerTopPadding: Dp = 14.dp,
    content: LazyListScope.() -> Unit,
) {
    // The content is recorded without the header, so the header can refract what slides under it.
    val backdrop = rememberGlassBackdrop()
    var headerHeight by remember(header != null) { mutableStateOf(if (header == null) 0.dp else 60.dp) }
    val density = LocalDensity.current
    val dockClearance = LocalDockClearance.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.widthIn(max = 650.dp).fillMaxSize().align(Alignment.TopCenter)
                .then(backdrop?.capture() ?: Modifier)
                .gradualEdgeFade(
                    irlColors.background,
                    topHeight = if (header == null) 0.dp else headerTopPadding + headerHeight * 0.90f,
                    bottomHeight = dockClearance * 0.48f,
                ),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("irl-screen"),
                state = state,
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = headerTopPadding + headerHeight + if (header == null) 0.dp else 18.dp,
                    end = 20.dp,
                    bottom = 16.dp + dockClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
        if (header != null) {
            Box(
                Modifier.align(Alignment.TopCenter).widthIn(max = 650.dp).fillMaxWidth()
                    .padding(horizontal = 20.dp).padding(top = headerTopPadding)
                    .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) { header() }
            }
        }
    }
}
