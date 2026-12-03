package com.varzden.gymtracker.di

import android.content.Context
import androidx.core.app.LocaleManagerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.varzden.gymtracker.R
import com.varzden.gymtracker.data.AppInitializer
import com.varzden.gymtracker.data.backup.BackupFiles
import com.varzden.gymtracker.data.backup.ContentResolverBackupFiles
import com.varzden.gymtracker.data.legacy.SharedPreferencesLegacyPreferences
import com.varzden.gymtracker.data.local.GymTrackerDatabase
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.OfflineWorkoutRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.data.seed.SeedDay
import com.varzden.gymtracker.data.seed.SeedExercise
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.timer.RestTimerNotifications
import com.varzden.gymtracker.timer.RestTimerService
import com.varzden.gymtracker.timer.RestTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Hand-rolled dependency container; the app is small enough that a DI framework would add more than it saves. */
interface AppContainer {
    val workoutRepository: WorkoutRepository
    val userPreferencesRepository: UserPreferencesRepository
    val appInitializer: AppInitializer
    val backupFiles: BackupFiles
    val restTimer: RestTimer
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

    /** Process-wide scope for work that must outlive any single screen, such as the rest countdown. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database: GymTrackerDatabase by lazy { GymTrackerDatabase.create(context) }

    override val workoutRepository: WorkoutRepository by lazy { OfflineWorkoutRepository(database) }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(
            dataStore = context.userPreferencesDataStore,
            // The region of the device, not the language of the app: someone in the United States
            // who reads the app in Croatian still lifts in pounds.
            defaultWeightUnit = {
                WeightUnit.defaultFor(LocaleManagerCompat.getSystemLocales(context)[0]?.country.orEmpty())
            },
        )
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

    override val backupFiles: BackupFiles by lazy { ContentResolverBackupFiles(context) }

    override val restTimer: RestTimer by lazy {
        RestTimer(appScope).also { timer ->
            // The timer itself is plain Kotlin; this is the one place that ties it to Android:
            // a foreground service keeps the countdown alive and shows it as a notification.
            appScope.launch {
                timer.state
                    .map { it::class }
                    .distinctUntilChanged()
                    .onEach { phase ->
                        when (phase) {
                            RestTimerState.Running::class -> RestTimerService.start(context)
                            RestTimerState.Idle::class -> RestTimerNotifications(context).cancelFinished()
                        }
                    }
                    .collect()
            }
        }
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
