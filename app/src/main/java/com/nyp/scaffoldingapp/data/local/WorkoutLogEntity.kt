package com.nyp.scaffoldingapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// kind is the LogKind name (REPS or TIMED), saved as a string (see WorkoutLogMappers.kt)
@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,   // 0 = let Room assign the id
    val exercise: String,
    val sets: Int,
    val reps: Int,
    val weight: Double,
    val timestamp: Long,
    val isPersonalRecord: Boolean,
    val kind: String,
    val durationSeconds: Int
)