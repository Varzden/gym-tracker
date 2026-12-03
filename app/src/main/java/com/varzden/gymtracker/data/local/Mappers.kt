package com.varzden.gymtracker.data.local

import com.varzden.gymtracker.domain.model.BodyWeight
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.domain.model.WorkoutDay

fun WorkoutDayWithLastTrained.toDomain() =
    WorkoutDay(id = day.id, name = day.name, position = day.position, lastTrainedAt = lastTrainedAt)

fun ExerciseEntity.toDomain() = Exercise(id = id, dayId = dayId, name = name, target = target, position = position)

fun SetLogEntity.toDomain() = SetLog(
    id = id,
    exerciseId = exerciseId,
    weightKg = weightKg,
    sets = sets,
    reps = reps,
    loggedAt = loggedAt,
)

fun BodyWeightEntity.toDomain() = BodyWeight(id = id, weightKg = weightKg, loggedAt = loggedAt)

fun ExerciseWithLatestLog.toDomain(): ExerciseSummary {
    val latest = logId?.let { id ->
        SetLog(
            id = id,
            exerciseId = exercise.id,
            weightKg = logWeightKg,
            sets = logSets,
            reps = logReps.orEmpty(),
            loggedAt = logLoggedAt ?: 0L,
        )
    }
    return ExerciseSummary(exercise = exercise.toDomain(), latestLog = latest)
}
