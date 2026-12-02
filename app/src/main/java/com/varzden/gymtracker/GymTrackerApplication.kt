package com.varzden.gymtracker

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.varzden.gymtracker.di.AppContainer
import com.varzden.gymtracker.di.DefaultAppContainer
import com.varzden.gymtracker.ui.settings.toNightMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class GymTrackerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)

        // Apply the saved theme before the first Activity exists so there is no flash of the wrong theme.
        // The preferences file is tiny, so the blocking read costs almost nothing.
        val themeMode = runBlocking { container.userPreferencesRepository.themeMode.first() }
        AppCompatDelegate.setDefaultNightMode(themeMode.toNightMode())
    }
}
