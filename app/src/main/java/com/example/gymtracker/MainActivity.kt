package com.example.gymtracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.model.Exercise
import com.example.gymtracker.ui.components.ExerciseCard
import com.example.gymtracker.ui.components.ExerciseDialog
import com.example.gymtracker.ui.theme.*
import com.example.gymtracker.util.LanguageProvider
import com.example.gymtracker.util.LocalLanguage
import com.example.gymtracker.util.StorageUtils
import com.example.gymtracker.util.Strings

enum class AppTheme { SYSTEM, LIGHT, DARK }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GymTrackerApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymTrackerApp() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("GymTrackerPrefs", Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf("hr") }

    var themeMode by remember {
        mutableStateOf(
            AppTheme.valueOf(sharedPrefs.getString("app_theme", AppTheme.SYSTEM.name) ?: AppTheme.SYSTEM.name)
        )
    }

    val darkTheme = when (themeMode) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    GymTrackerTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            LanguageProvider(lang = lang) {
                val currentLang = LocalLanguage.current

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
                            title = { Text(Strings.get("app_title", currentLang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                            actions = {
                                IconButton(onClick = {
                                    themeMode = when (themeMode) {
                                        AppTheme.SYSTEM -> AppTheme.LIGHT
                                        AppTheme.LIGHT -> AppTheme.DARK
                                        AppTheme.DARK -> AppTheme.SYSTEM
                                    }
                                    sharedPrefs.edit().putString("app_theme", themeMode.name).apply()
                                }) {
                                    Icon(
                                        imageVector = when (themeMode) {
                                            AppTheme.SYSTEM -> Icons.Default.SettingsBrightness
                                            AppTheme.LIGHT -> Icons.Default.LightMode
                                            AppTheme.DARK -> Icons.Default.DarkMode
                                        },
                                        contentDescription = "Toggle Theme",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(onClick = { lang = if (lang == "hr") "en" else "hr" }) {
                                    Text(lang.uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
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
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = {
                                    Text(
                                        Strings.get("day1_tab", currentLang),
                                        fontSize = 16.sp,
                                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = {
                                    Text(
                                        Strings.get("day2_tab", currentLang),
                                        fontSize = 16.sp,
                                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = Strings.get("add_exercise", currentLang), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(Strings.get("add_exercise", currentLang), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // --- DELETE DIALOG ---
                exerciseToDelete?.let { exercise ->
                    AlertDialog(
                        onDismissRequest = { exerciseToDelete = null },
                        title = { Text(Strings.get("delete_title", currentLang), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                        text = { Text(Strings.get("delete_confirm", currentLang).format(exercise.name), color = MaterialTheme.colorScheme.onSurface) },
                        containerColor = MaterialTheme.colorScheme.surface,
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
                                Text(Strings.get("delete", currentLang), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { exerciseToDelete = null }) {
                                Text(Strings.get("cancel", currentLang), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    )
                }

                // --- EDIT DIALOG ---
                exerciseToEdit?.let { exercise ->
                    ExerciseDialog(
                        exercise = exercise,
                        onDismiss = { exerciseToEdit = null },
                        onConfirm = { name, target ->
                            val formattedTarget = if (target.isBlank()) "Target: -" else if (!target.startsWith("Target:")) "Target: $target" else target
                            val updatedExercise = exercise.copy(name = name, defaultTarget = formattedTarget)

                            if (selectedTab == 0) {
                                val index = day1Exercises.indexOfFirst { it.id == exercise.id }
                                if (index != -1) day1Exercises[index] = updatedExercise
                                StorageUtils.saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                val index = day2Exercises.indexOfFirst { it.id == exercise.id }
                                if (index != -1) day2Exercises[index] = updatedExercise
                                StorageUtils.saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                            exerciseToEdit = null
                        }
                    )
                }

                // --- ADD DIALOG ---
                if (showAddDialog) {
                    ExerciseDialog(
                        onDismiss = { showAddDialog = false },
                        onConfirm = { name, target ->
                            val id = "custom_${System.currentTimeMillis()}"
                            val formattedTarget = if (target.isBlank()) "Target: -" else if (!target.startsWith("Target:")) "Target: $target" else target
                            val newExercise = Exercise(id, name, formattedTarget)

                            if (selectedTab == 0) {
                                day1Exercises.add(newExercise)
                                StorageUtils.saveExercises(sharedPrefs, "day1_list", day1Exercises)
                            } else {
                                day2Exercises.add(newExercise)
                                StorageUtils.saveExercises(sharedPrefs, "day2_list", day2Exercises)
                            }
                            showAddDialog = false
                        }
                    )
                }
            }
        }
    }
}
