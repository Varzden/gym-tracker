package com.varzden.gymtracker.domain.model

/**
 * A training day such as "Push" or "Legs". Days are shown as tabs on the home screen.
 * [lastTrainedAt] is the newest entry logged on any of the day's exercises, or null if none.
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

/** One logged entry: what was done on an exercise on one day. At most one exists per exercise per calendar day. */
data class SetLog(
    val id: Long,
    val exerciseId: Long,
    val weightKg: Double?,
    val sets: Int?,
    val reps: String,
    val loggedAt: Long,
)

/** What the home screen needs for one card: the exercise plus its most recent entry, if any. */
data class ExerciseSummary(
    val exercise: Exercise,
    val latestLog: SetLog?,
)

/** The values a user types in when logging an entry. */
data class SetEntry(
    val weightKg: Double?,
    val sets: Int?,
    val reps: String,
) {
    val isEmpty: Boolean get() = weightKg == null && sets == null && reps.isBlank()
}

/** What the user weighed on one day, in kilograms. At most one exists per calendar day. */
data class BodyWeight(
    val id: Long,
    val weightKg: Double,
    val loggedAt: Long,
)

/** One row of the progress overview: an exercise with its history condensed into a few numbers. */
data class ExerciseProgress(
    val exercise: Exercise,
    val dayName: String,
    val entryCount: Int,
    val bestWeightKg: Double?,
    val lastWeightKg: Double?,
    val lastLoggedAt: Long?,
    /** Weights of the most recent entries, oldest first, for a sparkline. */
    val recentWeights: List<Double>,
)

/** Everything the progress tab shows: one row per exercise plus the raw entry timestamps for the stats. */
data class ProgressOverview(
    val items: List<ExerciseProgress>,
    val entryTimes: List<Long>,
)

enum class MoveDirection { UP, DOWN }

/**
 * The unit weights are typed and shown in. Storage and backups are always in kilograms, so the
 * choice can change at any time without touching the log.
 */
enum class WeightUnit(private val kilograms: Double) {
    KG(1.0),
    LB(0.45359237);

    fun fromKg(weightKg: Double): Double = weightKg / kilograms

    fun toKg(value: Double): Double = value * kilograms

    companion object {
        /** `null` when nothing was chosen yet. */
        fun fromStorage(value: String?): WeightUnit? = entries.firstOrNull { it.name == value }

        /** Pounds where they are the everyday unit, kilograms everywhere else. */
        fun defaultFor(countryCode: String): WeightUnit =
            if (countryCode.uppercase() in POUND_COUNTRIES) LB else KG

        /** The United States, Liberia and Myanmar: the countries that have not gone metric. */
        private val POUND_COUNTRIES = setOf("US", "LR", "MM")
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
