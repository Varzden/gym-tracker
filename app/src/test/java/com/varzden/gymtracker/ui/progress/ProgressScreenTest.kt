package com.varzden.gymtracker.ui.progress

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.PHONE
import com.varzden.gymtracker.ui.theme.GymTrackerTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Drives the real progress screen against the in-memory fake on Robolectric. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeWorkoutRepository()
    private val clock: Clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)
    private var benchId = 0L
    private var opened: Long? = null
    private var workoutOpened = false

    @Before
    fun setUp(): Unit = runBlocking {
        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        benchId = repository.addExercise(push, "Bench Press", "4x6-8")
        repository.addExercise(push, "Dips", "")
        repository.addExercise(pull, "Barbell Row", "4x8")
    }

    private fun showProgress() {
        val viewModel = ProgressViewModel(repository, clock)
        composeRule.setContent {
            GymTrackerTheme {
                ProgressScreen(
                    onOpenExercise = { opened = it },
                    onOpenWorkout = { workoutOpened = true },
                    onOpenSettings = {},
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    @Test
    fun showsTheEmptyStateUntilSomethingIsLogged() {
        showProgress()

        composeRule.onNodeWithText(string(R.string.progress_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText("Bench Press").assertDoesNotExist()

        // The empty state leads somewhere: straight to the tab where logging happens.
        composeRule.onNodeWithText(string(R.string.action_log_workout)).performClick()

        assertTrue(workoutOpened)
    }

    @Test
    fun listsExercisesByDayWithTheirBestWeightAndOpensTheDetailOnTap() {
        runBlocking {
            repository.logSet(benchId, SetEntry(80.0, 4, "8"), NOW - 2 * DAY)
            repository.logSet(benchId, SetEntry(85.0, 3, "6"), NOW - DAY)
        }
        showProgress()

        // Day names group the rows and are announced as headings.
        composeRule.onNode(hasText("Push") and isHeading()).assertIsDisplayed()
        composeRule.onNode(hasText("Pull") and isHeading()).assertIsDisplayed()
        composeRule.onNodeWithText("Bench Press").assertIsDisplayed()
        // The weight on a row is the best one and is labelled as such, in the same item for a screen reader.
        composeRule.onNode(hasText(string(R.string.format_weight_kg, "85")) and hasText(string(R.string.stat_best)))
            .assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.nothing_logged_yet)).assertCountEquals(2) // Dips, Barbell Row
        composeRule.onNodeWithText(string(R.string.progress_stat_workouts)).assertIsDisplayed()

        composeRule.onNodeWithText("Bench Press").performClick()

        assertEquals(benchId, opened)
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        const val NOW = 1_700_050_000_000L
    }
}
