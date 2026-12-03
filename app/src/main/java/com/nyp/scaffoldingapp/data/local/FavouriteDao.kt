package com.nyp.scaffoldingapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {

    @Query("SELECT exerciseId FROM favourites WHERE userId = :userId")
    fun observeIds(userId: String): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE userId = :userId AND exerciseId = :exerciseId)")
    fun observeIsFavourite(userId: String, exerciseId: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(item: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE userId = :userId AND exerciseId = :exerciseId")
    suspend fun remove(userId: String, exerciseId: Int)
}
