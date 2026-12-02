package com.varzden.gymtracker.data.seed

/** A day with exercises used to populate a fresh install. */
data class SeedDay(val name: String, val exercises: List<SeedExercise>)

data class SeedExercise(val name: String, val target: String)
