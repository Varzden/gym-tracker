package com.example.gymtracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.model.Exercise
import com.example.gymtracker.util.Strings

private val DarkSurface = Color(0xFF1E1E1E)
private val AccentLime = Color(0xFFC6FF00)
private val TextWhite = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFFA0A0A0)
private val DangerRed = Color(0xFFFF5252)

@Composable
fun ExerciseCard(
    exercise: Exercise,
    lang: String,
    savedWeight: String,
    savedSets: String,
    savedReps: String,
    onSave: (String, String, String) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var weightText by remember(savedWeight) { mutableStateOf(savedWeight) }
    var setsText by remember(savedSets) { mutableStateOf(savedSets) }
    var repsText by remember(savedReps) { mutableStateOf(savedReps) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = exercise.defaultTarget,
                        fontSize = 12.sp,
                        color = AccentLime,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = Strings.get("edit_title", lang),
                            tint = TextMuted
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = Strings.get("delete_title", lang),
                            tint = DangerRed.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        onSave(weightText, setsText, repsText)
                    },
                    label = { Text(Strings.get("kg", lang), color = TextMuted, fontSize = 11.sp) },
                    placeholder = { Text("80", color = TextMuted, fontSize = 12.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLime,
                        unfocusedBorderColor = TextMuted.copy(alpha = 0.5f),
                        focusedLabelColor = AccentLime,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )

                OutlinedTextField(
                    value = setsText,
                    onValueChange = {
                        setsText = it
                        onSave(weightText, setsText, repsText)
                    },
                    label = { Text(Strings.get("sets", lang), color = TextMuted, fontSize = 11.sp) },
                    placeholder = { Text("4", color = TextMuted, fontSize = 12.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLime,
                        unfocusedBorderColor = TextMuted.copy(alpha = 0.5f),
                        focusedLabelColor = AccentLime,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )

                OutlinedTextField(
                    value = repsText,
                    onValueChange = {
                        repsText = it
                        onSave(weightText, setsText, repsText)
                    },
                    label = { Text(Strings.get("reps", lang), color = TextMuted, fontSize = 11.sp) },
                    placeholder = { Text("8-10", color = TextMuted, fontSize = 12.sp) },
                    modifier = Modifier.weight(1.3f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLime,
                        unfocusedBorderColor = TextMuted.copy(alpha = 0.5f),
                        focusedLabelColor = AccentLime,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )
            }
        }
    }
}
