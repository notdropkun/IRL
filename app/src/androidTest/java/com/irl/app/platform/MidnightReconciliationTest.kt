package com.irl.app.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irl.app.IrlApplication
import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlDatabase
import com.irl.app.data.IrlRepository
import com.irl.app.data.TaskStatus
import java.io.File
import java.io.FileInputStream
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MidnightReconciliationTest {
    @Test
    fun overnightSessionReplacesLegacyNotificationAndRepairsHistoryWithoutChangingTask() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as IrlApplication
        val manager = checkNotNull(app.getSystemService(NotificationManager::class.java))
        val zone = ZoneId.systemDefault()
        val previousDay = LocalDate.now(zone)
        val today = previousDay.plusDays(1)
        val start = previousDay.atStartOfDay(zone).toInstant().toEpochMilli()
        val midnight = today.atStartOfDay(zone).toInstant().toEpochMilli()
        var now = midnight - 60_000L
        val clock = object : Clock() {
            override fun getZone(): ZoneId = zone
            override fun withZone(zone: ZoneId): Clock = Clock.fixed(instant(), zone)
            override fun instant(): Instant = Instant.ofEpochMilli(now)
        }
        val events = listOf(
            UsageSignal(start, Signal.DISPLAY_OFF),
            UsageSignal(midnight - 8 * 60_000L, Signal.DISPLAY_ON),
            UsageSignal(midnight - 8 * 60_000L, Signal.UNLOCKED),
            UsageSignal(midnight - 8 * 60_000L, Signal.APP_RESUMED, "fixture.reader"),
        )
        val usage = object : UsageSource {
            override fun events(start: Long, end: Long, trackForeground: Boolean) =
                events.filter { it.at >= start && it.at < end }
            override fun isUnlockedAndInteractive() = true
        }
        val job = SupervisorJob()
        val scope = CoroutineScope(job + Dispatchers.IO)
        val id = UUID.randomUUID()
        val settingsFile = File(app.cacheDir, "rollover-settings-$id.preferences_pb")
        val deliveryFile = File(app.cacheDir, "rollover-delivery-$id.preferences_pb")
        val settings = PreferenceDataStoreFactory.create(scope = scope) { settingsFile }
        val delivery = PreferenceDataStoreFactory.create(scope = scope) { deliveryFile }
        val db = Room.inMemoryDatabaseBuilder(app, IrlDatabase::class.java).build()
        val repository = IrlRepository(db, settings, clock)
        var platform = IrlPlatform(app, repository, clock, usage, delivery)
        fun shell(command: String) = instrumentation.uiAutomation.executeShellCommand(command).use {
            FileInputStream(it.fileDescriptor).bufferedReader().readText()
        }
        val originalMode = Regex("""GET_USAGE_STATS: (\w+)""")
            .find(shell("cmd appops get ${app.packageName} GET_USAGE_STATS"))?.groupValues?.get(1) ?: "default"
        suspend fun sampleAndCheck(title: String, millis: Long) {
            platform.awarenessOpportunity(screenOff = false, fromAlarm = false)
            val sample = delivery.data.first()
            assertEquals(millis, sample[DeliveryKeys.awarenessSampleTotal])
            assertEquals(awarenessMilestone(millis), sample[DeliveryKeys.overallMilestone])
            withTimeout(10_000) {
                while (manager.activeNotifications.firstOrNull { it.tag == "screen" }
                        ?.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString() != title
                ) delay(50)
            }
        }
        try {
            shell("cmd appops set ${app.packageName} GET_USAGE_STATS allow")
            if (Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(
                app.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
            repository.updateSettings { it.copy(onboardingComplete = true, monitoringEnabled = true,
                overallAwarenessEnabled = true, appAwarenessEnabled = false, trackingSince = start,
                notificationImagesEnabled = false) }
            val invalid = 34 * 3_600_000L
            db.records().upsertUsage(listOf(DailyUsage(previousDay.toString(), invalid, invalid, false, start, zone.id)))
            delivery.edit { it[DeliveryKeys.awarenessSampleTotal] = invalid }
            val task = checkNotNull(repository.createTask("Read across midnight", 15))
            sampleAndCheck("7 min active today", 7 * 60_000L)
            now = midnight
            platform = IrlPlatform(app, repository, clock, usage, delivery)
            sampleAndCheck("0 min active today", 0L)
            now = midnight + 5 * 60_000L
            sampleAndCheck("5 min active today", 5 * 60_000L)
            sampleAndCheck("5 min active today", 5 * 60_000L)
            val days = repository.dailyUsage.first().associateBy(DailyUsage::date)
            assertEquals(8 * 60_000L, days.getValue(previousDay.toString()).totalMillis)
            assertEquals(true, days.getValue(previousDay.toString()).isComplete)
            assertEquals(5 * 60_000L, days.getValue(today.toString()).totalMillis)
            assertEquals(TaskStatus.ACTIVE, repository.getTask(task.id)?.status)
            assertEquals(task.dueAt, repository.getTask(task.id)?.dueAt)
        } finally {
            try {
                repository.updateSettings { it.copy(monitoringEnabled = false) }
                platform.awarenessOpportunity(screenOff = false, fromAlarm = false)
                shell("cmd appops set ${app.packageName} GET_USAGE_STATS $originalMode")
                app.platform.reconcile()
            } finally {
                job.cancelAndJoin()
                db.close()
                settingsFile.delete()
                deliveryFile.delete()
            }
        }
    }
}
