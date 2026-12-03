package com.varzden.gymtracker.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens a database as an older version of the app left it and moves it to the current schema.
 * A log that somebody has kept for months must come through every update untouched.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), GymTrackerDatabase::class.java)

    @Test
    fun aLogFromVersion1SurvivesAndGainsAnEmptyBodyWeightTable() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO workout_days (id, name, position) VALUES (1, 'Push', 0)")
            execSQL("INSERT INTO exercises (id, dayId, name, target, position) VALUES (1, 1, 'Bench Press', '4x8', 0)")
            execSQL("INSERT INTO set_logs (id, exerciseId, weightKg, sets, reps, loggedAt) VALUES (1, 1, 82.5, 4, '8', 1000)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true)

        migrated.query("SELECT e.name, l.weightKg, l.sets, l.reps, l.loggedAt FROM set_logs l JOIN exercises e ON e.id = l.exerciseId").use { row ->
            assertTrue(row.moveToFirst())
            assertEquals("Bench Press", row.getString(0))
            assertEquals(82.5, row.getDouble(1), 0.0)
            assertEquals(4, row.getInt(2))
            assertEquals("8", row.getString(3))
            assertEquals(1000L, row.getLong(4))
        }
        migrated.query("SELECT COUNT(*) FROM body_weights").use { row ->
            assertTrue(row.moveToFirst())
            assertEquals(0, row.getInt(0))
        }
        migrated.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
