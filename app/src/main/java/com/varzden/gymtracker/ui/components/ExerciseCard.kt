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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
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
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.util.SetEntryParser

/**
 * One exercise on the home screen: name, target, the most recent session and three fields
 * to log today's numbers. The fields are pre-filled with the last session so a repeat
 * workout is a single tap. Once today's session is saved the card switches to a "done" look.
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
    val exercise = summary.exercise
    val latest = summary.latestLog
    val isDoneToday = latest != null && isToday(latest.loggedAt)

    // Keyed on the latest log so the fields refresh whenever it is saved or edited, but survive scrolling.
    var weight by rememberSaveable(latest) {
        mutableStateOf(latest?.weightKg?.let(SetEntryParser::formatWeight).orEmpty())
    }
    var sets by rememberSaveable(latest) {
        mutableStateOf(latest?.sets?.toString().orEmpty())
    }
    var reps by rememberSaveable(latest) {
        mutableStateOf(latest?.reps.orEmpty())
    }
    val canLog = weight.isNotBlank() || sets.isNotBlank() || reps.isNotBlank()

    fun submit() {
        if (!canLog) return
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
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SessionStatus(
                        isDoneToday = isDoneToday,
                        text = when {
                            latest == null -> stringResource(R.string.no_sessions_yet)
                            isDoneToday -> stringResource(R.string.done_today_format, latest.summary(context))
                            else -> stringResource(
                                R.string.last_session_format,
                                latest.summary(context),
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
                    onValueChange = { weight = it },
                    label = stringResource(R.string.label_weight_kg),
                    placeholder = "80",
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                    modifier = fieldModifier,
                )
            }
            val setsField: @Composable (Modifier) -> Unit = { fieldModifier ->
                LogField(
                    value = sets,
                    onValueChange = { sets = it },
                    label = stringResource(R.string.label_sets),
                    placeholder = "4",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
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
                        SaveButton(isDoneToday = isDoneToday, enabled = canLog, onClick = ::submit)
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
                    SaveButton(isDoneToday = isDoneToday, enabled = canLog, onClick = ::submit)
                }
            }
        }
    }
}

@Composable
private fun SessionStatus(isDoneToday: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = Spacing.xs),
    ) {
        if (isDoneToday) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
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

/** Filled while a session is still to be logged today; tonal once it has been, since a tap then only edits it. */
@Composable
private fun SaveButton(isDoneToday: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val icon: @Composable () -> Unit = {
        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_save_session))
    }
    if (isDoneToday) {
        FilledTonalIconButton(onClick = onClick, enabled = enabled, content = icon)
    } else {
        FilledIconButton(onClick = onClick, enabled = enabled, content = icon)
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
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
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
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_exercise_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuItem(R.string.action_history, Icons.Default.History) { expanded = false; onOpen() }
            MenuItem(R.string.action_edit, Icons.Default.Edit) { expanded = false; onEdit() }
            MenuItem(R.string.action_move_up, Icons.Default.KeyboardArrowUp, enabled = canMoveUp) { expanded = false; onMoveUp() }
            MenuItem(R.string.action_move_down, Icons.Default.KeyboardArrowDown, enabled = canMoveDown) { expanded = false; onMoveDown() }
            HorizontalDivider()
            MenuItem(R.string.action_delete, Icons.Default.DeleteOutline, tint = MaterialTheme.colorScheme.error) {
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
