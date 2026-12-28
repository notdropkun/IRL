package com.irl.app.platform

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.view.descendants
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DynamicIslandOverlayTest {
    @get:Rule val activity = ActivityScenarioRule(ComponentActivity::class.java)
    private lateinit var overlay: DynamicIslandOverlay
    private lateinit var root: ViewGroup
    private val snapshot = IslandSnapshot(
        reelsApp = ReelsApp.INSTAGRAM, reelsLimit = 20,
        reelsState = ReelsDailyState("2026-12-28", count = 9),
        reducedMotion = true, hapticsEnabled = false,
    )

    @Before fun attach() {
        activity.scenario.onActivity { host ->
            // Attach a normal application window so the test needs no overlay grant.
            val windows = object : WindowManager by host.windowManager {
                override fun getCurrentWindowMetrics() = host.windowManager.currentWindowMetrics

                override fun addView(view: View, params: ViewGroup.LayoutParams) {
                    host.windowManager.addView(view, params)
                    root = view as ViewGroup
                }
            }
            overlay = DynamicIslandOverlay(host, windows, { WindowManager.LayoutParams.TYPE_APPLICATION },
                object : IslandActions {
                    override fun onGateAnswer(done: Boolean) {}
                    override fun onGateClosePhone() {}
                    override fun onGateDismiss() {}
                    override fun onOpenReelsSettings() {}
                    override fun onPauseMedia() {}
                })
            overlay.update(snapshot)
        }
        idle()
    }

    private fun idle() = InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    private fun at(count: Int) = snapshot.copy(reelsState = snapshot.reelsState!!.copy(count = count))
    private fun texts() = root.descendants.filterIsInstance<TextView>().toList()
    private fun expand() {
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(0L, 1L, action, 2f, 2f, 0)
            root.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    @After fun remove() {
        activity.scenario.onActivity { if (::overlay.isInitialized) overlay.detach() }
    }

    @Test fun incrementKeepsViewsAndShowsTheLatestLargeNumber() {
        activity.scenario.onActivity {
            val row = root.getChildAt(0)
            for (count in listOf(10, 11, 14, 15, 0)) {
                overlay.update(at(count))
                assertSame(row, root.getChildAt(0))
                val number = texts().single { it.text.toString() == count.toString() }
                assertTrue(number.textSize >= 15.9f * root.resources.displayMetrics.density)
                assertEquals(0f, number.translationY)
                assertEquals(1f, root.scaleX)
            }
        }
    }

    @Test fun expandedMoodAndCountStayLive() {
        activity.scenario.onActivity {
            expand()
            val summary = texts().single { it.text.contains("Instagram Reels") }
            overlay.update(at(15))
            assertSame(summary, texts().single { it.text.contains("Instagram Reels") })
            assertTrue(summary.text.contains("15 / 20"))
            assertTrue(summary.text.contains(ReelsMood.STRAINED.label))
        }
    }

    @Test fun unlimitedAndCombinedTimerUpdateWithoutMovingTheTimer() {
        val gate = PhoneGateRules.start(PhoneGateTopic.MESSAGES, "Messages", 1000L)
        activity.scenario.onActivity {
            val combined = at(99).copy(gate = gate, gateRemainingMillis = 180_000, reelsLimit = null)
            overlay.update(combined)
            val timer = texts().single { it.text == "MSG 3:00" }
            overlay.update(combined.copy(reelsState = at(100).reelsState, gateRemainingMillis = 179_000))
            assertSame(timer, texts().single { it.text == "MSG 2:59" })
            assertTrue(texts().any { it.text == "100" })
            assertTrue(texts().none { it.text.startsWith("/") })
        }
    }

    @Test fun expandedTimerBarFollowsCountdown() {
        val gate = PhoneGateRules.start(PhoneGateTopic.CALLING, "Calling", 1000L)
        val full = snapshot.copy(gate = gate, gateRemainingMillis = 300_000L)
        activity.scenario.onActivity { overlay.update(full); expand() }
        idle()
        activity.scenario.onActivity { overlay.update(full.copy(gateRemainingMillis = 150_000L)) }
        idle()
        activity.scenario.onActivity {
            assertTrue(texts().any { it.text == "2:30" })
            val bar = root.descendants.filterIsInstance<FrameLayout>().single()
            val fill = bar.getChildAt(0)
            assertEquals(bar.width * 0.5f, fill.width * fill.scaleX, 1f)
        }
    }
}
