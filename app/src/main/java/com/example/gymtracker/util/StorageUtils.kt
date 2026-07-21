package com.example.gymtracker.util

import android.content.SharedPreferences
import com.example.gymtracker.model.Exercise
import org.json.JSONArray
import org.json.JSONObject

object StorageUtils {
    fun saveExercises(prefs: SharedPreferences, key: String, exercises: List<Exercise>) {
        val jsonArray = JSONArray()
        for (ex in exercises) {
            val obj = JSONObject()
            obj.put("id", ex.id)
            obj.put("name", ex.name)
            obj.put("target", ex.defaultTarget)
            jsonArray.put(obj)
        }
        prefs.edit().putString(key, jsonArray.toString()).apply()
    }

    fun loadExercises(prefs: SharedPreferences, key: String, defaultList: List<Exercise>): List<Exercise> {
        val jsonString = prefs.getString(key, null) ?: return defaultList
        return try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<Exercise>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Exercise(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        defaultTarget = obj.getString("target")
                    )
                )
            }
            if (list.isEmpty()) defaultList else list
        } catch (e: Exception) {
            defaultList
        }
    }
}
