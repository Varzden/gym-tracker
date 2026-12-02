package com.varzden.gymtracker.domain

import com.varzden.gymtracker.domain.model.Exercise
import com.varzden.gymtracker.domain.model.SetLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressAggregationTest {

    private val bench = Exercise(id = 1, dayId = 1, name = "Bench Press", target = "", position = 0)
    private val dips = Exercise(id = 2, dayId = 1, name = "Dips", target = "", position = 1)
    private val row = Exercise(id = 3, dayId = 2, name = "Row", target = "", position = 0)

    private fun log(id: Long, exerciseId: Long, weight: Double?, loggedAt: Long) =
        SetLog(id = id, exerciseId = exerciseId, weightKg = weight, sets = 3, reps = "8", loggedAt = loggedAt)

    @Test
    fun `keeps exercise order and condenses each history`() {
        val logs = listOf(
            log(3, 1, 85.0, 3_000),
            log(1, 1, 80.0, 1_000),
            log(2, 1, 82.5, 2_000),
            log(4, 3, 60.0, 500),
        )

        val overview = aggregateProgress(listOf(bench to "Push", dips to "Push", row to "Pull"), logs)

        assertEquals(listOf("Bench Press", "Dips", "Row"), overview.items.map { it.exercise.name })
        val benchRow = overview.items[0]
        assertEquals("Push", benchRow.dayName)
        assertEquals(3, benchRow.sessionCount)
        assertEquals(85.0, benchRow.bestWeightKg)
        assertEquals(85.0, benchRow.lastWeightKg)
        assertEquals(3_000L, benchRow.lastLoggedAt)
        assertEquals(listOf(80.0, 82.5, 85.0), benchRow.recentWeights)
        assertEquals(4, overview.sessionTimes.size)
    }

    @Test
    fun `an exercise without logs has empty stats`() {
        val overview = aggregateProgress(listOf(dips to "Push"), emptyList())

        val dipsRow = overview.items.single()
        assertEquals(0, dipsRow.sessionCount)
        assertNull(dipsRow.bestWeightKg)
        assertNull(dipsRow.lastLoggedAt)
        assertEquals(emptyList<Double>(), dipsRow.recentWeights)
    }

    @Test
    fun `bodyweight sessions count but do not feed the sparkline, which keeps the last ten weights`() {
        val logs = (1..12).map { i -> log(i.toLong(), 1, i * 10.0, i * 1_000L) } + log(99, 1, null, 50_000)

        val benchRow = aggregateProgress(listOf(bench to "Push"), logs).items.single()

        assertEquals(13, benchRow.sessionCount)
        assertEquals(120.0, benchRow.bestWeightKg)
        assertEquals(120.0, benchRow.lastWeightKg)
        assertEquals(50_000L, benchRow.lastLoggedAt)
        assertEquals((3..12).map { it * 10.0 }, benchRow.recentWeights)
    }
}
