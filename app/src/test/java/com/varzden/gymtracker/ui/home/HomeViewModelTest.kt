package com.varzden.gymtracker.ui.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.varzden.gymtracker.data.backup.BackupCodec
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.testing.FakeBackupFiles
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.MainDispatcherRule
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.timer.RestTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val dataStoreScope = CoroutineScope(mainDispatcherRule.dispatcher + Job())
    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)

    private lateinit var repository: FakeWorkoutRepository
    private lateinit var userPreferences: UserPreferencesRepository
    private lateinit var restTimer: RestTimer
    private lateinit var backupFiles: FakeBackupFiles
    private var pushId = 0L
    private var pullId = 0L
    private var benchId = 0L
    private var rowId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.dispatcher) {
        repository = FakeWorkoutRepository()
        pushId = repository.addDay("Push")
        pullId = repository.addDay("Pull")
        benchId = repository.addExercise(pushId, "Bench Press", "4x6-8")
        repository.addExercise(pushId, "Overhead Press", "4x6-8")
        rowId = repository.addExercise(pullId, "Barbell Row", "4x8")

        val dataStore = PreferenceDataStoreFactory.create(scope = dataStoreScope) {
            File(tempFolder.root, "test.preferences_pb")
        }
        userPreferences = UserPreferencesRepository(dataStore)
        restTimer = RestTimer(scope = dataStoreScope, now = { NOW })
        backupFiles = FakeBackupFiles()
    }

    @After
    fun tearDown() = dataStoreScope.cancel()

    private fun viewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        HomeViewModel(repository, userPreferences, restTimer, backupFiles, savedStateHandle, clock)

    @Test
    fun `selects the first day by default and exposes its exercises`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Push", "Pull"), state.days.map { it.name })
        assertEquals(pushId, state.selectedDayId)
        assertEquals(listOf("Bench Press", "Overhead Press"), state.exercises.map { it.exercise.name })
    }

    @Test
    fun `opens on the day that was trained least recently`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - 2 * DAY)
        repository.logSet(rowId, SetEntry(60.0, 4, "8"), NOW - 5 * DAY)

        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        assertEquals(pullId, viewModel.uiState.value.selectedDayId)
    }

    @Test
    fun `opens on the day with a session logged today, even if another day is older`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - HOUR)
        repository.logSet(rowId, SetEntry(60.0, 4, "8"), NOW - 5 * DAY)

        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        assertEquals(pushId, viewModel.uiState.value.selectedDayId)
    }

    @Test
    fun `selecting a day switches the exercise list and survives recreation via SavedStateHandle`() = runTest(mainDispatcherRule.dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val viewModel = viewModel(savedStateHandle)
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.selectDay(pullId)

        assertEquals(pullId, viewModel.uiState.value.selectedDayId)
        assertEquals(listOf("Barbell Row"), viewModel.uiState.value.exercises.map { it.exercise.name })

        val recreated = viewModel(savedStateHandle)
        backgroundScope.launch { recreated.uiState.collect() }
        assertEquals(pullId, recreated.uiState.value.selectedDayId)
    }

    @Test
    fun `deleting the selected day falls back to the first remaining day`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.selectDay(pullId)

        viewModel.deleteDay(pullId)

        val state = viewModel.uiState.value
        assertEquals(listOf("Push"), state.days.map { it.name })
        assertEquals(pushId, state.selectedDayId)
        assertNull(state.dialog)
    }

    @Test
    fun `adding a day selects it and adding an exercise goes to the selected day`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.addDay("Legs")
        val legs = viewModel.uiState.value.days.first { it.name == "Legs" }
        assertEquals(legs.id, viewModel.uiState.value.selectedDayId)

        viewModel.addExercise("Squat", "4x5")
        assertEquals(listOf("Squat"), viewModel.uiState.value.exercises.map { it.exercise.name })
        assertEquals("4x5", viewModel.uiState.value.exercises.single().exercise.target)
    }

    @Test
    fun `moving an exercise down reorders the list`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.moveExercise(benchId, MoveDirection.DOWN)

        assertEquals(listOf("Overhead Press", "Bench Press"), viewModel.uiState.value.exercises.map { it.exercise.name })
    }

    @Test
    fun `logging a session stores parsed values and emits a SessionSaved event`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.logSession(benchId, "82,5", "4", " 6-8 ")

            assertEquals(HomeEvent.SessionSaved, awaitItem())
            val latest = viewModel.uiState.value.exercises.first { it.exercise.id == benchId }.latestLog
            assertEquals(82.5, latest?.weightKg)
            assertEquals(4, latest?.sets)
            assertEquals("6-8", latest?.reps)
        }
        assertEquals(RestTimerState.Idle, viewModel.uiState.value.restTimer)
    }

    @Test
    fun `logging a session starts the rest timer when one is configured`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.setRestTimerSeconds(90)
        assertEquals(90, viewModel.uiState.value.restTimerSeconds)

        viewModel.uiEvents.test {
            viewModel.logSession(benchId, "80", "4", "8")

            val timer = viewModel.uiState.value.restTimer as RestTimerState.Running
            assertEquals(90_000L, timer.totalMillis)
            assertEquals(NOW + 90_000L, timer.endsAtMillis)
            expectNoEvents() // the countdown bar is the confirmation; no snackbar on top of it
        }

        viewModel.extendRest()
        assertEquals(120_000L, (viewModel.uiState.value.restTimer as RestTimerState.Running).totalMillis)

        viewModel.skipRest()
        assertEquals(RestTimerState.Idle, viewModel.uiState.value.restTimer)
    }

    @Test
    fun `logging empty input is ignored`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.logSession(benchId, "", " ", "")

        assertTrue(repository.currentLogs.isEmpty())
        viewModel.uiEvents.test { expectNoEvents() }
    }

    @Test
    fun `dialog state is exposed through uiState and cleared on dismiss`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.showDialog(HomeDialog.AddExercise)
        assertEquals(HomeDialog.AddExercise, viewModel.uiState.value.dialog)

        viewModel.dismissDialog()
        assertNull(viewModel.uiState.value.dialog)
    }

    @Test
    fun `renaming and deleting exercises updates the list`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.updateExercise(benchId, "Paused Bench", "5x5")
        assertEquals("Paused Bench", viewModel.uiState.value.exercises.first().exercise.name)
        assertEquals("5x5", viewModel.uiState.value.exercises.first().exercise.target)

        viewModel.deleteExercise(benchId)
        assertEquals(listOf("Overhead Press"), viewModel.uiState.value.exercises.map { it.exercise.name })
    }

    @Test
    fun `export writes a backup that restore reads back, replacing current data`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - DAY)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.exportBackup("content://backup.json")
            assertEquals(HomeEvent.BackupExported, awaitItem())

            val backup = BackupCodec.decode(backupFiles.files.getValue("content://backup.json"))
            assertEquals(NOW, backup.exportedAt)
            assertEquals(listOf("Push", "Pull"), backup.days.map { it.name })
            assertEquals(80.0, backup.days[0].exercises[0].logs.single().weightKg)

            // Mess with the data, then restore: everything from before should be back.
            viewModel.addDay("Legs")
            viewModel.deleteExercise(benchId)
            viewModel.showDialog(HomeDialog.RestoreBackup("content://backup.json"))
            viewModel.restoreBackup("content://backup.json")

            assertEquals(HomeEvent.BackupRestored, awaitItem())
            assertNull(viewModel.uiState.value.dialog)
            assertEquals(listOf("Push", "Pull"), viewModel.uiState.value.days.map { it.name })
            assertEquals(listOf("Bench Press", "Overhead Press", "Barbell Row"), repository.currentExercises.map { it.name })
            assertEquals(80.0, repository.currentLogs.single().weightKg)
        }
    }

    @Test
    fun `restore rejects files that are not backups and reports IO failures`() = runTest(mainDispatcherRule.dispatcher) {
        backupFiles.files["content://notes.json"] = """{"hello": "world"}"""
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.restoreBackup("content://notes.json")
            assertEquals(HomeEvent.BackupFailed(BackupFailure.INVALID_FILE), awaitItem())

            viewModel.restoreBackup("content://missing.json")
            assertEquals(HomeEvent.BackupFailed(BackupFailure.IO), awaitItem())

            backupFiles.failWrites = true
            viewModel.exportBackup("content://out.json")
            assertEquals(HomeEvent.BackupFailed(BackupFailure.IO), awaitItem())
        }
        assertEquals(listOf("Push", "Pull"), repository.currentDays.map { it.name })
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val NOW = 1_700_050_000_000L // 2023-11-15T12:06:40Z
    }
}
