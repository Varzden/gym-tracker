package com.varzden.gymtracker.domain

import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseProgress
import com.varzden.gymtracker.domain.model.ProgressOverview
import com.varzden.gymtracker.domain.model.SetLog

/** How many recent weights a progress row keeps for its sparkline. */
const val SPARKLINE_POINTS = 10

/**
 * Condenses every exercise's history into one [ExerciseProgress] row. [exercises] must already be
 * in display order (day, then position); [logs] may be in any order.
 */
fun aggregateProgress(exercises: List<Pair<Exercise, String>>, logs: List<SetLog>): ProgressOverview {
    val logsByExercise = logs.groupBy { it.exerciseId }
    val items = exercises.map { (exercise, dayName) ->
        val history = logsByExercise[exercise.id].orEmpty().sortedWith(compareBy({ it.loggedAt }, { it.id }))
        val weights = history.mapNotNull { it.weightKg }
        ExerciseProgress(
            exercise = exercise,
            dayName = dayName,
            sessionCount = history.size,
            bestWeightKg = weights.maxOrNull(),
            lastWeightKg = weights.lastOrNull(),
            lastLoggedAt = history.lastOrNull()?.loggedAt,
            recentWeights = weights.takeLast(SPARKLINE_POINTS),
        )
    }
    return ProgressOverview(items = items, sessionTimes = logs.map { it.loggedAt })
}
