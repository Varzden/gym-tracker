package com.varzden.gymtracker.ui.components

import android.content.Context
import android.text.format.DateUtils
import com.varzden.gymtracker.R
import com.varzden.gymtracker.domain.model.SetLog
import com.varzden.gymtracker.util.SetEntryParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** "80 kg · 4 × 8-10", omitting whatever was not recorded. */
fun SetLog.summary(context: Context): String {
    val res = context.resources
    val parts = mutableListOf<String>()
    weightKg?.let { parts += res.getString(R.string.format_weight_kg, SetEntryParser.formatWeight(it)) }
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
