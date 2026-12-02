package com.varzden.gymtracker.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.varzden.gymtracker.data.legacy.LegacyPreferences
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.data.seed.SeedDay
import com.varzden.gymtracker.data.seed.SeedExercise
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AppInitializerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private val dataStoreScope = CoroutineScope(dispatcher + Job())
    private val repository = FakeWorkoutRepository()
    private val sample = listOf(
        SeedDay("Push", listOf(SeedExercise("Bench Press", "4x6-8"))),
        SeedDay("Legs", listOf(SeedExercise("Squat", "4x5"), SeedExercise("Leg Curl", "3x12"))),
    )

    private fun userPreferences(): UserPreferencesRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = dataStoreScope) {
            File(tempFolder.root, "test.preferences_pb")
        }
        return UserPreferencesRepository(dataStore)
    }

    private fun initializer(legacy: FakeLegacyPreferences, prefs: UserPreferencesRepository) =
        AppInitializer(legacy, repository, prefs, sampleRoutine = { sample }, now = { FIXED_NOW })

    @After
    fun tearDown() = dataStoreScope.cancel()

    @Test
    fun `seeds the sample routine on a fresh install`() = runTest(dispatcher) {
        val legacy = FakeLegacyPreferences(emptyMap<String, Any>())
        val prefs = userPreferences()

        initializer(legacy, prefs).ensureInitialized()

        assertEquals(listOf("Push", "Legs"), repository.currentDays.map { it.name })
        assertEquals(listOf("Bench Press", "Squat", "Leg Curl"), repository.currentExercises.map { it.name })
        assertTrue(repository.currentLogs.isEmpty())
        assertTrue(prefs.isOnboardingComplete.first())
        assertTrue(legacy.cleared)
    }

    @Test
    fun `imports days exercises and last values from the 1x preferences`() = runTest(dispatcher) {
        val legacy = FakeLegacyPreferences(
            mapOf(
                "day1_list" to """[{"id":"d1_bench","name":"Bench Press","target":"Target: 5x5"}]""",
                "d1_bench_weight" to "85",
                "d1_bench_sets" to "5",
                "d1_bench_reps" to "5",
                "d2_bb_row_weight" to "60",
            ),
        )
        val prefs = userPreferences()

        initializer(legacy, prefs).ensureInitialized()

        assertEquals(listOf("Push", "Pull"), repository.currentDays.map { it.name })
        val pushExercises = repository.currentExercises.filter { it.dayId == repository.currentDays[0].id }
        assertEquals(listOf("Bench Press"), pushExercises.map { it.name })
        assertEquals("5x5", pushExercises.single().target)
        // Day 2 was never edited in 1.x, so its built-in list comes along.
        assertEquals(8, repository.currentExercises.count { it.dayId == repository.currentDays[1].id })

        val benchLog = repository.currentLogs.single { it.exerciseId == pushExercises.single().id }
        assertEquals(85.0, benchLog.weightKg)
        assertEquals(5, benchLog.sets)
        assertEquals("5", benchLog.reps)
        assertEquals(FIXED_NOW, benchLog.loggedAt)

        val rowLog = repository.currentLogs.single { it.weightKg == 60.0 }
        assertEquals(null, rowLog.sets)
        assertEquals(2, repository.currentLogs.size)

        assertTrue(prefs.isOnboardingComplete.first())
        assertTrue(legacy.cleared)
    }

    @Test
    fun `runs only once`() = runTest(dispatcher) {
        val prefs = userPreferences()
        initializer(FakeLegacyPreferences(emptyMap<String, Any>()), prefs).ensureInitialized()
        repository.deleteDay(repository.currentDays.first().id)
        repository.deleteDay(repository.currentDays.first().id)
        assertTrue(repository.currentDays.isEmpty())

        val secondLegacy = FakeLegacyPreferences(mapOf("d1_bench_weight" to "80"))
        initializer(secondLegacy, prefs).ensureInitialized()

        assertTrue("A user who deleted every day must not get re-seeded", repository.currentDays.isEmpty())
        assertFalse(secondLegacy.cleared)
    }

    private class FakeLegacyPreferences(private val values: Map<String, *>) : LegacyPreferences {
        var cleared = false
        override fun snapshot(): Map<String, *> = if (cleared) emptyMap<String, Any>() else values
        override fun clear() {
            cleared = true
        }
    }

    private companion object {
        const val FIXED_NOW = 1_700_000_000_000L
    }
}
