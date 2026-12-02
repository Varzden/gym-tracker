package com.varzden.gymtracker.ui.home

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varzden.gymtracker.data.backup.BackupCodec
import com.varzden.gymtracker.data.backup.BackupFile
import com.varzden.gymtracker.data.backup.BackupFiles
import com.varzden.gymtracker.data.backup.InvalidBackupException
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.WorkoutDay
import com.varzden.gymtracker.domain.suggestDay
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.timer.RestTimerState
import com.varzden.gymtracker.util.SetEntryParser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val days: List<WorkoutDay> = emptyList(),
    val selectedDayId: Long? = null,
    val exercises: List<ExerciseSummary> = emptyList(),
    val dialog: HomeDialog? = null,
    val restTimer: RestTimerState = RestTimerState.Idle,
    /** Configured rest between sets; 0 means the timer is off. */
    val restTimerSeconds: Int = 0,
) {
    val selectedDay: WorkoutDay? get() = days.firstOrNull { it.id == selectedDayId }
}

/** Dialog state lives in the ViewModel so an open dialog survives rotation and theme changes. */
sealed interface HomeDialog {
    data object AddDay : HomeDialog
    data class RenameDay(val day: WorkoutDay) : HomeDialog
    data class DeleteDay(val day: WorkoutDay) : HomeDialog
    data object AddExercise : HomeDialog
    data class EditExercise(val exercise: Exercise) : HomeDialog
    data class DeleteExercise(val exercise: Exercise) : HomeDialog
    data object Theme : HomeDialog
    data object Language : HomeDialog
    data object RestTimer : HomeDialog

    /** Asks for confirmation before the file at [location] replaces all current data. */
    data class RestoreBackup(val location: String) : HomeDialog
}

/** One-off events the UI should react to exactly once, such as showing a snackbar. */
sealed interface HomeEvent {
    data object SessionSaved : HomeEvent
    data object BackupExported : HomeEvent
    data object BackupRestored : HomeEvent
    data class BackupFailed(val reason: BackupFailure) : HomeEvent
}

enum class BackupFailure { INVALID_FILE, IO }

class HomeViewModel(
    private val repository: WorkoutRepository,
    private val userPreferences: UserPreferencesRepository,
    private val restTimer: RestTimer,
    private val backupFiles: BackupFiles,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val selectedDayId: StateFlow<Long?> = savedStateHandle.getStateFlow(KEY_SELECTED_DAY, null)
    private val dialog = MutableStateFlow<HomeDialog?>(null)
    private val events = Channel<HomeEvent>(Channel.BUFFERED)

    val uiEvents: Flow<HomeEvent> = events.receiveAsFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val content: Flow<HomeUiState> =
        combine(repository.observeDays(), selectedDayId) { days, selectedId ->
            // Until the user picks a tab (or after the picked day was deleted) open on the day
            // that is up next, so a cold start lands on today's workout.
            days to (days.firstOrNull { it.id == selectedId } ?: suggestDay(days, todayStartMillis()))
        }.flatMapLatest { (days, day) ->
            if (day == null) {
                flowOf(HomeUiState(isLoading = false, days = days))
            } else {
                repository.observeExerciseSummaries(day.id).map { exercises ->
                    HomeUiState(isLoading = false, days = days, selectedDayId = day.id, exercises = exercises)
                }
            }
        }

    val uiState: StateFlow<HomeUiState> = combine(
        content,
        dialog,
        restTimer.state,
        userPreferences.restTimerSeconds,
    ) { state, dialog, timer, restSeconds ->
        state.copy(dialog = dialog, restTimer = timer, restTimerSeconds = restSeconds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    fun selectDay(dayId: Long) {
        savedStateHandle[KEY_SELECTED_DAY] = dayId
    }

    fun showDialog(dialog: HomeDialog) {
        this.dialog.value = dialog
    }

    fun dismissDialog() {
        dialog.value = null
    }

    fun addDay(name: String) {
        dismissDialog()
        viewModelScope.launch { selectDay(repository.addDay(name)) }
    }

    fun renameDay(dayId: Long, name: String) {
        dismissDialog()
        viewModelScope.launch { repository.renameDay(dayId, name) }
    }

    fun deleteDay(dayId: Long) {
        dismissDialog()
        viewModelScope.launch { repository.deleteDay(dayId) }
    }

    fun addExercise(name: String, target: String) {
        dismissDialog()
        val dayId = uiState.value.selectedDayId ?: return
        viewModelScope.launch { repository.addExercise(dayId, name, target) }
    }

    fun updateExercise(exerciseId: Long, name: String, target: String) {
        dismissDialog()
        viewModelScope.launch { repository.updateExercise(exerciseId, name, target) }
    }

    fun deleteExercise(exerciseId: Long) {
        dismissDialog()
        viewModelScope.launch { repository.deleteExercise(exerciseId) }
    }

    fun moveExercise(exerciseId: Long, direction: MoveDirection) {
        viewModelScope.launch { repository.moveExercise(exerciseId, direction) }
    }

    /**
     * Saves what the user typed into a card and, if a rest time is configured, starts the
     * countdown. Empty input is ignored.
     */
    fun logSession(exerciseId: Long, weight: String, sets: String, reps: String) {
        val entry = SetEntryParser.parse(weight, sets, reps)
        if (entry.isEmpty) return
        viewModelScope.launch {
            repository.logSet(exerciseId, entry)
            val restSeconds = userPreferences.restTimerSeconds.first()
            if (restSeconds > 0) {
                restTimer.start(restSeconds * 1000L)
            } else {
                events.send(HomeEvent.SessionSaved)
            }
        }
    }

    fun setRestTimerSeconds(seconds: Int) {
        dismissDialog()
        viewModelScope.launch { userPreferences.setRestTimerSeconds(seconds) }
    }

    fun extendRest() = restTimer.extend(REST_EXTENSION_MILLIS)

    fun skipRest() = restTimer.stop()

    fun exportBackup(location: String) {
        viewModelScope.launch {
            val event = try {
                val backup = BackupFile(exportedAt = clock.millis(), days = repository.snapshot())
                backupFiles.write(location, BackupCodec.encode(backup))
                HomeEvent.BackupExported
            } catch (error: Exception) {
                Log.w(TAG, "Backup export failed", error)
                HomeEvent.BackupFailed(BackupFailure.IO)
            }
            events.send(event)
        }
    }

    fun restoreBackup(location: String) {
        dismissDialog()
        viewModelScope.launch {
            val event = try {
                val backup = BackupCodec.decode(backupFiles.read(location))
                repository.restore(backup.days)
                HomeEvent.BackupRestored
            } catch (error: InvalidBackupException) {
                Log.w(TAG, "Backup file rejected", error)
                HomeEvent.BackupFailed(BackupFailure.INVALID_FILE)
            } catch (error: Exception) {
                Log.w(TAG, "Backup restore failed", error)
                HomeEvent.BackupFailed(BackupFailure.IO)
            }
            events.send(event)
        }
    }

    private fun todayStartMillis(): Long =
        LocalDate.now(clock).atStartOfDay(clock.zone).toInstant().toEpochMilli()

    companion object {
        private const val TAG = "HomeViewModel"
        private const val KEY_SELECTED_DAY = "selected_day_id"
        private const val STOP_TIMEOUT_MS = 5_000L
        const val REST_EXTENSION_MILLIS = 30_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(
                    repository = container.workoutRepository,
                    userPreferences = container.userPreferencesRepository,
                    restTimer = container.restTimer,
                    backupFiles = container.backupFiles,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
