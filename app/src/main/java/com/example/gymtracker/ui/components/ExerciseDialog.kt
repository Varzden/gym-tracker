package com.example.gymtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymtracker.model.Exercise
import com.example.gymtracker.util.LocalLanguage
import com.example.gymtracker.util.Strings

@Composable
fun ExerciseDialog(
    exercise: Exercise? = null, // If null, it's an "Add" dialog, otherwise "Edit"
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val lang = LocalLanguage.current
    var name by remember(exercise) { mutableStateOf(exercise?.name ?: "") }
    var target by remember(exercise) { mutableStateOf(exercise?.defaultTarget ?: "") }

    val titleKey = if (exercise == null) "new_title" else "edit_title"
    val confirmKey = if (exercise == null) "add" else "save"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(titleKey, lang),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(Strings.get("exercise_name", lang), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(Strings.get("target_label", lang), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), target.trim())
                    }
                }
            ) {
                Text(
                    text = Strings.get(confirmKey, lang),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = Strings.get("cancel", lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
