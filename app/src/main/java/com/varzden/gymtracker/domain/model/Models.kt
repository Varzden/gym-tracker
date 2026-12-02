package com.varzden.gymtracker.domain.model

/**
 * A training day such as "Push" or "Legs". Days are shown as tabs on the home screen.
 * [lastTrainedAt] is the newest session logged on any of the day's exercises, or null if none.
 */
data class WorkoutDay(
    val id: Long,
    val name: String,
    val position: Int,
    val lastTrainedAt: Long? = null,
)

/** An exercise that belongs to one [WorkoutDay]. [target] is free text such as "4x8-10". */
data class Exercise(
    val id: Long,
    val dayId: Long,
    val name: String,
    val target: String,
    val position: Int,
)

/** One logged training session for an exercise. At most one entry exists per exercise per calendar day. */
data class SetLog(
    val id: Long,
    val exerciseId: Long,
    val weightKg: Double?,
    val sets: Int?,
    val reps: String,
    val loggedAt: Long,
)

/** What the home screen needs for one card: the exercise plus its most recent session, if any. */
data class ExerciseSummary(
    val exercise: Exercise,
    val latestLog: SetLog?,
)

/** The values a user types in when logging a session. */
data class SetEntry(
    val weightKg: Double?,
    val sets: Int?,
    val reps: String,
) {
    val isEmpty: Boolean get() = weightKg == null && sets == null && reps.isBlank()
}

/** One row of the progress overview: an exercise with its history condensed into a few numbers. */
data class ExerciseProgress(
    val exercise: Exercise,
    val dayName: String,
    val sessionCount: Int,
    val bestWeightKg: Double?,
    val lastWeightKg: Double?,
    val lastLoggedAt: Long?,
    /** Weights of the most recent sessions, oldest first, for a sparkline. */
    val recentWeights: List<Double>,
)

/** Everything the progress tab shows: one row per exercise plus the raw session timestamps for the stats. */
data class ProgressOverview(
    val items: List<ExerciseProgress>,
    val sessionTimes: List<Long>,
)

enum class MoveDirection { UP, DOWN }

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
