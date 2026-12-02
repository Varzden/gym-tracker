package com.varzden.gymtracker.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WorkoutDay
import com.varzden.gymtracker.ui.components.ConfirmDeleteDialog
import com.varzden.gymtracker.ui.components.EmptyState
import com.varzden.gymtracker.ui.components.ExerciseCard
import com.varzden.gymtracker.ui.components.ExerciseDialog
import com.varzden.gymtracker.ui.components.RadioOption
import com.varzden.gymtracker.ui.components.RadioOptionsDialog
import com.varzden.gymtracker.ui.components.RestTimerBar
import com.varzden.gymtracker.ui.components.TextInputDialog
import com.varzden.gymtracker.ui.settings.AppLanguage
import java.time.LocalDate

@Composable
fun HomeScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenExercise: (exerciseId: Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val messages = mapOf(
        HomeEvent.SessionSaved to stringResource(R.string.snackbar_session_saved),
        HomeEvent.BackupExported to stringResource(R.string.snackbar_backup_exported),
        HomeEvent.BackupRestored to stringResource(R.string.snackbar_backup_restored),
        HomeEvent.BackupFailed(BackupFailure.INVALID_FILE) to stringResource(R.string.snackbar_backup_invalid),
        HomeEvent.BackupFailed(BackupFailure.IO) to stringResource(R.string.snackbar_backup_failed),
    )
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            messages[event]?.let { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
            }
        }
    }

    // Backup files go wherever the user points the system file picker; the app never sees a path.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
        uri?.let { viewModel.exportBackup(it.toString()) }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.showDialog(HomeDialog.RestoreBackup(it.toString())) }
    }
    // The countdown works without this permission; it only gates the notification on Android 13+.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    HomeContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectDay = viewModel::selectDay,
        onShowDialog = viewModel::showDialog,
        onExportBackup = { exportLauncher.launch("gym-tracker-backup-${LocalDate.now()}.json") },
        onRestoreBackup = { restoreLauncher.launch(arrayOf("*/*")) },
        onOpenExercise = onOpenExercise,
        onMoveExercise = viewModel::moveExercise,
        onLogSession = viewModel::logSession,
        onExtendRest = viewModel::extendRest,
        onSkipRest = viewModel::skipRest,
    )

    HomeDialogs(
        dialog = uiState.dialog,
        themeMode = themeMode,
        restTimerSeconds = uiState.restTimerSeconds,
        onThemeModeChange = onThemeModeChange,
        onRestTimerSecondsChange = { seconds ->
            viewModel.setRestTimerSeconds(seconds)
            val needsPermission = seconds > 0 &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        viewModel = viewModel,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onSelectDay: (Long) -> Unit,
    onShowDialog: (HomeDialog) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onMoveExercise: (Long, MoveDirection) -> Unit,
    onLogSession: (exerciseId: Long, weight: String, sets: String, reps: String) -> Unit,
    onExtendRest: () -> Unit,
    onSkipRest: () -> Unit,
) {
    val selectedDay = uiState.selectedDay

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    HomeMenu(
                        selectedDay = selectedDay,
                        onShowDialog = onShowDialog,
                        onExportBackup = onExportBackup,
                        onRestoreBackup = onRestoreBackup,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedDay != null) {
                ExtendedFloatingActionButton(
                    onClick = { onShowDialog(HomeDialog.AddExercise) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.action_add_exercise)) },
                )
            }
        },
        bottomBar = {
            RestTimerBar(
                state = uiState.restTimer,
                onExtend = onExtendRest,
                onSkip = onSkipRest,
                onDismiss = onSkipRest,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> Unit
                uiState.days.isEmpty() -> EmptyState(
                    icon = Icons.Default.FitnessCenter,
                    title = stringResource(R.string.empty_days_title),
                    message = stringResource(R.string.empty_days_message),
                    action = {
                        Button(onClick = { onShowDialog(HomeDialog.AddDay) }) {
                            Text(stringResource(R.string.action_create_first_day))
                        }
                    },
                )
                else -> {
                    DayTabs(days = uiState.days, selectedDayId = uiState.selectedDayId, onSelectDay = onSelectDay)
                    if (uiState.exercises.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.PlaylistAdd,
                            title = stringResource(R.string.empty_exercises_title),
                            message = stringResource(R.string.empty_exercises_message),
                        )
                    } else {
                        ExerciseList(
                            uiState = uiState,
                            onOpenExercise = onOpenExercise,
                            onShowDialog = onShowDialog,
                            onMoveExercise = onMoveExercise,
                            onLogSession = onLogSession,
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
    selectedDayId: Long?,
    onSelectDay: (Long) -> Unit,
) {
    val selectedIndex = days.indexOfFirst { it.id == selectedDayId }.coerceAtLeast(0)
    val tabs: @Composable () -> Unit = {
        days.forEach { day ->
            Tab(
                selected = day.id == selectedDayId,
                onClick = { onSelectDay(day.id) },
                text = { Text(day.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
    // Few days fill the width evenly; many days scroll so names stay readable.
    if (days.size <= MAX_FIXED_TABS) {
        PrimaryTabRow(selectedTabIndex = selectedIndex, containerColor = Color.Transparent, tabs = tabs)
    } else {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = Color.Transparent,
            edgePadding = 16.dp,
            tabs = tabs,
        )
    }
}

@Composable
private fun ExerciseList(
    uiState: HomeUiState,
    onOpenExercise: (Long) -> Unit,
    onShowDialog: (HomeDialog) -> Unit,
    onMoveExercise: (Long, MoveDirection) -> Unit,
    onLogSession: (exerciseId: Long, weight: String, sets: String, reps: String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                onLog = { weight, sets, reps -> onLogSession(exercise.id, weight, sets, reps) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun HomeMenu(
    selectedDay: WorkoutDay?,
    onShowDialog: (HomeDialog) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    fun open(dialog: HomeDialog) {
        expanded = false
        onShowDialog(dialog)
    }

    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_add_day)) },
            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
            onClick = { open(HomeDialog.AddDay) },
        )
        if (selectedDay != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_rename_day)) },
                leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                onClick = { open(HomeDialog.RenameDay(selectedDay)) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_delete_day)) },
                leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                onClick = { open(HomeDialog.DeleteDay(selectedDay)) },
            )
        }
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.settings_rest_timer)) },
            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
            onClick = { open(HomeDialog.RestTimer) },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.settings_theme)) },
            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
            onClick = { open(HomeDialog.Theme) },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.settings_language)) },
            leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null) },
            onClick = { open(HomeDialog.Language) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_export_backup)) },
            leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
            onClick = { expanded = false; onExportBackup() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_restore_backup)) },
            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
            onClick = { expanded = false; onRestoreBackup() },
        )
    }
}

