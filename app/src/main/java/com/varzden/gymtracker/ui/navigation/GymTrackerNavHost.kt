package com.varzden.gymtracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.ui.exercise.ExerciseDetailScreen
import com.varzden.gymtracker.ui.home.HomeScreen
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class ExerciseDetailRoute(val exerciseId: Long)

@Composable
fun GymTrackerNavHost(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
    ) {
        composable<HomeRoute> {
            HomeScreen(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onOpenExercise = { exerciseId -> navController.navigate(ExerciseDetailRoute(exerciseId)) },
            )
        }
        composable<ExerciseDetailRoute> {
            ExerciseDetailScreen(onBack = { navController.popBackStack() })
        }
    }
}
