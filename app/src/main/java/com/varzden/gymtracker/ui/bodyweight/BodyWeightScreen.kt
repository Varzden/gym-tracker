package com.varzden.gymtracker.ui.bodyweight

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.BodyWeight
import com.varzden.gymtracker.ui.components.EmptyState
import com.varzden.gymtracker.ui.components.GroupPosition
import com.varzden.gymtracker.ui.components.GroupedRow
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.SectionHeader
import com.varzden.gymtracker.ui.components.Stat
import com.varzden.gymtracker.ui.components.StatRow
import com.varzden.gymtracker.ui.components.formatDate
import com.varzden.gymtracker.ui.components.formatWeight
import com.varzden.gymtracker.ui.components.formatWeightChange
import com.varzden.gymtracker.ui.exercise.WeightChartCard
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Body weight over time: a few numbers, the chart, and every reading with edit and delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyWeightScreen(
    onBack: () -> Unit,
    viewModel: BodyWeightViewModel = viewModel(factory = BodyWeightViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.snackbar_body_weight_saved)
    val updatedMessage = stringResource(R.string.snackbar_entry_updated)
    val deletedMessage = stringResource(R.string.snackbar_entry_deleted)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            // Each snackbar waits in its own coroutine, so the next event is not held up behind it.
            launch {
                when (event) {
                    BodyWeightEvent.Saved ->
                        snackbarHostState.showSnackbar(savedMessage, duration = SnackbarDuration.Short)
                    BodyWeightEvent.Updated ->
                        snackbarHostState.showSnackbar(updatedMessage, duration = SnackbarDuration.Short)
                    is BodyWeightEvent.Deleted -> {
                        val result = snackbarHostState.showSnackbar(
                            message = deletedMessage,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.restore(event.entry)
                    }
                }
            }
        }
    }

    // Window insets are handled by the app shell; see GymTrackerApp.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text(stringResource(R.string.body_weight_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    FilledTonalIconButton(onClick = viewModel::showLogDialog) {
                        Icon(AppIcons.Add, contentDescription = stringResource(R.string.action_log_body_weight))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            uiState.isLoading -> Unit
            uiState.entries.isEmpty() -> EmptyState(
                icon = AppIcons.MonitorWeight,
                title = stringResource(R.string.body_weight_empty_title),
                message = stringResource(R.string.body_weight_empty_message),
                modifier = Modifier.padding(innerPadding),
                action = {
                    Button(onClick = viewModel::showLogDialog) {
                        Text(stringResource(R.string.action_log_body_weight))
                    }
                },
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = Spacing.xl),
            ) {
                item(key = "stats") { StatsRow(uiState) }
                item(key = "chart") {
                    WeightChartCard(
                        points = uiState.chartPoints,
                        hint = stringResource(R.string.body_weight_chart_hint),
                        modifier = Modifier.padding(top = Spacing.md),
                    )
                }
                item(key = "history_header") { SectionHeader(stringResource(R.string.detail_history_title)) }
                itemsIndexed(uiState.entries, key = { _, entry -> entry.id }) { index, entry ->
                    ReadingRow(
                        entry = entry,
                        position = GroupPosition.of(index, uiState.entries.size),
                        onEdit = { viewModel.requestEdit(entry) },
                        onDelete = { viewModel.delete(entry) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    BodyWeightDialogs(uiState = uiState, onConfirm = viewModel::confirm, onDismiss = viewModel::dismissDialog)
}

@Composable
private fun StatsRow(uiState: BodyWeightUiState) {
    val context = LocalContext.current
    val unit = LocalWeightUnit.current
    val noValue = stringResource(R.string.detail_no_value)
    StatRow(
        stats = listOf(
            Stat(
                stringResource(R.string.detail_stat_last),
                uiState.latest?.let { formatWeight(context, it.weightKg, unit) } ?: noValue,
            ),
            // Since the first reading. Up or down is not good or bad here, so it carries no colour.
            Stat(
                stringResource(R.string.body_weight_stat_change),
                uiState.changeKg?.let { formatWeightChange(context, it, unit) } ?: noValue,
            ),
            Stat(stringResource(R.string.body_weight_stat_entries), uiState.entries.size.toString()),
        ),
    )
}

/** One reading. Tapping the row edits it; the trailing icon deletes it, with an undo. */
@Composable
private fun ReadingRow(
    entry: BodyWeight,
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
                    text = formatWeight(context, entry.weightKg, LocalWeightUnit.current),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatDate(context, entry.loggedAt),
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
