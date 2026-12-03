package com.nyp.scaffoldingapp.data.local

import androidx.room.Entity

// Deliberately NO foreign key to "exercises": ExerciseDao.replaceAll() clears that table on
// every refresh, and a cascading FK would delete the favourites with it.
@Entity(tableName = "favourites", primaryKeys = ["userId", "exerciseId"])
data class FavouriteEntity(
    val userId: String,
    val exerciseId: Int
)
