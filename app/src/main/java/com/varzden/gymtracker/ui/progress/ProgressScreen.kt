package com.varzden.gymtracker.ui.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.varzden.gymtracker.ui.components.GroupPosition
import com.varzden.gymtracker.ui.components.GroupedRow
import com.varzden.gymtracker.ui.components.SectionHeader
import com.varzden.gymtracker.ui.components.Sparkline
import com.varzden.gymtracker.ui.components.Stat
import com.varzden.gymtracker.ui.components.StatRow
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.formatWeight
import com.varzden.gymtracker.ui.components.isTextCramped
import com.varzden.gymtracker.ui.components.relativeDay
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.ui.theme.tabular

/** The progress tab: a few totals and every exercise with its best weight and a trend line. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onOpenExercise: (exerciseId: Long) -> Unit,
    onOpenWorkout: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Window insets are handled by the app shell; see GymTrackerApp.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.progress_title)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(AppIcons.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> Unit
            uiState.isEmpty -> EmptyState(
                icon = AppIcons.TrendingUp,
                title = stringResource(R.string.progress_empty_title),
                message = stringResource(R.string.progress_empty_message),
                modifier = Modifier.padding(innerPadding),
                action = {
                    Button(onClick = onOpenWorkout) { Text(stringResource(R.string.action_log_workout)) }
                },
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
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = Spacing.xl),
    ) {
        item(key = "stats") {
            StatRow(
                stats = listOf(
                    Stat(stringResource(R.string.progress_stat_workouts), uiState.totalWorkouts.toString()),
                    Stat(stringResource(R.string.progress_stat_recent), uiState.workoutsLastSevenDays.toString()),
                    Stat(stringResource(R.string.progress_stat_exercises), uiState.trackedExercises.toString()),
                ),
            )
        }
        uiState.groupedByDay.forEach { (dayName, rows) ->
            item(key = "day:$dayName") { SectionHeader(dayName) }
            itemsIndexed(rows, key = { _, row -> row.exercise.id }) { index, row ->
                ProgressRow(
                    row = row,
                    position = GroupPosition.of(index, rows.size),
                    onClick = { onOpenExercise(row.exercise.id) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(
    row: ExerciseProgress,
    position: GroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openHistory = stringResource(R.string.cd_open_history)
    GroupedRow(position = position, modifier = modifier) {
        val name: @Composable () -> Unit = {
            Text(
                text = row.exercise.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val subtitle: @Composable () -> Unit = {
            Text(
                text = if (row.entryCount == 0 || row.lastLoggedAt == null) {
                    stringResource(R.string.nothing_logged_yet)
                } else {
                    stringResource(
                        R.string.progress_workouts_last_format,
                        pluralStringResource(R.plurals.progress_workouts, row.entryCount, row.entryCount),
                        relativeDay(context, row.lastLoggedAt),
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
        // The number is the best weight, not the latest one, and says so.
        val best: @Composable (Modifier) -> Unit = { bestModifier ->
            Column(horizontalAlignment = Alignment.End, modifier = bestModifier) {
                Text(
                    text = row.bestWeightKg?.let { formatWeight(context, it, LocalWeightUnit.current) }
                        ?: stringResource(R.string.detail_no_value),
                    style = MaterialTheme.typography.titleMedium.tabular,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                if (row.bestWeightKg != null) {
                    Text(
                        text = stringResource(R.string.stat_best),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
        }
        val rowModifier = Modifier
            .clickable(onClickLabel = openHistory, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md)

        if (isTextCramped()) {
            // Large font or narrow window: the trend and the best weight move to their own line.
            Column(modifier = rowModifier.fillMaxWidth()) {
                name()
                subtitle()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Spacing.sm)) {
                    Sparkline(values = row.recentWeights, modifier = Modifier.size(SPARKLINE_WIDTH, SPARKLINE_HEIGHT))
                    Spacer(Modifier.weight(1f))
                    best(Modifier)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = rowModifier) {
                Column(modifier = Modifier.weight(1f)) {
                    name()
                    subtitle()
                }
                Spacer(Modifier.width(Spacing.md))
                Sparkline(values = row.recentWeights, modifier = Modifier.size(SPARKLINE_WIDTH, SPARKLINE_HEIGHT))
                Spacer(Modifier.width(Spacing.md))
                best(Modifier.widthIn(min = BEST_WEIGHT_MIN_WIDTH))
            }
        }
    }
}

private val SPARKLINE_WIDTH = 64.dp
private val SPARKLINE_HEIGHT = 28.dp

/** Keeps the weights in one end-aligned column without ever limiting their height. */
private val BEST_WEIGHT_MIN_WIDTH = 72.dp
