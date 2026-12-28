package com.irl.app

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import com.irl.app.data.TaskStatus
import com.irl.app.platform.Delivery
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeNotificationFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as IrlApplication
    private val notifications = requireNotNull(app.getSystemService(NotificationManager::class.java))

    @Test
    fun pausedTimerClearsItsCardAndIgnoresStaleTimerDeliveriesUntilResumed() = runBlocking {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        val task = requireNotNull(app.repository.createTask("IRL pause check ${System.nanoTime()}", 5))
        val tag = "task/${task.id}"
        try {
            app.platform.refreshTaskNotifications()
            awaitNotification(tag)
            val paused = requireNotNull(app.repository.pauseTask(task.id))
            app.platform.refreshTaskNotifications()
            app.platform.receive(Delivery.TIMER, task.id, null, null)
            app.platform.receive(Delivery.RESTORE_TASK, task.id, null, null)
            assertEquals(paused, app.repository.getTask(task.id))
            assertFalse(notifications.activeNotifications.any { it.tag == tag })
            val resumed = requireNotNull(app.repository.resumeTask(task.id))
            app.platform.refreshTaskNotifications()
            assertEquals(resumed.dueAt, awaitNotification(tag).`when`)
        } finally {
            app.repository.cancelTask(task.id)
            app.repository.deleteTask(task.id)
            app.platform.refreshTaskNotifications()
        }
    }

    @Test
    fun elapsedTimerBecomesDismissibleAndLateRestoreCannotRecreateIt() = runBlocking {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        val task = requireNotNull(app.repository.createTask("IRL expiry check ${System.nanoTime()}", 1))
        val tag = "task/${task.id}"
        try {
            app.platform.refreshTaskNotifications()
            assertTrue(awaitNotification(tag).flags and Notification.FLAG_ONGOING_EVENT != 0)
            val elapsed = withTimeout(90_000) {
                var card = awaitNotification(tag)
                while (card.flags and Notification.FLAG_ONGOING_EVENT != 0) {
                    // Reconcile independently of exact alarm access on the test device.
                    delay(1_000)
                    app.platform.refreshTaskNotifications()
                    card = awaitNotification(tag)
                }
                card
            }
            assertEquals(
                listOf("Done · Screen off", "+5 min", "Cancel"),
                elapsed.actions.map { it.title.toString() },
            )
            val shown = notifications.activeNotifications.first { it.tag == tag }
            notifications.cancel(tag, shown.id)
            requireNotNull(elapsed.deleteIntent).send()
            withTimeout(10_000) {
                app.repository.tasks.first { tasks -> tasks.any { it.id == task.id && it.dismissedAt != null } }
            }
            app.platform.receive(Delivery.RESTORE_TASK, task.id, null, null)
            assertEquals(TaskStatus.ELAPSED, app.repository.getTask(task.id)?.status)
            assertFalse(notifications.activeNotifications.any { it.tag == tag })
        } finally {
            app.repository.cancelTask(task.id)
            app.repository.deleteTask(task.id)
            app.platform.refreshTaskNotifications()
        }
    }

    @Test
    fun repliesPersistAllDurationsAndSupportCompletionCancellationAndDismissal() = runBlocking {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(
                app.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        withContext(Dispatchers.IO) {
            WorkManager.getInstance(app).cancelUniqueWork("irl.periodic-reconcile")
                .result.get(30, TimeUnit.SECONDS)
        }
        try {
            listOf(5, 15, 30).forEach { verifyNotificationTask(it) }
        } finally {
            app.platform.start()
        }
    }

    private suspend fun verifyNotificationTask(duration: Int) {
        val title = "IRL test task ${System.nanoTime()}"
        try {
            assertTrue(app.platform.publishScreenReminder("side quest unlocked.", "Got time?"))
            val reply = awaitNotification("screen").actions.single()
            assertEquals("Add task", reply.title.toString())
            val input = Bundle().apply { putCharSequence(Delivery.REPLY_KEY, title) }
            val result = Intent()
            RemoteInput.addResultsToIntent(reply.remoteInputs, result, input)
            reply.actionIntent.send(app, 0, result)

            val choices = awaitNotification("draft").actions
            assertEquals(listOf("5 min", "15 min", "30 min"), choices.map { it.title.toString() })
            val draft = withTimeout(30_000) {
                app.repository.tasks.first { tasks -> tasks.any { it.title == title } }
                    .first { it.title == title }
            }
            assertEquals(TaskStatus.DRAFT, draft.status)
            choices.first { it.title.toString() == "$duration min" }.actionIntent.send()

            val taskTag = "task/${draft.id}"
            val activeNotice = awaitNotification(taskTag)
            assertTrue(activeNotice.flags and Notification.FLAG_ONGOING_EVENT != 0)
            assertEquals(listOf("Mark done", "Cancel"), activeNotice.actions.map { it.title.toString() })
            val active = requireNotNull(app.repository.getTask(draft.id))
            assertEquals(TaskStatus.ACTIVE, active.status)
            assertEquals(duration, active.durationMinutes)
            assertEquals(duration * 60_000L, requireNotNull(active.dueAt) - requireNotNull(active.startedAt))

            when (duration) {
                5, 15 -> {
                    val complete = duration == 5
                    val label = if (complete) "Mark done" else "Cancel"
                    val expected = if (complete) TaskStatus.COMPLETED else TaskStatus.CANCELLED
                    activeNotice.actions.first { it.title.toString() == label }.actionIntent.send()
                    withTimeout(30_000) {
                        app.repository.tasks.first { tasks ->
                            tasks.any { it.id == draft.id && it.status == expected }
                        }
                    }
                }
                30 -> {
                    val posted = notifications.activeNotifications.first { it.tag == taskTag }
                    notifications.cancel(taskTag, posted.id)
                    requireNotNull(activeNotice.deleteIntent).send()
                    val dismissed = withTimeout(30_000) {
                        app.repository.tasks.first { tasks ->
                            tasks.any { it.id == draft.id && it.dismissedAt != null }
                        }.first { it.id == draft.id }
                    }
                    assertEquals(TaskStatus.ACTIVE, dismissed.status)
                    assertNull(dismissed.completedAt)
                    app.platform.refreshTaskNotifications()
                    assertFalse(notifications.activeNotifications.any { it.tag == taskTag })
                    val restored = awaitNotification(taskTag)
                    assertTrue(restored.flags and Notification.FLAG_ONGOING_EVENT != 0)
                    assertEquals(activeNotice.`when`, restored.`when`)
                    assertEquals(listOf("Mark done", "Cancel"), restored.actions.map { it.title.toString() })
                    assertEquals(active.copy(dismissedAt = null), app.repository.getTask(draft.id))
                }
            }
        } finally {
            app.repository.tasks.first().filter { it.title == title }.forEach {
                app.repository.cancelTask(it.id)
                app.repository.deleteTask(it.id)
            }
            app.platform.refreshTaskNotifications()
        }
    }

    @Test
    fun notificationChannelsAndSoundResourcesAreConfigured() {
        app.platform.start()
        val taskChannel = notifications.getNotificationChannel("task_timers")
        val milestoneChannel = notifications.getNotificationChannel("screen_time_popups")
        assertTrue(taskChannel != null)
        assertTrue(milestoneChannel != null)
        assertEquals(10, com.irl.app.platform.IrlNotifications.TASK_EXPIRY_PATTERN.size)
        listOf(
            R.raw.irl_felt, R.raw.irl_popover, R.raw.irl_clasp, R.raw.irl_unclasp,
            R.raw.irl_breeze, R.raw.irl_chime, R.raw.irl_upgrade, R.raw.irl_lantern, R.raw.irl_banner,
        ).forEach { resId ->
            app.resources.openRawResourceFd(resId).use { fd -> assertTrue(fd.length > 0) }
        }
    }

    private suspend fun awaitNotification(tag: String): Notification = withTimeout(30_000) {
        var notification = notifications.activeNotifications.firstOrNull { it.tag == tag }
        while (notification == null) {
            delay(100)
            notification = notifications.activeNotifications.firstOrNull { it.tag == tag }
        }
        notification.notification
    }
}
