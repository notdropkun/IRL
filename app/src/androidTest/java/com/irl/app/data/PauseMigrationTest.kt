package com.irl.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PauseMigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun exportedSchema(version: Int): JSONObject {
        val asset = "com.irl.app.data.IrlDatabase/$version.json"
        return instrumentation.context.assets.open(asset).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
    }

    @Test fun releasedDatabaseKeepsDeadlinesHistoryAndBalanceThroughPauseUpgrade() = runBlocking {
        val context = instrumentation.targetContext
        val name = "test-migration-${UUID.randomUUID()}"
        try {
            val released = exportedSchema(1)
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                val tables = released.getJSONArray("entities")
                for (i in 0 until tables.length()) {
                    val entity = tables.getJSONObject(i)
                    old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
                val setup = released.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) old.execSQL(setup.getString(i))
                old.version = released.getInt("version")
                old.execSQL("""INSERT INTO tasks (id,title,durationMinutes,createdAt,startedAt,dueAt,status)
                    VALUES ('sample','Read',5,0,0,300000,'ACTIVE')""")
                old.execSQL("""INSERT INTO daily_usage (date,totalMillis,eligibleMillis,isComplete,reconciledAt,zoneId,exclusionRevision)
                    VALUES ('2026-12-01',600000,600000,1,1,'UTC',0)""")
                old.execSQL("""INSERT INTO reward_transactions (id,xpDelta,type,relatedId,timestamp)
                    VALUES ('week:sample',50,'WEEKLY_AWARD','sample',1)""")
            }
            val db = Room.databaseBuilder(context, IrlDatabase::class.java, name).addMigrations(*ALL_IRL_MIGRATIONS).build()
            try {
                val dao = db.records()
                val task = requireNotNull(dao.task("sample"))
                assertEquals(TaskStatus.ACTIVE, task.status)
                assertEquals(300_000L, task.dueAt)
                assertNull(task.pausedRemainingMillis)
                dao.updateTask(requireNotNull(TaskRules.pause(task, 30_000)))
                assertEquals(600_000L, dao.usage().single().totalMillis)
                assertEquals(50, dao.balance())
            } finally { db.close() }
            SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY).use { migrated ->
                assertEquals(4, migrated.version)
                migrated.rawQuery("SELECT identity_hash FROM room_master_table WHERE id=42", null).use { row ->
                    assertTrue(row.moveToFirst())
                    assertEquals(exportedSchema(4).getString("identityHash"), row.getString(0))
                }
                migrated.rawQuery("SELECT typeof(pausedRemainingMillis), typeof(dueAt) FROM tasks WHERE id='sample'", null).use { row ->
                    assertTrue(row.moveToFirst())
                    assertEquals("integer", row.getString(0))
                    assertEquals("null", row.getString(1))
                }
            }
            val reopened = Room.databaseBuilder(context, IrlDatabase::class.java, name).addMigrations(*ALL_IRL_MIGRATIONS).build()
            try {
                val dao = reopened.records()
                val task = requireNotNull(dao.widgetTask())
                assertEquals(TaskStatus.PAUSED, task.status)
                assertEquals(270_000L, task.pausedRemainingMillis)
                dao.updateTask(requireNotNull(TaskRules.resume(task, 1_000_000)))
                val resumed = requireNotNull(dao.task("sample"))
                assertEquals(TaskStatus.ACTIVE, resumed.status)
                assertEquals(1_270_000L, resumed.dueAt)
                assertNull(resumed.pausedRemainingMillis)
            } finally { reopened.close() }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }
}
