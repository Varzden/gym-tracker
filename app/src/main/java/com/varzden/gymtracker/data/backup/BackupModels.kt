package com.varzden.gymtracker.data.backup

import kotlinx.serialization.Serializable

/**
 * The portable form of everything the user has entered. Ids are deliberately absent: a restore
 * re-creates rows and assigns new ids, which keeps the format independent of the database.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val days: List<BackupDay>,
) {
    companion object {
        const val FORMAT = "gym-tracker-backup"
        const val VERSION = 1
    }
}

@Serializable
data class BackupDay(
    val name: String,
    val exercises: List<BackupExercise> = emptyList(),
)

@Serializable
data class BackupExercise(
    val name: String,
    val target: String = "",
    val logs: List<BackupLog> = emptyList(),
)

@Serializable
data class BackupLog(
    val weightKg: Double? = null,
    val sets: Int? = null,
    val reps: String = "",
    val loggedAt: Long,
)
