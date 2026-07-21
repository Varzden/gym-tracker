package com.example.gymtracker.util

object Strings {
    private val translations = mapOf(
        "en" to mapOf(
            "app_title" to "GYM TRACKER",
            "day1_tab" to "Day 1 (Push)",
            "day2_tab" to "Day 2 (Pull)",
            "add_exercise" to "Add New Exercise",
            "delete_title" to "Delete Exercise",
            "delete_confirm" to "Are you sure you want to delete exercise \"%s\"?",
            "edit_title" to "Edit Exercise",
            "new_title" to "New Exercise",
            "save" to "Save",
            "delete" to "Delete",
            "add" to "Add",
            "cancel" to "Cancel",
            "exercise_name" to "Exercise Name",
            "target_label" to "Target (e.g. 4x8)",
            "kg" to "Kg",
            "sets" to "Sets",
            "reps" to "Reps"
        ),
        "hr" to mapOf(
            "app_title" to "GYM TRACKER",
            "day1_tab" to "Dan 1 (Push)",
            "day2_tab" to "Dan 2 (Pull)",
            "add_exercise" to "Dodaj novu vježbu",
            "delete_title" to "Brisanje vježbe",
            "delete_confirm" to "Jesi li siguran da želiš izbrisati vježbu \"%s\"?",
            "edit_title" to "Uredi vježbu",
            "new_title" to "Nova vježba",
            "save" to "Spremi",
            "delete" to "Izbriši",
            "add" to "Dodaj",
            "cancel" to "Otkaži",
            "exercise_name" to "Naziv vježbe",
            "target_label" to "Cilj (npr. Target: 4x8)",
            "kg" to "Kg",
            "sets" to "Serije",
            "reps" to "Ponavljanja"
        )
    )

    fun get(key: String, lang: String): String {
        return translations[lang]?.get(key) ?: translations["en"]?.get(key) ?: key
    }
}
