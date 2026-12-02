package com.varzden.gymtracker.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.model.ExerciseProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

data class ProgressUiState(
    val isLoading: Boolean = true,
    /** Distinct calendar days with at least one session in the last seven days. */
    val workoutsThisWeek: Int = 0,
    val totalSessions: Int = 0,
    val trackedExercises: Int = 0,
    /** In day order, then exercise order. */
    val items: List<ExerciseProgress> = emptyList(),
) {
    val isEmpty: Boolean get() = !isLoading && totalSessions == 0
    val groupedByDay: List<Pair<String, List<ExerciseProgress>>>
        get() = items.groupBy { it.dayName }.map { (day, rows) -> day to rows }
}

class ProgressViewModel(
    repository: WorkoutRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = repository.observeProgress()
        .map { overview ->
            val weekStart = LocalDate.now(clock).minusDays(WEEK_DAYS - 1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
            val daysThisWeek = overview.sessionTimes
                .filter { it >= weekStart }
                .map { Instant.ofEpochMilli(it).atZone(clock.zone).toLocalDate() }
                .toSet()
            ProgressUiState(
                isLoading = false,
                workoutsThisWeek = daysThisWeek.size,
                totalSessions = overview.sessionTimes.size,
                trackedExercises = overview.items.count { it.sessionCount > 0 },
                items = overview.items,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProgressUiState())

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val WEEK_DAYS = 7L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ProgressViewModel(appContainer().workoutRepository) }
        }
    }
}
