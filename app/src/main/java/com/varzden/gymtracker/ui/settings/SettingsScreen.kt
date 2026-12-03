package com.varzden.gymtracker.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.ThemeMode
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.ui.components.ConfirmDeleteDialog
import com.varzden.gymtracker.ui.components.RadioOption
import com.varzden.gymtracker.ui.components.RadioOptionsDialog
import com.varzden.gymtracker.ui.components.SectionHeader
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import java.time.LocalDate

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val messages = mapOf(
        SettingsEvent.BackupExported to stringResource(R.string.snackbar_backup_exported),
        SettingsEvent.BackupRestored to stringResource(R.string.snackbar_backup_restored),
        SettingsEvent.BackupFailed(BackupFailure.INVALID_FILE) to stringResource(R.string.snackbar_backup_invalid),
        SettingsEvent.BackupFailed(BackupFailure.IO) to stringResource(R.string.snackbar_backup_failed),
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
        uri?.let { viewModel.showDialog(SettingsDialog.RestoreBackup(it.toString())) }
    }
    // The countdown works without this permission; it only gates the notification on Android 13+.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    SettingsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        versionName = remember(context) { versionName(context) },
        onBack = onBack,
        onShowDialog = viewModel::showDialog,
        onExportBackup = { exportLauncher.launch("gym-tracker-backup-${LocalDate.now()}.json") },
        onRestoreBackup = { restoreLauncher.launch(arrayOf("*/*")) },
    )

    SettingsDialogs(
        dialog = uiState.dialog,
        themeMode = themeMode,
        restTimerSeconds = uiState.restTimerSeconds,
        weightUnit = uiState.weightUnit,
        onThemeModeChange = { mode ->
            viewModel.dismissDialog()
            onThemeModeChange(mode)
        },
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
private fun SettingsContent(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    versionName: String,
    onBack: () -> Unit,
    onShowDialog: (SettingsDialog) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = stringResource(R.string.cd_back))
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(stringResource(R.string.settings_section_workout), Modifier.padding(horizontal = Spacing.lg))
            SettingsRow(
                icon = AppIcons.Timer,
                title = stringResource(R.string.settings_rest_timer),
                summary = restTimerLabel(uiState.restTimerSeconds),
                onClick = { onShowDialog(SettingsDialog.RestTimer) },
            )
            SettingsRow(
                icon = AppIcons.Weight,
                title = stringResource(R.string.settings_weight_unit),
                summary = weightUnitName(uiState.weightUnit),
                onClick = { onShowDialog(SettingsDialog.Unit) },
            )

            SectionHeader(stringResource(R.string.settings_section_appearance), Modifier.padding(horizontal = Spacing.lg))
            SettingsRow(
                icon = AppIcons.Palette,
                title = stringResource(R.string.settings_theme),
                summary = themeLabel(uiState.themeMode),
                onClick = { onShowDialog(SettingsDialog.Theme) },
            )
            SettingsRow(
                icon = AppIcons.Translate,
                title = stringResource(R.string.settings_language),
                summary = languageLabel(AppLanguage.current()),
                onClick = { onShowDialog(SettingsDialog.Language) },
            )

            SectionHeader(stringResource(R.string.settings_section_data), Modifier.padding(horizontal = Spacing.lg))
            SettingsRow(
                icon = AppIcons.Upload,
                title = stringResource(R.string.action_export_backup),
                summary = stringResource(R.string.settings_export_backup_summary),
                onClick = onExportBackup,
            )
            SettingsRow(
                icon = AppIcons.Download,
                title = stringResource(R.string.action_restore_backup),
                summary = stringResource(R.string.settings_restore_backup_summary),
                onClick = onRestoreBackup,
            )

            SectionHeader(stringResource(R.string.settings_section_about), Modifier.padding(horizontal = Spacing.lg))
            SettingsRow(
                icon = AppIcons.Info,
                title = stringResource(R.string.app_name),
                summary = stringResource(R.string.about_version_format, versionName),
                onClick = null,
            )
            val uriHandler = LocalUriHandler.current
            val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
            SettingsRow(
                icon = AppIcons.Policy,
                title = stringResource(R.string.settings_privacy_policy),
                summary = stringResource(R.string.settings_privacy_policy_summary),
                // A device without a browser throws here; the row then simply does nothing.
                onClick = { runCatching { uriHandler.openUri(privacyPolicyUrl) } },
            )
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, summary: String, onClick: (() -> Unit)?) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}

@Composable
private fun SettingsDialogs(
    dialog: SettingsDialog?,
    themeMode: ThemeMode,
    restTimerSeconds: Int,
    weightUnit: WeightUnit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRestTimerSecondsChange: (Int) -> Unit,
    viewModel: SettingsViewModel,
) {
    when (dialog) {
        null -> Unit

        SettingsDialog.RestTimer -> RadioOptionsDialog(
            title = stringResource(R.string.settings_rest_timer),
            options = (listOf(0) + REST_TIMER_CHOICES_SECONDS).map { RadioOption(it, restTimerLabel(it)) },
            selected = restTimerSeconds,
            onSelect = onRestTimerSecondsChange,
            onDismiss = viewModel::dismissDialog,
        )

        SettingsDialog.Unit -> RadioOptionsDialog(
            title = stringResource(R.string.settings_weight_unit),
            options = WeightUnit.entries.map { RadioOption(it, weightUnitName(it)) },
            selected = weightUnit,
            onSelect = viewModel::setWeightUnit,
            onDismiss = viewModel::dismissDialog,
        )

        SettingsDialog.Theme -> RadioOptionsDialog(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.map { RadioOption(it, themeLabel(it)) },
            selected = themeMode,
            onSelect = onThemeModeChange,
            onDismiss = viewModel::dismissDialog,
        )

        SettingsDialog.Language -> RadioOptionsDialog(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries.map { RadioOption(it, languageLabel(it)) },
            selected = AppLanguage.current(),
            onSelect = { language ->
                viewModel.dismissDialog()
                AppLanguage.apply(language)
            },
            onDismiss = viewModel::dismissDialog,
        )

        is SettingsDialog.RestoreBackup -> ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_restore_backup_title),
            message = stringResource(R.string.dialog_restore_backup_message),
            confirmText = stringResource(R.string.action_restore),
            onConfirm = { viewModel.restoreBackup(dialog.location) },
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun restTimerLabel(seconds: Int): String = when {
    seconds <= 0 -> stringResource(R.string.rest_timer_off)
    seconds % 60 == 0 -> stringResource(R.string.rest_timer_minutes_format, seconds / 60)
    else -> stringResource(R.string.rest_timer_seconds_format, seconds)
}

@Composable
private fun weightUnitName(unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> stringResource(R.string.weight_unit_kg)
    WeightUnit.LB -> stringResource(R.string.weight_unit_lb)
}

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
}

@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
    AppLanguage.CROATIAN -> stringResource(R.string.language_croatian)
}

private fun versionName(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull()
        .orEmpty()

private const val BACKUP_MIME_TYPE = "application/json"
private val REST_TIMER_CHOICES_SECONDS = listOf(60, 90, 120, 180)
