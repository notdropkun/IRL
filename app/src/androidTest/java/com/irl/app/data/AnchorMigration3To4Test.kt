package com.irl.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnchorMigration3To4Test {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun exportedSchema(version: Int): JSONObject {
        val asset = "com.irl.app.data.IrlDatabase/$version.json"
        return instrumentation.context.assets.open(asset).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
    }

    @Test
    fun migrate3To4PreservesAllLegacyDataAndCreatesIrl3Tables() = runBlocking {
        val context = instrumentation.targetContext
        val name = "anchor-migration-${UUID.randomUUID()}"
        try {
            val v3 = exportedSchema(3)
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                val tables = v3.getJSONArray("entities")
                for (i in 0 until tables.length()) {
                    val entity = tables.getJSONObject(i)
                    old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
                val setup = v3.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) old.execSQL(setup.getString(i))
                old.version = v3.getInt("version")
                old.execSQL(
                    """INSERT INTO daily_usage (date,totalMillis,eligibleMillis,isComplete,reconciledAt,zoneId,goalMinutes,exclusionRevision)
                        VALUES ('2026-12-20',1200000,900000,1,5000,'UTC',120,2)""",
                )
                old.execSQL(
                    """INSERT INTO tasks (id,title,durationMinutes,createdAt,startedAt,dueAt,status)
                        VALUES ('task-v3','Deep Reading',25,1000,1000,1501000,'ACTIVE')""",
                )
                old.execSQL(
                    """INSERT INTO reward_transactions (id,xpDelta,type,relatedId,timestamp)
                        VALUES ('week:2026-12-14',100,'WEEKLY_AWARD','2026-12-14',5000)""",
                )
            }

            val db = Room.databaseBuilder(context, IrlDatabase::class.java, name)
                .addMigrations(*ALL_IRL_MIGRATIONS)
                .build()
            try {
                val dao = db.records()
                val usage = dao.usage().single()
                assertEquals("2026-12-20", usage.date)
                assertEquals(900_000L, usage.eligibleMillis)
                assertEquals(2L, usage.exclusionRevision)

                val task = requireNotNull(dao.task("task-v3"))
                assertEquals("Deep Reading", task.title)
                assertEquals(TaskStatus.ACTIVE, task.status)
                assertEquals(100, dao.balance())

                val anchor = WorldAnchor(
                    id = "11111111-1111-4111-8111-111111111111",
                    label = "Study Desk",
                    triggerKind = AnchorTriggerKind.QR_IRL,
                    spaceId = IrlSpace.STUDY.id,
                    taskTitle = "Focus Block",
                    durationMinutes = 25,
                    createdAt = 10_000L,
                )
                dao.upsertAnchor(anchor)
                assertEquals(anchor, dao.anchor(anchor.id))

                val rhythm = HourlyRhythm(
                    date = "2026-12-20",
                    hour = 14,
                    zoneId = "UTC",
                    exclusionRevision = 2L,
                    activeMillis = 300_000L,
                    eligibleMillis = 250_000L,
                    emptyPickupCount = 1,
                    scrollBoutCount = 1,
                    hopCount = 0,
                    longestSocialStreakMillis = 120_000L,
                    reconciledAt = 12_000L,
                )
                dao.upsertHourlyRhythm(listOf(rhythm))
                assertEquals(listOf(rhythm), dao.hourlyRhythmForDate("2026-12-20"))

                val feedback = AwarenessFeedback(
                    id = "fb-1",
                    patternKind = "SCROLL_BOUT",
                    variantKey = "casual_1",
                    helpful = 1,
                    createdAt = 13_000L,
                )
                dao.upsertAwarenessFeedback(feedback)
                assertEquals(listOf(feedback), dao.awarenessFeedback())

                val exported = JSONObject(
                    LocalExport.encode(
                        now = 50_000L,
                        settings = IrlSettings(activeSpaceId = IrlSpace.STUDY.id),
                        usage = dao.usage(),
                        tasks = dao.tasks(),
                        rewards = RewardState(balanceXp = dao.balance()),
                        transactions = dao.transactions(),
                        anchors = dao.anchors(),
                        hourlyRhythm = dao.hourlyRhythm(),
                        awarenessFeedback = dao.awarenessFeedback(),
                    ),
                )
                assertEquals(3, exported.getInt("schemaVersion"))
                assertEquals(1, exported.getJSONArray("worldAnchors").length())
                assertEquals(1, exported.getJSONArray("hourlyRhythm").length())
                assertEquals(1, exported.getJSONArray("awarenessFeedback").length())
                assertTrue(exported.has("rewardTransactions"))
            } finally {
                db.close()
            }

            SQLiteDatabase.openDatabase(
                context.getDatabasePath(name).path,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).use { migrated ->
                assertEquals(4, migrated.version)
                migrated.rawQuery("SELECT identity_hash FROM room_master_table WHERE id=42", null).use { row ->
                    assertTrue(row.moveToFirst())
                    assertEquals(exportedSchema(4).getString("identityHash"), row.getString(0))
                }
                migrated.rawQuery("SELECT COUNT(*) FROM world_anchors", null).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(1, cursor.getInt(0))
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }
}
