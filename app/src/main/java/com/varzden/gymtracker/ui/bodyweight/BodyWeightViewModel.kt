package com.varzden.gymtracker.ui.bodyweight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.SPARKLINE_POINTS
import com.varzden.gymtracker.domain.model.BodyWeight
import com.varzden.gymtracker.ui.exercise.ChartPoint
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

data class BodyWeightUiState(
    val isLoading: Boolean = true,
    /** Newest first. */
    val entries: List<BodyWeight> = emptyList(),
    /** The reading already logged today, if any: logging again corrects it. */
    val todaysEntry: BodyWeight? = null,
    val dialog: BodyWeightDialog? = null,
) {
    val latest: BodyWeight? get() = entries.firstOrNull()

    /** The latest reading minus the first one; null until there are two to compare. */
    val changeKg: Double?
        get() = if (entries.size >= 2) entries.first().weightKg - entries.last().weightKg else null

    /** Oldest first. */
    val chartPoints: List<ChartPoint> get() = entries.asReversed().map { ChartPoint(it.loggedAt, it.weightKg) }

    /** The most recent readings, oldest first, for a sparkline. */
    val recentWeights: List<Double> get() = entries.take(SPARKLINE_POINTS).asReversed().map { it.weightKg }
}

sealed interface BodyWeightDialog {
    /** Today's weight: a new reading, or a correction of the one already logged today. */
    data object Log : BodyWeightDialog

    /** A past reading; its date stays as it is. */
    data class Edit(val entry: BodyWeight) : BodyWeightDialog
}

sealed interface BodyWeightEvent {
    data object Saved : BodyWeightEvent
    data object Updated : BodyWeightEvent

    /** Carries the reading that was removed, so the confirmation can offer to bring it back. */
    data class Deleted(val entry: BodyWeight) : BodyWeightEvent
}

/** Body weight: one reading per day. Shared by the card on the progress tab and the history screen. */
class BodyWeightViewModel(
    private val repository: WorkoutRepository,
    private val userPreferences: UserPreferencesRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val dialog = MutableStateFlow<BodyWeightDialog?>(null)
    private val events = Channel<BodyWeightEvent>(Channel.BUFFERED)

    val uiEvents: Flow<BodyWeightEvent> = events.receiveAsFlow()

    val uiState: StateFlow<BodyWeightUiState> = combine(repository.observeBodyWeights(), dialog) { entries, dialog ->
        val today = LocalDate.now(clock)
        BodyWeightUiState(
            isLoading = false,
            entries = entries,
            todaysEntry = entries.firstOrNull { Instant.ofEpochMilli(it.loggedAt).atZone(clock.zone).toLocalDate() == today },
            dialog = dialog,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BodyWeightUiState())

    fun showLogDialog() {
        dialog.value = BodyWeightDialog.Log
    }

    fun requestEdit(entry: BodyWeight) {
        dialog.value = BodyWeightDialog.Edit(entry)
    }

    fun dismissDialog() {
        dialog.value = null
    }

    /**
     * Saves what was typed into the open dialog. The dialog only confirms a weight that passed
     * validation; anything else changes nothing.
     */
    fun confirm(weight: String) {
        val open = dialog.value ?: return
        dialog.value = null
        val typed = SetEntryParser.parseWeight(weight) ?: return
        viewModelScope.launch {
            // Typed in the user's unit; stored in kilograms.
            val weightKg = userPreferences.weightUnit.first().toKg(typed)
            when (open) {
                BodyWeightDialog.Log -> {
                    repository.logBodyWeight(weightKg, clock.millis())
                    events.send(BodyWeightEvent.Saved)
                }
                is BodyWeightDialog.Edit -> {
                    repository.updateBodyWeight(open.entry.id, weightKg)
                    events.send(BodyWeightEvent.Updated)
                }
            }
        }
    }

    /** Removes one reading at once, without asking first; [restore] brings it back. */
    fun delete(entry: BodyWeight) {
        viewModelScope.launch {
            repository.deleteBodyWeight(entry.id)
            events.send(BodyWeightEvent.Deleted(entry))
        }
    }

    /** Undoes [delete]: the reading returns with the value and the date it had. */
    fun restore(entry: BodyWeight) {
        viewModelScope.launch { repository.logBodyWeight(entry.weightKg, entry.loggedAt) }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BodyWeightViewModel(
                    repository = appContainer().workoutRepository,
                    userPreferences = appContainer().userPreferencesRepository,
                )
            }
        }
    }
}
