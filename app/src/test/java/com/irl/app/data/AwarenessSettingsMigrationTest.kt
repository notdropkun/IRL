package com.irl.app.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AwarenessSettingsMigrationTest {
    private val oldSpacing = intPreferencesKey("reminder_interval_minutes")
    private val oldContinuous = intPreferencesKey("continuous_usage_reminder_minutes")
    private val oldQuiet = booleanPreferencesKey("quiet_hours_enabled")

    @Test
    fun upgradePreservesExistingChoicesAndRemovesRetiredOptions() = runBlocking {
        val old = preferencesOf(
            booleanPreferencesKey("reminders_enabled") to false,
            booleanPreferencesKey("meme_notifications_enabled") to true,
            intPreferencesKey("task_follow_up_minutes") to 27,
            intPreferencesKey("daily_goal_minutes") to 90,
            oldSpacing to 30,
            oldContinuous to 15,
            oldQuiet to true,
        )
        val migration = SettingsStore.awarenessMigration
        assertTrue(migration.shouldMigrate(old))
        val updated = migration.migrate(old)
        val settings = SettingsStore.read(updated)
        assertEquals(90, settings.dailyGoalMinutes)
        assertEquals(27, settings.taskFollowUpMinutes)
        assertFalse(settings.overallAwarenessEnabled)
        assertFalse(settings.appAwarenessEnabled)
        assertTrue(settings.notificationImagesEnabled)
        assertNull(updated[oldSpacing])
        assertNull(updated[oldContinuous])
        assertNull(updated[oldQuiet])
        assertFalse(migration.shouldMigrate(updated))
    }

    @Test
    fun freshInstallUsesTenMinuteFollowUpAndOlderInvalidValuesRespectFiveMinuteMinimum() {
        assertEquals(10, SettingsStore.read(emptyPreferences()).taskFollowUpMinutes)
        val legacy = preferencesOf(intPreferencesKey("task_follow_up_minutes") to 1)
        assertEquals(5, SettingsStore.read(legacy).taskFollowUpMinutes)
    }
}
