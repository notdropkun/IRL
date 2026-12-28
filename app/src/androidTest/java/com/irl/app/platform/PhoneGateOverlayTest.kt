package com.irl.app.platform

import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PhoneGateOverlayTest {
    @get:Rule val activity = ActivityScenarioRule(ComponentActivity::class.java)

    private lateinit var overlay: PhoneGateOverlay
    private var attachedView: View? = null
    private var attachedParams: WindowManager.LayoutParams? = null
    private val updatedParams = mutableListOf<WindowManager.LayoutParams>()
    private var removedView: View? = null
    private var failAdd = false
    private val starts = mutableListOf<Pair<PhoneGateTopic, String>>()

    @Before fun attach() {
        activity.scenario.onActivity { host ->
            // Attach to a normal application window so the test needs no overlay grant.
            val windows = object : WindowManager by host.windowManager {
                override fun getCurrentWindowMetrics() = host.windowManager.currentWindowMetrics

                override fun addView(view: View, params: ViewGroup.LayoutParams) {
                    if (failAdd) throw SecurityException("overlay denied")
                    host.windowManager.addView(view, params)
                    attachedView = view
                    attachedParams = params as WindowManager.LayoutParams
                }

                override fun updateViewLayout(view: View, params: ViewGroup.LayoutParams) {
                    host.windowManager.updateViewLayout(view, params)
                    updatedParams += params as WindowManager.LayoutParams
                }

                override fun removeViewImmediate(view: View) {
                    removedView = view
                    host.windowManager.removeViewImmediate(view)
                }
            }
            overlay = PhoneGateOverlay(
                context = host,
                windowManager = windows,
                overlayTypeProvider = { WindowManager.LayoutParams.TYPE_APPLICATION },
                onStart = { topic, reason -> starts += topic to reason },
            )
        }
    }

    private fun idle() = InstrumentationRegistry.getInstrumentation().waitForIdleSync()

    @After fun cleanUp() {
        activity.scenario.onActivity { if (::overlay.isInitialized) overlay.hide() }
    }

    @Test fun showAttachesFullScreenFocusableOverlayWithExpectedParams() {
        activity.scenario.onActivity {
            assertTrue(overlay.show(blur = false, reducedMotion = true, hapticsEnabled = true))
            assertTrue(overlay.isShowing)
        }
        idle()
        activity.scenario.onActivity { host ->
            val params = requireNotNull(attachedParams)
            val view = requireNotNull(attachedView)
            assertEquals(WindowManager.LayoutParams.TYPE_APPLICATION, params.type)
            assertEquals(WindowManager.LayoutParams.MATCH_PARENT, params.width)
            assertEquals(WindowManager.LayoutParams.MATCH_PARENT, params.height)
            assertEquals(PixelFormat.TRANSLUCENT, params.format)
            assertEquals(Gravity.FILL, params.gravity)
            assertEquals(0.24f, params.dimAmount, 0.0001f)
            assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, params.softInputMode)
            val flags = params.flags
            assertTrue(flags and WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN != 0)
            assertTrue(flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0)
            assertEquals(0, flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            assertEquals(0, flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
            if (Build.VERSION.SDK_INT >= 28) {
                assertEquals(
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
                    params.layoutInDisplayCutoutMode,
                )
            }
            if (Build.VERSION.SDK_INT >= 31) {
                assertEquals(0, flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            }
            assertTrue(view.isAttachedToWindow)

            val lifecycleOwner = requireNotNull(view.findViewTreeLifecycleOwner())
            assertSame(view, lifecycleOwner)
            assertEquals(Lifecycle.State.RESUMED, lifecycleOwner.lifecycle.currentState)
            val savedStateOwner = requireNotNull(view.findViewTreeSavedStateRegistryOwner())
            assertSame(view, savedStateOwner)
            assertTrue(savedStateOwner.savedStateRegistry.isRestored)
            val backOwner = requireNotNull(view.findViewTreeOnBackPressedDispatcherOwner())
            assertSame(view, backOwner)

            val blurRadiusPx = (34 * host.resources.displayMetrics.density).toInt()
            assertEquals(blurRadiusPx, host.dp(34))
        }
    }

    @Test fun showTwiceAndBlurUpdatesReuseTheSameViewAndParams() {
        activity.scenario.onActivity {
            assertTrue(overlay.show(blur = false, reducedMotion = false, hapticsEnabled = true))
        }
        idle()
        activity.scenario.onActivity {
            val firstView = attachedView
            assertNotNull(firstView)
            assertFalse(overlay.show(blur = true, reducedMotion = true, hapticsEnabled = false))
            assertTrue(overlay.isShowing)
            assertSame(firstView, attachedView)
            if (Build.VERSION.SDK_INT >= 31) {
                val updated = updatedParams.last()
                assertTrue(updated.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0)
                assertTrue(updated.blurBehindRadius > 0)
                overlay.update(blur = false, reducedMotion = false, hapticsEnabled = true)
                val cleared = updatedParams.last()
                assertEquals(0, cleared.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                assertTrue(updated !== cleared)
            }
        }
        idle()
    }

    @Test fun hideRemovesTheViewAndIsIdempotent() {
        activity.scenario.onActivity {
            overlay.hide()
            overlay.update(blur = true, reducedMotion = false, hapticsEnabled = false)
            assertFalse(overlay.isShowing)
            assertTrue(overlay.show(blur = false, reducedMotion = true, hapticsEnabled = false))
        }
        idle()
        activity.scenario.onActivity {
            val view = requireNotNull(attachedView)
            overlay.hide()
            assertFalse(overlay.isShowing)
            assertSame(view, removedView)
            assertNull(view.parent)
            overlay.hide()
            assertFalse(overlay.isShowing)
        }
    }

    @Test fun failedAttachRollsBackAndAllowsRetry() {
        activity.scenario.onActivity {
            failAdd = true
            assertFalse(overlay.show(blur = false, reducedMotion = true, hapticsEnabled = false))
            assertFalse(overlay.isShowing)
            failAdd = false
            assertTrue(overlay.show(blur = false, reducedMotion = true, hapticsEnabled = false))
            assertTrue(overlay.isShowing)
        }
    }

    @Test fun backKeyDispatchesToEnabledCallbacksAndIsConsumed() {
        activity.scenario.onActivity {
            assertTrue(overlay.show(blur = false, reducedMotion = true, hapticsEnabled = false))
        }
        idle()
        activity.scenario.onActivity {
            val view = requireNotNull(attachedView)
            val owner = requireNotNull(view.findViewTreeOnBackPressedDispatcherOwner())
            var backs = 0
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    backs++
                }
            }
            owner.onBackPressedDispatcher.addCallback(callback)

            val down = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
            val up = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)
            assertTrue(view.dispatchKeyEvent(down))
            assertEquals(0, backs)
            assertTrue(view.dispatchKeyEvent(up))
            assertEquals(1, backs)

            callback.remove()
            val home = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HOME)
            assertFalse(view.dispatchKeyEvent(home))
        }
    }

    private fun ComponentActivity.dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
