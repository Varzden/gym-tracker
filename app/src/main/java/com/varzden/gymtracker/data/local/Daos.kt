package com.varzden.gymtracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDayDao {
    @Query("SELECT * FROM workout_days ORDER BY position ASC, id ASC")
    fun observeAll(): Flow<List<WorkoutDayEntity>>

    @Query("SELECT COUNT(*) FROM workout_days")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM workout_days")
    suspend fun maxPosition(): Int

    @Insert
    suspend fun insert(day: WorkoutDayEntity): Long

    @Query("UPDATE workout_days SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM workout_days WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ExerciseDao {
    @Query(
        """
        SELECT e.*,
               l.id AS log_id,
               l.weightKg AS log_weight_kg,
               l.sets AS log_sets,
               l.reps AS log_reps,
               l.loggedAt AS log_logged_at
        FROM exercises AS e
        LEFT JOIN set_logs AS l ON l.id = (
            SELECT id FROM set_logs
            WHERE exerciseId = e.id
            ORDER BY loggedAt DESC, id DESC
            LIMIT 1
        )
        WHERE e.dayId = :dayId
        ORDER BY e.position ASC, e.id ASC
        """,
    )
    fun observeWithLatestLog(dayId: Long): Flow<List<ExerciseWithLatestLog>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE dayId = :dayId ORDER BY position ASC, id ASC")
    suspend fun getForDay(dayId: Long): List<ExerciseEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM exercises WHERE dayId = :dayId")
    suspend fun maxPosition(dayId: Long): Int

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Update
    suspend fun updateAll(exercises: List<ExerciseEntity>)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SetLogDao {
    @Query("SELECT * FROM set_logs WHERE exerciseId = :exerciseId ORDER BY loggedAt DESC, id DESC")
    fun observeForExercise(exerciseId: Long): Flow<List<SetLogEntity>>

    @Query(
        """
        SELECT * FROM set_logs
        WHERE exerciseId = :exerciseId AND loggedAt >= :fromInclusive AND loggedAt < :toExclusive
        ORDER BY loggedAt DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun getLatestBetween(exerciseId: Long, fromInclusive: Long, toExclusive: Long): SetLogEntity?

    @Insert
    suspend fun insert(log: SetLogEntity): Long

    @Update
    suspend fun update(log: SetLogEntity)

    @Query("DELETE FROM set_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
