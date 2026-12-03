package com.varzden.gymtracker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.WorkoutDay
import com.varzden.gymtracker.ui.components.ConfirmDeleteDialog
import com.varzden.gymtracker.ui.components.EmptyState
import com.varzden.gymtracker.ui.components.ExerciseCard
import com.varzden.gymtracker.ui.components.ExerciseDialog
import com.varzden.gymtracker.ui.components.TextInputDialog
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing

/** The workout tab: training days as tabs and one card per exercise to log today's numbers. */
@Composable
fun HomeScreen(
    onOpenExercise: (exerciseId: Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val entrySavedMessage = stringResource(R.string.snackbar_entry_saved)

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                HomeEvent.EntrySaved -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(entrySavedMessage, duration = SnackbarDuration.Short)
                }
            }
        }
    }

    HomeContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectDay = viewModel::selectDay,
        onShowDialog = viewModel::showDialog,
        onOpenSettings = onOpenSettings,
        onOpenExercise = onOpenExercise,
        onMoveExercise = viewModel::moveExercise,
        onLogEntry = viewModel::logEntry,
    )

    HomeDialogs(dialog = uiState.dialog, viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onSelectDay: (Long) -> Unit,
    onShowDialog: (HomeDialog) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onMoveExercise: (Long, MoveDirection) -> Unit,
    onLogEntry: (exerciseId: Long, weight: String, sets: String, reps: String) -> Unit,
) {
    val selectedDay = uiState.selectedDay

    // Window insets are handled by the app shell; see GymTrackerApp.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // Always in reach, however long the list below is. Tonal, so that it reads as a
                    // button without taking the accent from the save buttons. Settings stays last,
                    // where the Progress tab has it too.
                    if (selectedDay != null) {
                        FilledTonalIconButton(onClick = { onShowDialog(HomeDialog.AddExercise) }) {
                            Icon(AppIcons.Add, contentDescription = stringResource(R.string.action_add_exercise))
                        }
                    }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> Unit
                uiState.days.isEmpty() -> EmptyState(
                    icon = AppIcons.FitnessCenter,
                    title = stringResource(R.string.empty_days_title),
                    message = stringResource(R.string.empty_days_message),
                    action = {
                        Button(onClick = { onShowDialog(HomeDialog.AddDay) }) {
                            Text(stringResource(R.string.action_create_first_day))
                        }
                    },
                )
                else -> {
                    DayTabs(
                        days = uiState.days,
                        selectedDay = selectedDay,
                        onSelectDay = onSelectDay,
                        onShowDialog = onShowDialog,
                    )
                    if (uiState.exercises.isEmpty()) {
                        EmptyState(
                            icon = AppIcons.PlaylistAdd,
                            title = stringResource(R.string.empty_exercises_title),
                            message = stringResource(R.string.empty_exercises_message),
                            action = { AddExerciseButton(filled = true, onClick = { onShowDialog(HomeDialog.AddExercise) }) },
                        )
                    } else {
                        ExerciseList(
                            uiState = uiState,
                            onOpenExercise = onOpenExercise,
                            onShowDialog = onShowDialog,
                            onMoveExercise = onMoveExercise,
                            onLogEntry = onLogEntry,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayTabs(
    days: List<WorkoutDay>,
    selectedDay: WorkoutDay?,
    onSelectDay: (Long) -> Unit,
    onShowDialog: (HomeDialog) -> Unit,
) {
    val selectedDayId = selectedDay?.id
    val selectedIndex = days.indexOfFirst { it.id == selectedDayId }.coerceAtLeast(0)
    val tabs: @Composable () -> Unit = {
        days.forEach { day ->
            Tab(
                selected = day.id == selectedDayId,
                onClick = { onSelectDay(day.id) },
                text = { Text(day.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                // Without this every tab takes the accent colour and only the underline marks the selected one.
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    // The days are edited next to the days: the button sits at the end of their row, so it cannot be
    // mistaken for an app-wide menu. One divider runs under both.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) {
            // Few days fill the width evenly; many days scroll so names stay readable.
            if (days.size <= MAX_FIXED_TABS) {
                PrimaryTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = Color.Transparent,
                    divider = {},
                    tabs = tabs,
                )
            } else {
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = Color.Transparent,
                    edgePadding = Spacing.lg,
                    divider = {},
                    tabs = tabs,
                )
            }
        }
        Box(modifier = Modifier.padding(end = Spacing.xs)) {
            DayMenu(selectedDay = selectedDay, onShowDialog = onShowDialog)
        }
    }
    HorizontalDivider()
}

@Composable
private fun ExerciseList(
    uiState: HomeUiState,
    onOpenExercise: (Long) -> Unit,
    onShowDialog: (HomeDialog) -> Unit,
    onMoveExercise: (Long, MoveDirection) -> Unit,
    onLogEntry: (exerciseId: Long, weight: String, sets: String, reps: String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        itemsIndexed(uiState.exercises, key = { _, summary -> summary.exercise.id }) { index, summary ->
            val exercise = summary.exercise
            ExerciseCard(
                summary = summary,
                canMoveUp = index > 0,
                canMoveDown = index < uiState.exercises.lastIndex,
                onOpen = { onOpenExercise(exercise.id) },
                onEdit = { onShowDialog(HomeDialog.EditExercise(exercise)) },
                onDelete = { onShowDialog(HomeDialog.DeleteExercise(exercise)) },
                onMoveUp = { onMoveExercise(exercise.id, MoveDirection.UP) },
                onMoveDown = { onMoveExercise(exercise.id, MoveDirection.DOWN) },
                onLog = { weight, sets, reps -> onLogEntry(exercise.id, weight, sets, reps) },
                modifier = Modifier.animateItem(),
            )
        }
        item(key = "add_exercise") {
            AddExerciseButton(
                filled = false,
                onClick = { onShowDialog(HomeDialog.AddExercise) },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
    }
}

/**
 * The labelled way to add an exercise, at the end of the list and on an empty day. The plus in the
 * top bar does the same without scrolling. Not a floating button: it would sit on top of the save
 * buttons of the cards, and logging, not adding, is what this screen is for.
 */
@Composable
private fun AddExerciseButton(filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.action_add_exercise))
    }
    if (filled) {
        Button(onClick = onClick, modifier = modifier, content = content)
    } else {
        // Tonal, like the plus in the top bar: easy to find at the end of the list, without the accent.
        FilledTonalButton(onClick = onClick, modifier = modifier, content = content)
    }
}

/** Adding, renaming and deleting training days; it sits at the end of the row of day tabs. */
@Composable
private fun DayMenu(
    selectedDay: WorkoutDay?,
    onShowDialog: (HomeDialog) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    fun open(dialog: HomeDialog) {
        expanded = false
        onShowDialog(dialog)
    }

    IconButton(onClick = { expanded = true }) {
        Icon(
            AppIcons.Edit,
            contentDescription = stringResource(R.string.cd_edit_days),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_add_day)) },
            leadingIcon = { Icon(AppIcons.Add, contentDescription = null) },
            onClick = { open(HomeDialog.AddDay) },
        )
        if (selectedDay != null) {
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_rename_day)) },
                leadingIcon = { Icon(AppIcons.Rename, contentDescription = null) },
                onClick = { open(HomeDialog.RenameDay(selectedDay)) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_delete_day)) },
                leadingIcon = { Icon(AppIcons.Delete, contentDescription = null) },
                onClick = { open(HomeDialog.DeleteDay(selectedDay)) },
            )
        }
    }
}

