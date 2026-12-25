package com.irl.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.irl.app.data.Appearance
import com.irl.app.data.DailyUsage
import com.irl.app.data.IrlDatabase
import com.irl.app.data.IrlRepository
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.RewardCatalog
import com.irl.app.ui.UiToggle
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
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
class CreatorModeTest {
    @Test
    fun creatorCosmeticsAndPurchasesStaySeparateFromEarnedRewards() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as IrlApplication
        val previous = app.creatorPreferences.data.first()
        val preferenceFile = File(context.cacheDir, "creator-fixture-${UUID.randomUUID()}.preferences_pb")
        val fixtureJob = SupervisorJob()
        val fixtureScope = CoroutineScope(fixtureJob + Dispatchers.IO)
        val preferences = PreferenceDataStoreFactory.create(scope = fixtureScope) { preferenceFile }
        val database = Room.inMemoryDatabaseBuilder(context, IrlDatabase::class.java).build()
        val clock = Clock.fixed(Instant.parse("2026-03-15T12:00:00Z"), ZoneOffset.UTC)
        val repository = IrlRepository(database, preferences, clock)

        try {
            app.creatorPreferences.updateData { emptyPreferences() }
            repository.updateSettings {
                it.copy(dailyGoalMinutes = 120, appearance = Appearance.LIGHT)
            }
            val firstDay = LocalDate.parse("2026-03-01")
            repository.replaceDailyUsage((0L..13).map { offset ->
                val millis = if (offset < 7) 100_000L else 60_000L
                DailyUsage(firstDay.plusDays(offset).toString(), millis, millis, true, clock.millis(), "UTC")
            })
            repository.evaluateWeeks(firstDay.plusWeeks(2))
            val genuineReward = RewardCatalog.items.first()
            assertTrue(repository.redeemReward(genuineReward.id))
            val genuineSettings = repository.settings.first()
            val genuineRewards = repository.rewards.first()
            val genuineExport = repository.exportJson()
            assertTrue(genuineRewards.achievements.isNotEmpty())

            val displayed = VariantFeatures.displayConfiguration(app, repository.settings, repository.rewards)
            assertEquals(genuineSettings to genuineRewards, displayed.first())

            VariantFeatures.activate(app, true)
            val unlocked = displayed.first().second
            assertEquals(RewardCatalog.items.map { it.id }.toSet(), unlocked.unlocked.map { it.id }.toSet())
            assertTrue(unlocked.balanceXp >= RewardCatalog.items.sumOf { it.priceXp })
            assertEquals(genuineRewards.achievements, unlocked.achievements)
            assertEquals(genuineRewards.evaluations, unlocked.evaluations)
            assertTrue(VariantFeatures.allCosmeticsAvailable(app))

            assertTrue(VariantFeatures.setAppearance(app, Appearance.DARK))
            assertTrue(VariantFeatures.setTone(app, NotificationPersonality.COZY))
            assertTrue(VariantFeatures.setToggle(app, UiToggle.GlassTheme, true))
            assertTrue(VariantFeatures.setToggle(app, UiToggle.NotificationImages, true))
            val previewedSettings = genuineSettings.copy(
                appearance = Appearance.DARK,
                notificationPersonality = NotificationPersonality.COZY,
                glassThemeEnabled = true,
                notificationImagesEnabled = true,
            )
            assertEquals(previewedSettings, displayed.first().first)
            assertEquals(previewedSettings, VariantFeatures.notificationSettings(app, genuineSettings))

            assertTrue(VariantFeatures.setToggle(app, UiToggle.Twilight, true))
            assertTrue(VariantFeatures.setToggle(app, UiToggle.Iris, true))
            assertTrue(VariantFeatures.setToggle(app, UiToggle.DuskIcon, true))
            val cosmetics = displayed.first().first
            assertTrue(cosmetics.twilightEnabled && cosmetics.irisEnabled && cosmetics.duskIconEnabled)
            assertFalse(cosmetics.glassThemeEnabled || cosmetics.alternateIconEnabled)
            withTimeout(10_000) {
                // Manifest aliases resolve against the shared namespace (`com.irl.app`), not `applicationId`.
                while (app.packageManager.getLaunchIntentForPackage(app.packageName)?.component?.className !=
                    "com.irl.app.DuskLauncher") delay(50)
            }
            assertEquals(genuineExport, repository.exportJson())

            VariantFeatures.setLockedPreview(app, true)
            val locked = displayed.first()
            assertTrue(locked.second.unlocked.isEmpty())
            assertFalse(locked.first.glassThemeEnabled)
            assertFalse(locked.first.twilightEnabled || locked.first.irisEnabled || locked.first.duskIconEnabled)
            assertEquals(NotificationPersonality.CASUAL, locked.first.notificationPersonality)
            assertFalse(VariantFeatures.allCosmeticsAvailable(app))

            VariantFeatures.resetXp(app)
            assertEquals(0, displayed.first().second.balanceXp)
            val testPurchase = RewardCatalog.items.first { it.id != genuineReward.id }
            assertEquals(false, VariantFeatures.redeem(app, testPurchase.id))
            VariantFeatures.grantXp(app, testPurchase.priceXp + 75)
            assertEquals(true, VariantFeatures.redeem(app, testPurchase.id))
            val purchased = displayed.first().second
            assertEquals(75, purchased.balanceXp)
            assertEquals(listOf(testPurchase.id), purchased.unlocked.map { it.id })
            assertEquals(false, VariantFeatures.redeem(app, testPurchase.id))

            VariantFeatures.unlockAll(app)
            assertEquals(RewardCatalog.items.map { it.id }.toSet(), displayed.first().second.unlocked.map { it.id }.toSet())
            assertTrue(VariantFeatures.setRioCosmetic(app, "legend_halo"))
            assertEquals("legend_halo", displayed.first().first.selectedRioCosmetic)
            assertEquals(genuineExport, repository.exportJson())

            VariantFeatures.activate(app, false)
            assertEquals(genuineSettings to genuineRewards, displayed.first())
            assertEquals(genuineSettings, VariantFeatures.notificationSettings(app, genuineSettings))
            assertNull(VariantFeatures.redeem(app, testPurchase.id))
            assertEquals(genuineExport, repository.exportJson())
        } finally {
            withContext(NonCancellable) {
                try {
                    app.creatorPreferences.updateData { previous }
                } finally {
                    fixtureJob.cancelAndJoin()
                    database.close()
                    preferenceFile.delete()
                }
            }
        }
        Unit
    }
}
