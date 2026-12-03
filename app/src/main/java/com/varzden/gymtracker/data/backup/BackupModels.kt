package com.varzden.gymtracker.data.backup

import kotlinx.serialization.Serializable

/**
 * The portable form of everything the user has entered. Ids are deliberately absent: a restore
 * re-creates rows and assigns new ids, which keeps the format independent of the database.
 *
 * Version 2 added [bodyWeights]. A version 1 file has none and still restores.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val days: List<BackupDay>,
    val bodyWeights: List<BackupBodyWeight> = emptyList(),
) {
    /** What the file holds, without the envelope. */
    val content: BackupContent get() = BackupContent(days = days, bodyWeights = bodyWeights)

    companion object {
        const val FORMAT = "gym-tracker-backup"
        const val VERSION = 2

        fun of(content: BackupContent, exportedAt: Long) =
            BackupFile(exportedAt = exportedAt, days = content.days, bodyWeights = content.bodyWeights)
    }
}

/** Everything a backup carries: what the repository hands out for an export and takes back on a restore. */
data class BackupContent(
    val days: List<BackupDay>,
    val bodyWeights: List<BackupBodyWeight> = emptyList(),
)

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

@Serializable
data class BackupBodyWeight(
    val weightKg: Double,
    val loggedAt: Long,
)
