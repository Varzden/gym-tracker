package com.varzden.gymtracker.ui.progress

import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)
    private lateinit var repository: FakeWorkoutRepository
    private var benchId = 0L
    private var rowId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.dispatcher) {
        repository = FakeWorkoutRepository()
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        benchId = repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(push, "Dips", "")
        rowId = repository.addExercise(pull, "Row", "4x8")
    }

    @Test
    fun `is empty until an entry exists`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ProgressViewModel(repository, clock)
        backgroundScope.launch { viewModel.uiState.collect() }

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.isEmpty)
        assertEquals(3, viewModel.uiState.value.items.size)
    }

    @Test
    fun `counts training days rather than entries and groups rows by day`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - 8 * DAY)        // too old for the week count
        repository.logSet(benchId, SetEntry(82.5, 4, "8"), NOW - 6 * DAY)
        repository.logSet(rowId, SetEntry(60.0, 4, "8"), NOW - 6 * DAY + HOUR)   // same day as above
        repository.logSet(rowId, SetEntry(62.5, 4, "8"), NOW - HOUR)

        val viewModel = ProgressViewModel(repository, clock)
        backgroundScope.launch { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertFalse(state.isEmpty)
        assertEquals(3, state.totalWorkouts)          // four entries on three days
        assertEquals(2, state.workoutsLastSevenDays)
        assertEquals(2, state.trackedExercises)
        assertEquals(listOf("Push", "Pull"), state.groupedByDay.map { it.first })
        assertEquals(listOf("Bench Press", "Dips"), state.groupedByDay[0].second.map { it.exercise.name })
        assertEquals(82.5, state.items.first { it.exercise.id == benchId }.bestWeightKg)
        assertEquals(listOf(60.0, 62.5), state.items.first { it.exercise.id == rowId }.recentWeights)
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val NOW = 1_700_050_000_000L // 2023-11-15T12:06:40Z
    }
}
