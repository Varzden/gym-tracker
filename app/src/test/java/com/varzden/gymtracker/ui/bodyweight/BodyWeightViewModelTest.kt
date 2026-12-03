package com.varzden.gymtracker.ui.bodyweight

import app.cash.turbine.test
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class BodyWeightViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)
    private lateinit var repository: FakeWorkoutRepository
    private lateinit var userPreferences: UserPreferencesRepository

    @Before
    fun setUp() {
        repository = FakeWorkoutRepository()
        userPreferences = UserPreferencesRepository(InMemoryDataStore())
    }

    private fun viewModel() = BodyWeightViewModel(repository, userPreferences, clock)

    @Test
    fun `starts empty, with nothing to compare`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.entries.isEmpty())
        assertNull(state.latest)
        assertNull(state.todaysEntry)
        assertNull(state.changeKg)
    }

    @Test
    fun `logging saves today's weight and closes the dialog`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.showLogDialog()
        assertEquals(BodyWeightDialog.Log, viewModel.uiState.value.dialog)

        viewModel.uiEvents.test {
            viewModel.confirm("82,4")
            assertEquals(BodyWeightEvent.Saved, awaitItem())
        }

        val state = viewModel.uiState.value
        assertNull(state.dialog)
        assertEquals(82.4, state.latest?.weightKg ?: 0.0, 0.0001)
        assertEquals(NOW, state.latest?.loggedAt)
        assertEquals(state.latest, state.todaysEntry)
    }

    @Test
    fun `weighing in again on the same day replaces the reading`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logBodyWeight(82.4, NOW - HOUR)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.showLogDialog()
        viewModel.confirm("82.1")

        assertEquals(listOf(82.1), viewModel.uiState.value.entries.map { it.weightKg })
    }

    @Test
    fun `a weight typed in pounds is stored in kilograms`() = runTest(mainDispatcherRule.dispatcher) {
        userPreferences.setWeightUnit(WeightUnit.LB)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.showLogDialog()
        viewModel.confirm("180")

        assertEquals(81.6466, viewModel.uiState.value.latest?.weightKg ?: 0.0, 0.0001)
    }

    @Test
    fun `something that is not a weight changes nothing`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.showLogDialog()
        viewModel.confirm("0")
        viewModel.showLogDialog()
        viewModel.confirm("")
        // Nothing open: nothing to save into.
        viewModel.confirm("80")

        assertTrue(viewModel.uiState.value.entries.isEmpty())
    }

    @Test
    fun `lists newest first and compares the latest reading with the first`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logBodyWeight(84.0, NOW - 14 * DAY)
        repository.logBodyWeight(83.2, NOW - 7 * DAY)
        repository.logBodyWeight(82.5, NOW - DAY)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(listOf(82.5, 83.2, 84.0), state.entries.map { it.weightKg })
        assertEquals(-1.5, state.changeKg ?: 0.0, 0.0001)
        assertEquals(listOf(84.0, 83.2, 82.5), state.chartPoints.map { it.weightKg })
        assertEquals(listOf(84.0, 83.2, 82.5), state.recentWeights)
        // The last reading is from yesterday: nothing was logged today.
        assertNull(state.todaysEntry)
    }

    @Test
    fun `editing a past reading changes its value and keeps its date`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logBodyWeight(84.0, NOW - 7 * DAY)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.requestEdit(viewModel.uiState.value.entries.single())
        viewModel.uiEvents.test {
            viewModel.confirm("83.5")
            assertEquals(BodyWeightEvent.Updated, awaitItem())
        }

        val entry = viewModel.uiState.value.entries.single()
        assertEquals(83.5, entry.weightKg, 0.0001)
        assertEquals(NOW - 7 * DAY, entry.loggedAt)
    }

    @Test
    fun `a deleted reading can be brought back as it was`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logBodyWeight(84.0, NOW - 7 * DAY)
        repository.logBodyWeight(83.0, NOW - DAY)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }
        val oldest = viewModel.uiState.value.entries.last()

        viewModel.uiEvents.test {
            viewModel.delete(oldest)
            assertEquals(BodyWeightEvent.Deleted(oldest), awaitItem())
        }
        assertEquals(listOf(83.0), viewModel.uiState.value.entries.map { it.weightKg })

        viewModel.restore(oldest)

        assertEquals(listOf(83.0, 84.0), viewModel.uiState.value.entries.map { it.weightKg })
        assertEquals(NOW - 7 * DAY, viewModel.uiState.value.entries.last().loggedAt)
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR

        /** Noon UTC, so an hour earlier is still the same day. */
        const val NOW = 1_700_049_600_000L
    }
}
