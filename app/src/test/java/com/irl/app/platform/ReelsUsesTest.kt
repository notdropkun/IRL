package com.irl.app.platform

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelsUsesTest {
    @Test
    fun rankDeterminesDailyUsesGrant() {
        for (tier in listOf("Bronze", "Silver", "Gold", "Platinum", "Diamond", "Ascendant", null)) {
            assertEquals(tier ?: "null", ReelsQuota.STANDARD_DAILY_USES, ReelsQuota.dailyUsesForRank(tier))
        }
        assertEquals(ReelsQuota.HIGH_RANK_DAILY_USES, ReelsQuota.dailyUsesForRank("Immortal"))
        assertEquals(ReelsQuota.HIGH_RANK_DAILY_USES, ReelsQuota.dailyUsesForRank("IRL Legend"))
    }

    @Test
    fun firstInitAndDailyStackingWorkWithoutExpiry() {
        val day1 = LocalDate.of(2026, 12, 20)
        val init = ReelsUsesRules.advance(
            today = day1,
            storedUses = 0,
            dailyGrant = ReelsQuota.STANDARD_DAILY_USES,
            initialized = false,
            lastGrantDateStr = null,
        )
        assertEquals(5, init.usesRemaining)
        assertEquals(day1.toString(), init.lastGrantDate)
        assertTrue(init.dirty)

        // Same day does not re-grant.
        val sameDay = ReelsUsesRules.advance(
            today = day1,
            storedUses = 3,
            dailyGrant = ReelsQuota.STANDARD_DAILY_USES,
            initialized = true,
            lastGrantDateStr = day1.toString(),
        )
        assertEquals(3, sameDay.usesRemaining)
        assertFalse(sameDay.dirty)

        // Three days later, unused uses stack with +5/day.
        val day4 = day1.plusDays(3)
        val stacked = ReelsUsesRules.advance(
            today = day4,
            storedUses = 3,
            dailyGrant = ReelsQuota.STANDARD_DAILY_USES,
            initialized = true,
            lastGrantDateStr = day1.toString(),
        )
        assertEquals(18, stacked.usesRemaining)
        assertEquals(day4.toString(), stacked.lastGrantDate)
        assertTrue(stacked.dirty)

        // Catch-up is capped at 30 days.
        val farFuture = day1.plusDays(90)
        val capped = ReelsUsesRules.advance(
            today = farFuture,
            storedUses = 2,
            dailyGrant = ReelsQuota.HIGH_RANK_DAILY_USES,
            initialized = true,
            lastGrantDateStr = day1.toString(),
        )
        assertEquals(2 + 30 * 10, capped.usesRemaining)
        assertEquals(farFuture.toString(), capped.lastGrantDate)
    }

    @Test
    fun clockRollbackNeverRemovesUsesOrRewindsGrantDate() {
        val day10 = LocalDate.of(2026, 12, 10)
        val rolledBack = ReelsUsesRules.advance(
            today = day10.minusDays(5),
            storedUses = 4,
            dailyGrant = ReelsQuota.STANDARD_DAILY_USES,
            initialized = true,
            lastGrantDateStr = day10.toString(),
        )
        assertEquals(4, rolledBack.usesRemaining)
        assertEquals(day10.toString(), rolledBack.lastGrantDate)
        assertFalse(rolledBack.dirty)
    }

    @Test
    fun rankUpgradeTopsUpDeltaOnceAndConsumeStopsAtZero() {
        val initial = ReelsDailyState(
            date = "2026-12-25",
            count = 20,
            bonus = 0,
            usesRemaining = 2,
            dailyUsesGrant = 5,
        )
        val upgraded = ReelsUsesRules.applyRankUpgrade(initial, "Immortal")
        assertEquals(10, upgraded.dailyUsesGrant)
        assertEquals(7, upgraded.usesRemaining)

        // Repeating the same tier does not grant again.
        val repeat = ReelsUsesRules.applyRankUpgrade(upgraded, "IRL Legend")
        assertEquals(10, repeat.dailyUsesGrant)
        assertEquals(7, repeat.usesRemaining)

        // Consume decrements uses and adds bonus reels; stops cleanly at zero.
        val afterOne = ReelsUsesRules.consumeUse(initial.copy(usesRemaining = 1))!!
        assertEquals(0, afterOne.usesRemaining)
        assertEquals(ReelsQuota.BONUS_STEP, afterOne.bonus)
        assertFalse(afterOne.canUseExtra())
        assertNull(ReelsUsesRules.consumeUse(afterOne))
    }
}
