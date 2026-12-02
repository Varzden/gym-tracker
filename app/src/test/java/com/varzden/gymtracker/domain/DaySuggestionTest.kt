package com.varzden.gymtracker.domain

import com.varzden.gymtracker.domain.model.WorkoutDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DaySuggestionTest {

    private val push = WorkoutDay(1, "Push", 0, lastTrainedAt = TODAY - 2 * DAY)
    private val pull = WorkoutDay(2, "Pull", 1, lastTrainedAt = TODAY - 1 * DAY)
    private val legs = WorkoutDay(3, "Legs", 2, lastTrainedAt = TODAY - 3 * DAY)

    @Test
    fun `no days gives nothing`() {
        assertNull(suggestDay(emptyList(), TODAY))
    }

    @Test
    fun `picks the day trained longest ago`() {
        assertEquals(legs, suggestDay(listOf(push, pull, legs), TODAY))
    }

    @Test
    fun `a day never trained comes before any trained day`() {
        val fresh = WorkoutDay(4, "Arms", 3, lastTrainedAt = null)
        assertEquals(fresh, suggestDay(listOf(push, pull, legs, fresh), TODAY))
    }

    @Test
    fun `ties keep tab order`() {
        val days = listOf(push.copy(lastTrainedAt = null), pull.copy(lastTrainedAt = null))
        assertEquals(days[0], suggestDay(days, TODAY))
    }

    @Test
    fun `a day with a session today is a workout in progress and wins`() {
        val inProgress = pull.copy(lastTrainedAt = TODAY + 3 * HOUR)
        assertEquals(inProgress, suggestDay(listOf(push, inProgress, legs), TODAY))
    }

    @Test
    fun `a session logged just before midnight does not count as today`() {
        val yesterdayLate = pull.copy(lastTrainedAt = TODAY - 1)
        assertEquals(legs, suggestDay(listOf(push, yesterdayLate, legs), TODAY))
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val TODAY = 1_700_006_400_000L // 2023-11-15T00:00:00Z
    }
}
