package com.nyp.scaffoldingapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkoutLogDao {

    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    abstract fun observeAll(): Flow<List<WorkoutLogEntity>>

    // REPLACE so Undo can put a deleted log back under its original id
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs WHERE id = :id")
    abstract suspend fun deleteById(id: Int)
}