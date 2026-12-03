package com.varzden.gymtracker.ui

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varzden.gymtracker.R
import com.varzden.gymtracker.data.preferences.UserPreferencesRepository
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.FakeBackupFiles
import com.varzden.gymtracker.testing.FakeWorkoutRepository
import com.varzden.gymtracker.testing.InMemoryDataStore
import com.varzden.gymtracker.testing.PHONE
import com.varzden.gymtracker.testing.Variant
import com.varzden.gymtracker.testing.captureVariants
import com.varzden.gymtracker.timer.RestTimer
import com.varzden.gymtracker.timer.RestTimerState
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.RestTimerBar
import com.varzden.gymtracker.ui.exercise.ExerciseDetailScreen
import com.varzden.gymtracker.ui.exercise.ExerciseDetailViewModel
import com.varzden.gymtracker.ui.bodyweight.BodyWeightScreen
import com.varzden.gymtracker.ui.bodyweight.BodyWeightViewModel
import com.varzden.gymtracker.ui.home.HomeScreen
import com.varzden.gymtracker.ui.home.HomeViewModel
import com.varzden.gymtracker.ui.progress.ProgressScreen
import com.varzden.gymtracker.ui.progress.ProgressViewModel
import com.varzden.gymtracker.ui.settings.SettingsScreen
import com.varzden.gymtracker.ui.settings.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.TimeZone

