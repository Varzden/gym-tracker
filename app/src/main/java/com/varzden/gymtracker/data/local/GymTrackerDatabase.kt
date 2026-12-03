package com.varzden.gymtracker.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Version 2 added the body-weight table; nothing that existed before changed. */
@Database(
    entities = [WorkoutDayEntity::class, ExerciseEntity::class, SetLogEntity::class, BodyWeightEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class GymTrackerDatabase : RoomDatabase() {
    abstract fun workoutDayDao(): WorkoutDayDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun setLogDao(): SetLogDao
    abstract fun bodyWeightDao(): BodyWeightDao

    companion object {
        const val NAME = "gym_tracker.db"

        fun create(context: Context): GymTrackerDatabase =
            Room.databaseBuilder(context, GymTrackerDatabase::class.java, NAME).build()
    }
}
