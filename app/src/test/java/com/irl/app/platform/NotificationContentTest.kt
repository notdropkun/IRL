package com.irl.app.platform

import com.irl.app.data.NotificationPersonality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationContentTest {
    @Test
    fun chaoticUsesObservedOpeningsOnlyAndRotatesTheJokeWhenCountsChange() {
        val event = MessageEvent.APP_RETURN
        val tone = NotificationPersonality.CHAOTIC
        val index = NotificationCopy.choices(event, tone).indexOfFirst { "{{opens}}" in it }
        val unmeasured = NotificationCopy.select(event, tone, index, NotificationValues(appName = "Photos"))
        assertFalse("{{opens}}" in unmeasured.template)

        val first = NotificationCopy.select(event, tone, index,
            NotificationValues(appName = "Photos", observedAppOpenings = 3))
        assertTrue("3 trips to Photos" in first.text)
        val next = NotificationCopy.select(event, tone, index,
            NotificationValues(appName = "Photos", observedAppOpenings = 4), recentTemplates = setOf(first.template))
        assertFalse(first.template == next.template)
    }

    @Test
    fun chaoticOnlyMentionsTimeRemainingForAnActualRunningTask() {
        val event = MessageEvent.TASK_CREATED
        val tone = NotificationPersonality.CHAOTIC
        val index = NotificationCopy.choices(event, tone).indexOfFirst { "{{remaining}}" in it }
        val draft = NotificationCopy.select(event, tone, index, NotificationValues(taskName = "read"))
        assertFalse("{{remaining}}" in draft.template)
        val running = NotificationCopy.message(event, tone, index,
            NotificationValues(taskName = "read", taskMinutesRemaining = 4))
        assertTrue("4 min left for read" in running)
    }

    @Test
    fun chaoticHasOverOneHundredDistinctOriginalMessagesAndEventSpecificTone() {
        val events = MessageEvent.entries
        val library = events.flatMap { NotificationCopy.choices(it, NotificationPersonality.CHAOTIC) }
        assertTrue(library.distinct().size >= 100)
        events.forEach { event ->
            assertTrue(NotificationCopy.choices(event, NotificationPersonality.CHAOTIC).size >= 10)
            val samples = NotificationPersonality.entries.map { NotificationCopy.message(event, it, 0) }
            assertEquals(samples.size, samples.distinct().size)
        }
    }

    @Test
    fun fillDynamicValuesAndNeverExposeMissingTokens() {
        val templates = NotificationCopy.choices(MessageEvent.APP_RETURN, NotificationPersonality.CHAOTIC)
        val index = templates.indexOfFirst { it.contains("{{app}}") }
        val rendered = NotificationCopy.message(
            MessageEvent.APP_RETURN, NotificationPersonality.CHAOTIC, index,
            values = NotificationValues(appName = "Photos"),
        )
        assertTrue(rendered.contains("Photos"))
        assertFalse(NotificationCopy.message(MessageEvent.APP_RETURN, NotificationPersonality.CHAOTIC, index)
            .contains("{{"))
        val first = NotificationCopy.message(MessageEvent.SCREEN, NotificationPersonality.CHAOTIC, 0)
        val next = NotificationCopy.message(
            MessageEvent.SCREEN, NotificationPersonality.CHAOTIC, 0, recentMessages = setOf(first),
        )
        assertFalse(first == next)
    }

    @Test
    fun imageryRespectsToneAndPackAccessAndSkipsRecentCandidates() {
        val all = NotificationArt.packs.flatMap(NotificationImagePack::images)
        assertEquals(5, NotificationArt.packs.first { it.id == "professional" }.images.size)
        assertEquals(8, NotificationArt.packs.first { it.id == "starter" }.images.size)
        val memes = all.filter { it.category == NotificationImageCategory.REACTION }
        assertEquals(15, memes.size)
        assertEquals(7, NotificationArt.packs.first { it.id == "extended" }.images.size)
        assertTrue(memes.all { it.source.startsWith("https://commons.wikimedia.org/wiki/File:") && it.licenseUrl != null })
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.drawableId }.toSet().size)
        assertTrue(all.all {
            it.localPath.endsWith(".jpg") && it.source.isNotBlank() && it.license.isNotBlank() &&
                it.moodTags.isNotEmpty() && it.reactionTags.isNotEmpty()
        })
        MessageEvent.entries.forEach { event ->
            NotificationPersonality.entries.forEach { tone ->
                val art = NotificationArt.select(event, tone, 0, extendedUnlocked = false)
                assertNotNull(art)
                requireNotNull(art)
                assertTrue(event in art.events)
                assertTrue(tone in art.tones)
                assertEquals(tone == NotificationPersonality.CHAOTIC, art.category == NotificationImageCategory.REACTION)
                assertFalse(art.packId == "extended")
            }
        }
        val chosen = requireNotNull(NotificationArt.select(MessageEvent.APP_RETURN, NotificationPersonality.CHAOTIC, 0, true))
        val next = NotificationArt.select(MessageEvent.APP_RETURN, NotificationPersonality.CHAOTIC, 0, true, setOf(chosen.id))
        assertNotNull(next)
        assertFalse(chosen.id == next?.id)
        assertNull(NotificationArt.select(MessageEvent.SCREEN, NotificationPersonality.MINIMAL, 0, false, all.map { it.id }.toSet()))
    }
}
