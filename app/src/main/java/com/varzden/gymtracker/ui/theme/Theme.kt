package com.varzden.gymtracker.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Color.Black,
    primaryContainer = LimeContainerDark,
    onPrimaryContainer = Lime,
    secondary = LimeDim,
    onSecondary = Color.Black,
    secondaryContainer = NightSurfaceVariant,
    onSecondaryContainer = TextOnNight,
    background = Night,
    onBackground = TextOnNight,
    surface = Night,
    onSurface = TextOnNight,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = TextMutedOnNight,
    surfaceContainerLowest = NightSurfaceLowest,
    surfaceContainerLow = NightSurfaceLow,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = DangerDark,
    onError = Color.Black,
)

private val LightColorScheme = lightColorScheme(
    primary = OliveDeep,
    onPrimary = Color.White,
    primaryContainer = LimeContainerLight,
    onPrimaryContainer = OliveOnContainer,
    secondary = OliveSecondary,
    onSecondary = Color.White,
    secondaryContainer = DaySurfaceVariant,
    onSecondaryContainer = TextOnDay,
    background = Day,
    onBackground = TextOnDay,
    surface = Day,
    onSurface = TextOnDay,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = TextMutedOnDay,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DaySurfaceLow,
    surfaceContainer = DaySurface,
    surfaceContainerHigh = DaySurfaceHigh,
    surfaceContainerHighest = DaySurfaceHighest,
    outline = DayOutline,
    outlineVariant = DayOutlineVariant,
    error = DangerLight,
    onError = Color.White,
)

/**
 * The app theme. Light/dark is driven by the Activity's configuration, which AppCompat's
 * night mode controls, so the user's choice applies to dialogs and the window background too.
 */
@Composable
fun GymTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
