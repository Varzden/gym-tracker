package com.varzden.gymtracker.data

import com.varzden.gymtracker.data.legacy.LegacyDataParser
import com.varzden.gymtracker.data.legacy.LegacyPreferences
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.repository.WorkoutRepository
import com.varzden.gymtracker.data.seed.SeedDay
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.util.SetEntryParser
import kotlinx.coroutines.flow.first

/**
 * Runs once per install, before the UI is shown:
 *
 * 1. If the 1.x SharedPreferences file is present, its days, exercises and last typed values are
 *    imported into the database so an upgrade keeps the user's data.
 * 2. Otherwise a small sample routine is inserted so a fresh install is not an empty screen.
 */
class AppInitializer(
    private val legacyPreferences: LegacyPreferences,
    private val repository: WorkoutRepository,
    private val userPreferences: UserPreferencesRepository,
    private val sampleRoutine: () -> List<SeedDay>,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun ensureInitialized() {
        if (userPreferences.isOnboardingComplete.first()) return

        if (!repository.hasAnyDays()) {
            val legacy = LegacyDataParser.parse(legacyPreferences.snapshot())
            if (legacy != null) importLegacy(legacy) else seed(sampleRoutine())
        }

        userPreferences.setOnboardingComplete()
        legacyPreferences.clear()
    }

    private suspend fun importLegacy(snapshot: LegacyDataParser.LegacySnapshot) {
        val importedAt = now()
        snapshot.days.forEach { day ->
            val dayId = repository.addDay(day.name)
            day.exercises.forEach { exercise ->
                val exerciseId = repository.addExercise(dayId, exercise.name, exercise.target)
                exercise.entry?.let { entry ->
                    val parsed = SetEntry(
                        weightKg = SetEntryParser.parseWeight(entry.weight),
                        sets = SetEntryParser.parseSets(entry.sets),
                        reps = entry.reps,
                    )
                    if (!parsed.isEmpty) repository.logSet(exerciseId, parsed, importedAt)
                }
            }
        }
    }

    private suspend fun seed(days: List<SeedDay>) {
        days.forEach { day ->
            val dayId = repository.addDay(day.name)
            day.exercises.forEach { repository.addExercise(dayId, it.name, it.target) }
        }
    }
}
