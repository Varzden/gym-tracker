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
import com.varzden.gymtracker.util.SetEntryParser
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

/** Which history entry a dialog is currently open for, if any. */
sealed interface EntryDialog {
    data class Edit(val log: SetLog) : EntryDialog
    data class Delete(val log: SetLog) : EntryDialog
}

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    /** Newest first. */
    val logs: List<SetLog> = emptyList(),
    val dialog: EntryDialog? = null,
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
    data object EntryUpdated : ExerciseDetailEvent
}

class ExerciseDetailViewModel(
    private val repository: WorkoutRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val exerciseId: Long = savedStateHandle.toRoute<ExerciseDetailRoute>().exerciseId
    private val dialog = MutableStateFlow<EntryDialog?>(null)
    private val events = Channel<ExerciseDetailEvent>(Channel.BUFFERED)

    val uiEvents: Flow<ExerciseDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        repository.observeExercise(exerciseId),
        repository.observeSetLogs(exerciseId),
        dialog,
    ) { exercise, logs, dialog ->
        ExerciseDetailUiState(isLoading = false, exercise = exercise, logs = logs, dialog = dialog)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExerciseDetailUiState())

    fun requestEditLog(log: SetLog) {
        dialog.value = EntryDialog.Edit(log)
    }

    fun requestDeleteLog(log: SetLog) {
        dialog.value = EntryDialog.Delete(log)
    }

    fun dismissDialog() {
        dialog.value = null
    }

    /**
     * Applies edited values to the entry in the open dialog. The dialog only confirms values
     * that passed validation; anything else leaves the entry untouched.
     */
    fun confirmEditLog(weight: String, sets: String, reps: String) {
        val log = (dialog.value as? EntryDialog.Edit)?.log ?: return
        dialog.value = null
        val validation = SetEntryParser.validate(weight, sets, reps)
        if (!validation.isValid) return
        val entry = validation.entry
        viewModelScope.launch {
            repository.updateSetLog(log.id, entry)
            events.send(ExerciseDetailEvent.EntryUpdated)
        }
    }

    fun confirmDeleteLog() {
        val log = (dialog.value as? EntryDialog.Delete)?.log ?: return
        dialog.value = null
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
