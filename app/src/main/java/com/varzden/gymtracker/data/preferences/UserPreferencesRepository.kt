package com.varzden.gymtracker.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    /** The unit to use until the user picks one; the app derives it from the region of the device. */
    private val defaultWeightUnit: () -> WeightUnit = { WeightUnit.KG },
) {

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val themeMode: Flow<ThemeMode> = safeData.map { ThemeMode.fromStorage(it[Keys.THEME_MODE]) }

    val isOnboardingComplete: Flow<Boolean> = safeData.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

    /** Rest between sets in seconds; 0 means the rest timer is off. */
    val restTimerSeconds: Flow<Int> = safeData.map { (it[Keys.REST_TIMER_SECONDS] ?: 0).coerceAtLeast(0) }

    val weightUnit: Flow<WeightUnit> = safeData.map { WeightUnit.fromStorage(it[Keys.WEIGHT_UNIT]) ?: defaultWeightUnit() }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingComplete() {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true }
    }

    suspend fun setRestTimerSeconds(seconds: Int) {
        dataStore.edit { it[Keys.REST_TIMER_SECONDS] = seconds.coerceAtLeast(0) }
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    object Keys {
        /** Same key name the 1.x app used in SharedPreferences, so the DataStore migration can carry it over. */
        val THEME_MODE = stringPreferencesKey("app_theme")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val REST_TIMER_SECONDS = intPreferencesKey("rest_timer_seconds")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
    }
}
