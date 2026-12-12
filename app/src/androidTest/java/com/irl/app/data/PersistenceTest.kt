package com.irl.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    @Test
    fun concurrentRewardsAreAppliedOnceAndCosmeticUnlockIsAtomic() = withRepository { repo ->
        val start = LocalDate.of(2026, 3, 1)
        repo.replaceDailyUsage((0L..13).map { day ->
            val total = if (day < 7) 100_000L else 60_000L
            DailyUsage(start.plusDays(day).toString(), total, total, true, 10_000, "UTC")
        })
        val results = List(8) { async { repo.evaluateWeeks(start.plusDays(14)) } }.awaitAll()
        assertEquals(2, results.sumOf { it.size })
        assertEquals(750, repo.rewards.first().balanceXp)

        val unlocks = List(8) { async { repo.redeemReward("glass_theme") } }.awaitAll()
        assertEquals(1, unlocks.count { it })
        assertEquals(500, repo.rewards.first().balanceXp)
        assertTrue(repo.redeemReward("alternate_icon"))
        assertFalse(repo.redeemReward("meme_pack"))
        assertEquals(0, repo.rewards.first().balanceXp)
        assertTrue(repo.exportJson().contains("rewardTransactions"))
    }

    @Test
    fun draftCanStartExactlyOnceAndResetClearsPersistedSettingsAndTasks() =
        withRepository { repo ->
            repo.updateSettings { it.copy(dailyGoalMinutes = 150, excludedPackages = setOf("example.app")) }
            assertEquals(1L, repo.settingsSnapshot().exclusionRevision)
            assertEquals(10_000L, repo.settingsSnapshot().exclusionsChangedAt)
            repo.updateSettings { it.copy(hideComparisons = true) }
            assertEquals(1L, repo.settingsSnapshot().exclusionRevision)
            val draft = repo.createDraft("Read")!!
            val started = (1..8).map { async { repo.startDraft(draft.id, 5) } }.awaitAll()
            assertEquals(1, started.count { it != null })
            assertNull(repo.expireTask(draft.id))
            assertTrue(repo.markTaskDismissed(draft.id) != null)
            assertNull(repo.markTaskDismissed(draft.id))
            assertEquals(TaskStatus.ACTIVE, repo.getTask(draft.id)?.status)
            assertEquals(150, repo.settings.first().dailyGoalMinutes)
            repo.reset()
            assertTrue(repo.tasks.first().isEmpty())
            assertTrue(repo.settings.first().excludedPackages.isEmpty())
        }

    @Test
    fun taskAndPreferencesRestoreAfterReopeningLocalStores() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storeId = UUID.randomUUID().toString()
        val dbName = "test-$storeId.db"
        val file = File(context.cacheDir, "$storeId.preferences_pb")
        val clock = Clock.fixed(Instant.ofEpochMilli(10_000), ZoneOffset.UTC)

        suspend fun <T> open(block: suspend (IrlRepository) -> T): T {
            val job = SupervisorJob()
            val scope = CoroutineScope(job + Dispatchers.IO)
            val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
            val database = Room.databaseBuilder(context, IrlDatabase::class.java, dbName).build()
            return try {
                block(IrlRepository(database, dataStore, clock))
            } finally {
                job.cancelAndJoin()
                database.close()
            }
        }

        try {
            val id = open { repository ->
                repository.updateSettings { it.copy(dailyGoalMinutes = 120) }
                repository.createTask("Read a chapter", 15)!!.id
            }
            open { repository ->
                assertEquals(120, repository.settingsSnapshot().dailyGoalMinutes)
                assertEquals(TaskStatus.ACTIVE, repository.getTask(id)?.status)
                assertEquals(910_000L, repository.getTask(id)?.dueAt)
            }
        } finally {
            context.deleteDatabase(dbName)
            file.delete()
        }
        Unit
    }

    private fun withRepository(block: suspend CoroutineScope.(IrlRepository) -> Unit) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        val settings = PreferenceDataStoreFactory.create(scope = scope) { file }
        val db = Room.inMemoryDatabaseBuilder(context, IrlDatabase::class.java).build()
        try {
            block(IrlRepository(db, settings, Clock.fixed(Instant.ofEpochMilli(10_000), ZoneOffset.UTC)))
        } finally {
            scope.cancel()
            db.close()
            file.delete()
        }
    }
}
