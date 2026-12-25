package com.irl.app.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Irl3SchemaAndSettingsTest {
    @Test
    fun settingsDefaultsEnableAllOptionalFeaturesIncludingBedtime() {
        val defaults = SettingsStore.read(emptyPreferences())
        assertEquals(IrlSpace.DEFAULT.id, defaults.activeSpaceId)
        assertNull(defaults.activeSpaceStartedAt)
        assertNull(defaults.activeSpaceAnchorId)
        assertNull(defaults.activeAnchorTaskId)
        assertTrue(defaults.loopAwareness)
        assertTrue(defaults.notificationImagesEnabled)
        assertTrue(defaults.taskFollowUpsEnabled)
        assertTrue(defaults.dailyRecapEnabled)
        assertTrue(defaults.momentsEnabled)
        assertTrue(defaults.radarHoppingEnabled)
        assertTrue(defaults.radarEmptyPickupEnabled)
        assertTrue(defaults.radarScrollBoutEnabled)
        assertTrue(defaults.radarBedtimeEnabled)
        assertEquals(SettingsStore.DEFAULT_BEDTIME_START_MINUTES, defaults.bedtimeStartMinutes)
        assertEquals(SettingsStore.DEFAULT_BEDTIME_END_MINUTES, defaults.bedtimeEndMinutes)
        assertTrue(defaults.unlockedRioMilestones.isEmpty())
        assertEquals("classic", defaults.selectedRioCosmetic)
        assertTrue(defaults.phoneGateEnabled)
        assertTrue(defaults.reelsCounterEnabled)
        assertEquals(20, defaults.reelsDailyLimit)
        assertEquals(ReelsTargetPackages.toSet(), defaults.reelsAppPackages)
        assertEquals("Learning", IrlSpace.STUDY.label)
    }

    @Test
    fun allFeaturesOnMigrationTurnsEverythingOnOnceAndRespectsLaterOptOut() = kotlinx.coroutines.runBlocking {
        val old = mutablePreferencesOf()
        val previous = SettingsStore.read(old)
        SettingsStore.write(
            old,
            previous,
            previous.copy(
                loopAwareness = false,
                notificationImagesEnabled = false,
                taskFollowUpsEnabled = false,
                dailyRecapEnabled = false,
                momentsEnabled = false,
                radarBedtimeEnabled = false,
                bedtimeStartMinutes = null,
                bedtimeEndMinutes = null,
            ),
            now = 5_000L,
        )
        old.remove(androidx.datastore.preferences.core.booleanPreferencesKey("all_features_on_v1"))

        val migration = SettingsStore.allFeaturesOnV1Migration
        assertTrue(migration.shouldMigrate(old))
        val migrated = migration.migrate(old)
        assertFalse(migration.shouldMigrate(migrated))

        val settings = SettingsStore.read(migrated)
        assertTrue(settings.loopAwareness)
        assertTrue(settings.notificationImagesEnabled)
        assertTrue(settings.taskFollowUpsEnabled)
        assertTrue(settings.dailyRecapEnabled)
        assertTrue(settings.momentsEnabled)
        assertTrue(settings.radarBedtimeEnabled)
        assertEquals(SettingsStore.DEFAULT_BEDTIME_START_MINUTES, settings.bedtimeStartMinutes)
        assertEquals(SettingsStore.DEFAULT_BEDTIME_END_MINUTES, settings.bedtimeEndMinutes)

        val optedOut = migrated.toMutablePreferences()
        SettingsStore.write(
            optedOut,
            settings,
            settings.copy(momentsEnabled = false, loopAwareness = false),
            now = 6_000L,
        )
        assertFalse(migration.shouldMigrate(optedOut))
        val reread = SettingsStore.read(optedOut)
        assertFalse(reread.momentsEnabled)
        assertFalse(reread.loopAwareness)
    }

    @Test
    fun phoneGateAndReelsSettingsRoundTripAndClamp() {
        val prefs = mutablePreferencesOf()
        val previous = SettingsStore.read(prefs)
        SettingsStore.write(
            prefs,
            previous,
            previous.copy(
                phoneGateEnabled = false,
                reelsCounterEnabled = false,
                reelsDailyLimit = 10_000,
                reelsAppPackages = setOf("com.instagram.android"),
            ),
            now = 40_000L,
        )
        val stored = SettingsStore.read(prefs)
        assertFalse(stored.phoneGateEnabled)
        assertFalse(stored.reelsCounterEnabled)
        assertEquals(500, stored.reelsDailyLimit)
        assertEquals(setOf("com.instagram.android"), stored.reelsAppPackages)

        SettingsStore.write(
            prefs,
            stored,
            stored.copy(reelsDailyLimit = -3, reelsAppPackages = emptySet()),
            now = 50_000L,
        )
        val clamped = SettingsStore.read(prefs)
        assertEquals(0, clamped.reelsDailyLimit)
        assertTrue(clamped.reelsAppPackages.isEmpty())
    }

    @Test
    fun bedtimeRadarCannotActivateWithoutConfiguredWindowAndSpaceNormalizes() {
        val prefs = mutablePreferencesOf()
        val previous = SettingsStore.read(prefs)
        val withoutWindow = previous.copy(
            activeSpaceId = "nonexistent_space",
            radarBedtimeEnabled = true,
            bedtimeStartMinutes = null,
            bedtimeEndMinutes = null,
            selectedRioCosmetic = "  ",
        )
        SettingsStore.write(prefs, previous, withoutWindow, now = 10_000L)
        val storedWithoutWindow = SettingsStore.read(prefs)
        assertEquals(IrlSpace.DEFAULT.id, storedWithoutWindow.activeSpaceId)
        assertFalse(storedWithoutWindow.radarBedtimeEnabled)
        assertEquals("classic", storedWithoutWindow.selectedRioCosmetic)

        val withWindow = storedWithoutWindow.copy(
            activeSpaceId = IrlSpace.DEEP_FOCUS.id,
            radarBedtimeEnabled = true,
            bedtimeStartMinutes = 23 * 60,
            bedtimeEndMinutes = 7 * 60,
            unlockedRioMilestones = setOf("first_week"),
            selectedRioCosmetic = "sage_visor",
        )
        SettingsStore.write(prefs, storedWithoutWindow, withWindow, now = 20_000L)
        val storedWithWindow = SettingsStore.read(prefs)
        assertEquals(IrlSpace.DEEP_FOCUS.id, storedWithWindow.activeSpaceId)
        assertTrue(storedWithWindow.radarBedtimeEnabled)
        assertEquals(23 * 60, storedWithWindow.bedtimeStartMinutes)
        assertEquals(7 * 60, storedWithWindow.bedtimeEndMinutes)
        assertEquals(setOf("first_week"), storedWithWindow.unlockedRioMilestones)
        assertEquals("sage_visor", storedWithWindow.selectedRioCosmetic)
    }

    @Test
    fun spaceLookupNormalizesUnknownIdsAndClampsBedtimeBounds() {
        assertEquals(IrlSpace.DEFAULT, IrlSpace.fromId(null))
        assertEquals(IrlSpace.DEFAULT, IrlSpace.fromId("unknown"))
        assertEquals(IrlSpace.DEEP_FOCUS, IrlSpace.fromId("deep_focus"))
        assertEquals(IrlSpace.STUDY, IrlSpace.fromId("study"))
        assertEquals(IrlSpace.WIND_DOWN, IrlSpace.fromId("wind_down"))

        val prefs = mutablePreferencesOf()
        val previous = SettingsStore.read(prefs)
        SettingsStore.write(
            prefs,
            previous,
            previous.copy(
                bedtimeStartMinutes = -10,
                bedtimeEndMinutes = 2_000,
                radarBedtimeEnabled = true,
            ),
            now = 30_000L,
        )
        val clamped = SettingsStore.read(prefs)
        assertEquals(0, clamped.bedtimeStartMinutes)
        assertEquals(1_439, clamped.bedtimeEndMinutes)
        assertTrue(clamped.radarBedtimeEnabled)
    }
}
