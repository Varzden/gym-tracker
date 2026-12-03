package com.varzden.gymtracker.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varzden.gymtracker.R
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.testing.FakeBackupFiles
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
import com.varzden.gymtracker.testing.PHONE
import com.varzden.gymtracker.ui.exercise.ExerciseDetailScreen
import com.varzden.gymtracker.ui.exercise.ExerciseDetailViewModel
import com.varzden.gymtracker.ui.settings.SettingsScreen
import com.varzden.gymtracker.ui.settings.SettingsViewModel
import com.varzden.gymtracker.ui.theme.GymTrackerTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a screen reader is told: section titles are headings and a stat is read as one item. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeWorkoutRepository()

    private fun string(id: Int) = composeRule.activity.getString(id)

    @Test
    fun settingsSectionsAreHeadings() {
        val viewModel = SettingsViewModel(UserPreferencesRepository(InMemoryDataStore()), repository, FakeBackupFiles())
        composeRule.setContent {
            GymTrackerTheme {
                SettingsScreen(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}, onBack = {}, viewModel = viewModel)
            }
        }

        listOf(
            R.string.settings_section_workout,
            R.string.settings_section_appearance,
            R.string.settings_section_data,
            R.string.settings_section_about,
        ).forEach { section ->
            composeRule.onNode(hasText(string(section)) and isHeading()).assertExists()
        }
    }

    @Test
    fun exerciseDetailMarksHistoryAsAHeadingAndReadsEachStatAsOneItem() {
        val benchId = runBlocking {
            val push = repository.addDay("Push")
            repository.addExercise(push, "Bench Press", "4x6-8").also { id ->
                repository.logSet(id, SetEntry(85.0, 3, "6"), loggedAt = 1_700_000_000_000L)
            }
        }
        val viewModel = ExerciseDetailViewModel(
            repository,
            UserPreferencesRepository(InMemoryDataStore()),
            SavedStateHandle(mapOf("exerciseId" to benchId)),
        )
        composeRule.setContent {
            GymTrackerTheme { ExerciseDetailScreen(onBack = {}, viewModel = viewModel) }
        }

        composeRule.onNode(hasText(string(R.string.detail_history_title)) and isHeading()).assertExists()
        // Label and value are merged, so TalkBack says "85 kg, Best" instead of two unrelated stops.
        composeRule.onNode(hasText(string(R.string.stat_best)) and hasText("85 kg")).assertExists()
    }
}