@Composable
private fun HomeDialogs(
    dialog: HomeDialog?,
    themeMode: ThemeMode,
    restTimerSeconds: Int,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRestTimerSecondsChange: (Int) -> Unit,
    viewModel: HomeViewModel,
) {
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

        HomeDialog.Theme -> RadioOptionsDialog(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                RadioOption(ThemeMode.SYSTEM, stringResource(R.string.theme_system)),
                RadioOption(ThemeMode.LIGHT, stringResource(R.string.theme_light)),
                RadioOption(ThemeMode.DARK, stringResource(R.string.theme_dark)),
            ),
            selected = themeMode,
            onSelect = { mode ->
                viewModel.dismissDialog()
                onThemeModeChange(mode)
            },
            onDismiss = viewModel::dismissDialog,
        )

        HomeDialog.Language -> RadioOptionsDialog(
            title = stringResource(R.string.settings_language),
            options = listOf(
                RadioOption(AppLanguage.SYSTEM, stringResource(R.string.language_system)),
                RadioOption(AppLanguage.ENGLISH, stringResource(R.string.language_english)),
                RadioOption(AppLanguage.CROATIAN, stringResource(R.string.language_croatian)),
            ),
            selected = AppLanguage.current(),
            onSelect = { language ->
                viewModel.dismissDialog()
                AppLanguage.apply(language)
            },
            onDismiss = viewModel::dismissDialog,
        )

        HomeDialog.RestTimer -> RadioOptionsDialog(
            title = stringResource(R.string.settings_rest_timer),
            options = listOf(RadioOption(0, stringResource(R.string.rest_timer_off))) +
                REST_TIMER_CHOICES_SECONDS.map { seconds ->
                    RadioOption(
                        seconds,
                        if (seconds % 60 == 0) {
                            stringResource(R.string.rest_timer_minutes_format, seconds / 60)
                        } else {
                            stringResource(R.string.rest_timer_seconds_format, seconds)
                        },
                    )
                },
            selected = restTimerSeconds,
            onSelect = onRestTimerSecondsChange,
            onDismiss = viewModel::dismissDialog,
        )

        is HomeDialog.RestoreBackup -> ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_restore_backup_title),
            message = stringResource(R.string.dialog_restore_backup_message),
            confirmText = stringResource(R.string.action_restore),
            onConfirm = { viewModel.restoreBackup(dialog.location) },
            onDismiss = viewModel::dismissDialog,
        )
    }
}

private const val MAX_FIXED_TABS = 3
private const val BACKUP_MIME_TYPE = "application/json"
private val REST_TIMER_CHOICES_SECONDS = listOf(60, 90, 120, 180)
