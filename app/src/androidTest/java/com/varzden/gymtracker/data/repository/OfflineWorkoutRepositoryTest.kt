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

    @Test
    fun daysReportWhenTheyWereLastTrained() = runTest {
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        val bench = repository.addExercise(push, "Bench Press", "")
        val ohp = repository.addExercise(push, "Overhead Press", "")
        repository.addExercise(pull, "Row", "")
        repository.logSet(bench, SetEntry(80.0, 4, "8"), DAY_START)
        repository.logSet(ohp, SetEntry(50.0, 4, "8"), DAY_START + 30 * HOUR)

        val days = repository.observeDays().first()
        assertEquals(DAY_START + 30 * HOUR, days.first { it.id == push }.lastTrainedAt)
        assertNull(days.first { it.id == pull }.lastTrainedAt)
    }

    @Test
    fun updateSetLogChangesValuesButKeepsTheDate() = runTest {
        val push = repository.addDay("Push")
        val bench = repository.addExercise(push, "Bench Press", "")
        val id = repository.logSet(bench, SetEntry(80.0, 4, "8"), DAY_START)

        repository.updateSetLog(id, SetEntry(82.5, 3, "6"))

        val log = repository.observeSetLogs(bench).first().single()
        assertEquals(82.5, log.weightKg)
        assertEquals(3, log.sets)
        assertEquals("6", log.reps)
        assertEquals(DAY_START, log.loggedAt)
    }

    @Test
    fun bodyWeightKeepsOneReadingPerDayNewestFirst() = runTest {
        val first = repository.logBodyWeight(84.0, DAY_START + 7 * HOUR)
        // Later the same day: a correction, not a second reading.
        val corrected = repository.logBodyWeight(83.6, DAY_START + 20 * HOUR)
        repository.logBodyWeight(83.1, DAY_START + 24 * HOUR)

        assertEquals(first, corrected)
        val readings = repository.observeBodyWeights().first()
        assertEquals(listOf(83.1, 83.6), readings.map { it.weightKg })
        assertEquals(DAY_START + 20 * HOUR, readings.last().loggedAt)
    }

    @Test
    fun bodyWeightReadingsCanBeEditedAndDeleted() = runTest {
        val id = repository.logBodyWeight(84.0, DAY_START)
        repository.logBodyWeight(83.0, DAY_START + 24 * HOUR)

        repository.updateBodyWeight(id, 84.5)
        val edited = repository.observeBodyWeights().first().last()
        assertEquals(84.5, edited.weightKg, 0.0)
        assertEquals(DAY_START, edited.loggedAt)

        repository.deleteBodyWeight(id)
        assertEquals(listOf(83.0), repository.observeBodyWeights().first().map { it.weightKg })
    }

    @Test
    fun snapshotAndRestoreRoundTripAndReplaceExistingData() = runTest {
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        val bench = repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(push, "Dips", "")
        repository.addExercise(pull, "Row", "4x8")
        repository.logSet(bench, SetEntry(80.0, 4, "8"), DAY_START)
        repository.logSet(bench, SetEntry(82.5, 4, "6"), DAY_START + 48 * HOUR)
        repository.logBodyWeight(84.0, DAY_START)
        repository.logBodyWeight(83.5, DAY_START + 48 * HOUR)

        val snapshot = repository.snapshot()
        assertEquals(listOf("Push", "Pull"), snapshot.days.map { it.name })
        assertEquals(listOf("Bench Press", "Dips"), snapshot.days[0].exercises.map { it.name })
        assertEquals(listOf(80.0, 82.5), snapshot.days[0].exercises[0].logs.map { it.weightKg })
        assertEquals(listOf(84.0, 83.5), snapshot.bodyWeights.map { it.weightKg })

        repository.addDay("Legs")
        repository.deleteExercise(bench)
        repository.logBodyWeight(90.0, DAY_START + 96 * HOUR)
        repository.restore(snapshot)

        assertEquals(listOf(83.5, 84.0), repository.observeBodyWeights().first().map { it.weightKg })
        assertEquals(DAY_START, repository.observeBodyWeights().first().last().loggedAt)

        assertEquals(listOf("Push", "Pull"), repository.observeDays().first().map { it.name })
        val restoredPush = repository.observeDays().first().first { it.name == "Push" }
        assertEquals(listOf("Bench Press", "Dips"), names(restoredPush.id))
        val restoredBench = repository.observeExerciseSummaries(restoredPush.id).first().first()
        assertEquals(82.5, restoredBench.latestLog?.weightKg)
        assertEquals(2, repository.observeSetLogs(restoredBench.exercise.id).first().size)
    }

    @Test
    fun progressOverviewFollowsDayAndExerciseOrderAndCondensesHistory() = runTest {
        val pull = repository.addDay("Pull")
        val push = repository.addDay("Push")
        val row = repository.addExercise(pull, "Row", "")
        val bench = repository.addExercise(push, "Bench Press", "")
        repository.addExercise(push, "Dips", "")
        repository.logSet(bench, SetEntry(80.0, 4, "8"), DAY_START)
        repository.logSet(bench, SetEntry(85.0, 3, "5"), DAY_START + 48 * HOUR)
        repository.logSet(row, SetEntry(null, 3, "10"), DAY_START + 24 * HOUR)
        repository.moveExercise(bench, MoveDirection.DOWN)

        val overview = repository.observeProgress().first()

        assertEquals(listOf("Row", "Dips", "Bench Press"), overview.items.map { it.exercise.name })
        assertEquals(listOf("Pull", "Push", "Push"), overview.items.map { it.dayName })
        val benchRow = overview.items.last()
        assertEquals(2, benchRow.entryCount)
        assertEquals(85.0, benchRow.bestWeightKg)
        assertEquals(listOf(80.0, 85.0), benchRow.recentWeights)
        assertEquals(DAY_START + 48 * HOUR, benchRow.lastLoggedAt)
        assertNull(overview.items.first().bestWeightKg)
        assertEquals(3, overview.entryTimes.size)
    }

    private suspend fun names(dayId: Long) = repository.observeExerciseSummaries(dayId).first().map { it.exercise.name }

    private companion object {
        val UTC: ZoneId = ZoneId.of("UTC")
        const val HOUR = 60 * 60 * 1000L
        const val DAY_START = 1_700_006_400_000L // 2023-11-15T00:00:00Z
    }
}
