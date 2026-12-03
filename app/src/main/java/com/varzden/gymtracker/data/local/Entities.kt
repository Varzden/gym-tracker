package com.varzden.gymtracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workout_days")
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
)

@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dayId")],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val name: String,
    val target: String,
    val position: Int,
)

@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("exerciseId"), Index(value = ["exerciseId", "loggedAt"])],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val weightKg: Double?,
    val sets: Int?,
    val reps: String,
    val loggedAt: Long,
)

/** One body-weight reading. The repository keeps at most one per calendar day. */
@Entity(tableName = "body_weights", indices = [Index("loggedAt")])
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weightKg: Double,
    val loggedAt: Long,
)

/** Query result row: a day plus the timestamp of the newest entry on any of its exercises. */
data class WorkoutDayWithLastTrained(
    @Embedded val day: WorkoutDayEntity,
    @ColumnInfo(name = "last_trained_at") val lastTrainedAt: Long?,
)

/** Query result row: an exercise with the name of the day it belongs to. */
data class ExerciseWithDayName(
    @Embedded val exercise: ExerciseEntity,
    @ColumnInfo(name = "day_name") val dayName: String,
)

/** Query result row: an exercise joined with its most recent set log (all log columns null when none exists). */
data class ExerciseWithLatestLog(
    @Embedded val exercise: ExerciseEntity,
    @ColumnInfo(name = "log_id") val logId: Long?,
    @ColumnInfo(name = "log_weight_kg") val logWeightKg: Double?,
    @ColumnInfo(name = "log_sets") val logSets: Int?,
    @ColumnInfo(name = "log_reps") val logReps: String?,
    @ColumnInfo(name = "log_logged_at") val logLoggedAt: Long?,
)
