package com.varzden.gymtracker.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.varzden.gymtracker.GymTrackerApplication

/** Resolves the app's dependency container from inside a `viewModelFactory { initializer { ... } }` block. */
fun CreationExtras.appContainer(): AppContainer =
    (this[APPLICATION_KEY] as GymTrackerApplication).container
