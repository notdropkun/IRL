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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
    Settings("settings", "Settings", IrlIcon.Settings),
}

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
    var tutorialExit by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onAction(IrlAction.DismissMessage)
        }
    }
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

@Composable
private fun MainNavigation(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    creatorSettings: (@Composable () -> Unit)?,
    tutorialExit: String?,
    onTutorialDelivered: () -> Unit,
) {
    val nav = rememberNavController()
    val sounds = rememberIrlSounds(state.settings.soundEffectsEnabled)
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
    val showTabs = Tab.entries.any { it.route == destination?.route }
    fun selectTab(tab: Tab) {
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    var handledTaskRequest by rememberSaveable { mutableIntStateOf(0) }
    var handledWidgetRequest by rememberSaveable { mutableIntStateOf(0) }
    val widgetRequested = state.widgetNavigationRequest > 0 && state.widgetNavigationRequest != handledWidgetRequest
    LaunchedEffect(widgetRequested, state.widgetNavigationRequest) {
        if (widgetRequested) {
            selectTab(Tab.Home)
            if (state.widgetCaption == null) handledWidgetRequest = state.widgetNavigationRequest
        }
    }
    LaunchedEffect(state.taskNavigationRequest) {
        if (state.taskNavigationRequest > 0 && state.taskNavigationRequest != handledTaskRequest) {
            selectTab(Tab.Tasks)
            handledTaskRequest = state.taskNavigationRequest
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        NavHost(
            navController = nav,
            startDestination = Tab.Home.route,
            modifier = Modifier.weight(1f),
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
                HomeScreen(currentState, dispatch) { selectTab(Tab.Settings) }
            }
            composable(Tab.Tasks.route) { TasksScreen(currentState.tasks, dispatch) }
            composable(Tab.Ranked.route) { RewardsScreen(currentState, dispatch) }
            composable(Tab.Settings.route) {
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
        val entryCaption = tutorialExit ?: state.widgetCaption.takeIf { widgetRequested }
        MascotCompanion(destination?.route.orEmpty(), state, sounds, entryCaption) {
            if (tutorialExit != null) onTutorialDelivered()
            else handledWidgetRequest = state.widgetNavigationRequest
        }
        if (showTabs) {
            val current = Tab.entries.firstOrNull { tab -> destination?.hierarchy?.any { it.route == tab.route } == true }
            FloatingTabs(current ?: Tab.Home, !motion) { tab ->
                if (tab != current) {
                    if (state.settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    sounds?.click()
                    selectTab(tab)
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
private fun FloatingTabs(selected: Tab, reducedMotion: Boolean, onSelect: (Tab) -> Unit) {
    val colors = irlColors
    val dockLens = rememberDockLens(colors)
    val selectedFill = colors.mutedFill
    val position = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        Tab.entries.lastIndex - selected.ordinal
    } else {
        selected.ordinal
    }
    val indicator = animateFloatAsState(
        position.toFloat(),
        if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 560f),
        label = "Selected tab indicator",
    )
    Row(
        Modifier.widthIn(max = 430.dp).fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp)
            .glassSurface(colors, CircleShape, elevation = 4.dp)
            .then(dockLens)
            .padding(5.dp).drawBehind {
                val gap = 1.dp.toPx()
                val width = (size.width - gap * Tab.entries.lastIndex) / Tab.entries.size
                if (width > 0f) {
                    val radius = minOf(width, size.height) / 2f
                    drawRoundRect(
                        color = selectedFill,
                        topLeft = Offset((width + gap) * indicator.value, 0f),
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(radius),
                    )
                }
            }.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val active = tab == selected
            val ink = if (active) colors.accentText else colors.secondaryText
            Column(
                Modifier.weight(1f).heightIn(min = 51.dp).clip(CircleShape)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                IrlGlyph(tab.icon, ink, Modifier.size(19.dp))
                Text(tab.title, color = ink, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun Screen(
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 650.dp).fillMaxSize().testTag("irl-screen"),
            state = state,
            contentPadding = PaddingValues(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}
