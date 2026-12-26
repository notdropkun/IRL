package com.irl.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelsDetectorTest {
    @Test
    fun viewerTokensMatchOnlyDedicatedReelsAndShortsContainers() {
        for (app in ReelsApp.entries) {
            val token = when (app) {
                ReelsApp.INSTAGRAM -> "com.instagram.android:id/clips_viewer"
                ReelsApp.YOUTUBE -> "com.google.android.youtube:id/reel_recycler"
                ReelsApp.FACEBOOK -> "com.facebook.katana:id/reels_pager"
                ReelsApp.SNAPCHAT -> "com.snapchat.android:id/spotlight_view"
            }
            assertTrue(app.name, ReelsDetector.isReelsContext(app, setOf(token)))
        }
        val homeFeed = setOf(
            "com.instagram.android:id/feed_recycler_view",
            "com.instagram.android:id/main_feed",
            "androidx.recyclerview.widget.RecyclerView",
            "com.google.android.youtube:id/watch_while",
        )
        for (app in ReelsApp.entries) {
            assertFalse(app.name, ReelsDetector.isReelsContext(app, homeFeed))
            assertFalse(app.name, ReelsDetector.isReelsContext(app, emptySet()))
        }
    }

    @Test
    fun onlyForwardScrollsCountAsNextReel() {
        assertTrue(ReelsDetector.isNextReelScroll(scrollDeltaY = 1))
        assertTrue(ReelsDetector.isNextReelScroll(scrollDeltaY = 420))
        assertFalse(ReelsDetector.isNextReelScroll(scrollDeltaY = -1))
        assertFalse(ReelsDetector.isNextReelScroll(scrollDeltaY = 0))
        assertFalse(ReelsDetector.isNextReelScroll(scrollDeltaY = 0, fromIndex = -1, toIndex = -1))
        assertTrue(ReelsDetector.isNextReelScroll(scrollDeltaY = 0, fromIndex = 2, toIndex = 3))
        assertFalse(ReelsDetector.isNextReelScroll(scrollDeltaY = 0, fromIndex = 3, toIndex = 2))
        assertFalse(ReelsDetector.isNextReelScroll(scrollDeltaY = 0, fromIndex = 3, toIndex = 3))
    }

    @Test
    fun onlyTheFeedPagerCountsAsAScrollSource() {
        assertTrue(ReelsDetector.isReelScrollSource(ReelsApp.INSTAGRAM, "androidx.viewpager.widget.ViewPager"))
        assertTrue(ReelsDetector.isReelScrollSource(ReelsApp.INSTAGRAM, "androidx.viewpager2.widget.ViewPager2"))
        // Comments and caption sheets use RecyclerView and must not move the reel count.
        assertFalse(ReelsDetector.isReelScrollSource(ReelsApp.INSTAGRAM, "androidx.recyclerview.widget.RecyclerView"))
        assertFalse(ReelsDetector.isReelScrollSource(ReelsApp.INSTAGRAM, "android.widget.ScrollView"))
        for (app in listOf(ReelsApp.YOUTUBE, ReelsApp.FACEBOOK, ReelsApp.SNAPCHAT)) {
            assertTrue(app.name, ReelsDetector.isReelScrollSource(app, "androidx.recyclerview.widget.RecyclerView"))
            assertTrue(app.name, ReelsDetector.isReelScrollSource(app, "androidx.viewpager.widget.ViewPager"))
            assertFalse(app.name, ReelsDetector.isReelScrollSource(app, "android.widget.ScrollView"))
        }
    }

    @Test
    fun oneSwipeWithSeveralScrollEventsCountsOnce() {
        var state = ReelsScrollState()
        var total = 0
        // A single drag emits several scroll events over a few hundred milliseconds.
        for ((at, dy) in listOf(1_000L to 537, 1_050L to 383, 1_120L to 961, 1_180L to 351)) {
            val outcome = state.onReelScroll(now = at, scrollDeltaY = dy)
            state = outcome.state
            if (outcome.counted) total++
        }
        assertEquals(1, total)
        assertTrue(state.burstCounted)
    }

    @Test
    fun fastFlicksInSeparateBurstsEachCount() {
        var state = ReelsScrollState()
        var total = 0
        // Swipes every 300ms would be lost by a 650ms debounce; bursts still separate them.
        for (at in listOf(1_000L, 1_300L, 1_600L, 1_900L)) {
            val outcome = state.onReelScroll(now = at, scrollDeltaY = 420)
            state = outcome.state
            if (outcome.counted) total++
        }
        assertEquals(4, total)
    }

    @Test
    fun tinyDragsBelowTheThresholdDoNotCount() {
        var state = ReelsScrollState()
        var total = 0
        // A slow 150px drag that never crosses the page-change threshold.
        for ((at, dy) in listOf(1_000L to 80, 1_050L to 40, 1_100L to 30)) {
            val outcome = state.onReelScroll(now = at, scrollDeltaY = dy)
            state = outcome.state
            if (outcome.counted) total++
        }
        assertEquals(0, total)
        // A new gesture also has to cross the threshold on its own.
        val retry = state.onReelScroll(now = 1_500L, scrollDeltaY = 100)
        assertEquals(0, if (retry.counted) 1 else 0)

        // A slow drag split across events counts once it crosses the threshold, then stops.
        var slow = ReelsScrollState()
        val first = slow.onReelScroll(now = 2_000L, scrollDeltaY = 150)
        assertFalse(first.counted)
        slow = first.state
        val second = slow.onReelScroll(now = 2_060L, scrollDeltaY = 120)
        assertTrue(second.counted)
        slow = second.state
        val third = slow.onReelScroll(now = 2_120L, scrollDeltaY = 120)
        assertFalse(third.counted)
    }

    @Test
    fun swipingBackNeverCountsAndClosesTheBurst() {
        var state = ReelsScrollState()
        val back = state.onReelScroll(now = 1_000L, scrollDeltaY = -500)
        assertFalse(back.counted)
        state = back.state
        // A trailing positive bounce in the same gesture stays suppressed.
        val bounce = state.onReelScroll(now = 1_100L, scrollDeltaY = 400)
        assertFalse(bounce.counted)
        state = bounce.state
        // Once the gesture is over, the next forward swipe counts normally.
        val next = state.onReelScroll(now = 1_400L, scrollDeltaY = 400)
        assertTrue(next.counted)
    }

    @Test
    fun forwardPageEventWithZeroDeltaCounts() {
        val outcome = ReelsScrollState().onReelScroll(now = 1_000L, scrollDeltaY = 0, fromIndex = 2, toIndex = 3)
        assertTrue(outcome.counted)
        val samePage = ReelsScrollState().onReelScroll(now = 1_000L, scrollDeltaY = 0, fromIndex = 2, toIndex = 2)
        assertFalse(samePage.counted)
        val backwards = ReelsScrollState().onReelScroll(now = 1_000L, scrollDeltaY = 0, fromIndex = 3, toIndex = 2)
        assertFalse(backwards.counted)
    }

    @Test
    fun enteringReelsIsDebouncedForTwoSeconds() {
        assertTrue(ReelsDetector.shouldCountEntering(now = 1_000L, lastEnteredAt = 0L))
        assertFalse(ReelsDetector.shouldCountEntering(now = 2_999L, lastEnteredAt = 1_000L))
        assertTrue(ReelsDetector.shouldCountEntering(now = 3_000L, lastEnteredAt = 1_000L))
    }

    @Test
    fun dailyLimitZeroMeansUnlimitedAndBonusExtendsTheCap() {
        assertEquals(0, ReelsQuota.normalizeLimit(-5))
        assertEquals(500, ReelsQuota.normalizeLimit(999))
        assertEquals(20, ReelsQuota.normalizeLimit(20))

        val fresh = ReelsDailyState("2026-12-25")
        assertNull(fresh.effectiveLimit(0))
        assertNull(fresh.effectiveLimit(-3))
        assertNull(fresh.remaining(0))
        assertFalse(fresh.isAtLimit(0))
        assertTrue(fresh.isAtLimit(1).not())

        val atCap = ReelsDailyState("2026-12-25", count = 20, bonus = 0)
        assertEquals(20, atCap.effectiveLimit(20))
        assertEquals(0, atCap.remaining(20))
        assertTrue(atCap.isAtLimit(20))
        assertFalse(atCap.isAtLimit(21))

        val withBonus = ReelsDailyState("2026-12-25", count = 20, bonus = 5)
        assertEquals(25, withBonus.effectiveLimit(20))
        assertEquals(5, withBonus.remaining(20))
        assertFalse(withBonus.isAtLimit(20))
        val over = withBonus.copy(count = 25)
        assertTrue(over.isAtLimit(20))

        // Negative stored bonus can never shrink the base limit.
        assertEquals(20, ReelsDailyState("2026-12-25", bonus = -4).effectiveLimit(20))

        // Each supported app maps back to its package and the default set covers all four.
        for (app in ReelsApp.entries) {
            assertEquals(app, ReelsApp.fromPackage(app.packageName))
        }
        assertNull(ReelsApp.fromPackage("com.example.feed"))
        assertEquals(ReelsApp.entries.map { it.packageName }.toSet(), ReelsApp.defaultPackages)
        assertEquals(ReelsApp.defaultPackages, com.irl.app.data.ReelsTargetPackages.toSet())
    }

    @Test
    fun reelsMoodEscalatesProgressivelyWithCount() {
        assertEquals(ReelsMood.FRESH, ReelsMood.fromCount(0))
        assertEquals(ReelsMood.FRESH, ReelsMood.fromCount(4))
        assertEquals(ReelsMood.TIRED, ReelsMood.fromCount(5))
        assertEquals(ReelsMood.TIRED, ReelsMood.fromCount(14))
        assertEquals(ReelsMood.STRAINED, ReelsMood.fromCount(15))
        assertEquals(ReelsMood.STRAINED, ReelsMood.fromCount(29))
        assertEquals(ReelsMood.BURNT_OUT, ReelsMood.fromCount(30))
        assertEquals(ReelsMood.BURNT_OUT, ReelsMood.fromCount(120))
        assertEquals(ReelsMood.BURNT_OUT, ReelsMood.fromCount(2, degradedToday = true))
    }
}
