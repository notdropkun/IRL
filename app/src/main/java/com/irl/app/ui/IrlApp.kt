package com.irl.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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
            var startupCompleted by rememberSaveable { mutableStateOf(false) }
            val motion = LocalIrlMotion.current
            IrlBackdrop {
                Box(Modifier.fillMaxSize()) {
                    when {
                        !state.ready -> Unit
                        !state.settings.onboarded -> Box(
                            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
                        ) {
                            IrlTutorial(state, onAction, firstRun = true) { result ->
                                tutorialExit = result
                                onAction(IrlAction.FinishOnboarding)
                            }
                        }
                        else -> MainNavigation(state, onAction, creatorSettings, tutorialExit) { tutorialExit = null }
                    }
                    SnackbarHost(
                        snackbar,
                        Modifier.align(Alignment.BottomCenter).widthIn(max = 590.dp).fillMaxWidth()
                            .navigationBarsPadding().imePadding().padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                    AnimatedVisibility(
                        visible = !state.ready || (!startupCompleted && motion),
                        enter = EnterTransition.None,
                        exit = if (motion) fadeOut(tween(260, easing = FastOutSlowInEasing)) else ExitTransition.None,
                    ) {
                        StartupRevealOverlay(
                            ready = state.ready,
                            motion = motion,
                            onDone = { startupCompleted = true },
                        )
                    }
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
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        CompositionLocalProvider(
            LocalDockClearance provides (if (showTabs) 86.dp + navBottom else navBottom),
            LocalFullScreenMoment provides { active -> fullScreenMoment = active },
        ) {
            Box(Modifier.fillMaxSize().then(backdrop?.takeIf { showTabs || destination?.route == SETTINGS_ROUTE }?.capture() ?: Modifier)) {
                if (backdrop != null) {
                    val colors = irlColors
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        drawRect(colors.background)
                        drawRect(
                            Brush.radialGradient(
                                listOf(colors.ambient, colors.background),
                                center = Offset(size.width * .86f, size.height * .05f),
                                radius = size.maxDimension * .63f,
                            ),
                        )
                    }
                }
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
                    composable(Tab.Tasks.route) { TasksScreen(currentState.tasks, dispatch, currentState.newTaskRequest) { openSettings() } }
                    composable(Tab.Ranked.route) { RewardsScreen(currentState, dispatch, celebration) { openSettings() } }
                    composable(SETTINGS_ROUTE) {
                        SettingsScreen(
                            currentState, dispatch, creatorSettings = currentExtension,
                            onTutorial = { nav.navigate("tutorial") { launchSingleTop = true } },
                            onBack = { if (!nav.popBackStack()) selectTab(Tab.Home) },
                        )
                    }
                    composable("tutorial") {
                        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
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
                Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 100.dp)) {
                    MascotCompanion(current.route, currentState, sounds, celebration?.dialogueId.takeIf { current == Tab.Ranked }) {}
                }
            }
        }
    }
}