/**
 * Reference screenshots of every screen in light, dark and at 200% font size, rendered on
 * Robolectric from the same fakes as the other screen tests.
 *
 * `./gradlew recordRoborazziDebug` rewrites the images in `src/test/screenshots`,
 * `./gradlew verifyRoborazziDebug` fails when a screen no longer matches them.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeWorkoutRepository()
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val previousZone: TimeZone = TimeZone.getDefault()
    private var benchId = 0L
    private var legsId = 0L

    @Before
    fun setUp(): Unit = runBlocking {
        // A fixed moment and zone, so "Today", "Yesterday" and the dates never change the images.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        SystemClock.setCurrentTimeMillis(NOW.toEpochMilli())

        val push = repository.addDay("Push")
        val pull = repository.addDay("Pull")
        val legs = repository.addDay("Legs")
        legsId = legs

        benchId = repository.addExercise(push, "Bench Press", "4x6-8")
        log(benchId, 38 to 70.0, 31 to 72.5, 24 to 75.0, 19 to 77.5, 15 to 80.0, 10 to 82.5, 5 to 85.0, 2 to 85.0, 0 to 87.5)
        log(repository.addExercise(push, "Overhead Press", "4x6-8"), 30 to 42.5, 21 to 45.0, 12 to 47.5, 1 to 50.0)
        log(repository.addExercise(push, "Incline Dumbbell Press", "3x8-10"), 21 to 24.0, 12 to 24.0, 1 to 26.5)
        repository.addExercise(push, "Lateral Raises", "4x12-15")

        log(repository.addExercise(pull, "Weighted Pull-Ups", "4x5-8"), 9 to 5.0, 3 to 7.5)
        log(repository.addExercise(pull, "Barbell Row", "4x8"), 16 to 60.0, 9 to 62.5, 3 to 65.0)
        log(repository.addExercise(legs, "Back Squat", "5x5"), 11 to 100.0, 4 to 105.0)

        listOf(42 to 84.2, 35 to 83.8, 28 to 83.9, 21 to 83.1, 14 to 82.6, 7 to 82.4, 0 to 82.0).forEach { (daysAgo, kg) ->
            repository.logBodyWeight(kg, NOW.toEpochMilli() - daysAgo * DAY)
        }
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(previousZone)
    }

    /** One entry per (days ago, weight) pair, logged at the same hour as [NOW]. */
    private suspend fun log(exerciseId: Long, vararg entries: Pair<Int, Double>) {
        entries.forEach { (daysAgo, weight) ->
            repository.logSet(exerciseId, SetEntry(weight, 3, "6"), NOW.toEpochMilli() - daysAgo * DAY)
        }
    }

    /** [selectedDayId] restores a tab the way process death would; null lets the app suggest one. */
    private fun homeViewModel(selectedDayId: Long? = null, source: FakeWorkoutRepository = repository) = HomeViewModel(
        repository = source,
        userPreferences = UserPreferencesRepository(InMemoryDataStore()),
        restTimer = RestTimer(CoroutineScope(SupervisorJob() + Dispatchers.Main)),
        savedStateHandle = SavedStateHandle(selectedDayId?.let { mapOf("selected_day_id" to it) }.orEmpty()),
        clock = clock,
    )

    private fun progressViewModel(source: FakeWorkoutRepository = repository) = ProgressViewModel(source, clock)

    private fun bodyWeightViewModel(source: FakeWorkoutRepository = repository) =
        BodyWeightViewModel(source, UserPreferencesRepository(InMemoryDataStore()), clock)

    private fun exerciseDetailViewModel() =
        ExerciseDetailViewModel(
            repository,
            UserPreferencesRepository(InMemoryDataStore()),
            SavedStateHandle(mapOf("exerciseId" to benchId)),
        )

    private fun settingsViewModel() = SettingsViewModel(
        userPreferences = UserPreferencesRepository(InMemoryDataStore()),
        repository = repository,
        backupFiles = FakeBackupFiles(),
        clock = clock,
    )

    @Test
    fun home() {
        val viewModel = homeViewModel()
        composeRule.captureVariants("home") {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** A day short enough to show where the list ends: with the button that adds an exercise. */
    @Test
    fun homeEndOfList() {
        val viewModel = homeViewModel(selectedDayId = legsId)
        composeRule.captureVariants("home_end", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** More days than fit side by side: the tabs scroll, the button that edits the days stays put. */
    @Test
    fun homeWithManyDays() {
        runBlocking { listOf("Upper body", "Lower body", "Conditioning").forEach { repository.addDay(it) } }
        val viewModel = homeViewModel()
        composeRule.captureVariants("home_many_days", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** A narrow phone in Croatian, whose labels are longer: the tightest layout that still fits side by side. */
    @Test
    @Config(qualifiers = "hr-w360dp-h640dp-xhdpi")
    fun homeOnASmallCroatianPhone() {
        val viewModel = homeViewModel()
        composeRule.captureVariants("home_small_hr", listOf(Variant.LIGHT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** A fresh install after the starter routine was deleted: nothing but the invitation to create a day. */
    @Test
    fun homeWithoutDays() {
        val viewModel = homeViewModel(source = FakeWorkoutRepository())
        composeRule.captureVariants("home_no_days", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    @Test
    fun homeOnADayWithoutExercises() {
        val empty = FakeWorkoutRepository()
        runBlocking { listOf("Push", "Pull", "Legs").forEach { empty.addDay(it) } }
        val viewModel = homeViewModel(source = empty)
        composeRule.captureVariants("home_empty_day", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** Saving a card with nothing in it: the fields and one line under them say what is missing. */
    @Test
    fun homeAfterSavingAnEmptyCard() {
        val fresh = FakeWorkoutRepository()
        runBlocking { fresh.addExercise(fresh.addDay("Push"), "Lateral Raises", "4x12-15") }
        val viewModel = homeViewModel(source = fresh)
        composeRule.captureVariants(
            name = "home_entry_error",
            prepare = {
                // The click action rather than a touch: a touch leaves a ripple that fades over several frames.
                onNodeWithContentDescription(activity.getString(R.string.cd_save_entry))
                    .performSemanticsAction(SemanticsActions.OnClick)
            },
        ) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    /** A phone on its side: little height, so anything that does not scroll gets cut off here first. */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun homeInLandscape() {
        val viewModel = homeViewModel()
        composeRule.captureVariants("home_land", listOf(Variant.LIGHT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun homeWithoutDaysInLandscape() {
        val viewModel = homeViewModel(source = FakeWorkoutRepository())
        composeRule.captureVariants("home_no_days_land", listOf(Variant.LIGHT)) {
            HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
        }
    }

    @Test
    fun progress() {
        val viewModel = progressViewModel()
        val bodyWeight = bodyWeightViewModel()
        composeRule.captureVariants("progress") {
            ProgressScreen(
                onOpenExercise = {},
                onOpenBodyWeight = {},
                onOpenWorkout = {},
                onOpenSettings = {},
                viewModel = viewModel,
                bodyWeightViewModel = bodyWeight,
            )
        }
    }

    @Test
    fun progressWithNothingLogged() {
        val nothing = FakeWorkoutRepository()
        val viewModel = progressViewModel(nothing)
        val bodyWeight = bodyWeightViewModel(nothing)
        composeRule.captureVariants("progress_empty", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            ProgressScreen(
                onOpenExercise = {},
                onOpenBodyWeight = {},
                onOpenWorkout = {},
                onOpenSettings = {},
                viewModel = viewModel,
                bodyWeightViewModel = bodyWeight,
            )
        }
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun progressInLandscape() {
        val viewModel = progressViewModel()
        val bodyWeight = bodyWeightViewModel()
        composeRule.captureVariants("progress_land", listOf(Variant.LIGHT)) {
            ProgressScreen(
                onOpenExercise = {},
                onOpenBodyWeight = {},
                onOpenWorkout = {},
                onOpenSettings = {},
                viewModel = viewModel,
                bodyWeightViewModel = bodyWeight,
            )
        }
    }

    @Test
    @Config(qualifiers = CROATIAN)
    fun progressInCroatian() {
        val viewModel = progressViewModel()
        val bodyWeight = bodyWeightViewModel()
        composeRule.captureVariants("progress_hr", listOf(Variant.LIGHT)) {
            ProgressScreen(
                onOpenExercise = {},
                onOpenBodyWeight = {},
                onOpenWorkout = {},
                onOpenSettings = {},
                viewModel = viewModel,
                bodyWeightViewModel = bodyWeight,
            )
        }
    }

    @Test
    fun bodyWeight() {
        val viewModel = bodyWeightViewModel()
        composeRule.captureVariants("body_weight") {
            BodyWeightScreen(onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    fun bodyWeightWithNothingLogged() {
        val viewModel = bodyWeightViewModel(FakeWorkoutRepository())
        composeRule.captureVariants("body_weight_empty", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            BodyWeightScreen(onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    @Config(qualifiers = CROATIAN)
    fun bodyWeightInCroatian() {
        val viewModel = bodyWeightViewModel()
        composeRule.captureVariants("body_weight_hr", listOf(Variant.LIGHT)) {
            BodyWeightScreen(onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    fun bodyWeightInPounds() {
        val viewModel = bodyWeightViewModel()
        composeRule.captureVariants("body_weight_lb", listOf(Variant.LIGHT)) {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
                BodyWeightScreen(onBack = {}, viewModel = viewModel)
            }
        }
    }

    @Test
    fun exerciseDetail() {
        val viewModel = exerciseDetailViewModel()
        composeRule.captureVariants("exercise") {
            ExerciseDetailScreen(onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    @Config(qualifiers = CROATIAN)
    fun exerciseDetailInCroatian() {
        val viewModel = exerciseDetailViewModel()
        composeRule.captureVariants("exercise_hr", listOf(Variant.LIGHT)) {
            ExerciseDetailScreen(onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    fun settings() {
        val viewModel = settingsViewModel()
        composeRule.captureVariants("settings", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            SettingsScreen(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}, onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    @Config(qualifiers = CROATIAN)
    fun settingsInCroatian() {
        val viewModel = settingsViewModel()
        composeRule.captureVariants("settings_hr", listOf(Variant.LIGHT)) {
            SettingsScreen(themeMode = ThemeMode.SYSTEM, onThemeModeChange = {}, onBack = {}, viewModel = viewModel)
        }
    }

    @Test
    fun homeInPounds() {
        val viewModel = homeViewModel()
        composeRule.captureVariants("home_lb", listOf(Variant.LIGHT)) {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
                HomeScreen(onOpenExercise = {}, onOpenSettings = {}, viewModel = viewModel)
            }
        }
    }

    @Test
    fun exerciseDetailInPounds() {
        val viewModel = exerciseDetailViewModel()
        composeRule.captureVariants("exercise_lb", listOf(Variant.LIGHT)) {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
                ExerciseDetailScreen(onBack = {}, viewModel = viewModel)
            }
        }
    }

    @Test
    fun restTimerBar() {
        val running = RestTimerState.Running(endsAtMillis = 0, totalMillis = 90_000, remainingMillis = 59_000)
        composeRule.captureVariants("rest_timer", listOf(Variant.LIGHT, Variant.LARGE_FONT)) {
            Surface(Modifier.fillMaxWidth()) {
                RestTimerBar(state = running, onExtend = {}, onSkip = {}, onDismiss = {}, padNavigationBar = false)
            }
        }
    }


    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        const val LANDSCAPE = "w891dp-h411dp-land-xxhdpi"
        const val CROATIAN = "hr-w411dp-h891dp-xxhdpi"
        val NOW: Instant = Instant.parse("2026-12-03T10:00:00Z")
    }
}
