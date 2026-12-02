package com.varzden.gymtracker.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.ui.navigation.ExerciseDetailRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChartPoint(val timeMillis: Long, val weightKg: Double)

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    /** Newest first. */
    val logs: List<SetLog> = emptyList(),
    val pendingDelete: SetLog? = null,
) {
    val sessionCount: Int get() = logs.size
    val bestWeightKg: Double? get() = logs.mapNotNull { it.weightKg }.maxOrNull()
    val lastWeightKg: Double? get() = logs.firstOrNull { it.weightKg != null }?.weightKg

    /** Oldest first, only sessions that recorded a weight. */
    val chartPoints: List<ChartPoint>
        get() = logs.asReversed().mapNotNull { log -> log.weightKg?.let { ChartPoint(log.loggedAt, it) } }
}

sealed interface ExerciseDetailEvent {
    data object EntryDeleted : ExerciseDetailEvent
}

class ExerciseDetailViewModel(
    private val repository: WorkoutRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val exerciseId: Long = savedStateHandle.toRoute<ExerciseDetailRoute>().exerciseId
    private val pendingDelete = MutableStateFlow<SetLog?>(null)
    private val events = Channel<ExerciseDetailEvent>(Channel.BUFFERED)

    val uiEvents: Flow<ExerciseDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        repository.observeExercise(exerciseId),
        repository.observeSetLogs(exerciseId),
        pendingDelete,
    ) { exercise, logs, pending ->
        ExerciseDetailUiState(isLoading = false, exercise = exercise, logs = logs, pendingDelete = pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExerciseDetailUiState())

    fun requestDeleteLog(log: SetLog) {
        pendingDelete.value = log
    }

    fun cancelDeleteLog() {
        pendingDelete.value = null
    }

    fun confirmDeleteLog() {
        val log = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            repository.deleteSetLog(log.id)
            events.send(ExerciseDetailEvent.EntryDeleted)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ExerciseDetailViewModel(
                    repository = appContainer().workoutRepository,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
