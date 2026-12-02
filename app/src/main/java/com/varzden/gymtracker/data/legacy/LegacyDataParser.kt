package com.varzden.gymtracker.data.legacy

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads the data layout of GymTracker 1.x, which kept everything in one SharedPreferences file:
 *
 * - `day1_list` / `day2_list`: optional JSON arrays of `{id, name, target}` (absent until the user edited the list)
 * - `<exerciseId>_weight`, `<exerciseId>_sets`, `<exerciseId>_reps`: the last values typed into a card
 *
 * The parser is pure Kotlin so it can be unit tested without Android.
 */
object LegacyDataParser {

    data class LegacyExercise(val id: String, val name: String, val target: String, val entry: LegacyEntry?)
    data class LegacyEntry(val weight: String, val sets: String, val reps: String)
    data class LegacyDay(val name: String, val exercises: List<LegacyExercise>)
    data class LegacySnapshot(val days: List<LegacyDay>)

    private const val TARGET_PREFIX = "Target:"
    private val json = Json { ignoreUnknownKeys = true }

    private data class ExerciseStub(val id: String, val name: String, val target: String)
    private data class LegacyDayTemplate(val listKey: String, val name: String, val defaults: List<ExerciseStub>)

    /** The built-in lists of 1.x, shown whenever the user had not yet edited a day. */
    private val legacyDays = listOf(
        LegacyDayTemplate(
            listKey = "day1_list",
            name = "Push",
            defaults = listOf(
                ExerciseStub("d1_bench", "Bench Press", "4x6-8"),
                ExerciseStub("d1_ohp", "Overhead Press", "4x6-8"),
                ExerciseStub("d1_incline", "Incline Bench Press", "3x8-10"),
                ExerciseStub("d1_flys", "Lateral Raises", "4x12-15"),
                ExerciseStub("d1_cable_fly", "Cable Flys", "3x12-15"),
            ),
        ),
        LegacyDayTemplate(
            listKey = "day2_list",
            name = "Pull",
            defaults = listOf(
                ExerciseStub("d2_pullups", "Weighted Pull-Ups", "4x6-10"),
                ExerciseStub("d2_bb_row", "Barbell Row", "4x8"),
                ExerciseStub("d2_tbar_row", "T-Bar Row", "4x8-10"),
                ExerciseStub("d2_facepulls", "Face Pulls", "3x15"),
                ExerciseStub("d2_bb_curl", "Barbell Curl", "3x10-12"),
                ExerciseStub("d2_db_curl", "Incline Dumbbell Curl", "3x10-12"),
                ExerciseStub("d2_pushdowns", "Cable Rope Pushdowns", "3x12-15"),
                ExerciseStub("d2_plank", "Plank Variations", "3x1 min"),
            ),
        ),
    )

    /** Returns `null` when the preferences contain nothing from the 1.x app. */
    fun parse(prefs: Map<String, *>): LegacySnapshot? {
        val hasLegacyData = prefs.keys.any { key ->
            key == "day1_list" || key == "day2_list" ||
                key.endsWith("_weight") || key.endsWith("_sets") || key.endsWith("_reps")
        }
        if (!hasLegacyData) return null

        val days = legacyDays.map { template ->
            val stored = (prefs[template.listKey] as? String)?.let(::parseExerciseList)
            val exercises = stored ?: template.defaults
            LegacyDay(
                name = template.name,
                exercises = exercises.map { stub ->
                    LegacyExercise(
                        id = stub.id,
                        name = stub.name,
                        target = normalizeTarget(stub.target),
                        entry = readEntry(prefs, stub.id),
                    )
                },
            )
        }
        return LegacySnapshot(days)
    }

    /** Turns the 1.x display string ("Target: 4x8", "Target: -") into the bare target ("4x8", ""). */
    fun normalizeTarget(raw: String): String {
        val stripped = raw.trim().removePrefix(TARGET_PREFIX).trim()
        return if (stripped == "-") "" else stripped
    }

    private fun parseExerciseList(rawJson: String): List<ExerciseStub>? = runCatching {
        json.parseToJsonElement(rawJson).jsonArray.map { element ->
            val obj = element.jsonObject
            ExerciseStub(
                id = obj.getValue("id").jsonPrimitive.content,
                name = obj.getValue("name").jsonPrimitive.content,
                target = obj["target"]?.jsonPrimitive?.content.orEmpty(),
            )
        }
    }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun readEntry(prefs: Map<String, *>, exerciseId: String): LegacyEntry? {
        val weight = (prefs["${exerciseId}_weight"] as? String).orEmpty().trim()
        val sets = (prefs["${exerciseId}_sets"] as? String).orEmpty().trim()
        val reps = (prefs["${exerciseId}_reps"] as? String).orEmpty().trim()
        if (weight.isEmpty() && sets.isEmpty() && reps.isEmpty()) return null
        return LegacyEntry(weight = weight, sets = sets, reps = reps)
    }
}
