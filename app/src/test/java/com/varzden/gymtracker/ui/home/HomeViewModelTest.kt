package com.varzden.gymtracker.ui.home

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val timerScope = CoroutineScope(mainDispatcherRule.dispatcher + Job())
    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)

    private lateinit var repository: FakeWorkoutRepository
    private lateinit var userPreferences: UserPreferencesRepository
    private lateinit var restTimer: RestTimer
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

        userPreferences = UserPreferencesRepository(InMemoryDataStore())
        restTimer = RestTimer(scope = timerScope, now = { NOW })
    }

    @After
    fun tearDown() = timerScope.cancel()

    private fun viewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        HomeViewModel(repository, userPreferences, restTimer, savedStateHandle, clock)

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
    fun `opens on the day with an entry logged today, even if another day is older`() = runTest(mainDispatcherRule.dispatcher) {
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
    fun `logging an entry stores parsed values and emits an EntrySaved event`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.logEntry(benchId, "82,5", "4", " 6-8 ")

            assertEquals(HomeEvent.EntrySaved, awaitItem())
            val latest = viewModel.uiState.value.exercises.first { it.exercise.id == benchId }.latestLog
            assertEquals(82.5, latest?.weightKg)
            assertEquals(4, latest?.sets)
            assertEquals("6-8", latest?.reps)
        }
        assertEquals(RestTimerState.Idle, restTimer.state.value)
    }

    @Test
    fun `logging an entry starts the rest timer when one is configured`() = runTest(mainDispatcherRule.dispatcher) {
        userPreferences.setRestTimerSeconds(90)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.logEntry(benchId, "80", "4", "8")

            val timer = restTimer.state.value as RestTimerState.Running
            assertEquals(90_000L, timer.totalMillis)
            assertEquals(NOW + 90_000L, timer.endsAtMillis)
            expectNoEvents() // the countdown bar is the confirmation; no snackbar on top of it
        }
        // The clock is frozen, so the ticker would otherwise spin forever on the test scheduler.
        restTimer.stop()
        assertEquals(RestTimerState.Idle, restTimer.state.value)
    }

    @Test
    fun `a weight logged in pounds is stored in kilograms`() = runTest(mainDispatcherRule.dispatcher) {
        userPreferences.setWeightUnit(WeightUnit.LB)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.logEntry(benchId, "135", "3", "5")
            assertEquals(HomeEvent.EntrySaved, awaitItem())
        }

        val latest = viewModel.uiState.value.exercises.first { it.exercise.id == benchId }.latestLog
        assertEquals(61.2349, latest?.weightKg ?: 0.0, 0.0001)
        assertEquals(3, latest?.sets)
    }

    @Test
    fun `logging empty input is ignored`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.logEntry(benchId, "", " ", "")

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

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val NOW = 1_700_050_000_000L // 2023-11-15T12:06:40Z
    }
}
