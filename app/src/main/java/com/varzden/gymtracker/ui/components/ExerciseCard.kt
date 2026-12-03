package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.util.SetEntryParser

/**
 * One exercise on the home screen: name, target, the most recent entry and three fields
 * to log today's numbers. The fields are pre-filled with the last entry so a repeat
 * workout is a single tap. Once today's entry is saved the card switches to a "done" look.
 */
@Composable
fun ExerciseCard(
    summary: ExerciseSummary,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onLog: (weight: String, sets: String, reps: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val unit = LocalWeightUnit.current
    val exercise = summary.exercise
    val latest = summary.latestLog
    val isDoneToday = latest != null && isToday(latest.loggedAt)

    // The fields start again from the latest log whenever it is saved or edited, and survive scrolling.
    // The log is part of the saved-state key as well as an input: inputs are only compared while the
    // card is on screen, so on their own a card coming back from the back stack (after an edit on the
    // exercise screen, or a change in Settings) would restore what it showed before.
    val logKey = "${exercise.id}:${latest?.id}:${latest?.weightKg}:${latest?.sets}:${latest?.reps}"
    // The weight also follows the unit. A number typed as pounds must never return under a "kg" label.
    var weight by rememberSaveable(latest, unit, key = "weight:$unit:$logKey") {
        mutableStateOf(latest?.weightKg?.let { SetEntryParser.formatWeight(it, context.displayLocale, unit) }.orEmpty())
    }
    var sets by rememberSaveable(latest, key = "sets:$logKey") {
        mutableStateOf(latest?.sets?.toString().orEmpty())
    }
    var reps by rememberSaveable(latest, key = "reps:$logKey") {
        mutableStateOf(latest?.reps.orEmpty())
    }
    // Nothing is flagged until a save was tried: an untouched, empty card is not a mistake.
    var showErrors by rememberSaveable(latest, key = "errors:$logKey") { mutableStateOf(false) }
    val validation = SetEntryParser.validate(weight, sets, reps)
    val errorText = if (showErrors) validation.errorText() else null

    fun submit() {
        if (!validation.isValid) {
            showErrors = true
            return
        }
        showErrors = false
        focusManager.clearFocus()
        onLog(weight, sets, reps)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION),
        border = if (isDoneToday) BorderStroke(DONE_BORDER_WIDTH, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(modifier = Modifier.padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.xs, bottom = Spacing.lg)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClickLabel = stringResource(R.string.cd_open_history), onClick = onOpen)
                        .padding(top = Spacing.md, end = Spacing.sm),
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (exercise.target.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.target_format, exercise.target),
                            style = MaterialTheme.typography.labelMedium,
                            // Neutral on purpose: on a card the accent colour means "done today".
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    EntryStatus(
                        isDoneToday = isDoneToday,
                        text = when {
                            latest == null -> stringResource(R.string.nothing_logged_yet)
                            isDoneToday -> stringResource(R.string.done_today_format, latest.summary(context, unit))
                            else -> stringResource(
                                R.string.last_entry_format,
                                latest.summary(context, unit),
                                relativeDay(context, latest.loggedAt),
                            )
                        },
                    )
                }
                ExerciseMenu(
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    onOpen = onOpen,
                    onEdit = onEdit,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onDelete = onDelete,
                )
            }

            Spacer(Modifier.height(Spacing.md))

            val weightField: @Composable (Modifier) -> Unit = { fieldModifier ->
                LogField(
                    value = weight,
                    onValueChange = { weight = SetEntryParser.filterWeightInput(it) },
                    label = weightUnitLabel(unit),
                    placeholder = if (unit == WeightUnit.LB) "135" else "80",
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                    isError = showErrors && (validation.weightInvalid || validation.nothingEntered),
                    modifier = fieldModifier,
                )
            }
            val setsField: @Composable (Modifier) -> Unit = { fieldModifier ->
                LogField(
                    value = sets,
                    onValueChange = { sets = SetEntryParser.filterSetsInput(it) },
                    label = stringResource(R.string.label_sets),
                    placeholder = "4",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    isError = showErrors && (validation.setsInvalid || validation.nothingEntered),
                    modifier = fieldModifier,
                )
            }
            val repsField: @Composable (Modifier) -> Unit = { fieldModifier ->
                LogField(
                    value = reps,
                    onValueChange = { reps = it },
                    label = stringResource(R.string.label_reps),
                    placeholder = "8-10",
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                    isError = showErrors && validation.nothingEntered,
                    onDone = ::submit,
                    modifier = fieldModifier,
                )
            }

            if (isTextCramped()) {
                // Large font or narrow window: two rows, so every label keeps a full line.
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.padding(end = Spacing.sm),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        weightField(Modifier.weight(1f))
                        setsField(Modifier.weight(1f))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repsField(Modifier.weight(1f))
                        SaveButton(isDoneToday = isDoneToday, onClick = ::submit)
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = Spacing.sm),
                ) {
                    weightField(Modifier.weight(1f))
                    setsField(Modifier.weight(0.85f))
                    repsField(Modifier.weight(1f))
                    SaveButton(isDoneToday = isDoneToday, onClick = ::submit)
                }
            }
            if (errorText != null) {
                FieldError(errorText, Modifier.padding(top = Spacing.sm, end = Spacing.sm))
            }
        }
    }
}

@Composable
private fun EntryStatus(isDoneToday: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = Spacing.xs),
    ) {
        if (isDoneToday) {
            Icon(
                imageVector = AppIcons.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(STATUS_ICON_SIZE),
            )
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isDoneToday) FontWeight.Medium else null,
            color = if (isDoneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Filled while an entry is still to be logged today; tonal once it has been, since a tap then only edits it.
 * Never disabled: a tap on an empty card explains what is missing instead of doing nothing.
 */
@Composable
private fun SaveButton(isDoneToday: Boolean, onClick: () -> Unit) {
    val icon: @Composable () -> Unit = {
        Icon(AppIcons.Check, contentDescription = stringResource(R.string.cd_save_entry))
    }
    if (isDoneToday) {
        FilledTonalIconButton(onClick = onClick, content = icon)
    } else {
        FilledIconButton(onClick = onClick, content = icon)
    }
}

@Composable
private fun LogField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = modifier,
    )
}

@Composable
private fun ExerciseMenu(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(AppIcons.MoreVert, contentDescription = stringResource(R.string.cd_exercise_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuItem(R.string.action_history, AppIcons.History) { expanded = false; onOpen() }
            MenuItem(R.string.action_edit, AppIcons.Edit) { expanded = false; onEdit() }
            MenuItem(R.string.action_move_up, AppIcons.ArrowUp, enabled = canMoveUp) { expanded = false; onMoveUp() }
            MenuItem(R.string.action_move_down, AppIcons.ArrowDown, enabled = canMoveDown) { expanded = false; onMoveDown() }
            HorizontalDivider()
            MenuItem(R.string.action_delete, AppIcons.Delete, tint = MaterialTheme.colorScheme.error) {
                expanded = false
                onDelete()
            }
        }
    }
}

@Composable
private fun MenuItem(
    textRes: Int,
    icon: ImageVector,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit,
) {
    val color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    DropdownMenuItem(
        text = { Text(stringResource(textRes), color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant) },
        enabled = enabled,
        onClick = onClick,
    )
}

private val CARD_ELEVATION = 1.dp
private val DONE_BORDER_WIDTH = 1.dp
private val STATUS_ICON_SIZE = 16.dp
