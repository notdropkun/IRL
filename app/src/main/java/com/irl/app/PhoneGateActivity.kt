package com.irl.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irl.app.platform.PhoneGatePhase
import com.irl.app.platform.PhoneGateStore
import com.irl.app.ui.IrlTheme
import com.irl.app.ui.PhoneGateScreen
import com.irl.app.ui.UiSettings
import java.util.function.Consumer

/**
 * Translucent, blurred centered "why did you open your phone?" gate launched on unlock.
 * Leaves the underlying screen softly visible and hands directly off to the floating Dynamic Island pill.
 */
class PhoneGateActivity : ComponentActivity() {
    private var blurSupported by mutableStateOf(false)
    private var blurListener: Consumer<Boolean>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = PhoneGateStore(this)
        val existing = store.read()
        if (existing != null && existing.phase != PhoneGatePhase.DONE) {
            finishWithoutAnimation()
            return
        }
        if (existing != null) store.clear()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        configureWindowBlur()

        val app = application as? IrlApplication
        setContent {
            val saved = app?.repository?.settings?.collectAsStateWithLifecycle(initialValue = null)?.value
            val uiSettings = UiSettings(
                appearance = "Dark",
                reducedMotion = saved?.reducedMotion ?: false,
                hapticsEnabled = saved?.hapticsEnabled ?: true,
            )
            IrlTheme(uiSettings) {
                PhoneGateScreen(
                    blurActive = blurSupported,
                    onStart = { topic, reason ->
                        store.start(topic, reason, System.currentTimeMillis())
                        finishWithoutAnimation()
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= 31) {
            blurListener?.let { listener ->
                runCatching { windowManager.removeCrossWindowBlurEnabledListener(listener) }
            }
            blurListener = null
        }
        super.onDestroy()
    }

    private fun configureWindowBlur() {
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val params = window.attributes
        params.dimAmount = 0.24f
        if (Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val radiusPx = (34f * resources.displayMetrics.density).toInt()
            params.blurBehindRadius = radiusPx
            blurSupported = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
            val listener = Consumer<Boolean> { enabled -> blurSupported = enabled }
            blurListener = listener
            runCatching { windowManager.addCrossWindowBlurEnabledListener(listener) }
        }
        window.attributes = params
    }

    private fun finishWithoutAnimation() {
        finish()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
