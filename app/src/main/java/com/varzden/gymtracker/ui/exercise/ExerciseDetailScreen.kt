package com.varzden.gymtracker.ui.exercise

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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.material3.Surface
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
import com.varzden.gymtracker.ui.components.ConfirmDeleteDialog
import com.varzden.gymtracker.ui.components.SetEntryDialog
import com.varzden.gymtracker.ui.components.formatDate
import com.varzden.gymtracker.ui.components.summary
import com.varzden.gymtracker.util.SetEntryParser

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

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            val message = when (event) {
                ExerciseDetailEvent.EntryDeleted -> entryDeletedMessage
                ExerciseDetailEvent.EntryUpdated -> entryUpdatedMessage
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    // The exercise can disappear underneath us (deleted from another screen); leave gracefully.
    LaunchedEffect(uiState.isLoading, uiState.exercise) {
        if (!uiState.isLoading && uiState.exercise == null) onBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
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
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "stats") { StatsRow(uiState) }
            item(key = "chart") { ProgressCard(uiState.chartPoints) }
            item(key = "history_header") {
                Text(
                    text = stringResource(R.string.detail_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (uiState.logs.isEmpty() && !uiState.isLoading) {
                item(key = "history_empty") {
                    Text(
                        text = stringResource(R.string.detail_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(uiState.logs, key = { it.id }) { log ->
                HistoryRow(
                    log = log,
                    onEdit = { viewModel.requestEditLog(log) },
                    onDelete = { viewModel.requestDeleteLog(log) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    when (val dialog = uiState.dialog) {
        null -> Unit
        is EntryDialog.Edit -> SetEntryDialog(
            title = stringResource(R.string.dialog_edit_entry_title),
            subtitle = formatDate(context, dialog.log.loggedAt),
            initialWeight = dialog.log.weightKg?.let(SetEntryParser::formatWeight).orEmpty(),
            initialSets = dialog.log.sets?.toString().orEmpty(),
            initialReps = dialog.log.reps,
            onConfirm = viewModel::confirmEditLog,
            onDismiss = viewModel::dismissDialog,
        )
        is EntryDialog.Delete -> ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_entry_title),
            message = stringResource(R.string.dialog_delete_entry_message, formatDate(context, dialog.log.loggedAt)),
            onConfirm = viewModel::confirmDeleteLog,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun StatsRow(uiState: ExerciseDetailUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile(
            label = stringResource(R.string.detail_stat_sessions),
            value = uiState.sessionCount.toString(),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.detail_stat_best),
            value = weightLabel(uiState.bestWeightKg),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.detail_stat_last),
            value = weightLabel(uiState.lastWeightKg),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun weightLabel(weightKg: Double?): String =
    if (weightKg == null) {
        stringResource(R.string.detail_no_value)
    } else {
        stringResource(R.string.format_weight_kg, SetEntryParser.formatWeight(weightKg))
    }

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressCard(points: List<ChartPoint>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.detail_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(12.dp))
            if (points.size >= 2) {
                WeightProgressChart(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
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

/** One past session. Tapping the row edits it; the trailing icon deletes it. */
@Composable
private fun HistoryRow(log: SetLog, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onEdit)
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.summary(context).ifBlank { stringResource(R.string.detail_no_value) },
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
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_entry),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
