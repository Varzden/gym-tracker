package com.varzden.gymtracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.navigation.GymTrackerApp
import com.varzden.gymtracker.ui.settings.toNightMode
import com.varzden.gymtracker.ui.theme.GymTrackerTheme

/**
 * AppCompatActivity rather than ComponentActivity so that per-app language and night mode
 * work on every supported API level, not only on Android 13+.
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splashScreen.setKeepOnScreenCondition { !viewModel.isReady.value }

        setContent {
            val isReady by viewModel.isReady.collectAsStateWithLifecycle()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val restTimer by viewModel.restTimerState.collectAsStateWithLifecycle()
            val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()

            GymTrackerTheme {
                if (isReady) {
                    CompositionLocalProvider(LocalWeightUnit provides weightUnit) {
                        GymTrackerApp(
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                viewModel.setThemeMode(mode)
                                AppCompatDelegate.setDefaultNightMode(mode.toNightMode())
                            },
                            restTimer = restTimer,
                            onExtendRest = viewModel::extendRest,
                            onSkipRest = viewModel::skipRest,
                        )
                    }
                }
            }
        }
    }
}
