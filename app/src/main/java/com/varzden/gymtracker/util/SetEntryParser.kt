package com.varzden.gymtracker.util

import com.varzden.gymtracker.domain.model.SetEntry

/** Turns the free text typed into the weight / sets / reps fields into a [SetEntry]. */
object SetEntryParser {

    fun parse(weight: String, sets: String, reps: String): SetEntry = SetEntry(
        weightKg = parseWeight(weight),
        sets = parseSets(sets),
        reps = reps.trim(),
    )

    /** Accepts "80", "82.5" and "82,5". Anything that is not a positive number becomes `null`. */
    fun parseWeight(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

    fun parseSets(raw: String): Int? = raw.trim().toIntOrNull()?.takeIf { it > 0 }

    /** Formats a weight for display or an input field: 80.0 -> "80", 82.5 -> "82.5". */
    fun formatWeight(weightKg: Double): String =
        if (weightKg % 1.0 == 0.0) weightKg.toLong().toString() else weightKg.toString()
}
