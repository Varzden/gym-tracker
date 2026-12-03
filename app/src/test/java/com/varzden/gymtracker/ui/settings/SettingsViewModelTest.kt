package com.varzden.gymtracker.ui.settings

import app.cash.turbine.test
import com.varzden.gymtracker.data.backup.BackupCodec
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeBackupFiles
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
import com.varzden.gymtracker.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)

    private lateinit var repository: FakeWorkoutRepository
    private lateinit var userPreferences: UserPreferencesRepository
    private lateinit var backupFiles: FakeBackupFiles
    private var benchId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.dispatcher) {
        repository = FakeWorkoutRepository()
        val push = repository.addDay("Push")
        repository.addDay("Pull")
        benchId = repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(push, "Overhead Press", "4x6-8")

        userPreferences = UserPreferencesRepository(InMemoryDataStore())
        backupFiles = FakeBackupFiles()
    }

    private fun viewModel() = SettingsViewModel(userPreferences, repository, backupFiles, clock)

    @Test
    fun `reflects preferences and stores the rest timer choice`() = runTest(mainDispatcherRule.dispatcher) {
        userPreferences.setThemeMode(ThemeMode.DARK)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertEquals(0, viewModel.uiState.value.restTimerSeconds)

        viewModel.showDialog(SettingsDialog.RestTimer)
        viewModel.setRestTimerSeconds(90)

        assertEquals(90, viewModel.uiState.value.restTimerSeconds)
        assertNull(viewModel.uiState.value.dialog)
    }

    @Test
    fun `stores the weight unit choice and closes the dialog`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }
        assertEquals(WeightUnit.KG, viewModel.uiState.value.weightUnit)

        viewModel.showDialog(SettingsDialog.Unit)
        viewModel.setWeightUnit(WeightUnit.LB)

        assertEquals(WeightUnit.LB, viewModel.uiState.value.weightUnit)
        assertNull(viewModel.uiState.value.dialog)
    }

    @Test
    fun `export writes a backup that restore reads back, replacing current data`() = runTest(mainDispatcherRule.dispatcher) {
        repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - DAY)
        repository.logBodyWeight(82.4, NOW - DAY)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.exportBackup("content://backup.json")
            assertEquals(SettingsEvent.BackupExported, awaitItem())
            assertEquals(82.4, BackupCodec.decode(backupFiles.files.getValue("content://backup.json")).bodyWeights.single().weightKg, 0.0)

            val backup = BackupCodec.decode(backupFiles.files.getValue("content://backup.json"))
            assertEquals(NOW, backup.exportedAt)
            assertEquals(listOf("Push", "Pull"), backup.days.map { it.name })
            assertEquals(80.0, backup.days[0].exercises[0].logs.single().weightKg)

            // Mess with the data, then restore: everything from before should be back.
            repository.addDay("Legs")
            repository.deleteExercise(benchId)
            repository.logBodyWeight(90.0, NOW)
            viewModel.showDialog(SettingsDialog.RestoreBackup("content://backup.json"))
            viewModel.restoreBackup("content://backup.json")

            assertEquals(SettingsEvent.BackupRestored, awaitItem())
            assertNull(viewModel.uiState.value.dialog)
            assertEquals(listOf("Push", "Pull"), repository.currentDays.map { it.name })
            assertEquals(listOf("Bench Press", "Overhead Press"), repository.currentExercises.map { it.name })
            assertEquals(80.0, repository.currentLogs.single().weightKg)
            assertEquals(listOf(82.4), repository.currentBodyWeights.map { it.weightKg })
        }
    }

    @Test
    fun `restore rejects files that are not backups and reports IO failures`() = runTest(mainDispatcherRule.dispatcher) {
        backupFiles.files["content://notes.json"] = """{"hello": "world"}"""
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.uiEvents.test {
            viewModel.restoreBackup("content://notes.json")
            assertEquals(SettingsEvent.BackupFailed(BackupFailure.INVALID_FILE), awaitItem())

            viewModel.restoreBackup("content://missing.json")
            assertEquals(SettingsEvent.BackupFailed(BackupFailure.IO), awaitItem())

            backupFiles.failWrites = true
            viewModel.exportBackup("content://out.json")
            assertEquals(SettingsEvent.BackupFailed(BackupFailure.IO), awaitItem())
        }
        assertEquals(listOf("Push", "Pull"), repository.currentDays.map { it.name })
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        const val NOW = 1_700_050_000_000L
    }
}
