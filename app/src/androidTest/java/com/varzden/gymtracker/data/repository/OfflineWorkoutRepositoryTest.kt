package com.varzden.gymtracker.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varzden.gymtracker.data.local.GymTrackerDatabase
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.SetEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId

/** Exercises the real Room database in memory; verifies ordering, cascades and the same-day upsert. */
@RunWith(AndroidJUnit4::class)
class OfflineWorkoutRepositoryTest {

    private lateinit var database: GymTrackerDatabase
    private lateinit var repository: OfflineWorkoutRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GymTrackerDatabase::class.java)
            .build()
        repository = OfflineWorkoutRepository(database, zoneId = { UTC })
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun daysAndExercisesKeepInsertionOrder() = runTest {
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(push, "Overhead Press", "4x6-8")
        repository.addExercise(pull, "Row", "4x8")

        assertEquals(listOf("Push", "Pull"), repository.observeDays().first().map { it.name })
        assertEquals(
            listOf("Bench Press", "Overhead Press"),
            repository.observeExerciseSummaries(push).first().map { it.exercise.name },
        )
    }

    @Test
    fun moveExerciseSwapsNeighboursAndIgnoresEdges() = runTest {
        val push = repository.addDay("Push")
        val bench = repository.addExercise(push, "Bench Press", "")
        val ohp = repository.addExercise(push, "Overhead Press", "")
        repository.addExercise(push, "Flys", "")

        repository.moveExercise(ohp, MoveDirection.UP)
        assertEquals(listOf("Overhead Press", "Bench Press", "Flys"), names(push))

        repository.moveExercise(ohp, MoveDirection.UP) // already first
        assertEquals(listOf("Overhead Press", "Bench Press", "Flys"), names(push))

        repository.moveExercise(bench, MoveDirection.DOWN)
        assertEquals(listOf("Overhead Press", "Flys", "Bench Press"), names(push))
    }

    @Test
    fun logSetUpdatesTheEntryFromTheSameDayInsteadOfDuplicating() = runTest {
        val push = repository.addDay("Push")
        val bench = repository.addExercise(push, "Bench Press", "")
        val morning = DAY_START + 8 * HOUR
        val evening = DAY_START + 20 * HOUR
        val nextDay = DAY_START + 30 * HOUR

        repository.logSet(bench, SetEntry(80.0, 4, "8"), morning)
        repository.logSet(bench, SetEntry(82.5, 4, "6"), evening)
        repository.logSet(bench, SetEntry(85.0, 3, "5"), nextDay)

        val logs = repository.observeSetLogs(bench).first()
        assertEquals(2, logs.size)
        assertEquals(85.0, logs[0].weightKg)
        assertEquals(82.5, logs[1].weightKg)
        assertEquals(evening, logs[1].loggedAt)

        val summary = repository.observeExerciseSummaries(push).first().single()
        assertEquals(85.0, summary.latestLog?.weightKg)
    }

    @Test
    fun deletingADayCascadesToExercisesAndLogs() = runTest {
        val push = repository.addDay("Push")
        val bench = repository.addExercise(push, "Bench Press", "")
        repository.logSet(bench, SetEntry(80.0, 4, "8"), DAY_START)

        repository.deleteDay(push)

        assertTrue(repository.observeDays().first().isEmpty())
        assertNull(repository.observeExercise(bench).first())
        assertTrue(repository.observeSetLogs(bench).first().isEmpty())
        assertTrue(database.setLogDao().observeForExercise(bench).first().isEmpty())
    }

    @Test
    fun exercisesWithoutLogsHaveNoLatestLog() = runTest {
        val push = repository.addDay("Push")
        repository.addExercise(push, "Bench Press", "")

        assertNull(repository.observeExerciseSummaries(push).first().single().latestLog)
    }

    private suspend fun names(dayId: Long) = repository.observeExerciseSummaries(dayId).first().map { it.exercise.name }

    private companion object {
        val UTC: ZoneId = ZoneId.of("UTC")
        const val HOUR = 60 * 60 * 1000L
        const val DAY_START = 1_700_006_400_000L // 2023-11-15T00:00:00Z
    }
}
