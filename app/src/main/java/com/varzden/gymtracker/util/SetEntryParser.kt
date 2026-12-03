package com.varzden.gymtracker.util

import com.varzden.gymtracker.domain.model.SetEntry
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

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

    /**
     * Formats a weight for display or an input field: 80.0 -> "80", 82.5 -> "82.5" in English and
     * "82,5" where [locale] writes decimals with a comma. Only the separator follows the locale;
     * the digits stay Western, so [parseWeight] reads every result back.
     */
    fun formatWeight(weightKg: Double, locale: Locale): String {
        val symbols = DecimalFormatSymbols(Locale.ROOT)
        if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') symbols.decimalSeparator = ','
        return DecimalFormat(WEIGHT_PATTERN, symbols).format(weightKg)
    }

    /** No grouping separator and at most two decimals, which covers 1.25 kg plates. */
    private const val WEIGHT_PATTERN = "0.##"
}
