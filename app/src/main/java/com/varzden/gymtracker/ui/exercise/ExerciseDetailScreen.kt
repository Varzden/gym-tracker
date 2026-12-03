package com.varzden.gymtracker.ui.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.ui.components.SetEntryDialog
import com.varzden.gymtracker.ui.components.GroupPosition
import com.varzden.gymtracker.ui.components.GroupedRow
import com.varzden.gymtracker.ui.components.SectionHeader
import com.varzden.gymtracker.ui.components.Stat
import com.varzden.gymtracker.ui.components.StatRow
import com.varzden.gymtracker.ui.components.displayLocale
import com.varzden.gymtracker.ui.components.formatDate
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.formatWeight
import com.varzden.gymtracker.ui.components.summary
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.util.SetEntryParser
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    viewModel: ExerciseDetailViewModel = viewModel(factory = ExerciseDetailViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val entryDeletedMessage = stringResource(R.string.snackbar_entry_deleted)
    val entryUpdatedMessage = stringResource(R.string.snackbar_entry_updated)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            // Each snackbar waits in its own coroutine, so the next event is not held up behind it.
            launch {
                when (event) {
                    is ExerciseDetailEvent.EntryDeleted -> {
                        val result = snackbarHostState.showSnackbar(
                            message = entryDeletedMessage,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.restoreLog(event.log)
                    }
                    ExerciseDetailEvent.EntryUpdated ->
                        snackbarHostState.showSnackbar(entryUpdatedMessage, duration = SnackbarDuration.Short)
                }
            }
        }
    }

    // The exercise can disappear underneath us (deleted from another screen); leave gracefully.
    LaunchedEffect(uiState.isLoading, uiState.exercise) {
        if (!uiState.isLoading && uiState.exercise == null) onBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Column {
                        Text(
                            text = uiState.exercise?.name.orEmpty(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val target = uiState.exercise?.target.orEmpty()
                        if (target.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.target_format, target),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = Spacing.xl),
        ) {
            item(key = "stats") { StatsRow(uiState) }
            item(key = "chart") { ProgressCard(uiState.chartPoints, Modifier.padding(top = Spacing.md)) }
            item(key = "history_header") { SectionHeader(stringResource(R.string.detail_history_title)) }
            if (uiState.logs.isEmpty() && !uiState.isLoading) {
                item(key = "history_empty") {
                    Text(
                        text = stringResource(R.string.detail_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(uiState.logs, key = { _, log -> log.id }) { index, log ->
                HistoryRow(
                    log = log,
                    position = GroupPosition.of(index, uiState.logs.size),
                    onEdit = { viewModel.requestEditLog(log) },
                    onDelete = { viewModel.deleteLog(log) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    uiState.editing?.let { log ->
        SetEntryDialog(
            title = stringResource(R.string.dialog_edit_entry_title),
            subtitle = formatDate(context, log.loggedAt),
            initialWeight = log.weightKg
                ?.let { SetEntryParser.formatWeight(it, context.displayLocale, LocalWeightUnit.current) }
                .orEmpty(),
            initialSets = log.sets?.toString().orEmpty(),
            initialReps = log.reps,
            onConfirm = viewModel::confirmEditLog,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun StatsRow(uiState: ExerciseDetailUiState) {
    StatRow(
        stats = listOf(
            Stat(stringResource(R.string.detail_stat_workouts), uiState.entryCount.toString()),
            Stat(stringResource(R.string.stat_best), weightLabel(uiState.bestWeightKg)),
            Stat(stringResource(R.string.detail_stat_last), weightLabel(uiState.lastWeightKg)),
        ),
    )
}

@Composable
private fun weightLabel(weightKg: Double?): String =
    if (weightKg == null) {
        stringResource(R.string.detail_no_value)
    } else {
        formatWeight(LocalContext.current, weightKg, LocalWeightUnit.current)
    }

@Composable
private fun ProgressCard(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(R.string.detail_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(Spacing.md))
            if (points.size >= 2) {
                WeightProgressChart(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT),
                )
            } else {
                Text(
                    text = stringResource(R.string.detail_chart_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One past entry. Tapping the row edits it; the trailing icon deletes it, with an undo. */
@Composable
private fun HistoryRow(
    log: SetLog,
    position: GroupPosition,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    GroupedRow(position = position, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.cd_edit_entry), onClick = onEdit)
                .padding(start = Spacing.lg, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.summary(context, LocalWeightUnit.current).ifBlank { stringResource(R.string.detail_no_value) },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatDate(context, log.loggedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = AppIcons.Delete,
                    contentDescription = stringResource(R.string.cd_delete_entry),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val CHART_HEIGHT = 180.dp
