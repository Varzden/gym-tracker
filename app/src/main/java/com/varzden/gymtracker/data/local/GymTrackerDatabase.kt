package com.varzden.gymtracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorkoutDayEntity::class, ExerciseEntity::class, SetLogEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class GymTrackerDatabase : RoomDatabase() {
    abstract fun workoutDayDao(): WorkoutDayDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun setLogDao(): SetLogDao

    companion object {
        const val NAME = "gym_tracker.db"

        fun create(context: Context): GymTrackerDatabase =
            Room.databaseBuilder(context, GymTrackerDatabase::class.java, NAME).build()
    }
}
