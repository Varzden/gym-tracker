package com.varzden.gymtracker.ui.progress

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.varzden.gymtracker.R
import com.varzden.gymtracker.ui.components.EmptyState

/** Placeholder until the progress overview lands; keeps the bottom navigation functional. */
@Composable
fun ProgressScreen(onOpenExercise: (exerciseId: Long) -> Unit) {
    EmptyState(
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        title = stringResource(R.string.progress_empty_title),
        message = stringResource(R.string.progress_empty_message),
    )
}
