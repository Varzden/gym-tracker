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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.varzden.gymtracker.ui.bodyweight.BodyWeightDialogs
import com.varzden.gymtracker.ui.bodyweight.BodyWeightEvent
import com.varzden.gymtracker.ui.bodyweight.BodyWeightSummary
import com.varzden.gymtracker.ui.bodyweight.BodyWeightViewModel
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
import kotlinx.coroutines.launch

/**
 * The progress tab: a few totals, the body weight, and every exercise with its best weight and a
 * trend line. Body weight has its own view model, shared with its history screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onOpenExercise: (exerciseId: Long) -> Unit,
    onOpenBodyWeight: () -> Unit,
    onOpenWorkout: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory),
    bodyWeightViewModel: BodyWeightViewModel = viewModel(factory = BodyWeightViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bodyWeight by bodyWeightViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val bodyWeightSavedMessage = stringResource(R.string.snackbar_body_weight_saved)

    LaunchedEffect(bodyWeightViewModel) {
        bodyWeightViewModel.uiEvents.collect { event ->
            // Only logging happens on this screen; editing and deleting live in the history.
            if (event == BodyWeightEvent.Saved) {
                snackbarHostState.currentSnackbarData?.dismiss()
                launch { snackbarHostState.showSnackbar(bodyWeightSavedMessage, duration = SnackbarDuration.Short) }
            }
        }
    }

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
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val bodyWeightSection: @Composable () -> Unit = {
            SectionHeader(stringResource(R.string.body_weight_title))
            BodyWeightSummary(
                uiState = bodyWeight,
                onOpen = onOpenBodyWeight,
                onLog = bodyWeightViewModel::showLogDialog,
            )
        }
        when {
            uiState.isLoading || bodyWeight.isLoading -> Unit
            // No workout yet: the body weight can be logged all the same, above the empty state.
            uiState.isEmpty -> Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            ) {
                Column(modifier = Modifier.padding(horizontal = Spacing.lg)) { bodyWeightSection() }
                EmptyState(
                    icon = AppIcons.TrendingUp,
                    title = stringResource(R.string.progress_empty_title),
                    message = stringResource(R.string.progress_empty_message),
                    modifier = Modifier.weight(1f),
                    action = {
                        Button(onClick = onOpenWorkout) { Text(stringResource(R.string.action_log_workout)) }
                    },
                )
            }
            else -> ProgressList(uiState, bodyWeightSection, onOpenExercise, Modifier.padding(innerPadding))
        }
    }

    BodyWeightDialogs(
        uiState = bodyWeight,
        onConfirm = bodyWeightViewModel::confirm,
        onDismiss = bodyWeightViewModel::dismissDialog,
    )
}

@Composable
private fun ProgressList(
    uiState: ProgressUiState,
    bodyWeightSection: @Composable () -> Unit,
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
        item(key = "body_weight") { Column { bodyWeightSection() } }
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
