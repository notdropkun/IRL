package com.irl.app.platform

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.irl.app.BuildConfig
import com.irl.app.IrlApplication
import com.irl.app.MainActivity
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.TaskStatus
import java.util.function.Consumer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Accessibility service with two tightly scoped jobs:
 *  - Phone Gate: launch the full-screen reason picker on unlock and keep a floating pill with the
 *    running timer, the Yes / No (+5 min) check-in, and the "close or keep going" follow-up.
 *  - Reels counter: count viewer scrolls in Instagram, YouTube, Facebook and Snapchat using only
 *    view ids and class names (never text or content), show the count while in those apps, and
 *    show a full-screen pause at the daily cap.
 *
 * No foreground service and no network are used. All state lives in local SharedPreferences.
 */
class IrlAccessibilityService : AccessibilityService() {
    private lateinit var gateStore: PhoneGateStore
    private lateinit var reelsStore: ReelsStore
    private var settings: IrlSettings? = null
    private var activeFocusTitle: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())

    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private lateinit var island: DynamicIslandOverlay
    private lateinit var gateOverlay: PhoneGateOverlay
    private var gateOverlayShownAt = 0L
    private var homePackage: String? = null
    private var blurEnabled = false
    private var blurListener: Consumer<Boolean>? = null
    private var blockerView: View? = null
    private var blockerKey: String = ""

    private var screenOn = true
    private var ownActivityOpen = false
    private var foregroundPackage: String? = null
    private var reelsActive = false
    private var lastEnteredAt = 0L
    private var scrollState = ReelsScrollState()
    private var lastScanLogAt = 0L
    private var numberScanPosted = false
    private var refreshPosted = false

    private val gateListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> scheduleRefresh() }
    private val reelsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> scheduleRefresh() }

    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_LOCK_SCREEN) closePhoneFromGate()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    reelsActive = false
                    clearAllOverlays()
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    scheduleRefresh()
                }
                Intent.ACTION_USER_PRESENT -> {
                    screenOn = true
                    gateStore.read()?.let { session ->
                        if (session.phase == PhoneGatePhase.ACTIVE) {
                            val ticked = PhoneGateRules.tick(session, System.currentTimeMillis())
                            if (ticked != session) gateStore.save(ticked)
                        }
                    }
                    onPhoneUnlocked()
                    scheduleRefresh()
                }
            }
        }
    }

    private val refreshRunnable = Runnable {
        refreshPosted = false
        refreshNow()
    }

    private val ticker = object : Runnable {
        override fun run() {
            refreshNow()
            main.postDelayed(this, 1000L)
        }
    }

    private val scanRunnable = Runnable {
        numberScanPosted = false
        scanActiveWindow()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        gateStore = PhoneGateStore(this)
        reelsStore = ReelsStore(this)
        homePackage = runCatching {
            packageManager.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY,
            )?.activityInfo?.packageName
        }.getOrNull()
        island = DynamicIslandOverlay(
            context = this,
            windowManager = windowManager,
            overlayTypeProvider = ::overlayType,
            actions = object : IslandActions {
                override fun onGateAnswer(done: Boolean) = answerGate(done)
                override fun onGateClosePhone() = closePhoneFromGate()
                override fun onGateDismiss() {
                    gateStore.clear()
                    refreshNow()
                }
                override fun onOpenReelsSettings() = openIrlReelsSettings()
                override fun onPauseMedia() = MediaPauseController.pauseActiveMedia(this@IrlAccessibilityService)
            },
        )
        gateOverlay = PhoneGateOverlay(
            context = this,
            windowManager = windowManager,
            overlayTypeProvider = ::overlayType,
            onStart = { topic, reason ->
                gateStore.start(topic, reason, System.currentTimeMillis())
                hideGateOverlay()
                refreshNow()
            },
        )
        if (Build.VERSION.SDK_INT >= 31) {
            blurEnabled = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
            val listener = Consumer<Boolean> { enabled ->
                blurEnabled = enabled
                scheduleRefresh()
            }
            blurListener = listener
            runCatching { windowManager.addCrossWindowBlurEnabledListener(listener) }
        }
        gateStore.registerListener(gateListener)
        reelsStore.registerListener(reelsListener)
        gateStore.read() // touch prefs so the listener registration is live on all vendors
        reelsStore.read()
        screenOn = getSystemService(PowerManager::class.java)?.isInteractive != false
        val app = application as? IrlApplication
        if (app != null) {
            scope.launch {
                app.repository.settings.collect { value ->
                    settings = value
                    debug("settings collected phoneGate=${value.phoneGateEnabled} reels=${value.reelsCounterEnabled} limit=${value.reelsDailyLimit} apps=${value.reelsAppPackages.size}")
                    scheduleRefresh()
                }
            }
            scope.launch {
                app.repository.tasks.collect { list ->
                    activeFocusTitle = list.firstOrNull {
                        it.status == TaskStatus.ACTIVE || it.status == TaskStatus.ELAPSED
                    }?.title
                    scheduleRefresh()
                }
            }
        } else {
            debug("application is not IrlApplication: ${application?.javaClass?.name}")
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(
            this,
            lockReceiver,
            IntentFilter(ACTION_LOCK_SCREEN),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        main.postDelayed(ticker, 1000L)
        scheduleRefresh()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val cls = event.className?.toString().orEmpty()
                debug("win pkg=$pkg cls=$cls")
                onWindowStateChanged(pkg, cls)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (ReelsApp.fromPackage(pkg) != null) {
                    debug("content pkg=$pkg cls=${event.className} reelsActive=$reelsActive fg=$foregroundPackage")
                }
                onWindowContentChanged(pkg)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (ReelsApp.fromPackage(pkg) != null) {
                    debug(
                        "scroll pkg=$pkg cls=${event.className} dy=${event.scrollDeltaY} " +
                            "from=${event.fromIndex} to=${event.toIndex} items=${event.itemCount} " +
                            "reelsActive=$reelsActive fg=$foregroundPackage own=$ownActivityOpen",
                    )
                }
                onViewScrolled(event, pkg)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        if (::gateStore.isInitialized) gateStore.unregisterListener(gateListener)
        if (::reelsStore.isInitialized) reelsStore.unregisterListener(reelsListener)
        if (Build.VERSION.SDK_INT >= 31) {
            blurListener?.let { listener ->
                runCatching { windowManager.removeCrossWindowBlurEnabledListener(listener) }
            }
            blurListener = null
        }
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        try {
            unregisterReceiver(lockReceiver)
        } catch (_: IllegalArgumentException) {
        }
        clearAllOverlays()
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- unlock gate

    private fun onPhoneUnlocked() {
        val current = settings ?: return
        if (!current.phoneGateEnabled) return
        val session = gateStore.read()
        if (session != null && session.phase != PhoneGatePhase.DONE) return
        if (session != null) gateStore.clear()
        if (!::gateOverlay.isInitialized) return
        val attached = gateOverlay.show(blurEnabled, current.reducedMotion, current.hapticsEnabled)
        if (attached) {
            gateOverlayShownAt = System.currentTimeMillis()
            debug("phone gate overlay shown")
        } else if (!gateOverlay.isShowing) {
            debug("phone gate overlay failed to attach")
        }
        scheduleRefresh()
    }

    private val gateOverlayShowing: Boolean
        get() = ::gateOverlay.isInitialized && gateOverlay.isShowing

    private fun hideGateOverlay() {
        if (::gateOverlay.isInitialized) gateOverlay.hide()
    }

    private fun dismissGateOverlayFromForeground() {
        if (!gateOverlayShowing) return
        if (System.currentTimeMillis() - gateOverlayShownAt < GATE_HOME_GRACE_MS) return
        hideGateOverlay()
        scheduleRefresh()
    }

    // ---------------------------------------------------------------- reels detection

    private fun onWindowStateChanged(pkg: String, className: String) {
        // Overlay windows we add ourselves report our package too (class is a layout, not an
        // Activity). Ignore those, or the pill would immediately hide itself after appearing.
        if (pkg == packageName) {
            // Overlay windows we add ourselves report our package too, but only real activities
            // should count as an own foreground screen. Resolving the window class handles both
            // the Creator application id suffix and the Phone Gate overlay's Compose root.
            val ownActivity = className.isNotBlank() && runCatching {
                packageManager.getActivityInfo(ComponentName(pkg, className), 0)
            }.isSuccess
            debug("own window cls=$className ownActivity=$ownActivity")
            if (!ownActivity) return
            // MainActivity, anchor scanner or a launcher alias is in front:
            // hide Reels overlays and forget the previous app.
            reelsActive = false
            scrollState = ReelsScrollState()
            foregroundPackage = null
            ownActivityOpen = true
            dismissGateOverlayFromForeground()
            scheduleRefresh()
            return
        }
        if (isSystemChrome(pkg)) return
        ownActivityOpen = false
        if (pkg == homePackage) dismissGateOverlayFromForeground()
        val changedApp = pkg != foregroundPackage
        if (changedApp) {
            reelsActive = false
            scrollState = ReelsScrollState()
        }
        foregroundPackage = pkg
        val target = ReelsApp.fromPackage(pkg)
        if (target == null) {
            reelsActive = false
            scrollState = ReelsScrollState()
            scheduleRefresh()
            return
        }
        scheduleScan(if (changedApp) 260L else 120L)
        scheduleRefresh()
    }

    private fun onWindowContentChanged(pkg: String) {
        if (pkg == packageName || isSystemChrome(pkg)) return
        val current = settings ?: return
        if (!current.reelsCounterEnabled) return
        if (ReelsApp.fromPackage(pkg) == null) return
        if (pkg != foregroundPackage) {
            foregroundPackage = pkg
            scheduleRefresh()
        }
        scheduleScan(420L)
    }

    private fun onViewScrolled(event: AccessibilityEvent, pkg: String) {
        val current = settings ?: return
        if (!current.reelsCounterEnabled || ownActivityOpen || gateOverlayShowing) return
        val app = ReelsApp.fromPackage(pkg) ?: return
        if (pkg != foregroundPackage || app.packageName !in current.reelsAppPackages) return
        val cls = event.className?.toString().orEmpty()
        if (!ReelsDetector.isReelScrollSource(app, cls)) {
            debug("scroll ignored: source cls=$cls")
            return
        }
        if (!reelsActive) {
            scheduleScan(140L)
            return
        }
        val now = System.currentTimeMillis()
        val outcome = scrollState.onReelScroll(
            now = now,
            scrollDeltaY = event.scrollDeltaY,
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
        )
        scrollState = outcome.state
        if (outcome.counted) {
            val state = reelsStore.increment(now)
            debug("scroll counted cls=$cls dy=${event.scrollDeltaY} from=${event.fromIndex} to=${event.toIndex} count=${state.count}")
        }
    }

    private fun scheduleScan(delayMs: Long) {
        if (numberScanPosted) return
        numberScanPosted = true
        main.postDelayed(scanRunnable, delayMs)
    }

    private fun scanActiveWindow() {
        val current = settings
        if (current == null) {
            debug("scan skip: settings=null")
            return
        }
        val pkg = foregroundPackage
        if (pkg == null) {
            debug("scan skip: fg=null")
            return
        }
        val app = ReelsApp.fromPackage(pkg)
        if (app == null) {
            debug("scan skip: app=null pkg=$pkg")
            return
        }
        if (!current.reelsCounterEnabled || ownActivityOpen || gateOverlayShowing || app.packageName !in current.reelsAppPackages) {
            debug("scan skip: disabled reels=${current.reelsCounterEnabled} own=$ownActivityOpen gate=$gateOverlayShowing inApps=${app.packageName in current.reelsAppPackages}")
            updateReelsContext(false)
            return
        }
        val now = System.currentTimeMillis()
        val root = try {
            rootInActiveWindow
        } catch (e: Exception) {
            debug("scan root exception: ${e.javaClass.simpleName}")
            null
        }
        if (root == null) {
            debug("scan skip: root=null pkg=$pkg")
            return
        }
        val rootPkg = root.packageName?.toString()
        if (rootPkg != pkg) {
            debug("scan skip: rootPkg=$rootPkg pkg=$pkg")
            return
        }
        val tokens = collectTokens(root)
        val detected = ReelsDetector.isReelsContext(app, tokens)
        val wasActive = reelsActive
        reelsActive = detected
        if (!detected) {
            scrollState = ReelsScrollState()
        } else if (!wasActive && ReelsDetector.shouldCountEntering(now, lastEnteredAt)) {
            lastEnteredAt = now
            scrollState = ReelsScrollState()
            reelsStore.increment(now)
            debug("entered reels count=${reelsStore.read(now).count}")
        }
        if (detected != wasActive || now - lastScanLogAt >= 5_000L) {
            lastScanLogAt = now
            val allIds = tokens.filter { it.startsWith(app.packageName) }
            val interesting = tokens.filter { t ->
                t.contains("reel", true) || t.contains("clip", true) || t.contains("pager", true) ||
                    t.contains("short", true) || t.contains("spotlight", true) || t.contains("story", true)
            }
            debug(
                "scan pkg=$pkg detected=$detected was=$wasActive tokens=${tokens.size} " +
                    "interesting=${interesting.take(10)} ids=${allIds.take(8)}",
            )
        }
        scheduleRefresh()
    }

    private fun updateReelsContext(active: Boolean) {
        if (reelsActive == active) return
        reelsActive = active
        scheduleRefresh()
    }

    /**
     * Collects only view-id resource names and class names. Text, content descriptions and any
     * other user data are never read.
     */
    private fun collectTokens(root: AccessibilityNodeInfo): Set<String> {
        val tokens = HashSet<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 450) {
            val node = queue.removeFirst()
            visited++
            node.viewIdResourceName?.let { tokens.add(it) }
            node.className?.toString()?.let { tokens.add(it) }
            val count = node.childCount
            val capped = if (count > 40) 40 else count
            for (i in 0 until capped) {
                val child = try {
                    node.getChild(i)
                } catch (_: Exception) {
                    null
                }
                if (child != null) queue.add(child)
            }
        }
        return tokens
    }

    private fun debug(message: String) {
        if (BuildConfig.DEBUG) Log.i("IrlA11y", message)
    }

    private fun isSystemChrome(pkg: String): Boolean =
        pkg == "com.android.systemui" || pkg == "android" || pkg == "com.android.inputmethod.latin"

    // ---------------------------------------------------------------- overlay state

    private fun scheduleRefresh() {
        if (refreshPosted) return
        refreshPosted = true
        main.postDelayed(refreshRunnable, 50L)
    }

    private fun refreshNow() {
        val current = settings
        val now = System.currentTimeMillis()
        if (current == null || !screenOn) {
            clearAllOverlays()
            return
        }
        var activeGate: PhoneGateSession? = null
        if (current.phoneGateEnabled) {
            var session = gateStore.read()
            if (session != null) {
                val ticked = PhoneGateRules.tick(session, now)
                if (ticked != session) {
                    if (ticked.phase == PhoneGatePhase.ASKING && session.phase == PhoneGatePhase.ACTIVE) {
                        MediaPauseController.pauseActiveMedia(this)
                    }
                    gateStore.save(ticked)
                    session = ticked
                }
                activeGate = session
            }
        } else if (gateStore.read() != null) {
            gateStore.clear()
        }

        if (gateOverlayShowing) {
            if (activeGate != null || !current.phoneGateEnabled) {
                hideGateOverlay()
            } else {
                gateOverlay.update(blurEnabled, current.reducedMotion, current.hapticsEnabled)
                if (::island.isInitialized) island.detach()
                removeOverlay(blockerView)
                blockerView = null
                blockerKey = ""
                return
            }
        }

        val activeGoal = current.primaryGoal.takeIf { it.isNotBlank() }
            ?: activeFocusTitle?.takeIf { it.isNotBlank() }
            ?: activeGate?.reason?.takeIf { it.isNotBlank() }
            ?: IrlSpace.fromId(current.activeSpaceId).takeIf { it != IrlSpace.DEFAULT }?.label.orEmpty()

        val target = ReelsApp.fromPackage(foregroundPackage)
        var islandReelsApp: ReelsApp? = null
        var islandReelsState: ReelsDailyState? = null
        var islandReelsLimit: Int? = null
        val dailyReelsState = if (current.reelsCounterEnabled) reelsStore.read(now) else null
        if (target != null && dailyReelsState != null && !ownActivityOpen && !gateOverlayShowing &&
            target.packageName in current.reelsAppPackages
        ) {
            val limit = dailyReelsState.effectiveLimit(current.reelsDailyLimit)
            if (limit != null && reelsActive && dailyReelsState.isAtLimit(current.reelsDailyLimit)) {
                if (::island.isInitialized) island.detach()
                showBlocker(target, dailyReelsState, limit, current.reducedMotion, activeGoal)
                return
            }
            removeOverlay(blockerView)
            blockerView = null
            blockerKey = ""
            islandReelsApp = target
            islandReelsState = dailyReelsState
            islandReelsLimit = limit
        } else {
            removeOverlay(blockerView)
            blockerView = null
            blockerKey = ""
        }

        if (::island.isInitialized) {
            island.update(
                IslandSnapshot(
                    gate = activeGate,
                    gateRemainingMillis = activeGate?.let { PhoneGateRules.remainingMillis(it, now) } ?: 0L,
                    reelsApp = islandReelsApp,
                    reelsState = islandReelsState,
                    reelsLimit = islandReelsLimit,
                    todayReelsCount = dailyReelsState?.count ?: 0,
                    todayReelsDegraded = dailyReelsState?.degradedToday == true,
                    activeGoal = activeGoal,
                    blurEnabled = blurEnabled,
                    reducedMotion = current.reducedMotion,
                    hapticsEnabled = current.hapticsEnabled,
                ),
            )
        }
    }

    private fun clearAllOverlays() {
        hideGateOverlay()
        if (::island.isInitialized) island.detach()
        removeOverlay(blockerView)
        blockerView = null
        blockerKey = ""
    }

    private fun removeOverlay(view: View?) {
        if (view == null) return
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: Exception) {
        }
    }

    private fun addOverlay(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
        }
    }

    private fun overlayType(): Int =
        if (Settings.canDrawOverlays(this)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        }

    private fun baseParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

    private fun answerGate(done: Boolean) {
        val session = gateStore.read() ?: return
        if (session.phase != PhoneGatePhase.ASKING) return
        if (done) {
            closePhoneFromGate()
            return
        }
        val updated = PhoneGateRules.answer(session, done = false, now = System.currentTimeMillis())
        gateStore.save(updated)
        refreshNow()
    }

    private fun closePhoneFromGate() {
        gateStore.clear()
        hideGateOverlay()
        refreshNow()
        // Lock the phone when the system allows it; otherwise at least leave the app to Home.
        if (!performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    private fun openIrlReelsSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            putExtra("irl_destination", "settings_reels")
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun showBlocker(
        app: ReelsApp,
        state: ReelsDailyState,
        limit: Int,
        reducedMotion: Boolean,
        activeGoal: String,
    ) {
        val key = "${app.packageName}|${state.count}|${state.bonus}|$limit|${state.degradedToday}|$activeGoal|$blurEnabled"
        if (key == blockerKey && blockerView?.isAttachedToWindow == true) return
        MediaPauseController.pauseActiveMedia(this)
        removeOverlay(blockerView)
        blockerKey = key

        val scrimColor = if (blurEnabled) 0x5A070B11 else 0xA8070B11.toInt()
        val root = FrameLayout(this).apply {
            setBackgroundColor(scrimColor)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = LiquidGlassDrawable(
                cornerRadiusPx = dp(30).toFloat(),
                blurEnabled = blurEnabled,
                accentColor = COLOR_DANGER,
                isCard = true,
                strokeWidthPx = dp(1).toFloat(),
            )
        }
        card.addView(
            IslandMascotView(this, dp(54)).apply {
                reelsCount = maxOf(state.count, 30)
                degraded = true
            },
        )
        val badge = TextView(this).apply {
            text = "${app.shortLabel} · ${state.count} / $limit"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(COLOR_DANGER)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            includeFontPadding = false
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(0x28FF5A4E)
                setStroke(dp(1), 0x66FF5A4E)
            }
        }
        card.addView(
            badge,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) },
        )
        card.addView(
            label("You hit ${state.count} / $limit reels", 23f, COLOR_PRIMARY, bold = true).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) },
        )
        val reminderCopy = if (activeGoal.isNotBlank()) {
            "Remember what you are working for: $activeGoal. Do not trade your focus for another five reels."
        } else {
            "You already reached your cap in ${app.label}. Every continue from here drains discipline and drops your rank."
        }
        card.addView(
            label(
                reminderCopy,
                14f,
                COLOR_SECONDARY,
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 4
                setLineSpacing(dp(2).toFloat(), 1f)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) },
        )
        card.addView(
            label(
                "Continuing deducts 50 XP (-1 Rank point) and leaves Rio burnt out today.",
                12f,
                COLOR_DANGER,
                bold = true,
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) },
        )
        card.addView(
            blockerButton("Stop · Turn screen off", filled = true) {
                foregroundPackage = null
                reelsActive = false
                removeOverlay(blockerView)
                blockerView = null
                blockerKey = ""
                if (!performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(20) },
        )
        card.addView(
            blockerButton(
                "Continue (+${ReelsQuota.BONUS_STEP} · -50 XP & De-level)",
                filled = false,
                enabled = true,
            ) {
                reelsStore.addBonus(ReelsQuota.BONUS_STEP)
                reelsStore.markDegraded()
                (application as? IrlApplication)?.let { irlApp ->
                    scope.launch(Dispatchers.IO) {
                        irlApp.repository.applyDisciplinePenalty(50, "reels_override")
                    }
                }
                refreshNow()
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(10) },
        )
        val cardLp = FrameLayout.LayoutParams(
            minOf(resources.displayMetrics.widthPixels - dp(44), dp(360)),
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        )
        root.addView(card, cardLp)
        if (!reducedMotion) {
            root.alpha = 0f
            card.scaleX = 0.90f
            card.scaleY = 0.90f
        }
        val params = baseParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        ).apply {
            gravity = Gravity.FILL
            // Full-screen window receives all touches, so the feed underneath is not reachable.
            flags = flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            if (Build.VERSION.SDK_INT >= 31 && blurEnabled) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = dp(32)
            }
        }
        blockerView = root
        addOverlay(root, params)
        if (!reducedMotion) {
            root.animate().alpha(1f).setDuration(200).start()
            card.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240)
                .setInterpolator(OvershootInterpolator(0.9f))
                .start()
        }
    }

    // ---------------------------------------------------------------- view helpers

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()

    private fun label(
        value: CharSequence,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        maxWidthDp: Int = 280,
    ): TextView = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        maxWidth = dp(maxWidthDp)
        includeFontPadding = false
        if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun blockerButton(
        value: String,
        filled: Boolean,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ): TextView =
        TextView(this).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTextColor(
                when {
                    !enabled -> COLOR_SECONDARY
                    filled -> COLOR_ON_ACCENT
                    else -> COLOR_PRIMARY
                },
            )
            alpha = if (enabled) 1f else 0.52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26).toFloat()
                if (filled && enabled) setColor(COLOR_PRIMARY) else setColor(COLOR_GHOST_FILL)
                if (!filled || !enabled) setStroke(dp(1), COLOR_PILL_STROKE)
            }
            isEnabled = enabled
            isClickable = enabled
            isFocusable = enabled
            if (enabled) setOnClickListener { onClick() }
        }

    internal companion object {
        const val ACTION_LOCK_SCREEN = "com.irl.app.action.LOCK_SCREEN"
        private const val GATE_HOME_GRACE_MS = 500L
        const val COLOR_PRIMARY = 0xFFF3F6FA.toInt()
        const val COLOR_SECONDARY = 0xFFC0CBD7.toInt()
        const val COLOR_ON_ACCENT = 0xFF10161D.toInt()
        const val COLOR_DANGER = 0xFFFF6B5E.toInt()
        const val COLOR_PILL_STROKE = 0x44FFFFFF
        const val COLOR_GHOST_FILL = 0x26FFFFFF
    }
}
