package com.varzden.gymtracker.ui.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.ExerciseProgress
import com.varzden.gymtracker.ui.components.EmptyState
import com.varzden.gymtracker.ui.components.Sparkline
import com.varzden.gymtracker.ui.components.StatTile
import com.varzden.gymtracker.ui.components.relativeDay
import com.varzden.gymtracker.util.SetEntryParser

/** The progress tab: a few totals and every exercise with its best weight and a trend line. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onOpenExercise: (exerciseId: Long) -> Unit,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Window insets are handled by the app shell; see GymTrackerApp.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.progress_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> Unit
            uiState.isEmpty -> EmptyState(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                title = stringResource(R.string.progress_empty_title),
                message = stringResource(R.string.progress_empty_message),
                modifier = Modifier.padding(innerPadding),
            )
            else -> ProgressList(uiState, onOpenExercise, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun ProgressList(
    uiState: ProgressUiState,
    onOpenExercise: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                StatTile(stringResource(R.string.progress_stat_week), uiState.workoutsThisWeek.toString(), Modifier.weight(1f))
                StatTile(stringResource(R.string.progress_stat_sessions), uiState.totalSessions.toString(), Modifier.weight(1f))
                StatTile(stringResource(R.string.progress_stat_exercises), uiState.trackedExercises.toString(), Modifier.weight(1f))
            }
        }
        uiState.groupedByDay.forEach { (dayName, rows) ->
            item(key = "day:$dayName") {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                )
            }
            items(rows, key = { it.exercise.id }) { row ->
                ProgressRow(row = row, onClick = { onOpenExercise(row.exercise.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun ProgressRow(row: ExerciseProgress, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (row.sessionCount == 0 || row.lastLoggedAt == null) {
                        stringResource(R.string.no_sessions_yet)
                    } else {
                        stringResource(
                            R.string.progress_sessions_last_format,
                            pluralStringResource(R.plurals.progress_sessions, row.sessionCount, row.sessionCount),
                            relativeDay(context, row.lastLoggedAt),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Sparkline(
                values = row.recentWeights,
                modifier = Modifier
                    .width(64.dp)
                    .height(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = row.bestWeightKg?.let { stringResource(R.string.format_weight_kg, SetEntryParser.formatWeight(it)) }
                    ?: stringResource(R.string.detail_no_value),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(width = 72.dp, height = 24.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
    }
}
