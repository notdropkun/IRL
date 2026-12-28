package com.irl.app.platform

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.irl.app.ui.IrlTheme
import com.irl.app.ui.LocalHapticsEnabled
import com.irl.app.ui.PhoneGateScreen
import com.irl.app.ui.UiSettings

/**
 * Full-screen WindowManager overlay for the unlock gate. Rendering the Compose picker directly in
 * an overlay avoids launching an Activity, so there is no task, recents entry or activity
 * transition between unlock and the reason picker.
 */
internal class PhoneGateOverlay(
    private val context: Context,
    private val windowManager: WindowManager,
    private val overlayTypeProvider: () -> Int,
    private val onStart: (PhoneGateTopic, String) -> Unit,
) {
    private var view: GateComposeView? = null
    private var blurEnabled = false

    val isShowing: Boolean get() = view != null

    fun show(blur: Boolean, reducedMotion: Boolean, hapticsEnabled: Boolean): Boolean {
        if (view != null) {
            update(blur, reducedMotion, hapticsEnabled)
            return false
        }
        val gateView = GateComposeView(context, blur, reducedMotion, hapticsEnabled, onStart)
        val layoutParams = buildParams(blur)
        val attached = runCatching { windowManager.addView(gateView, layoutParams) }.isSuccess
        if (!attached) {
            gateView.dispose()
            return false
        }
        view = gateView
        blurEnabled = blur
        return true
    }

    fun update(blur: Boolean, reducedMotion: Boolean, hapticsEnabled: Boolean) {
        val current = view ?: return
        current.updateConfig(blur, reducedMotion, hapticsEnabled)
        if (blur != blurEnabled) {
            if (runCatching { windowManager.updateViewLayout(current, buildParams(blur)) }.isSuccess) {
                blurEnabled = blur
            }
        }
    }

    fun hide() {
        val current = view ?: return
        view = null
        runCatching { windowManager.removeViewImmediate(current) }
        current.dispose()
    }

    private fun buildParams(blur: Boolean): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayTypeProvider(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.FILL
            dimAmount = 0.24f
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= 31 && blur) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = dp(34)
            }
        }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics,
    ).toInt()

    private class GateComposeView(
        context: Context,
        initialBlur: Boolean,
        initialReducedMotion: Boolean,
        initialHaptics: Boolean,
        private val onStart: (PhoneGateTopic, String) -> Unit,
    ) : AbstractComposeView(context), LifecycleOwner, SavedStateRegistryOwner, OnBackPressedDispatcherOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val backDispatcher = OnBackPressedDispatcher()

        private var blurActive by mutableStateOf(initialBlur)
        private var reducedMotion by mutableStateOf(initialReducedMotion)
        private var hapticsEnabled by mutableStateOf(initialHaptics)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
        override val onBackPressedDispatcher: OnBackPressedDispatcher get() = backDispatcher

        init {
            setViewTreeLifecycleOwner(this)
            setViewTreeSavedStateRegistryOwner(this)
            setViewTreeOnBackPressedDispatcherOwner(this)
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            // Match the former Activity's dark system-bar style over the translucent scrim.
            if (Build.VERSION.SDK_INT >= 30) {
                windowInsetsController?.setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
            }
        }

        @Composable
        override fun Content() {
            val blur = blurActive
            val reduced = reducedMotion
            val haptics = hapticsEnabled
            val settings = UiSettings(
                appearance = "Dark",
                reducedMotion = reduced,
                hapticsEnabled = haptics,
            )
            CompositionLocalProvider(LocalHapticsEnabled provides haptics) {
                IrlTheme(settings) {
                    PhoneGateScreen(blurActive = blur, onStart = onStart)
                }
            }
        }

        fun updateConfig(blur: Boolean, reduced: Boolean, haptics: Boolean) {
            blurActive = blur
            reducedMotion = reduced
            hapticsEnabled = haptics
        }

        fun dispose() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && onBackPressedDispatcher.hasEnabledCallbacks()) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    onBackPressedDispatcher.onBackPressed()
                }
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }
}
