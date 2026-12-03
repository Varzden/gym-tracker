package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.varzden.gymtracker.R
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.util.SetEntryParser

/**
 * Single-field dialog used for adding and renaming workout days. The confirm button stays
 * enabled; confirming without a name says what is missing under the field.
 */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialValue: String = "",
    placeholder: String? = null,
) {
    var value by rememberSaveable { mutableStateOf(initialValue) }
    var showError by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val nameMissing = showError && value.isBlank()

    fun confirm() {
        if (value.isBlank()) showError = true else onConfirm(value.trim())
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = placeholder?.let { { Text(it) } },
                isError = nameMissing,
                supportingText = nameRequiredText(nameMissing),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { confirm() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        confirmButton = {
            TextButton(onClick = ::confirm) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Name + target dialog used for both creating and editing an exercise. */
@Composable
fun ExerciseDialog(
    title: String,
    confirmText: String,
    onConfirm: (name: String, target: String) -> Unit,
    onDismiss: () -> Unit,
    initialName: String = "",
    initialTarget: String = "",
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var target by rememberSaveable { mutableStateOf(initialTarget) }
    var showError by rememberSaveable { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val nameMissing = showError && name.isBlank()

    fun confirm() {
        if (name.isBlank()) showError = true else onConfirm(name.trim(), target.trim())
    }

    LaunchedEffect(Unit) { nameFocus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_exercise_name)) },
                    isError = nameMissing,
                    supportingText = nameRequiredText(nameMissing),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocus),
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(stringResource(R.string.label_target)) },
                    placeholder = { Text(stringResource(R.string.hint_target)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::confirm) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Weight / sets / reps fields for editing one logged entry. */
@Composable
fun SetEntryDialog(
    title: String,
    subtitle: String,
    initialWeight: String,
    initialSets: String,
    initialReps: String,
    onConfirm: (weight: String, sets: String, reps: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var weight by rememberSaveable { mutableStateOf(initialWeight) }
    var sets by rememberSaveable { mutableStateOf(initialSets) }
    var reps by rememberSaveable { mutableStateOf(initialReps) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val weightFocus = remember { FocusRequester() }
    val validation = SetEntryParser.validate(weight, sets, reps)
    val errorText = if (showErrors) validation.errorText() else null

    fun confirm() {
        if (validation.isValid) onConfirm(weight, sets, reps) else showErrors = true
    }

    LaunchedEffect(Unit) { weightFocus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val weightField: @Composable (Modifier) -> Unit = { fieldModifier ->
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = SetEntryParser.filterWeightInput(it) },
                        label = { Text(weightUnitLabel()) },
                        isError = showErrors && (validation.weightInvalid || validation.nothingEntered),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = fieldModifier.focusRequester(weightFocus),
                    )
                }
                val setsField: @Composable (Modifier) -> Unit = { fieldModifier ->
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = SetEntryParser.filterSetsInput(it) },
                        label = { Text(stringResource(R.string.label_sets)) },
                        isError = showErrors && (validation.setsInvalid || validation.nothingEntered),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = fieldModifier,
                    )
                }
                val repsField: @Composable (Modifier) -> Unit = { fieldModifier ->
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it },
                        label = { Text(stringResource(R.string.label_reps)) },
                        isError = showErrors && validation.nothingEntered,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { confirm() }),
                        modifier = fieldModifier,
                    )
                }
                if (isTextCramped()) {
                    weightField(Modifier.fillMaxWidth())
                    setsField(Modifier.fillMaxWidth())
                    repsField(Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        weightField(Modifier.weight(1f))
                        setsField(Modifier.weight(0.85f))
                        repsField(Modifier.weight(1f))
                    }
                }
                if (errorText != null) FieldError(errorText)
            }
        },
        confirmButton = {
            TextButton(onClick = ::confirm) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** A single weight field, in the user's unit: logs the body weight or corrects a reading. */
@Composable
fun WeightInputDialog(
    title: String,
    subtitle: String,
    initialWeight: String,
    onConfirm: (weight: String) -> Unit,
    onDismiss: () -> Unit,
    placeholder: String? = null,
) {
    var weight by rememberSaveable { mutableStateOf(initialWeight) }
    var showError by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val weightInvalid = showError && SetEntryParser.parseWeight(weight) == null

    fun confirm() {
        if (SetEntryParser.parseWeight(weight) == null) showError = true else onConfirm(weight)
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = SetEntryParser.filterWeightInput(it) },
                    label = { Text(weightUnitLabel()) },
                    placeholder = placeholder?.let { { Text(it) } },
                    isError = weightInvalid,
                    supportingText = if (weightInvalid) {
                        { FieldError(stringResource(R.string.error_weight_invalid)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::confirm) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** The line under a name field once a save was tried without a name; nothing before that. */
@Composable
private fun nameRequiredText(show: Boolean): (@Composable () -> Unit)? =
    if (show) {
        { FieldError(stringResource(R.string.error_name_required)) }
    } else {
        null
    }

/** Destructive confirmation; the confirm button is rendered in the error color. */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.action_delete),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

data class RadioOption<T>(val value: T, val label: String)

/**
 * A list of radio buttons; selecting one applies immediately and closes the dialog.
 * The list scrolls, so every option stays reachable at a large font size on a small phone.
 */
@Composable
fun <T> RadioOptionsDialog(
    title: String,
    options: List<RadioOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(option.value) },
                            )
                            .padding(vertical = Spacing.md),
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Spacing.md),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
