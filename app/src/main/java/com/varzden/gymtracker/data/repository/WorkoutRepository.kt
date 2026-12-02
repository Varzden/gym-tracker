package com.varzden.gymtracker.data.repository

import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.domain.model.WorkoutDay
import kotlinx.coroutines.flow.Flow

/** Single source of truth for workout days, exercises and logged sessions. */
interface WorkoutRepository {
    fun observeDays(): Flow<List<WorkoutDay>>
    fun observeExerciseSummaries(dayId: Long): Flow<List<ExerciseSummary>>
    fun observeExercise(exerciseId: Long): Flow<Exercise?>
    fun observeSetLogs(exerciseId: Long): Flow<List<SetLog>>

    suspend fun hasAnyDays(): Boolean
    suspend fun addDay(name: String): Long
    suspend fun renameDay(dayId: Long, name: String)
    suspend fun deleteDay(dayId: Long)

    suspend fun addExercise(dayId: Long, name: String, target: String): Long
    suspend fun updateExercise(exerciseId: Long, name: String, target: String)
    suspend fun moveExercise(exerciseId: Long, direction: MoveDirection)
    suspend fun deleteExercise(exerciseId: Long)

    /**
     * Records a session. If the exercise already has an entry on the same calendar day that
     * entry is updated instead, so correcting a value never produces duplicate history rows.
     */
    suspend fun logSet(exerciseId: Long, entry: SetEntry, loggedAt: Long = System.currentTimeMillis()): Long
    suspend fun deleteSetLog(logId: Long)
}
