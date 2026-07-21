package com.example.gymtracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val DarkBackground = Color(0xFF121212)
private val DarkSurface = Color(0xFF1E1E1E)
private val AccentLime = Color(0xFFC6FF00)
private val TextWhite = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFFA0A0A0)
private val DangerRed = Color(0xFFFF5252)

private val GymDarkColorScheme = darkColorScheme(
    primary = AccentLime,
    onPrimary = Color.Black,
    surface = DarkSurface,
    onSurface = TextWhite,
    background = DarkBackground,
    onBackground = TextWhite
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = GymDarkColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GymTrackerApp()
                }
            }
        }
    }
}

data class Exercise(
    val id: String,
    val name: String,
    val defaultTarget: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymTrackerApp() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("GymTrackerPrefs", Context.MODE_PRIVATE) }

    val defaultDay1 = listOf(
        Exercise("d1_bench", "Bench Press", "Target: 4x6-8"),
        Exercise("d1_ohp", "Overhead Press", "Target: 4x6-8"),
        Exercise("d1_incline", "Incline Bench Press", "Target: 3x8-10"),
        Exercise("d1_flys", "Lateral Raises (U širinu)", "Target: 4x12-15"),
        Exercise("d1_cable_fly", "Cable Flys", "Target: 3x12-15")
    )

    val defaultDay2 = listOf(
        Exercise("d2_pullups", "Weighted Pull-Ups", "Target: 4x6-10"),
        Exercise("d2_bb_row", "Barbell Row", "Target: 4x8"),
        Exercise("d2_tbar_row", "T-Bar Row", "Target: 4x8-10"),
        Exercise("d2_facepulls", "Face Pulls", "Target: 3x15"),
        Exercise("d2_bb_curl", "Barbell Curl", "Target: 3x10-12"),
        Exercise("d2_db_curl", "Incline Dumbbell Curl", "Target: 3x10-12"),
        Exercise("d2_pushdowns", "Cable Rope Pushdowns", "Target: 3x12-15"),
        Exercise("d2_plank", "Plank Variations", "Target: 3x1 min")
    )

    val day1Exercises = remember { mutableStateListOf<Exercise>().apply { addAll(loadExercises(sharedPrefs, "day1_list", defaultDay1)) } }
    val day2Exercises = remember { mutableStateListOf<Exercise>().apply { addAll(loadExercises(sharedPrefs, "day2_list", defaultDay2)) } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }
    var exerciseToEdit by remember { mutableStateOf<Exercise?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GYM TRACKER", fontWeight = FontWeight.Bold, color = AccentLime) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = DarkSurface,
                contentColor = AccentLime
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "Dan 1 (Push)",
                            fontSize = 16.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) AccentLime else TextMuted
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "Dan 2 (Pull)",
                            fontSize = 16.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) AccentLime else TextMuted
                        )
                    }
                )
            }

            val currentExercises = if (selectedTab == 0) day1Exercises else day2Exercises

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
            ) {
                items(currentExercises, key = { it.id }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        savedWeight = sharedPrefs.getString("${exercise.id}_weight", "") ?: "",
                        savedSets = sharedPrefs.getString("${exercise.id}_sets", "") ?: "",
                        savedReps = sharedPrefs.getString("${exercise.id}_reps", "") ?: "",
                        onSave = { weight, sets, reps ->
                            sharedPrefs.edit()
                                .putString("${exercise.id}_weight", weight)
                                .putString("${exercise.id}_sets", sets)
                                .putString("${exercise.id}_reps", reps)
                                .apply()
                        },
                        onEditClick = { exerciseToEdit = exercise },
                        onDeleteClick = { exerciseToDelete = exercise }
                    )
                }

                item {
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurface, contentColor = AccentLime),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Dodaj vježbu", tint = AccentLime)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dodaj novu vježbu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // --- POP-UP DIJALOG ZA BRISANJE ---
    exerciseToDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text("Brisanje vježbe", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Jesi li siguran da želiš izbrisati vježbu \"${exercise.name}\"?", color = TextWhite) },
            containerColor = DarkSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedTab == 0) {
                            day1Exercises.remove(exercise)
                            saveExercises(sharedPrefs, "day1_list", day1Exercises)
                        } else {
                            day2Exercises.remove(exercise)
                            saveExercises(sharedPrefs, "day2_list", day2Exercises)
                        }
                        sharedPrefs.edit()
                            .remove("${exercise.id}_weight")
                            .remove("${exercise.id}_sets")
                            .remove("${exercise.id}_reps")
                            .apply()

                        exerciseToDelete = null
                    }
                ) {
                    Text("Izbriši", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text("Otkaži", color = TextMuted)
                }
            }
        )
    }

    // --- POP-UP DIJALOG ZA UREĐIVANJE (EDIT) VJEŽBE ---
    exerciseToEdit?.let { exercise ->
        var editedName by remember(exercise) { mutableStateOf(exercise.name) }
        var editedTarget by remember(exercise) { mutableStateOf(exercise.defaultTarget) }

        AlertDialog(
            onDismissRequest = { exerciseToEdit = null },
            title = { Text("Uredi vježbu", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Naziv vježbe", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentLime,
                            unfocusedBorderColor = TextMuted,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )
                    OutlinedTextField(
                        value = editedTarget,
                        onValueChange = { editedTarget = it },
                        label = { Text("Cilj (npr. Target: 4x8)", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentLime,
                            unfocusedBorderColor = TextMuted,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )
                }
            },
            containerColor = DarkSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editedName.isNotBlank()) {
                            val formattedTarget = if (editedTarget.isBlank()) "Target: -" else if (!editedTarget.startsWith("Target:")) "Target: $editedTarget" else editedTarget
                            val updatedExercise = exercise.copy(name = editedName.trim(), defaultTarget = formattedTarget.trim())

                            if (selectedTab == 0) {
                                val index = day1Exercises.indexOfFirst { it.id == exercise.id }
                                if (index != -1) day1Exercises[index] = updatedExercise
                                saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                val index = day2Exercises.indexOfFirst { it.id == exercise.id }
                                if (index != -1) day2Exercises[index] = updatedExercise
                                saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                        }
                        exerciseToEdit = null
                    }
                ) {
                    Text("Spremi", color = AccentLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToEdit = null }) {
                    Text("Otkaži", color = TextMuted)
                }
            }
        )
    }

    // --- POP-UP DIJALOG ZA DODAVANJE NOVE VJEŽBE ---
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newTarget by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nova vježba", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Naziv vježbe", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentLime,
                            unfocusedBorderColor = TextMuted,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { newTarget = it },
                        label = { Text("Cilj (npr. Target: 4x8)", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentLime,
                            unfocusedBorderColor = TextMuted,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )
                }
            },
            containerColor = DarkSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            val id = "custom_${System.currentTimeMillis()}"
                            val formattedTarget = if (newTarget.isBlank()) "Target: -" else if (!newTarget.startsWith("Target:")) "Target: $newTarget" else newTarget
                            val newExercise = Exercise(id, newName.trim(), formattedTarget.trim())

                            if (selectedTab == 0) {
                                day1Exercises.add(newExercise)
                                saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                day2Exercises.add(newExercise)
                                saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                        }
                        showAddDialog = false
                    }
                ) {
                    Text("Dodaj", color = AccentLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Otkaži", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun ExerciseCard(
    exercise: Exercise,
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
                            contentDescription = "Uredi vježbu",
                            tint = TextMuted
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Izbriši vježbu",
                            tint = DangerRed.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Tri polja u redu: Kg | Serije | Ponavljanja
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
                    label = { Text("Kg", color = TextMuted, fontSize = 11.sp) },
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
                    label = { Text("Serije", color = TextMuted, fontSize = 11.sp) },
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
                    label = { Text("Ponavljanja", color = TextMuted, fontSize = 11.sp) },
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

private fun saveExercises(context: android.content.SharedPreferences, key: String, exercises: List<Exercise>) {
    val jsonArray = JSONArray()
    for (ex in exercises) {
        val obj = JSONObject()
        obj.put("id", ex.id)
        obj.put("name", ex.name)
        obj.put("target", ex.defaultTarget)
        jsonArray.put(obj)
    }
    context.edit().putString(key, jsonArray.toString()).apply()
}

private fun loadExercises(context: android.content.SharedPreferences, key: String, defaultList: List<Exercise>): List<Exercise> {
    val jsonString = context.getString(key, null) ?: return defaultList
    return try {
        val jsonArray = JSONArray(jsonString)
        val list = mutableListOf<Exercise>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                Exercise(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    defaultTarget = obj.getString("target")
                )
            )
        }
        if (list.isEmpty()) defaultList else list
    } catch (e: Exception) {
        defaultList
    }
}