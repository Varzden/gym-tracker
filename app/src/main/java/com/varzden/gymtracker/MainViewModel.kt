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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Activity-scoped state: whether first-run initialization has finished and the chosen theme. */
class MainViewModel(
    initializer: AppInitializer,
    private val userPreferences: UserPreferencesRepository,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)

    /** The splash screen stays visible until this becomes true. */
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = userPreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    init {
        viewModelScope.launch {
            try {
                initializer.ensureInitialized()
            } catch (error: Exception) {
                Log.e(TAG, "First-run initialization failed; continuing with whatever data exists", error)
            } finally {
                _isReady.value = true
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPreferences.setThemeMode(mode) }
    }

    companion object {
        private const val TAG = "MainViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                MainViewModel(container.appInitializer, container.userPreferencesRepository)
            }
        }
    }
}
