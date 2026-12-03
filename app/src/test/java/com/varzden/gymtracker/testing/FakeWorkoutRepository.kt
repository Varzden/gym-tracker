package com.varzden.gymtracker.testing

import com.varzden.gymtracker.data.backup.BackupBodyWeight
import com.varzden.gymtracker.data.backup.BackupContent
import com.varzden.gymtracker.data.backup.BackupDay
import com.varzden.gymtracker.data.backup.BackupExercise
import com.varzden.gymtracker.data.backup.BackupLog
import com.varzden.gymtracker.data.repository.WorkoutRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [WorkoutRepository] with the same semantics as the Room implementation. */
class FakeWorkoutRepository : WorkoutRepository {

    private val days = MutableStateFlow<List<WorkoutDay>>(emptyList())
    private val exercises = MutableStateFlow<List<Exercise>>(emptyList())
    private val logs = MutableStateFlow<List<SetLog>>(emptyList())
    private val bodyWeights = MutableStateFlow<List<BodyWeight>>(emptyList())
    private var nextId = 1L

    val currentDays: List<WorkoutDay> get() = days.value.sortedBy { it.position }
    val currentExercises: List<Exercise> get() = exercises.value
    val currentLogs: List<SetLog> get() = logs.value

    /** Newest first, as the repository hands them out. */
    val currentBodyWeights: List<BodyWeight> get() = bodyWeights.value.sortedByDescending { it.loggedAt }

    override fun observeDays(): Flow<List<WorkoutDay>> =
        combine(days, exercises, logs) { dayList, exerciseList, logList ->
            dayList.sortedBy { it.position }.map { day ->
                val exerciseIds = exerciseList.filter { it.dayId == day.id }.map { it.id }.toSet()
                day.copy(lastTrainedAt = logList.filter { it.exerciseId in exerciseIds }.maxOfOrNull { it.loggedAt })
            }
        }

    override fun observeExerciseSummaries(dayId: Long): Flow<List<ExerciseSummary>> =
        combine(exercises, logs) { exerciseList, logList ->
            exerciseList
                .filter { it.dayId == dayId }
                .sortedBy { it.position }
                .map { exercise ->
                    ExerciseSummary(exercise, logList.filter { it.exerciseId == exercise.id }.maxByOrNull { it.loggedAt })
                }
        }

    override fun observeExercise(exerciseId: Long): Flow<Exercise?> =
        exercises.map { list -> list.firstOrNull { it.id == exerciseId } }

    override fun observeSetLogs(exerciseId: Long): Flow<List<SetLog>> =
        logs.map { list -> list.filter { it.exerciseId == exerciseId }.sortedByDescending { it.loggedAt } }

    override fun observeProgress(): Flow<ProgressOverview> =
        combine(days, exercises, logs) { dayList, exerciseList, logList ->
            val dayById = dayList.associateBy { it.id }
            val ordered = exerciseList
                .filter { it.dayId in dayById }
                .sortedWith(compareBy({ dayById.getValue(it.dayId).position }, { it.position }))
            aggregateProgress(ordered.map { it to dayById.getValue(it.dayId).name }, logList)
        }

    override suspend fun hasAnyDays(): Boolean = days.value.isNotEmpty()

    override suspend fun addDay(name: String): Long {
        val id = nextId++
        days.update { it + WorkoutDay(id = id, name = name.trim(), position = it.size) }
        return id
    }

    override suspend fun renameDay(dayId: Long, name: String) {
        days.update { list -> list.map { if (it.id == dayId) it.copy(name = name.trim()) else it } }
    }

    override suspend fun deleteDay(dayId: Long) {
        val removedExercises = exercises.value.filter { it.dayId == dayId }.map { it.id }.toSet()
        days.update { list -> list.filter { it.id != dayId } }
        exercises.update { list -> list.filter { it.dayId != dayId } }
        logs.update { list -> list.filter { it.exerciseId !in removedExercises } }
    }

    override suspend fun addExercise(dayId: Long, name: String, target: String): Long {
        val id = nextId++
        exercises.update { list ->
            list + Exercise(id = id, dayId = dayId, name = name.trim(), target = target.trim(), position = list.count { it.dayId == dayId })
        }
        return id
    }

    override suspend fun updateExercise(exerciseId: Long, name: String, target: String) {
        exercises.update { list ->
            list.map { if (it.id == exerciseId) it.copy(name = name.trim(), target = target.trim()) else it }
        }
    }

