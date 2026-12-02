package com.varzden.gymtracker.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.varzden.gymtracker.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val themeMode: Flow<ThemeMode> = safeData.map { ThemeMode.fromStorage(it[Keys.THEME_MODE]) }

    val isOnboardingComplete: Flow<Boolean> = safeData.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingComplete() {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true }
    }

    object Keys {
        /** Same key name the 1.x app used in SharedPreferences, so the DataStore migration can carry it over. */
        val THEME_MODE = stringPreferencesKey("app_theme")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
    }
}
