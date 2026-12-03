package com.varzden.gymtracker.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.ui.navigation.ExerciseDetailRoute
import com.varzden.gymtracker.util.SetEntryParser
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChartPoint(val timeMillis: Long, val weightKg: Double)

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    /** Newest first. */
    val logs: List<SetLog> = emptyList(),
    /** The entry whose edit dialog is open, if any. */
    val editing: SetLog? = null,
) {
    val entryCount: Int get() = logs.size
    val bestWeightKg: Double? get() = logs.mapNotNull { it.weightKg }.maxOrNull()
    val lastWeightKg: Double? get() = logs.firstOrNull { it.weightKg != null }?.weightKg

    /** Oldest first, only entries that recorded a weight. */
    val chartPoints: List<ChartPoint>
        get() = logs.asReversed().mapNotNull { log -> log.weightKg?.let { ChartPoint(log.loggedAt, it) } }
}

sealed interface ExerciseDetailEvent {
    /** Carries the entry that was removed, so the confirmation can offer to bring it back. */
    data class EntryDeleted(val log: SetLog) : ExerciseDetailEvent
    data object EntryUpdated : ExerciseDetailEvent
}

class ExerciseDetailViewModel(
    private val repository: WorkoutRepository,
    private val userPreferences: UserPreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val exerciseId: Long = savedStateHandle.toRoute<ExerciseDetailRoute>().exerciseId
    private val editing = MutableStateFlow<SetLog?>(null)
    private val events = Channel<ExerciseDetailEvent>(Channel.BUFFERED)

    val uiEvents: Flow<ExerciseDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        repository.observeExercise(exerciseId),
        repository.observeSetLogs(exerciseId),
        editing,
    ) { exercise, logs, editing ->
        ExerciseDetailUiState(isLoading = false, exercise = exercise, logs = logs, editing = editing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExerciseDetailUiState())

    fun requestEditLog(log: SetLog) {
        editing.value = log
    }

    fun dismissDialog() {
        editing.value = null
    }

    /**
     * Applies edited values to the entry in the open dialog. The dialog only confirms values
     * that passed validation; anything else leaves the entry untouched.
     */
    fun confirmEditLog(weight: String, sets: String, reps: String) {
        val log = editing.value ?: return
        editing.value = null
        if (!SetEntryParser.validate(weight, sets, reps).isValid) return
        viewModelScope.launch {
            // The weight was typed in the user's unit; the log keeps kilograms.
            val entry = SetEntryParser.parse(weight, sets, reps, userPreferences.weightUnit.first())
            repository.updateSetLog(log.id, entry)
            events.send(ExerciseDetailEvent.EntryUpdated)
        }
    }

    /**
     * Removes one entry at once, without asking first: it is a single row and [restoreLog]
     * brings it back, which costs less than a confirmation on every delete.
     */
    fun deleteLog(log: SetLog) {
        viewModelScope.launch {
            repository.deleteSetLog(log.id)
            events.send(ExerciseDetailEvent.EntryDeleted(log))
        }
    }

    /** Undoes [deleteLog]: the entry returns with the values and the date it had. */
    fun restoreLog(log: SetLog) {
        viewModelScope.launch {
            repository.logSet(log.exerciseId, SetEntry(log.weightKg, log.sets, log.reps), log.loggedAt)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ExerciseDetailViewModel(
                    repository = appContainer().workoutRepository,
                    userPreferences = appContainer().userPreferencesRepository,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