    override suspend fun moveExercise(exerciseId: Long, direction: MoveDirection) {
        val exercise = exercises.value.firstOrNull { it.id == exerciseId } ?: return
        val ordered = exercises.value.filter { it.dayId == exercise.dayId }.sortedBy { it.position }.toMutableList()
        val index = ordered.indexOfFirst { it.id == exerciseId }
        val target = index + if (direction == MoveDirection.UP) -1 else 1
        if (target !in ordered.indices) return
        ordered[index] = ordered[target].also { ordered[target] = ordered[index] }
        val reindexed = ordered.mapIndexed { i, e -> e.copy(position = i) }.associateBy { it.id }
        exercises.update { list -> list.map { reindexed[it.id] ?: it } }
    }

    override suspend fun deleteExercise(exerciseId: Long) {
        exercises.update { list -> list.filter { it.id != exerciseId } }
        logs.update { list -> list.filter { it.exerciseId != exerciseId } }
    }

    override suspend fun logSet(exerciseId: Long, entry: SetEntry, loggedAt: Long): Long {
        val id = nextId++
        logs.update { it + SetLog(id, exerciseId, entry.weightKg, entry.sets, entry.reps.trim(), loggedAt) }
        return id
    }

    override suspend fun updateSetLog(logId: Long, entry: SetEntry) {
        logs.update { list ->
            list.map { if (it.id == logId) it.copy(weightKg = entry.weightKg, sets = entry.sets, reps = entry.reps.trim()) else it }
        }
    }

    override suspend fun deleteSetLog(logId: Long) {
        logs.update { list -> list.filter { it.id != logId } }
    }

    override fun observeBodyWeights(): Flow<List<BodyWeight>> =
        bodyWeights.map { list -> list.sortedByDescending { it.loggedAt } }

    /** One reading per calendar day, counted in UTC: the tests run on fixed clocks in that zone. */
    override suspend fun logBodyWeight(weightKg: Double, loggedAt: Long): Long {
        val sameDay = bodyWeights.value.firstOrNull { it.loggedAt / DAY_MILLIS == loggedAt / DAY_MILLIS }
        if (sameDay != null) {
            bodyWeights.update { list ->
                list.map { if (it.id == sameDay.id) it.copy(weightKg = weightKg, loggedAt = loggedAt) else it }
            }
            return sameDay.id
        }
        val id = nextId++
        bodyWeights.update { it + BodyWeight(id, weightKg, loggedAt) }
        return id
    }

    override suspend fun updateBodyWeight(id: Long, weightKg: Double) {
        bodyWeights.update { list -> list.map { if (it.id == id) it.copy(weightKg = weightKg) else it } }
    }

    override suspend fun deleteBodyWeight(id: Long) {
        bodyWeights.update { list -> list.filter { it.id != id } }
    }

    override suspend fun snapshot(): BackupContent = BackupContent(
        days = snapshotDays(),
        bodyWeights = bodyWeights.value.sortedBy { it.loggedAt }.map { BackupBodyWeight(it.weightKg, it.loggedAt) },
    )

    private fun snapshotDays(): List<BackupDay> = currentDays.map { day ->
        BackupDay(
            name = day.name,
            exercises = exercises.value.filter { it.dayId == day.id }.sortedBy { it.position }.map { exercise ->
                BackupExercise(
                    name = exercise.name,
                    target = exercise.target,
                    logs = logs.value.filter { it.exerciseId == exercise.id }.sortedBy { it.loggedAt }.map { log ->
                        BackupLog(log.weightKg, log.sets, log.reps, log.loggedAt)
                    },
                )
            },
        )
    }

    override suspend fun restore(content: BackupContent) {
        days.value = emptyList()
        exercises.value = emptyList()
        logs.value = emptyList()
        bodyWeights.value = content.bodyWeights.map { BodyWeight(nextId++, it.weightKg, it.loggedAt) }
        content.days.forEach { day ->
            val dayId = addDay(day.name)
            day.exercises.forEach { exercise ->
                val exerciseId = addExercise(dayId, exercise.name, exercise.target)
                exercise.logs.forEach { log -> logSet(exerciseId, SetEntry(log.weightKg, log.sets, log.reps), log.loggedAt) }
            }
        }
    }

    private companion object {
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
