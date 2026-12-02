package com.varzden.gymtracker.ui.home

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeWorkoutRepository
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
    }

    private fun viewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        HomeViewModel(repository, savedStateHandle)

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
}
