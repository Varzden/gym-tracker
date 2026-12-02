package com.varzden.gymtracker.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.timer.RestTimerState
import com.varzden.gymtracker.ui.components.RestTimerBar
import com.varzden.gymtracker.ui.exercise.ExerciseDetailScreen
import com.varzden.gymtracker.ui.home.HomeScreen
import com.varzden.gymtracker.ui.progress.ProgressScreen
import com.varzden.gymtracker.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object ProgressRoute

@Serializable
object SettingsRoute

@Serializable
data class ExerciseDetailRoute(val exerciseId: Long)

/** Top-level destinations shown in the bottom navigation bar. */
private enum class TopLevelDestination(val route: Any, val labelRes: Int, val icon: ImageVector) {
    WORKOUT(HomeRoute, R.string.nav_workout, Icons.Default.FitnessCenter),
    PROGRESS(ProgressRoute, R.string.nav_progress, Icons.AutoMirrored.Filled.TrendingUp),
}

private fun NavDestination?.isTopLevel(destination: TopLevelDestination): Boolean = when (destination) {
    TopLevelDestination.WORKOUT -> this?.hasRoute<HomeRoute>() == true
    TopLevelDestination.PROGRESS -> this?.hasRoute<ProgressRoute>() == true
}

/**
 * App shell: the bottom navigation bar with the rest countdown stacked above it, and the NavHost.
 * The shell owns the window insets; screens inside it must not apply them again.
 */
@Composable
fun GymTrackerApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    restTimer: RestTimerState,
    onExtendRest: () -> Unit,
    onSkipRest: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigationBar = TopLevelDestination.entries.any { currentDestination.isTopLevel(it) }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column {
                RestTimerBar(
                    state = restTimer,
                    onExtend = onExtendRest,
                    onSkip = onSkipRest,
                    onDismiss = onSkipRest,
                    padNavigationBar = !showNavigationBar,
                )
                if (showNavigationBar) {
                    NavigationBar {
                        TopLevelDestination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = currentDestination.isTopLevel(destination),
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(stringResource(destination.labelRes)) },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                // Whatever the bottom bar did not cover (keyboard, or the gesture bar when the
                // navigation bar is hidden) is padded here, once, for every screen.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onOpenExercise = { exerciseId -> navController.navigate(ExerciseDetailRoute(exerciseId)) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<ProgressRoute> {
                ProgressScreen(
                    onOpenExercise = { exerciseId -> navController.navigate(ExerciseDetailRoute(exerciseId)) },
                )
            }
            composable<ExerciseDetailRoute> {
                ExerciseDetailScreen(onBack = { navController.popBackStack() })
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
