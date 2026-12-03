package com.varzden.gymtracker.util

import com.varzden.gymtracker.domain.model.SetEntry
import com.varzden.gymtracker.domain.model.WeightUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * What the weight / sets / reps fields hold, checked. A field left blank is fine, as long as
 * something was entered; a field that holds something unusable (a weight of 0, a lone comma) is not.
 */
data class SetEntryValidation(
    val entry: SetEntry,
    val weightInvalid: Boolean,
    val setsInvalid: Boolean,
) {
    /** All three fields were left blank. */
    val nothingEntered: Boolean get() = entry.isEmpty && !weightInvalid && !setsInvalid
    val isValid: Boolean get() = !entry.isEmpty && !weightInvalid && !setsInvalid
}

/** Turns the free text typed into the weight / sets / reps fields into a [SetEntry]. */
object SetEntryParser {

    /** Parses the three fields and says which of them cannot be saved as typed. [unit] is what the weight was typed in. */
    fun validate(weight: String, sets: String, reps: String, unit: WeightUnit = WeightUnit.KG): SetEntryValidation {
        val entry = parse(weight, sets, reps, unit)
        return SetEntryValidation(
            entry = entry,
            weightInvalid = weight.isNotBlank() && entry.weightKg == null,
            setsInvalid = sets.isNotBlank() && entry.sets == null,
        )
    }

    /** What a weight field keeps of what was typed or pasted: digits and one decimal separator. */
    fun filterWeightInput(raw: String): String {
        val kept = StringBuilder()
        var hasSeparator = false
        for (char in raw) {
            if (kept.length == MAX_WEIGHT_LENGTH) break
            when {
                char in '0'..'9' -> kept.append(char)
                (char == '.' || char == ',') && !hasSeparator -> {
                    hasSeparator = true
                    kept.append(char)
                }
            }
        }
        return kept.toString()
    }

    /** What a sets field keeps of what was typed or pasted: digits only. */
    fun filterSetsInput(raw: String): String = raw.filter { it in '0'..'9' }.take(MAX_SETS_LENGTH)

    fun parse(weight: String, sets: String, reps: String, unit: WeightUnit = WeightUnit.KG): SetEntry = SetEntry(
        weightKg = parseWeight(weight)?.let(unit::toKg),
        sets = parseSets(sets),
        reps = reps.trim(),
    )

    /** Accepts "80", "82.5" and "82,5". Anything that is not a positive number becomes `null`. */
    fun parseWeight(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

    fun parseSets(raw: String): Int? = raw.trim().toIntOrNull()?.takeIf { it > 0 }

    /**
     * Formats a weight, converted to [unit], for display or an input field: 80.0 -> "80",
     * 82.5 -> "82.5" in English and "82,5" where [locale] writes decimals with a comma. Only the
     * separator follows the locale; the digits stay Western, so [parseWeight] reads every result back.
     */
    fun formatWeight(weightKg: Double, locale: Locale, unit: WeightUnit = WeightUnit.KG): String {
        val symbols = DecimalFormatSymbols(Locale.ROOT)
        if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') symbols.decimalSeparator = ','
        return DecimalFormat(WEIGHT_PATTERN, symbols).format(unit.fromKg(weightKg))
    }

    /**
     * A difference between two weights with its sign, in [unit]: "+1.5", "−0.8", or a plain "0"
     * when it rounds to nothing.
     */
    fun formatWeightChange(deltaKg: Double, locale: Locale, unit: WeightUnit = WeightUnit.KG): String {
        val size = formatWeight(abs(deltaKg), locale, unit)
        return when {
            size == "0" -> size
            deltaKg > 0 -> "+$size"
            else -> "−$size"
        }
    }

    /** Room for "1000.25". */
    private const val MAX_WEIGHT_LENGTH = 7
    private const val MAX_SETS_LENGTH = 3

    /**
     * No grouping separator and at most two decimals. That covers 1.25 kg plates, and a weight typed
     * in pounds comes back as typed after its trip through kilograms (135 lb -> 61.23... kg -> "135").
     */
    private const val WEIGHT_PATTERN = "0.##"
}
