package com.irl.app.ui

import com.irl.app.data.RankRules
import com.irl.app.platform.IrlNotifications
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundAndRankIntegrityTest {
    @Test
    fun defaultSfxGainAndTaskExpiryPulsesMatchSpecification() {
        assertEquals(0.2f, DEFAULT_SFX_GAIN, 0.0001f)
        assertArrayEquals(
            longArrayOf(0L, 30L, 70L, 30L, 70L, 30L, 70L, 30L, 70L, 30L),
            IrlNotifications.TASK_EXPIRY_PATTERN,
        )
    }

    @Test
    fun allEightRankSilhouettesAndForgeTimelineMatchSpecification() {
        val tierNames = RankRules.tiers.map { it.name }
        assertEquals(8, tierNames.size)
        tierNames.forEach { name ->
            val shape = RankArt.shapes[name]
            assertNotNull("Missing RankArt shape for $name", shape)
            assertTrue(shape!!.parts.isNotEmpty())
            assertEquals(3, shape.tint.size)
        }
        assertEquals(8, tierNames.map { RankArt.shape(it).parts.size to RankArt.shape(it).color }.distinct().size)
        assertEquals(1.50f, FORGE_HOLD_END - FORGE_RETURN_END, 0.001f)
        assertEquals(8.60f, FORGE_END, 0.001f)
    }
}
