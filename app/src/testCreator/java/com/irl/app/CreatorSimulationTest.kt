package com.irl.app

import com.irl.app.data.Appearance
import com.irl.app.data.IrlSettings
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

class CreatorSimulationTest {
    @Test
    fun sampleWeeksExerciseEveryGenuineRewardTier() {
        RewardCatalog.tiers.forEach { tier ->
            val percentage = tier.minimum.toInt().coerceAtLeast(2)
            val result = CreatorSimulation.evaluate(percentage)
            assertEquals(tier.id, result.achievementId)
            assertEquals(tier.xp, result.xpAwarded)
        }
        assertEquals(0, CreatorSimulation.evaluate(0).xpAwarded)
    }

    @Test
    fun disablingCosmeticOverridesRestoresThePersistedSettingsObject() {
        val genuine = IrlSettings(dailyGoalMinutes = 120, appearance = Appearance.LIGHT)
        val preview = CosmeticOverrides(enabled = true, appearance = Appearance.DARK, tone = NotificationPersonality.COZY)
        assertEquals(120, preview.applyTo(genuine).dailyGoalMinutes)
        assertEquals(Appearance.DARK, preview.applyTo(genuine).appearance)
        assertSame(genuine, preview.copy(enabled = false).applyTo(genuine))
    }

    @Test
    fun lockedPreviewDoesNotInheritGenuinelyUnlockedCosmetics() {
        val genuine = IrlSettings(
            glassThemeEnabled = true,
            alternateIconEnabled = true,
            notificationPersonality = NotificationPersonality.COZY,
        )
        val preview = CosmeticOverrides(enabled = true, hideGenuineUnlocks = true)
        val locked = preview.applyTo(genuine)
        assertFalse(locked.glassThemeEnabled)
        assertFalse(locked.alternateIconEnabled)
        assertEquals(NotificationPersonality.CASUAL, locked.notificationPersonality)
        assertSame(genuine, preview.copy(enabled = false).applyTo(genuine))
    }
}
