package com.varzden.gymtracker

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks through the real app, from a fresh install with the starter routine, and lets the
 * Accessibility Test Framework inspect every screen on the way: touch target sizes, contrast,
 * missing labels. Once enabled, the checks also run after each action, so a failure names the
 * step that produced the offending screen.
 *
 * The checks need the platform's accessibility tree and only exist on API 34+, so this is an
 * instrumented test; under Robolectric they pass without inspecting anything.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class AccessibilityChecksTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** A dialog is a second window with its own root; the newest root is the one on top. */
    private fun checkTopWindow() {
        composeRule.onAllNodes(isRoot()).onLast().tryPerformAccessibilityChecks()
    }

    @Test
    fun everyScreenPassesTheAccessibilityChecks() {
        val firstExercise = composeRule.activity.resources
            .getStringArray(R.array.sample_exercises_push).first().substringBefore('|')
        composeRule.enableAccessibilityChecks()

        // Workout tab: the starter routine, then the validation message of an empty card.
        waitForText(firstExercise)
        assumeTrue(
            "Needs a fresh install: with a log already on the device the cards are pre-filled",
            composeRule.onAllNodesWithText(string(R.string.nothing_logged_yet)).fetchSemanticsNodes().isNotEmpty(),
        )
        checkTopWindow()
        composeRule.onAllNodesWithContentDescription(string(R.string.cd_save_entry)).onFirst().performClick()
        waitForText(string(R.string.error_entry_empty))
        checkTopWindow()

        // Logging an entry: the card switches to its "done today" look.
        // The weight field is labelled kg or lb, depending on the region of the device.
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("60")
        composeRule.onAllNodes(hasText(string(R.string.label_sets)) and hasSetTextAction()).onFirst().performTextInput("3")
        composeRule.onAllNodes(hasText(string(R.string.label_reps)) and hasSetTextAction()).onFirst().performTextInput("8")
        composeRule.onAllNodesWithContentDescription(string(R.string.cd_save_entry)).onFirst().performClick()
        waitForText(LOGGED, substring = true)
        checkTopWindow()

        // The dialog for a new exercise, with its own validation message.
        composeRule.onNodeWithContentDescription(string(R.string.action_add_exercise)).performClick()
        waitForText(string(R.string.dialog_new_exercise_title))
        composeRule.onNodeWithText(string(R.string.action_add)).performClick()
        waitForText(string(R.string.error_name_required))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.action_cancel)).performClick()

        // The menu for the days at the end of the tab row, and the dialog for a new day.
        composeRule.onNodeWithContentDescription(string(R.string.cd_edit_days)).performClick()
        waitForText(string(R.string.action_rename_day))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.action_add_day)).performClick()
        waitForText(string(R.string.dialog_new_day_title))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.action_cancel)).performClick()

        // Progress tab.
        composeRule.onNodeWithText(string(R.string.nav_progress)).performClick()
        waitForText(string(R.string.progress_stat_workouts))
        checkTopWindow()

        // Body weight: the dialog with its validation message, a saved reading, then the history.
        composeRule.onNodeWithContentDescription(string(R.string.action_log_body_weight)).performClick()
        waitForText(string(R.string.action_save))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.action_save)).performClick()
        waitForText(string(R.string.error_weight_invalid))
        checkTopWindow()
        composeRule.onNode(hasSetTextAction()).performTextInput("77")
        composeRule.onNodeWithText(string(R.string.action_save)).performClick()
        waitForText(string(R.string.snackbar_body_weight_saved))
        checkTopWindow()
        composeRule.onNodeWithText("77", substring = true).performClick()
        waitForText(string(R.string.body_weight_stat_change))
        checkTopWindow()
        composeRule.onNodeWithContentDescription(string(R.string.cd_back)).performClick()
        waitForText(string(R.string.progress_stat_workouts))

        // Exercise detail, then deleting the entry: the snackbar with Undo.
        composeRule.onNodeWithText(firstExercise).performClick()
        waitForText(string(R.string.detail_history_title))
        checkTopWindow()
        composeRule.onNodeWithContentDescription(string(R.string.cd_delete_entry)).performClick()
        waitForText(string(R.string.action_undo))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.action_undo)).performClick()
        waitForText(LOGGED, substring = true)
        composeRule.onNodeWithContentDescription(string(R.string.cd_back)).performClick()

        // Settings and one of its option dialogs.
        waitForText(string(R.string.progress_stat_workouts))
        composeRule.onNodeWithContentDescription(string(R.string.settings_title)).performClick()
        waitForText(string(R.string.settings_section_appearance))
        checkTopWindow()
        composeRule.onNodeWithText(string(R.string.settings_theme)).performClick()
        waitForText(string(R.string.theme_dark))
        checkTopWindow()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L

        /** The end of the summary of the entry the test logs, whatever the weight unit. */
        const val LOGGED = "· 3 × 8"
    }
}
