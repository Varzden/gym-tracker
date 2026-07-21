package com.example.gymtracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.model.Exercise
import com.example.gymtracker.ui.components.ExerciseCard
import com.example.gymtracker.util.StorageUtils
import com.example.gymtracker.util.Strings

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymTrackerApp() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("GymTrackerPrefs", Context.MODE_PRIVATE) }

    var lang by remember { mutableStateOf("hr") }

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

    val day1Exercises = remember { mutableStateListOf<Exercise>().apply { addAll(StorageUtils.loadExercises(sharedPrefs, "day1_list", defaultDay1)) } }
    val day2Exercises = remember { mutableStateListOf<Exercise>().apply { addAll(StorageUtils.loadExercises(sharedPrefs, "day2_list", defaultDay2)) } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }
    var exerciseToEdit by remember { mutableStateOf<Exercise?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Strings.get("app_title", lang), fontWeight = FontWeight.Bold, color = AccentLime) },
                actions = {
                    TextButton(onClick = { lang = if (lang == "hr") "en" else "hr" }) {
                        Text(lang.uppercase(), color = AccentLime, fontWeight = FontWeight.Bold)
                    }
                },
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
                            Strings.get("day1_tab", lang),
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
                            Strings.get("day2_tab", lang),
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
                        lang = lang,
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
                        Icon(Icons.Default.Add, contentDescription = Strings.get("add_exercise", lang), tint = AccentLime)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(Strings.get("add_exercise", lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // --- DELETE DIALOG ---
    exerciseToDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text(Strings.get("delete_title", lang), color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text(Strings.get("delete_confirm", lang).format(exercise.name), color = TextWhite) },
            containerColor = DarkSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedTab == 0) {
                            day1Exercises.remove(exercise)
                            StorageUtils.saveExercises(sharedPrefs, "day1_list", day1Exercises)
                        } else {
                            day2Exercises.remove(exercise)
                            StorageUtils.saveExercises(sharedPrefs, "day2_list", day2Exercises)
                        }
                        sharedPrefs.edit()
                            .remove("${exercise.id}_weight")
                            .remove("${exercise.id}_sets")
                            .remove("${exercise.id}_reps")
                            .apply()

                        exerciseToDelete = null
                    }
                ) {
                    Text(Strings.get("delete", lang), color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text(Strings.get("cancel", lang), color = TextMuted)
                }
            }
        )
    }

    // --- EDIT DIALOG ---
    exerciseToEdit?.let { exercise ->
        var editedName by remember(exercise) { mutableStateOf(exercise.name) }
        var editedTarget by remember(exercise) { mutableStateOf(exercise.defaultTarget) }

        AlertDialog(
            onDismissRequest = { exerciseToEdit = null },
            title = { Text(Strings.get("edit_title", lang), color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text(Strings.get("exercise_name", lang), color = TextMuted) },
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
                        label = { Text(Strings.get("target_label", lang), color = TextMuted) },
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
                                StorageUtils.saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                val index = day2Exercises.indexOfFirst { it.id == exercise.id }
                                if (index != -1) day2Exercises[index] = updatedExercise
                                StorageUtils.saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                        }
                        exerciseToEdit = null
                    }
                ) {
                    Text(Strings.get("save", lang), color = AccentLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToEdit = null }) {
                    Text(Strings.get("cancel", lang), color = TextMuted)
                }
            }
        )
    }

    // --- ADD DIALOG ---
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newTarget by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(Strings.get("new_title", lang), color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(Strings.get("exercise_name", lang), color = TextMuted) },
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
                        label = { Text(Strings.get("target_label", lang), color = TextMuted) },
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
                                StorageUtils.saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                day2Exercises.add(newExercise)
                                StorageUtils.saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                        }
                        showAddDialog = false
                    }
                ) {
                    Text(Strings.get("add", lang), color = AccentLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(Strings.get("cancel", lang), color = TextMuted)
                }
            }
        )
    }
}
