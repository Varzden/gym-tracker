package com.varzden.gymtracker.data.legacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LegacyDataParserTest {

    @Test
    fun `returns null when nothing from the old app is present`() {
        assertNull(LegacyDataParser.parse(emptyMap<String, Any>()))
        assertNull(LegacyDataParser.parse(mapOf("app_theme" to "DARK", "something_else" to 1)))
    }

    @Test
    fun `falls back to the built-in lists when a day was never edited`() {
        val snapshot = LegacyDataParser.parse(mapOf("d1_bench_weight" to "80"))

        assertNotNull(snapshot)
        val (push, pull) = snapshot!!.days
        assertEquals("Push", push.name)
        assertEquals("Pull", pull.name)
        assertEquals(5, push.exercises.size)
        assertEquals(8, pull.exercises.size)
        assertEquals("Bench Press", push.exercises.first().name)
        assertEquals("4x6-8", push.exercises.first().target)
    }

    @Test
    fun `attaches the last typed values to the matching exercise`() {
        val snapshot = LegacyDataParser.parse(
            mapOf(
                "d1_bench_weight" to "82,5",
                "d1_bench_sets" to "4",
                "d1_bench_reps" to "6-8",
                "d2_bb_row_reps" to "8",
            ),
        )!!

        val bench = snapshot.days[0].exercises.first { it.id == "d1_bench" }
        assertEquals(LegacyDataParser.LegacyEntry("82,5", "4", "6-8"), bench.entry)

        val row = snapshot.days[1].exercises.first { it.id == "d2_bb_row" }
        assertEquals(LegacyDataParser.LegacyEntry("", "", "8"), row.entry)

        val ohp = snapshot.days[0].exercises.first { it.id == "d1_ohp" }
        assertNull(ohp.entry)
    }

    @Test
    fun `reads an edited list and strips the Target prefix`() {
        val day1 = """
            [
              {"id":"d1_bench","name":"Bench Press","target":"Target: 5x5"},
              {"id":"custom_123","name":"Dips","target":"Target: -"},
              {"id":"custom_456","name":"Push-Ups","target":"3x20"}
            ]
        """.trimIndent()

        val snapshot = LegacyDataParser.parse(mapOf("day1_list" to day1))!!
        val push = snapshot.days[0].exercises

        assertEquals(listOf("Bench Press", "Dips", "Push-Ups"), push.map { it.name })
        assertEquals(listOf("5x5", "", "3x20"), push.map { it.target })
        // Day 2 was never edited, so it still comes from the built-in list.
        assertEquals(8, snapshot.days[1].exercises.size)
    }

    @Test
    fun `malformed or empty stored lists fall back to the built-in list`() {
        assertEquals(5, LegacyDataParser.parse(mapOf("day1_list" to "not json"))!!.days[0].exercises.size)
        assertEquals(5, LegacyDataParser.parse(mapOf("day1_list" to "[]"))!!.days[0].exercises.size)
    }

    @Test
    fun `normalizeTarget handles every 1x spelling`() {
        assertEquals("4x8", LegacyDataParser.normalizeTarget("Target: 4x8"))
        assertEquals("4x8", LegacyDataParser.normalizeTarget("4x8"))
        assertEquals("", LegacyDataParser.normalizeTarget("Target: -"))
        assertEquals("", LegacyDataParser.normalizeTarget("  "))
    }
}
