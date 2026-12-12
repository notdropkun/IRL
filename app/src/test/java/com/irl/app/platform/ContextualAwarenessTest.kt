package com.irl.app.platform

import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.NotificationPersonality
import org.junit.Assert.*
import org.junit.Test

class ContextualAwarenessTest {
    @Test fun countsRecentVisitsOncePerPackageSwitchAndExpiresOldVisits() {
        val minute = MILLIS_PER_MINUTE
        val events = listOf(
            UsageSignal(0, Signal.DISPLAY_ON), UsageSignal(0, Signal.UNLOCKED),
            UsageSignal(0, Signal.APP_RESUMED, "feed", "a"),
            UsageSignal(minute, Signal.APP_RESUMED, "home"),
            UsageSignal(2 * minute, Signal.APP_RESUMED, "feed", "b"),
            UsageSignal(3 * minute, Signal.APP_RESUMED, "feed", "c"),
            UsageSignal(4 * minute, Signal.APP_RESUMED, "home", "b"),
            UsageSignal(5 * minute, Signal.APP_RESUMED, "feed", "d"),
        )
        val sample = requireNotNull(ForegroundAwareness.measure(events, 0, 6 * minute))
        assertEquals(3, sample.recentOpenings)
        assertTrue(loopDue(sample, null, 6 * minute))
        assertFalse(loopDue(sample, minute, 6 * minute))
        val later = requireNotNull(ForegroundAwareness.measure(events, 0, 11 * minute))
        assertEquals(2, later.recentOpenings)
        assertFalse(loopDue(later, null, 11 * minute))
    }

    @Test fun intentionHasOneEligibleWindowPerSelection() {
        val start = 1000L
        assertFalse(intentionDue(start, null, start - 1))
        assertFalse(intentionDue(start, null, start + 9 * MILLIS_PER_MINUTE))
        assertTrue(intentionDue(start, null, start + 10 * MILLIS_PER_MINUTE))
        assertFalse(intentionDue(start, start, start + 30 * MILLIS_PER_MINUTE))
        assertFalse(intentionDue(start, null, start + 121 * MILLIS_PER_MINUTE))
    }

    @Test fun aLoopUsesOneIndividualCardAndRespectsItsThresholdSwipeAndCooldown() {
        val now = 60 * MILLIS_PER_MINUTE
        val sample = ForegroundAppUsage("feed", 6 * MILLIS_PER_MINUTE, now, null, recentOpenings = 4)
        val earlier = AppNoticeHistory("feed", usageBucket = 1, visitStart = now, postedAt = now - 2 * MILLIS_PER_MINUTE)
        fun reason(current: ForegroundAppUsage = sample, enabled: Boolean = true, last: Long? = null,
                   dismissed: Long? = null, history: AppNoticeHistory = earlier) =
            eligibleAppNotice(current, history, now, dismissed, detectLoop = enabled, lastLoopAt = last)
        assertEquals(AppNoticeReason.LOOP, reason())
        assertNull(reason(enabled = false))
        assertNull(reason(current = sample.copy(activeMillis = 4 * MILLIS_PER_MINUTE)))
        assertNull(reason(dismissed = 1))
        assertNull(reason(last = now - 29 * MILLIS_PER_MINUTE))
        assertNull(reason(history = earlier.copy(postedAt = now - 1_000)))
        assertEquals(AppNoticeReason.LOOP, reason(last = now - 30 * MILLIS_PER_MINUTE))
        assertEquals(AppNoticeReason.MILESTONE,
            reason(current = sample.copy(activeMillis = 10 * MILLIS_PER_MINUTE), last = now))
    }

    @Test fun usesObservedLoopCountIntentionAndCompatibleMeme() {
        val event = MessageEvent.APP_RETURN
        val loop = NotificationValues(appName = "Photos", recentOpenings = 4)
        val lines = ChaoticIntensity.entries.map {
            NotificationCopy.message(event, NotificationPersonality.CHAOTIC, 0, loop, intensity = it)
        }
        assertEquals(3, lines.distinct().size)
        assertTrue(lines.all { "Photos" in it })
        assertTrue("4 visits" in lines[1])
        val image = NotificationArt.select(event, NotificationPersonality.CHAOTIC, 0, false,
            preferredReaction = NotificationArt.preferredReaction(event, loop, ChaoticIntensity.MENACE))
        assertTrue("side-eye" in requireNotNull(image).reactionTags)
        for (tone in NotificationPersonality.entries) {
            val text = NotificationCopy.message(MessageEvent.SCREEN, tone, 0, NotificationValues(intention = "Studying"))
            assertTrue("Studying" in text)
            for (scenario in MessageEvent.entries) for (level in ChaoticIntensity.entries) {
                val fallback = NotificationCopy.message(scenario, tone, 0, intensity = level)
                assertTrue(fallback.isNotBlank() && "{{" !in fallback)
            }
        }
    }
}
