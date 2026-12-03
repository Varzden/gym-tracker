package com.varzden.gymtracker.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varzden.gymtracker.R
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.PHONE
import com.varzden.gymtracker.testing.InMemoryDataStore
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.theme.GymTrackerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the real home screen against the in-memory fakes on Robolectric.
 * Dialog flows are covered in HomeViewModelTest: Compose dialog windows do not settle under Robolectric.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeWorkoutRepository()
    private var benchId = 0L

    @Before
    fun setUp(): Unit = runBlocking {
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        benchId = repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(pull, "Barbell Row", "4x8")
    }

    private fun homeViewModel() = HomeViewModel(
        repository = repository,
        userPreferences = UserPreferencesRepository(InMemoryDataStore()),
        restTimer = RestTimer(CoroutineScope(SupervisorJob() + Dispatchers.Main)),
        savedStateHandle = SavedStateHandle(),
    )

    private fun showHome() {
        val viewModel = homeViewModel()
        composeRule.setContent {
            GymTrackerTheme {
                HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
            }
        }
    }

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    @Test
    fun loggingASetMarksTheCardAsDoneToday() {
        showHome()
        composeRule.onNodeWithText("Bench Press").assertIsDisplayed()

        // The first card's three fields, found by their labels.
        composeRule.onAllNodes(hasText(string(R.string.label_weight_kg)) and hasSetTextAction())[0].performTextInput("80")
        composeRule.onAllNodes(hasText(string(R.string.label_sets)) and hasSetTextAction())[0].performTextInput("4")
        composeRule.onAllNodes(hasText(string(R.string.label_reps)) and hasSetTextAction())[0].performTextInput("8")
        composeRule.onAllNodesWithContentDescription(string(R.string.cd_save_entry))[0].performClick()

        composeRule.onNodeWithText(string(R.string.done_today_format, "80 kg · 4 × 8")).assertIsDisplayed()
        val log = repository.currentLogs.single()
        assertEquals(benchId, log.exerciseId)
        assertEquals(80.0, log.weightKg)
        assertEquals(4, log.sets)
        assertEquals("8", log.reps)
    }

    /**
     * The unit is changed in Settings while this screen waits on the back stack, and its fields come
     * back from saved state. A number that was pounds must not return under a "kg" label, where one
     * tap would log it as kilograms.
     */
    @Test
    fun aWeightFieldRestoredAfterTheUnitChangedShowsTheNewUnit() {
        runBlocking { repository.logSet(benchId, SetEntry(100.0, 3, "5"), System.currentTimeMillis()) }
        val viewModel = homeViewModel()
        // Deliberately not Compose state: it changes while the screen is not composed.
        var unit = WeightUnit.LB
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            GymTrackerTheme {
                CompositionLocalProvider(LocalWeightUnit provides unit) {
                    HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
                }
            }
        }
        composeRule.onNode(hasText("220.46") and hasSetTextAction()).assertIsDisplayed()

        unit = WeightUnit.KG
        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNode(hasText("100") and hasSetTextAction()).assertIsDisplayed()
        composeRule.onNode(hasText("220.46") and hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun savingAnEmptyCardExplainsWhatIsMissingInsteadOfDoingNothing() {
        showHome()

        composeRule.onNodeWithText(string(R.string.error_entry_empty)).assertDoesNotExist()
        composeRule.onAllNodesWithContentDescription(string(R.string.cd_save_entry))[0].performClick()

        composeRule.onNodeWithText(string(R.string.error_entry_empty)).assertIsDisplayed()
        assertTrue(repository.currentLogs.isEmpty())

        // Fixing the input clears the message without another tap.
        composeRule.onAllNodes(hasText(string(R.string.label_reps)) and hasSetTextAction())[0].performTextInput("12")

        composeRule.onNodeWithText(string(R.string.error_entry_empty)).assertDoesNotExist()
    }

    @Test
    fun theWeightFieldIgnoresLettersAndAWeightOfZeroIsRejected() {
        showHome()
        val weightField = composeRule.onAllNodes(hasText(string(R.string.label_weight_kg)) and hasSetTextAction())[0]

        weightField.performTextInput("8o0")
        weightField.assertTextContains("80")

        weightField.performTextClearance()
        weightField.performTextInput("0")
        composeRule.onAllNodes(hasText(string(R.string.label_reps)) and hasSetTextAction())[0].performTextInput("8")
        composeRule.onAllNodesWithContentDescription(string(R.string.cd_save_entry))[0].performClick()

        composeRule.onNodeWithText(string(R.string.error_weight_invalid)).assertIsDisplayed()
        assertTrue(repository.currentLogs.isEmpty())
    }

    @Test
    fun showsTheEmptyStateWhenThereAreNoDays() {
        runBlocking { repository.currentDays.forEach { repository.deleteDay(it.id) } }
        showHome()

        composeRule.onNodeWithText(string(R.string.empty_days_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_create_first_day)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_add_exercise), useUnmergedTree = true).assertDoesNotExist()
        // Nothing to add an exercise to, and no days to edit.
        composeRule.onNodeWithContentDescription(string(R.string.action_add_exercise)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(string(R.string.cd_edit_days)).assertDoesNotExist()
    }

    @Test
    fun addingAnExerciseAndEditingTheDaysAreInReachWithoutScrolling() {
        showHome()

        composeRule.onNodeWithContentDescription(string(R.string.action_add_exercise)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.cd_edit_days)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.settings_title)).assertIsDisplayed()
    }

    @Test
    fun addingAnExerciseIsOfferedAtTheEndOfTheListAndOnAnEmptyDay() {
        runBlocking { repository.addDay("Legs") }
        showHome()

        composeRule.onNodeWithText(string(R.string.action_add_exercise), useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithText("Legs").performClick()

        composeRule.onNodeWithText(string(R.string.empty_exercises_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_add_exercise), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun switchingTheDayTabShowsThatDaysExercises() {
        showHome()
        composeRule.onNodeWithText("Bench Press").assertIsDisplayed()

        composeRule.onNodeWithText("Pull").performClick()

        composeRule.onNodeWithText("Barbell Row").assertIsDisplayed()
        composeRule.onNodeWithText("Bench Press").assertDoesNotExist()
    }
}
