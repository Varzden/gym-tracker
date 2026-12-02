package com.varzden.gymtracker.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.varzden.gymtracker.R
import com.varzden.gymtracker.data.AppInitializer
import com.varzden.gymtracker.data.legacy.SharedPreferencesLegacyPreferences
import com.varzden.gymtracker.data.local.GymTrackerDatabase
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.OfflineWorkoutRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.data.seed.SeedDay
import com.varzden.gymtracker.data.seed.SeedExercise

/** Hand-rolled dependency container; the app is small enough that a DI framework would add more than it saves. */
interface AppContainer {
    val workoutRepository: WorkoutRepository
    val userPreferencesRepository: UserPreferencesRepository
    val appInitializer: AppInitializer
}

/** Name of the SharedPreferences file used by GymTracker 1.x. */
const val LEGACY_PREFS_NAME = "GymTrackerPrefs"

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_PREFS_NAME,
                keysToMigrate = setOf(UserPreferencesRepository.Keys.THEME_MODE.name),
            ),
        )
    },
)

class DefaultAppContainer(private val context: Context) : AppContainer {

    private val database: GymTrackerDatabase by lazy { GymTrackerDatabase.create(context) }

    override val workoutRepository: WorkoutRepository by lazy { OfflineWorkoutRepository(database) }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context.userPreferencesDataStore)
    }

    override val appInitializer: AppInitializer by lazy {
        AppInitializer(
            legacyPreferences = SharedPreferencesLegacyPreferences(
                context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE),
            ),
            repository = workoutRepository,
            userPreferences = userPreferencesRepository,
            sampleRoutine = { sampleRoutine(context) },
        )
    }

    /** The starter routine for fresh installs. Each array item is "Exercise name|target". */
    private fun sampleRoutine(context: Context): List<SeedDay> {
        val res = context.resources
        fun day(nameRes: Int, listRes: Int) = SeedDay(
            name = res.getString(nameRes),
            exercises = res.getStringArray(listRes).map { line ->
                val parts = line.split('|', limit = 2)
                SeedExercise(name = parts[0].trim(), target = parts.getOrElse(1) { "" }.trim())
            },
        )
        return listOf(
            day(R.string.sample_day_push, R.array.sample_exercises_push),
            day(R.string.sample_day_pull, R.array.sample_exercises_pull),
            day(R.string.sample_day_legs, R.array.sample_exercises_legs),
        )
    }
}
