package com.varzden.gymtracker.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
import com.varzden.gymtracker.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Runs on Robolectric because the type-safe route is read from the SavedStateHandle through a Bundle. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ExerciseDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeWorkoutRepository
    private lateinit var userPreferences: UserPreferencesRepository
    private var benchId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.dispatcher) {
        repository = FakeWorkoutRepository()
        userPreferences = UserPreferencesRepository(InMemoryDataStore())
        benchId = repository.addExercise(repository.addDay("Push"), "Bench Press", "4x6-8")
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), OLDER)
        repository.logSet(benchId, SetEntry(82.5, 3, "6"), NEWER)
    }

    private fun viewModel() =
        ExerciseDetailViewModel(repository, userPreferences, SavedStateHandle(mapOf("exerciseId" to benchId)))

    @Test
    fun `history is newest first and feeds the stats`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(listOf(NEWER, OLDER), state.logs.map { it.loggedAt })
        assertEquals(2, state.entryCount)
        assertEquals(82.5, state.bestWeightKg)
        assertEquals(82.5, state.lastWeightKg)
        assertEquals(listOf(80.0, 82.5), state.chartPoints.map { it.weightKg })
    }

    @Test
    fun `deleting an entry removes it at once and undo brings it back unchanged`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }
        val older = viewModel.uiState.value.logs.last()

        viewModel.uiEvents.test {
            viewModel.deleteLog(older)

            assertEquals(ExerciseDetailEvent.EntryDeleted(older), awaitItem())
            assertEquals(listOf(NEWER), viewModel.uiState.value.logs.map { it.loggedAt })

            viewModel.restoreLog(older)

            val restored = viewModel.uiState.value.logs.last()
            assertEquals(OLDER, restored.loggedAt)
            assertEquals(80.0, restored.weightKg)
            assertEquals(4, restored.sets)
            assertEquals("8", restored.reps)
            assertEquals(2, viewModel.uiState.value.logs.size)
            expectNoEvents()
        }
    }

    @Test
    fun `editing an entry keeps its date and rejects values that cannot be saved`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }
        val newer = viewModel.uiState.value.logs.first()

        viewModel.requestEditLog(newer)
        assertEquals(newer, viewModel.uiState.value.editing)

        viewModel.uiEvents.test {
            viewModel.confirmEditLog("85", "3", "5")

            assertEquals(ExerciseDetailEvent.EntryUpdated, awaitItem())
            assertNull(viewModel.uiState.value.editing)
            val edited = viewModel.uiState.value.logs.first()
            assertEquals(85.0, edited.weightKg)
            assertEquals("5", edited.reps)
            assertEquals(NEWER, edited.loggedAt)

            viewModel.requestEditLog(edited)
            viewModel.confirmEditLog("0", "3", "5")

            assertEquals(85.0, viewModel.uiState.value.logs.first().weightKg)
            expectNoEvents()
        }
    }

    @Test
    fun `an edit typed in pounds is stored in kilograms`() = runTest(mainDispatcherRule.dispatcher) {
        userPreferences.setWeightUnit(WeightUnit.LB)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.requestEditLog(viewModel.uiState.value.logs.first())
        viewModel.uiEvents.test {
            viewModel.confirmEditLog("185", "3", "5")
            assertEquals(ExerciseDetailEvent.EntryUpdated, awaitItem())
        }

        assertEquals(83.9146, viewModel.uiState.value.logs.first().weightKg ?: 0.0, 0.0001)
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        const val NEWER = 1_700_050_000_000L
        const val OLDER = NEWER - 7 * DAY
    }
}
