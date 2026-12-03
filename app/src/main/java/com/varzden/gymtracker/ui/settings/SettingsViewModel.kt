package com.varzden.gymtracker.ui.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Rest between sets in seconds; 0 means off. */
    val restTimerSeconds: Int = 0,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val dialog: SettingsDialog? = null,
)

sealed interface SettingsDialog {
    data object RestTimer : SettingsDialog
    data object Unit : SettingsDialog
    data object Theme : SettingsDialog
    data object Language : SettingsDialog

    /** Asks for confirmation before the file at [location] replaces all current data. */
    data class RestoreBackup(val location: String) : SettingsDialog
}

sealed interface SettingsEvent {
    data object BackupExported : SettingsEvent
    data object BackupRestored : SettingsEvent
    data class BackupFailed(val reason: BackupFailure) : SettingsEvent
}

enum class BackupFailure { INVALID_FILE, IO }

class SettingsViewModel(
    private val userPreferences: UserPreferencesRepository,
    private val repository: WorkoutRepository,
    private val backupFiles: BackupFiles,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val dialog = MutableStateFlow<SettingsDialog?>(null)
    private val events = Channel<SettingsEvent>(Channel.BUFFERED)

    val uiEvents: Flow<SettingsEvent> = events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        userPreferences.themeMode,
        userPreferences.restTimerSeconds,
        userPreferences.weightUnit,
        dialog,
    ) { theme, restSeconds, weightUnit, dialog ->
        SettingsUiState(themeMode = theme, restTimerSeconds = restSeconds, weightUnit = weightUnit, dialog = dialog)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    fun showDialog(dialog: SettingsDialog) {
        this.dialog.value = dialog
    }

    fun dismissDialog() {
        dialog.value = null
    }

    fun setRestTimerSeconds(seconds: Int) {
        dismissDialog()
        viewModelScope.launch { userPreferences.setRestTimerSeconds(seconds) }
    }

    /** Changes how weights are typed and shown. The log itself stays in kilograms. */
    fun setWeightUnit(unit: WeightUnit) {
        dismissDialog()
        viewModelScope.launch { userPreferences.setWeightUnit(unit) }
    }

    fun exportBackup(location: String) {
        viewModelScope.launch {
            val event = try {
                val backup = BackupFile(exportedAt = clock.millis(), days = repository.snapshot())
                backupFiles.write(location, BackupCodec.encode(backup))
                SettingsEvent.BackupExported
            } catch (error: Exception) {
                Log.w(TAG, "Backup export failed", error)
                SettingsEvent.BackupFailed(BackupFailure.IO)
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
                SettingsEvent.BackupRestored
            } catch (error: InvalidBackupException) {
                Log.w(TAG, "Backup file rejected", error)
                SettingsEvent.BackupFailed(BackupFailure.INVALID_FILE)
            } catch (error: Exception) {
                Log.w(TAG, "Backup restore failed", error)
                SettingsEvent.BackupFailed(BackupFailure.IO)
            }
            events.send(event)
        }
    }

    companion object {
        private const val TAG = "SettingsViewModel"
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                SettingsViewModel(
                    userPreferences = container.userPreferencesRepository,
                    repository = container.workoutRepository,
                    backupFiles = container.backupFiles,
                )
            }
        }
    }
}