@Composable
private fun StartupRevealOverlay(ready: Boolean, motion: Boolean, onDone: () -> Unit) {
    val sweep = remember { Animatable(-0.6f) }
    val taglineAlpha = remember { Animatable(0f) }
    val currentReady by rememberUpdatedState(ready)
    val currentOnDone by rememberUpdatedState(onDone)
    val colors = irlColors
    LaunchedEffect(motion) {
        if (motion) {
            sweep.animateTo(1.6f, tween(920, easing = FastOutSlowInEasing))
            taglineAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            delay(160L)
        }
        snapshotFlow { currentReady }.first { it }
        currentOnDone()
    }
    Box(
        Modifier.fillMaxSize().background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val pos = sweep.value
                        val band = size.width * 0.45f
                        val center = pos * size.width
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    LunarSilver.copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.92f),
                                    LunarSilver.copy(alpha = 0.72f),
                                    Color.Transparent,
                                ),
                                start = Offset(center - band, 0f),
                                end = Offset(center + band, size.height),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    },
            ) {
                Text("irl.", color = colors.primaryText, style = MaterialTheme.typography.displayLarge)
            }
            Text(
                "More life. Less scrolling.",
                color = colors.secondaryText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.alpha(if (motion) taglineAlpha.value else 1f),
            )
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
    val dark = colors.background.luminance() < 0.5f
    val scope = rememberCoroutineScope()
    val maxIndex = (Tab.entries.size - 1).toFloat()
    val lensPosition = remember { Animatable(selected.ordinal.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var touchNorm by remember { mutableStateOf(Offset(-1f, -1f)) }
    LaunchedEffect(selected, isDragging, reducedMotion) {
        if (!isDragging) {
            if (reducedMotion) lensPosition.snapTo(selected.ordinal.toFloat())
            else lensPosition.animateTo(selected.ordinal.toFloat(), spring(dampingRatio = .76f, stiffness = 430f))
        }
    }
    val dragScaleX by animateFloatAsState(if (isDragging && !reducedMotion) 1.07f else 1f, spring(stiffness = 500f), label = "Lens drag scaleX")
    val dragScaleY by animateFloatAsState(if (isDragging && !reducedMotion) 1.06f else 1f, spring(stiffness = 500f), label = "Lens drag scaleY")
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    BoxWithConstraints(
        Modifier.navigationBarsPadding().imePadding()
            .widthIn(max = 470.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
            .shadow(9.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .border(0.9.dp, liquidGlassEdge(colors), CircleShape)
            .touchGlareAndElastic(colors.highlight, CircleShape),
    ) {
        val dockWidth = maxWidth
        val trackWidthPx = with(LocalDensity.current) { (dockWidth - 10.dp).toPx().coerceAtLeast(1f) }
        val cellPx = trackWidthPx / Tab.entries.size
        // Observe on Initial pass on the Box wrapping the tab Row so press-and-drag works across tab children.
        val pointerTrackModifier = Modifier.pointerInput(trackWidthPx, cellPx, reducedMotion) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val tracker = VelocityTracker()
                tracker.addPosition(down.uptimeMillis, down.position)
                val lensCenterPx = (currentSelected.ordinal + 0.5f) * cellPx
                if (abs(down.position.x - lensCenterPx) <= cellPx * 0.65f) {
                    val downLensPos = lensPosition.value
                    var latestLensPos = downLensPos
                    var startedDrag = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (startedDrag) change.consume()
                            break
                        }
                        val dxTotal = change.position.x - down.position.x
                        if (!startedDrag && abs(dxTotal) > viewConfiguration.touchSlop * 0.45f) {
                            startedDrag = true
                            isDragging = true
                        }
                        if (startedDrag) {
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val vel = tracker.calculateVelocity().x
                            dragVelocity = (vel / trackWidthPx).coerceIn(-1.5f, 1.5f)
                            touchNorm = Offset(
                                (change.position.x / trackWidthPx).coerceIn(0f, 1f),
                                (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                            )
                            latestLensPos = (downLensPos + dxTotal / cellPx).coerceIn(0f, maxIndex)
                            val targetSnap = latestLensPos
                            scope.launch { lensPosition.snapTo(targetSnap) }
                        }
                    }
                    if (startedDrag) {
                        val velTabsPerSec = tracker.calculateVelocity().x / cellPx
                        val projected = (latestLensPos + velTabsPerSec * 0.12f).coerceIn(0f, maxIndex)
                        val targetTab = Tab.entries[projected.roundToInt().coerceIn(0, Tab.entries.lastIndex)]
                        isDragging = false
                        dragVelocity = 0f
                        touchNorm = Offset(-1f, -1f)
                        scope.launch {
                            if (reducedMotion) lensPosition.snapTo(targetTab.ordinal.toFloat())
                            else lensPosition.animateTo(targetTab.ordinal.toFloat(), spring(dampingRatio = 0.72f, stiffness = 420f))
                        }
                        currentOnSelect(targetTab)
                    }
                }
            }
        }
        LiquidGlassBacking(backdrop = backdrop, cornerRadius = 36.dp)
        Box(Modifier.fillMaxWidth().padding(5.dp).then(pointerTrackModifier)) {
            Box(Modifier.matchParentSize()) {
                val cell = (dockWidth - 10.dp) / Tab.entries.size
                val lensShape = CircleShape
                Box(
                    Modifier
                        .offset { IntOffset((cell.toPx() * lensPosition.value).roundToInt(), 0) }
                        .width(cell).fillMaxHeight()
                        .graphicsLayer {
                            scaleX = dragScaleX
                            scaleY = dragScaleY
                            if (isDragging && !reducedMotion) rotationZ = (dragVelocity * 1.4f).coerceIn(-2f, 2f)
                            shape = lensShape
                            clip = true
                        }
                        .clip(lensShape)
                        .border(0.9.dp, liquidGlassEdge(colors, selection = true), lensShape),
                ) {
                    LiquidGlassBacking(
                        backdrop = backdrop,
                        cornerRadius = 30.dp,
                        selection = true,
                        touchPos = touchNorm,
                        touchStrength = if (isDragging) 1f else 0f,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tab.entries.forEach { tab ->
                    val active = tab == selected
                    val interactions = remember { MutableInteractionSource() }
                    val pressed by interactions.collectIsPressedAsState()
                    val scale = animateFloatAsState(
                        if (pressed && !reducedMotion) .92f else 1f,
                        if (reducedMotion) snap() else spring(dampingRatio = .63f, stiffness = 550f),
                        label = "Dock press scale",
                    )
                    val ink = if (active) colors.accentText else colors.secondaryText
                    Box(
                        Modifier.weight(1f).heightIn(min = 60.dp).clip(CircleShape)
                            .selectable(
                                selected = active,
                                interactionSource = interactions,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(tab) },
                            )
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
}

@Composable
internal fun Screen(
    state: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
    headerTopPadding: Dp? = null,
    content: LazyListScope.() -> Unit,
) {
    val backdrop = rememberGlassBackdrop()
    var headerHeight by remember(header != null) { mutableStateOf(if (header == null) 0.dp else 54.dp) }
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val effectiveTopPadding = headerTopPadding ?: (statusTop + 8.dp)
    val dockClearance = LocalDockClearance.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.widthIn(max = 650.dp).fillMaxSize().align(Alignment.TopCenter)
                .then(backdrop?.capture() ?: Modifier)
                .gradualEdgeFade(
                    irlColors.background,
                    topHeight = if (header == null) 0.dp else effectiveTopPadding + headerHeight * 0.78f,
                    bottomHeight = dockClearance * 0.48f,
                ),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("irl-screen"),
                state = state,
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = effectiveTopPadding + headerHeight + if (header == null) 0.dp else 14.dp,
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
                    .padding(horizontal = 20.dp).padding(top = effectiveTopPadding)
                    .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) { header() }
            }
        }
    }
}