@Composable
private fun HomeDialogs(dialog: HomeDialog?, viewModel: HomeViewModel) {
    when (dialog) {
        null -> Unit

        HomeDialog.AddDay -> TextInputDialog(
            title = stringResource(R.string.dialog_new_day_title),
            label = stringResource(R.string.label_day_name),
            placeholder = stringResource(R.string.hint_day_name),
            confirmText = stringResource(R.string.action_add),
            onConfirm = viewModel::addDay,
            onDismiss = viewModel::dismissDialog,
        )

        is HomeDialog.RenameDay -> TextInputDialog(
            title = stringResource(R.string.dialog_rename_day_title),
            label = stringResource(R.string.label_day_name),
            initialValue = dialog.day.name,
            confirmText = stringResource(R.string.action_save),
            onConfirm = { viewModel.renameDay(dialog.day.id, it) },
            onDismiss = viewModel::dismissDialog,
        )

        is HomeDialog.DeleteDay -> ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_day_title),
            message = stringResource(R.string.dialog_delete_day_message, dialog.day.name),
            onConfirm = { viewModel.deleteDay(dialog.day.id) },
            onDismiss = viewModel::dismissDialog,
        )

        HomeDialog.AddExercise -> ExerciseDialog(
            title = stringResource(R.string.dialog_new_exercise_title),
            confirmText = stringResource(R.string.action_add),
            onConfirm = viewModel::addExercise,
            onDismiss = viewModel::dismissDialog,
        )

        is HomeDialog.EditExercise -> ExerciseDialog(
            title = stringResource(R.string.dialog_edit_exercise_title),
            confirmText = stringResource(R.string.action_save),
            initialName = dialog.exercise.name,
            initialTarget = dialog.exercise.target,
            onConfirm = { name, target -> viewModel.updateExercise(dialog.exercise.id, name, target) },
            onDismiss = viewModel::dismissDialog,
        )

        is HomeDialog.DeleteExercise -> ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_exercise_title),
            message = stringResource(R.string.dialog_delete_exercise_message, dialog.exercise.name),
            onConfirm = { viewModel.deleteExercise(dialog.exercise.id) },
            onDismiss = viewModel::dismissDialog,
        )
    }
}

private const val MAX_FIXED_TABS = 3
