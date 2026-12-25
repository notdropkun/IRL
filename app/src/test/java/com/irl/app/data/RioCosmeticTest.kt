package com.irl.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RioCosmeticTest {
    @Test
    fun allFiveFinishesHaveDistinctIdsAndMonotonicMilestoneUnlocks() {
        assertEquals(5, RioCosmetic.entries.size)
        assertEquals(
            setOf("classic", "sage_visor", "desk_lamp", "starlight_visor", "legend_halo"),
            RioCosmetic.entries.map { it.id }.toSet(),
        )

        val baseline = RioMilestones.resolveUnlocked(
            existing = emptySet(),
            completedTasks = 0,
            anchorTriggers = 0,
            completeWeeks = 0,
            rankPoints = 0,
        )
        assertEquals(setOf("classic"), baseline)
        assertTrue(RioMilestones.isUnlocked("classic", emptySet()))
        assertFalse(RioMilestones.isUnlocked("sage_visor", baseline))

        val afterTask = RioMilestones.resolveUnlocked(baseline, 1, 0, 0, 0)
        assertEquals(setOf("classic", "sage_visor"), afterTask)
        assertEquals(listOf(RioCosmetic.SAGE_VISOR), RioMilestones.newlyUnlocked(baseline, afterTask))

        val afterAnchor = RioMilestones.resolveUnlocked(afterTask, 0, 1, 0, 0)
        assertTrue("sage_visor" in afterAnchor) // monotonic preservation
        assertTrue("desk_lamp" in afterAnchor)

        val afterWeekAndRank = RioMilestones.resolveUnlocked(afterAnchor, 1, 1, 1, 5)
        assertEquals(
            RioCosmetic.entries.map { it.id }.toSet(),
            afterWeekAndRank,
        )
    }

    @Test
    fun unknownCosmeticIdsFallbackToClassic() {
        assertEquals(RioCosmetic.CLASSIC, RioCosmetic.fromId(null))
        assertEquals(RioCosmetic.CLASSIC, RioCosmetic.fromId("unknown_skin"))
        assertEquals(RioCosmetic.LEGEND_HALO, RioCosmetic.fromId("LEGEND_HALO"))
    }
}
