package com.irl.app

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.PhoneIntention
import com.irl.app.platform.MessageEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CreatorAwarenessAndroidTest {
    @Test
    fun loopAndIntentionPreviewsPostPrivateSampleCopyAndKeepGenuineHistory() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as IrlApplication
        val manager = requireNotNull(app.getSystemService(NotificationManager::class.java))
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        suspend fun genuineData() = JSONObject(app.repository.exportJson()).apply { remove("exportedAt") }.toString()
        suspend fun posted(event: MessageEvent): Notification = withTimeout(5_000) {
            var result = manager.activeNotifications.firstOrNull { it.tag == "creator_sample" && it.id == event.ordinal }
            while (result == null) {
                delay(50)
                result = manager.activeNotifications.firstOrNull { it.tag == "creator_sample" && it.id == event.ordinal }
            }
            result.notification
        }
        val loop = MessageEvent.APP_RETURN
        val intention = MessageEvent.EXTENDED
        val before = genuineData()
        try {
            assertTrue(CreatorPreviews.show(app, loop, NotificationPersonality.CHAOTIC, images = true,
                sampleXp = 0, intensity = ChaoticIntensity.UNHINGED, recentOpenings = 4))
            val loopNotice = posted(loop)
            val loopText = loopNotice.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
            assertTrue(loopText, loopText.contains("4 visits to Sample app in ten minutes"))
            assertEquals("irl_creator_tests", loopNotice.channelId)
            assertEquals(Notification.VISIBILITY_PRIVATE, loopNotice.visibility)

            assertTrue(CreatorPreviews.show(app, intention, NotificationPersonality.MINIMAL, images = false,
                sampleXp = 0, intention = PhoneIntention.STUDY.label))
            val intentionNotice = posted(intention)
            assertEquals("Your intention: Studying.", intentionNotice.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            assertEquals(loopNotice.channelId, intentionNotice.channelId)
            assertEquals(before, genuineData())
        } finally {
            manager.cancel("creator_sample", loop.ordinal)
            manager.cancel("creator_sample", intention.ordinal)
        }
    }

    @Test
    fun simulatedMilestonesUseOneNoticeAndDoNotRepostInTheSameBucket() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val manager = requireNotNull(app.getSystemService(NotificationManager::class.java))
        val tag = "creator_awareness_milestone"
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        suspend fun waitForNotice(visible: Boolean) = withTimeout(5_000) {
            while (manager.activeNotifications.any { it.tag == tag && it.id == 1 } != visible) delay(50)
        }
        try {
            for (milestone in 0L..2L) {
                assertTrue(CreatorPreviews.milestone(app, milestone, milestone - 1))
                waitForNotice(true)
                assertTrue(manager.activeNotifications.count { it.tag == tag } == 1)
                manager.cancel(tag, 1)
                waitForNotice(false)
                assertFalse(CreatorPreviews.milestone(app, milestone, milestone))
            }
        } finally {
            manager.cancel(tag, 1)
        }
    }
}
