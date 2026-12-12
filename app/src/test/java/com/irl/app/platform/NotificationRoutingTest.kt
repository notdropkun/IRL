package com.irl.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRoutingTest {
    @Test
    fun recognizedSocialPackagesAreSuggestedOffline() {
        assertTrue(NotificationRouting.isSuggestedSocial("com.instagram.android"))
        assertTrue(NotificationRouting.isSuggestedSocial("com.google.android.youtube"))
        assertFalse(NotificationRouting.isSuggestedSocial("com.example.notes"))
    }

    @Test
    fun onlyFirstRefreshAppliesSuggestionsAndLaterRefreshPreservesManualChoices() {
        val apps = listOf(
            InstalledApp("com.instagram.android", "Instagram", true),
            InstalledApp("com.example.notes", "Notes", false),
        )
        assertEquals(
            setOf("com.instagram.android"),
            NotificationRouting.socialSelection(apps, emptySet(), initialized = false),
        )
        val manual = setOf("com.example.notes")
        assertEquals(manual, NotificationRouting.socialSelection(apps, manual, initialized = true))
    }

    @Test
    fun mutedAppsSuppressBothReminderRoutesButStillRemainSeparateFromSocialSelection() {
        val muted = setOf("com.instagram.android")
        val social = setOf("com.instagram.android", "com.reddit.frontpage")
        assertFalse(NotificationRouting.shouldPostAppReminder("com.instagram.android", muted, social))
        assertTrue(NotificationRouting.shouldPostAppReminder("com.reddit.frontpage", muted, social))
        assertFalse(NotificationRouting.shouldPostHeadsUp("com.instagram.android", muted))
        assertTrue(NotificationRouting.shouldPostHeadsUp("com.reddit.frontpage", muted))
        assertFalse(NotificationRouting.shouldPostHeadsUp(null, muted))
        assertTrue(NotificationRouting.shouldPostHeadsUp(null, emptySet()))
    }

    @Test
    fun notificationCopyUsesOnlyMeasuredAppTimeAndOpenCount() {
        val text = NotificationCopy.message(
            MessageEvent.APP_USAGE,
            com.irl.app.data.NotificationPersonality.CHAOTIC,
            0,
            NotificationValues(appName = "Video", appMinutes = 24),
        )
        assertTrue(text.contains("24 minutes"))
        assertTrue(text.contains("Video"))
        assertFalse(text.contains("null"))
    }
}
