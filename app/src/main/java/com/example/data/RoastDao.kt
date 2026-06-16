package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoastDao {
    @Query("SELECT * FROM roasts ORDER BY timestamp DESC")
    fun getAllRoasts(): Flow<List<RoastEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoast(roast: RoastEntity): Long

    @Query("DELETE FROM roasts WHERE id = :id")
    suspend fun deleteRoastById(id: Int)

    @Query("DELETE FROM roasts")
    suspend fun clearAllRoasts()
}
