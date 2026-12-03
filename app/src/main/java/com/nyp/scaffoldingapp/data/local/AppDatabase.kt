package com.nyp.scaffoldingapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutLogEntity::class,
        FavouriteEntity::class      // 1. add the new table
    ],
    version = 4,                    // 2. bump this by 1 from whatever it is now
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutLogDao(): WorkoutLogDao

    abstract fun favouriteDao(): FavouriteDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fitness.db"
                )
                    // Version 1 -> 2 adds the workout_logs table. Exercises are re-downloaded
                    // from the API, so rebuilding the database once is fine.
                    // Before you ship, replace this with a real Migration so logs are never wiped.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instance = it }
            }
    }
}