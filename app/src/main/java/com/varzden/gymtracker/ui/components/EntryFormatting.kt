package com.varzden.gymtracker.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.util.SetEntryParser
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * The locale the screen is shown in. It follows the in-app language choice, which the default
 * locale of the process does not on every Android version.
 */
val Context.displayLocale: Locale get() = resources.configuration.locales[0]

/**
 * The unit the user lifts in. Provided once at the top of the app from the stored preference;
 * screens rendered on their own (previews, tests) get kilograms.
 */
val LocalWeightUnit = compositionLocalOf { WeightUnit.KG }

/** A stored weight in the chosen unit: "82.5 kg" or "181.88 lb", with a comma where the region writes one. */
fun formatWeight(context: Context, weightKg: Double, unit: WeightUnit): String =
    withUnit(context, SetEntryParser.formatWeight(weightKg, context.displayLocale, unit), unit)

/** How much a weight went up or down, in the chosen unit: "+1.5 kg", "−0.8 kg" or "0 kg". */
fun formatWeightChange(context: Context, deltaKg: Double, unit: WeightUnit): String =
    withUnit(context, SetEntryParser.formatWeightChange(deltaKg, context.displayLocale, unit), unit)

private fun withUnit(context: Context, number: String, unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> context.getString(R.string.format_weight_kg, number)
    WeightUnit.LB -> context.getString(R.string.format_weight_lb, number)
}

/** The label of a weight field: "kg" or "lb". */
@Composable
fun weightUnitLabel(unit: WeightUnit = LocalWeightUnit.current): String = when (unit) {
    WeightUnit.KG -> stringResource(R.string.label_weight_kg)
    WeightUnit.LB -> stringResource(R.string.label_weight_lb)
}

/** "80 kg · 4 × 8-10", omitting whatever was not recorded. */
fun SetLog.summary(context: Context, unit: WeightUnit): String {
    val res = context.resources
    val parts = mutableListOf<String>()
    weightKg?.let { parts += formatWeight(context, it, unit) }
    val sets = sets
    when {
        sets != null && reps.isNotBlank() -> parts += res.getString(R.string.format_sets_x_reps, sets, reps)
        sets != null -> parts += res.getQuantityString(R.plurals.format_sets, sets, sets)
        reps.isNotBlank() -> parts += res.getString(R.string.format_reps, reps)
    }
    return parts.joinToString(" · ")
}

/** Whether [timeMillis] falls on the current calendar day in the device time zone. */
fun isToday(timeMillis: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Boolean =
    Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate() == Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

/** "Today", "Yesterday", "3 days ago", or a short date once it is more than a week old. */
fun relativeDay(context: Context, timeMillis: Long, now: Long = System.currentTimeMillis()): String =
    DateUtils.getRelativeTimeSpanString(
        timeMillis,
        now,
        DateUtils.DAY_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()

/** "12 Nov 2026" in the device locale. */
fun formatDate(context: Context, timeMillis: Long): String =
    DateUtils.formatDateTime(
        context,
        timeMillis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_YEAR,
    )

/** "12 Nov", for compact chart axis labels. */
fun formatShortDate(context: Context, timeMillis: Long): String =
    DateUtils.formatDateTime(
        context,
        timeMillis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR,
    )
