package com.varzden.gymtracker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varzden.gymtracker.data.AppInitializer
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.di.appContainer
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.timer.RestTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Activity-scoped state: whether first-run initialization has finished, the chosen theme and the
 * rest countdown, which is shown above the bottom bar on every screen.
 */
class MainViewModel(
    initializer: AppInitializer,
    private val userPreferences: UserPreferencesRepository,
    private val restTimer: RestTimer,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)

    /** The splash screen stays visible until this becomes true. */
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = userPreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val restTimerState: StateFlow<RestTimerState> = restTimer.state

    private val _weightUnit = MutableStateFlow(WeightUnit.KG)

    /** Known before [isReady] turns true, so no screen ever shows weights in the wrong unit first. */
    val weightUnit: StateFlow<WeightUnit> = _weightUnit.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                initializer.ensureInitialized()
            } catch (error: Exception) {
                Log.e(TAG, "First-run initialization failed; continuing with whatever data exists", error)
            }
            userPreferences.weightUnit
                .catch { emit(WeightUnit.KG) }
                .collect { unit ->
                    _weightUnit.value = unit
                    _isReady.value = true
                }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPreferences.setThemeMode(mode) }
    }

    fun extendRest() = restTimer.extend(REST_EXTENSION_MILLIS)

    fun skipRest() = restTimer.stop()

    companion object {
        private const val TAG = "MainViewModel"
        const val REST_EXTENSION_MILLIS = 30_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                MainViewModel(container.appInitializer, container.userPreferencesRepository, container.restTimer)
            }
        }
    }
}
