package com.varzden.gymtracker.data.repository

import androidx.room.withTransaction
import com.varzden.gymtracker.data.backup.BackupBodyWeight
import com.varzden.gymtracker.data.backup.BackupContent
import com.varzden.gymtracker.data.backup.BackupDay
import com.varzden.gymtracker.data.backup.BackupExercise
import com.varzden.gymtracker.data.backup.BackupLog
import com.varzden.gymtracker.data.local.BodyWeightEntity
import com.varzden.gymtracker.data.local.ExerciseEntity
import com.varzden.gymtracker.data.local.GymTrackerDatabase
import com.varzden.gymtracker.data.local.SetLogEntity
import com.varzden.gymtracker.data.local.WorkoutDayEntity
import com.varzden.gymtracker.data.local.toDomain
import com.varzden.gymtracker.domain.model.BodyWeight
import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.ExerciseSummary
import com.varzden.gymtracker.domain.model.MoveDirection
import com.varzden.gymtracker.domain.model.ProgressOverview
import com.varzden.gymtracker.domain.aggregateProgress
import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.domain.model.WorkoutDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

class OfflineWorkoutRepository(
    private val database: GymTrackerDatabase,
    private val zoneId: () -> ZoneId = { ZoneId.systemDefault() },
) : WorkoutRepository {

    private val dayDao get() = database.workoutDayDao()
    private val exerciseDao get() = database.exerciseDao()
    private val setLogDao get() = database.setLogDao()
    private val bodyWeightDao get() = database.bodyWeightDao()

    override fun observeDays(): Flow<List<WorkoutDay>> =
        dayDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeExerciseSummaries(dayId: Long): Flow<List<ExerciseSummary>> =
        exerciseDao.observeWithLatestLog(dayId).map { rows -> rows.map { it.toDomain() } }

    override fun observeExercise(exerciseId: Long): Flow<Exercise?> =
        exerciseDao.observeById(exerciseId).map { it?.toDomain() }

    override fun observeSetLogs(exerciseId: Long): Flow<List<SetLog>> =
        setLogDao.observeForExercise(exerciseId).map { rows -> rows.map { it.toDomain() } }

    override fun observeProgress(): Flow<ProgressOverview> =
        combine(exerciseDao.observeAllWithDay(), setLogDao.observeAll()) { exercises, logs ->
            aggregateProgress(
                exercises = exercises.map { it.exercise.toDomain() to it.dayName },
                logs = logs.map { it.toDomain() },
            )
        }

    override suspend fun hasAnyDays(): Boolean = dayDao.count() > 0

    override suspend fun addDay(name: String): Long = database.withTransaction {
        dayDao.insert(WorkoutDayEntity(name = name.trim(), position = dayDao.maxPosition() + 1))
    }

    override suspend fun renameDay(dayId: Long, name: String) = dayDao.rename(dayId, name.trim())

    override suspend fun deleteDay(dayId: Long) = dayDao.deleteById(dayId)

    override suspend fun addExercise(dayId: Long, name: String, target: String): Long = database.withTransaction {
        exerciseDao.insert(
            ExerciseEntity(
                dayId = dayId,
                name = name.trim(),
                target = target.trim(),
                position = exerciseDao.maxPosition(dayId) + 1,
            ),
        )
    }

    override suspend fun updateExercise(exerciseId: Long, name: String, target: String) {
        val existing = exerciseDao.getById(exerciseId) ?: return
        exerciseDao.update(existing.copy(name = name.trim(), target = target.trim()))
    }

    override suspend fun moveExercise(exerciseId: Long, direction: MoveDirection) = database.withTransaction {
        val exercise = exerciseDao.getById(exerciseId) ?: return@withTransaction
        val ordered = exerciseDao.getForDay(exercise.dayId).toMutableList()
        val index = ordered.indexOfFirst { it.id == exerciseId }
        val target = index + if (direction == MoveDirection.UP) -1 else 1
        if (index == -1 || target !in ordered.indices) return@withTransaction
        ordered[index] = ordered[target].also { ordered[target] = ordered[index] }
        exerciseDao.updateAll(ordered.mapIndexed { i, entity -> entity.copy(position = i) })
    }

    override suspend fun deleteExercise(exerciseId: Long) = exerciseDao.deleteById(exerciseId)

    /** The calendar day [timeMillis] falls on, as the first millisecond of it and of the day after. */
    private fun dayBounds(timeMillis: Long): Pair<Long, Long> {
        val zone = zoneId()
        val day = Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate()
        return day.atStartOfDay(zone).toInstant().toEpochMilli() to
            day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    override suspend fun logSet(exerciseId: Long, entry: SetEntry, loggedAt: Long): Long = database.withTransaction {
        val (dayStart, nextDayStart) = dayBounds(loggedAt)

        val existing = setLogDao.getLatestBetween(exerciseId, dayStart, nextDayStart)
        if (existing != null) {
            setLogDao.update(
                existing.copy(weightKg = entry.weightKg, sets = entry.sets, reps = entry.reps.trim(), loggedAt = loggedAt),
            )
            existing.id
        } else {
            setLogDao.insert(
                SetLogEntity(
                    exerciseId = exerciseId,
                    weightKg = entry.weightKg,
                    sets = entry.sets,
                    reps = entry.reps.trim(),
                    loggedAt = loggedAt,
                ),
            )
        }
    }

    override suspend fun updateSetLog(logId: Long, entry: SetEntry) {
        val existing = setLogDao.getById(logId) ?: return
        setLogDao.update(existing.copy(weightKg = entry.weightKg, sets = entry.sets, reps = entry.reps.trim()))
    }

    override suspend fun deleteSetLog(logId: Long) = setLogDao.deleteById(logId)

    override fun observeBodyWeights(): Flow<List<BodyWeight>> =
        bodyWeightDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun logBodyWeight(weightKg: Double, loggedAt: Long): Long = database.withTransaction {
        val (dayStart, nextDayStart) = dayBounds(loggedAt)
        val existing = bodyWeightDao.getLatestBetween(dayStart, nextDayStart)
        if (existing != null) {
            bodyWeightDao.update(existing.copy(weightKg = weightKg, loggedAt = loggedAt))
            existing.id
        } else {
            bodyWeightDao.insert(BodyWeightEntity(weightKg = weightKg, loggedAt = loggedAt))
        }
    }

    override suspend fun updateBodyWeight(id: Long, weightKg: Double) {
        val existing = bodyWeightDao.getById(id) ?: return
        bodyWeightDao.update(existing.copy(weightKg = weightKg))
    }

    override suspend fun deleteBodyWeight(id: Long) = bodyWeightDao.deleteById(id)

    override suspend fun snapshot(): BackupContent = database.withTransaction {
        val exercisesByDay = exerciseDao.getAll().groupBy { it.dayId }
        val logsByExercise = setLogDao.getAll().groupBy { it.exerciseId }
        val days = dayDao.getAll().map { day ->
            BackupDay(
                name = day.name,
                exercises = exercisesByDay[day.id].orEmpty().map { exercise ->
                    BackupExercise(
                        name = exercise.name,
                        target = exercise.target,
                        logs = logsByExercise[exercise.id].orEmpty().map { log ->
                            BackupLog(weightKg = log.weightKg, sets = log.sets, reps = log.reps, loggedAt = log.loggedAt)
                        },
                    )
                },
            )
        }
        BackupContent(
            days = days,
            bodyWeights = bodyWeightDao.getAll().map { BackupBodyWeight(weightKg = it.weightKg, loggedAt = it.loggedAt) },
        )
    }

    override suspend fun restore(content: BackupContent) = database.withTransaction {
        dayDao.deleteAll()
        bodyWeightDao.deleteAll()
        bodyWeightDao.insertAll(
            content.bodyWeights.map { BodyWeightEntity(weightKg = it.weightKg, loggedAt = it.loggedAt) },
        )
        content.days.forEachIndexed { dayIndex, day ->
            val dayId = dayDao.insert(WorkoutDayEntity(name = day.name.trim(), position = dayIndex))
            day.exercises.forEachIndexed { exerciseIndex, exercise ->
                val exerciseId = exerciseDao.insert(
                    ExerciseEntity(
                        dayId = dayId,
                        name = exercise.name.trim(),
                        target = exercise.target.trim(),
                        position = exerciseIndex,
                    ),
                )
                setLogDao.insertAll(
                    exercise.logs.map { log ->
                        SetLogEntity(
                            exerciseId = exerciseId,
                            weightKg = log.weightKg,
                            sets = log.sets,
                            reps = log.reps.trim(),
                            loggedAt = log.loggedAt,
                        )
                    },
                )
            }
        }
    }
}
