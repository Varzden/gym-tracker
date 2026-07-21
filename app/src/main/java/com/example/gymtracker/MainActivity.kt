package com.example.gymtracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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

private val DarkBackground = Color(0xFF121212)
private val DarkSurface = Color(0xFF1E1E1E)
private val AccentLime = Color(0xFFC6FF00)
private val TextWhite = Color(0xFFEEEEEE)
private val TextMuted = Color(0xFFA0A0A0)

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

    val day1Exercises = listOf(
        Exercise("d1_bench", "Bench Press", "Target: 4x6-8"),
        Exercise("d1_ohp", "Overhead Press", "Target: 4x6-8"),
        Exercise("d1_incline", "Incline Bench Press", "Target: 3x8-10"),
        Exercise("d1_flys", "Lateral Raises (U širinu)", "Target: 4x12-15"),
        Exercise("d1_cable_fly", "Cable Flys", "Target: 3x12-15")
    )

    val day2Exercises = listOf(
        Exercise("d2_pullups", "Weighted Pull-Ups", "Target: 4x6-10"),
        Exercise("d2_bb_row", "Barbell Row", "Target: 4x8"),
        Exercise("d2_tbar_row", "T-Bar Row", "Target: 4x8-10"),
        Exercise("d2_facepulls", "Face Pulls", "Target: 3x15"),
        Exercise("d2_bb_curl", "Barbell Curl", "Target: 3x10-12"),
        Exercise("d2_db_curl", "Incline Dumbbell Curl", "Target: 3x10-12"),
        Exercise("d2_pushdowns", "Cable Rope Pushdowns", "Target: 3x12-15"),
        Exercise("d2_plank", "Plank Variations", "Target: 3x1 min")
    )

    var selectedTab by remember { mutableIntStateOf(0) }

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
                .imePadding() // KLJUČNO: Odguruje sadržaj prema gore kad izađe tipkovnica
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
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
            ) {
                items(currentExercises, key = { it.id }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        savedWeight = sharedPrefs.getString("${exercise.id}_weight", "") ?: "",
                        savedNotes = sharedPrefs.getString("${exercise.id}_notes", "") ?: "",
                        onSave = { weight, notes ->
                            sharedPrefs.edit()
                                .putString("${exercise.id}_weight", weight)
                                .putString("${exercise.id}_notes", notes)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ExerciseCard(
    exercise: Exercise,
    savedWeight: String,
    savedNotes: String,
    onSave: (String, String) -> Unit
) {
    var weightText by remember(savedWeight) { mutableStateOf(savedWeight) }
    var notesText by remember(savedNotes) { mutableStateOf(savedNotes) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        onSave(weightText, notesText)
                    },
                    label = { Text("Kg", color = TextMuted) },
                    placeholder = { Text("80 kg", color = TextMuted) },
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
                    value = notesText,
                    onValueChange = {
                        notesText = it
                        onSave(weightText, notesText)
                    },
                    label = { Text("Serije / Ponavljanja", color = TextMuted) },
                    placeholder = { Text("4x8", color = TextMuted) },
                    modifier = Modifier.weight(1.5f),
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