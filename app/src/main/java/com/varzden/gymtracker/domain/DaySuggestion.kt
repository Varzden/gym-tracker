package com.varzden.gymtracker.domain

import com.varzden.gymtracker.domain.model.WorkoutDay

/**
 * Picks the day the home screen should open on when the user has not chosen one explicitly.
 *
 * A day that already has a session logged today is a workout in progress and wins. Otherwise the
 * day trained least recently is up next, with days that were never trained first. Ties keep tab
 * order, so a fresh routine starts on its first day.
 */
fun suggestDay(days: List<WorkoutDay>, todayStartMillis: Long): WorkoutDay? {
    if (days.isEmpty()) return null
    val inProgress = days
        .filter { (it.lastTrainedAt ?: Long.MIN_VALUE) >= todayStartMillis }
        .maxByOrNull { it.lastTrainedAt ?: Long.MIN_VALUE }
    return inProgress ?: days.minByOrNull { it.lastTrainedAt ?: Long.MIN_VALUE }
}
