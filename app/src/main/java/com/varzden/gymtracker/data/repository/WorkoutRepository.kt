package com.varzden.gymtracker.data.repository

import com.varzden.gymtracker.data.backup.BackupContent
import com.varzden.gymtracker.domain.model.BodyWeight
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.ProgressOverview
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.domain.model.WorkoutDay
import kotlinx.coroutines.flow.Flow

/** Single source of truth for workout days, exercises, logged entries and body weight. */
interface WorkoutRepository {
    fun observeDays(): Flow<List<WorkoutDay>>
    fun observeExerciseSummaries(dayId: Long): Flow<List<ExerciseSummary>>
    fun observeExercise(exerciseId: Long): Flow<Exercise?>
    fun observeSetLogs(exerciseId: Long): Flow<List<SetLog>>

    /** Every exercise with its condensed history, in day order then exercise order. */
    fun observeProgress(): Flow<ProgressOverview>

    suspend fun hasAnyDays(): Boolean
    suspend fun addDay(name: String): Long
    suspend fun renameDay(dayId: Long, name: String)
    suspend fun deleteDay(dayId: Long)

    suspend fun addExercise(dayId: Long, name: String, target: String): Long
    suspend fun updateExercise(exerciseId: Long, name: String, target: String)
    suspend fun moveExercise(exerciseId: Long, direction: MoveDirection)
    suspend fun deleteExercise(exerciseId: Long)

    /**
     * Records an entry. If the exercise already has an entry on the same calendar day that
     * entry is updated instead, so correcting a value never produces duplicate history rows.
     */
    suspend fun logSet(exerciseId: Long, entry: SetEntry, loggedAt: Long = System.currentTimeMillis()): Long

    /** Changes the values of an existing entry; its date is kept. */
    suspend fun updateSetLog(logId: Long, entry: SetEntry)
    suspend fun deleteSetLog(logId: Long)

    /** Every body-weight reading, newest first. */
    fun observeBodyWeights(): Flow<List<BodyWeight>>

    /**
     * Records the body weight. A reading that already exists on the same calendar day is
     * replaced, so weighing in twice or correcting a typo never leaves two readings for one day.
     */
    suspend fun logBodyWeight(weightKg: Double, loggedAt: Long = System.currentTimeMillis()): Long

    /** Changes the value of an existing reading; its date is kept. */
    suspend fun updateBodyWeight(id: Long, weightKg: Double)
    suspend fun deleteBodyWeight(id: Long)

    /** Everything the user has entered, in a form suitable for a backup file. */
    suspend fun snapshot(): BackupContent

    /** Replaces all days, exercises, history and body-weight readings with the given snapshot, atomically. */
    suspend fun restore(content: BackupContent)
}
