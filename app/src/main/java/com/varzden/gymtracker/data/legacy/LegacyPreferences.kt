package com.varzden.gymtracker.data.legacy

import android.content.SharedPreferences
import androidx.core.content.edit

/** Minimal view of the 1.x SharedPreferences file, abstracted so the import can be unit tested. */
interface LegacyPreferences {
    fun snapshot(): Map<String, *>
    fun clear()
}

class SharedPreferencesLegacyPreferences(private val prefs: SharedPreferences) : LegacyPreferences {
    override fun snapshot(): Map<String, *> = prefs.all
    override fun clear() = prefs.edit { clear() }
}
