package com.varzden.gymtracker.testing

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.varzden.gymtracker.ui.theme.GymTrackerTheme

/** Robolectric's default screen is 320x470dp; lay the screens out like a phone instead. */
const val PHONE = "w411dp-h891dp-xxhdpi"

/** The renderings every screen is checked in. */
enum class Variant(val suffix: String, val dark: Boolean, val fontScale: Float) {
    LIGHT("light", dark = false, fontScale = 1f),
    DARK("dark", dark = true, fontScale = 1f),

    /** The largest system font size: nothing may clip, truncate to nonsense or break mid-word. */
    LARGE_FONT("font200", dark = false, fontScale = 2f),
}

typealias ScreenRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/**
 * Renders [content] once per variant and writes `<name>_<variant>.png` into the reference folder.
 * Roborazzi only records or compares when asked to (`recordRoborazziDebug`, `verifyRoborazziDebug`);
 * in a plain unit test run this still lays every variant out, which catches crashes.
 * [prepare] runs once after the first layout, to bring the screen into the state worth a picture.
 */
fun ScreenRule.captureVariants(
    name: String,
    variants: List<Variant> = Variant.entries,
    prepare: ScreenRule.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    var variant by mutableStateOf(variants.first())
    setContent {
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, variant.fontScale)) {
            GymTrackerTheme(darkTheme = variant.dark) {
                Box(Modifier.testTag(SHOT_TAG)) { content() }
            }
        }
    }
    waitForIdle()
    prepare()
    variants.forEach { next ->
        variant = next
        waitForIdle()
        onNodeWithTag(SHOT_TAG).captureRoboImage(
            filePath = "$SCREENSHOT_DIR/${name}_${next.suffix}.png",
            roborazziOptions = OPTIONS,
        )
    }
}

private const val SHOT_TAG = "screenshot"

/** Relative to the module directory; must match `roborazzi.outputDir` in the build script. */
private const val SCREENSHOT_DIR = "src/test/screenshots"

/** Half size keeps the committed images small while every glyph stays legible. */
private val OPTIONS = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))
