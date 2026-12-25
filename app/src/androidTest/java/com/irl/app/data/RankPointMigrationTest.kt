package com.irl.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RankPointMigrationTest {
    @Test
    fun v2MigrationBackfillsOnlyProvableStableGoalWeeksWithoutChangingLegacyXp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "rank-migration-${UUID.randomUUID()}"
        val schema = InstrumentationRegistry.getInstrumentation().context.assets
            .open("com.irl.app.data.IrlDatabase/2.json").bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("database")
            }
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                val entities = schema.getJSONArray("entities")
                for (index in 0 until entities.length()) {
                    val entity = entities.getJSONObject(index)
                    old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
                val setup = schema.getJSONArray("setupQueries")
                for (index in 0 until setup.length()) old.execSQL(setup.getString(index))
                old.version = 2

                insertEvaluation(old, "2026-12-07", "2026-12-13", previous = null, current = 420_000)
                insertWeek(old, "2026-12-07", goal = 2, eligible = 60_000)

                insertEvaluation(old, "2026-12-14", "2026-12-20", previous = 420_000, current = 420_000)
                insertWeek(old, "2026-12-14", goal = 2, eligible = 60_000, mixedLastDay = true)

                insertEvaluation(old, "2026-12-21", "2026-12-27", previous = 420_000, current = 400_000)
                insertWeek(old, "2026-12-21", goal = 2, eligible = 60_000)

                insertEvaluation(old, "2026-12-28", "2027-01-03", previous = 0, current = 0)
                insertWeek(old, "2026-12-28", goal = 2, eligible = 0)

                insertEvaluation(old, "2027-01-04", "2027-01-10", previous = 0, current = 122_760_000)
                insertWeek(old, "2027-01-04", goal = 2, eligible = 60_000)
                old.execSQL("UPDATE daily_usage SET totalMillis = 122400000, eligibleMillis = 122400000 WHERE date = '2027-01-04'")

                old.execSQL("INSERT INTO reward_transactions (id,xpDelta,type,relatedId,timestamp) VALUES ('legacy',50,'WEEKLY_AWARD','legacy',1)")
            }

            val db = Room.databaseBuilder(context, IrlDatabase::class.java, name)
                .addMigrations(*ALL_IRL_MIGRATIONS)
                .build()
            try {
                val migrated = db.records().evaluations().associateBy(WeeklyEvaluation::periodStart)
                assertEquals(true, migrated.getValue("2026-12-07").rankGoalPointAwarded)
                assertEquals(false, migrated.getValue("2026-12-14").rankGoalPointAwarded)
                assertEquals(false, migrated.getValue("2026-12-21").rankGoalPointAwarded)
                assertEquals(true, migrated.getValue("2026-12-28").rankGoalPointAwarded)
                assertEquals(false, migrated.getValue("2027-01-04").rankGoalPointAwarded)
                assertEquals(50, db.records().balance())
            } finally {
                db.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    private fun insertEvaluation(
        db: android.database.sqlite.SQLiteDatabase,
        start: String,
        end: String,
        previous: Long?,
        current: Long,
    ) {
        db.execSQL(
            """INSERT INTO weekly_evaluations
                (periodStart,periodEnd,previousMillis,currentMillis,reductionPercent,reclaimedMillis,isValid,xpAwarded,achievementId,zoneId,exclusionRevision,maintainedGoal)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?)""",
            arrayOf<Any?>(start, end, previous, current, null, null, 1, 0, null, "UTC", 0, 0),
        )
    }

    private fun insertWeek(
        db: android.database.sqlite.SQLiteDatabase,
        start: String,
        goal: Int,
        eligible: Long,
        mixedLastDay: Boolean = false,
    ) {
        for (offset in 0..6) {
            val date = java.time.LocalDate.parse(start).plusDays(offset.toLong()).toString()
            val goalForDay = if (mixedLastDay && offset == 6) goal + 1 else goal
            db.execSQL(
                """INSERT INTO daily_usage
                    (date,totalMillis,eligibleMillis,isComplete,reconciledAt,zoneId,goalMinutes,exclusionRevision)
                    VALUES (?,?,?,?,?,?,?,?)""",
                arrayOf<Any?>(date, eligible, eligible, 1, 1, "UTC", goalForDay, 0),
            )
        }
    }
}
