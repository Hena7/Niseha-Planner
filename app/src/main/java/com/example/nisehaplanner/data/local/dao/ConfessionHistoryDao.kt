package com.example.nisehaplanner.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfessionHistoryDao {
    @Query("SELECT * FROM confession_history ORDER BY completedAt DESC")
    fun getAllHistory(): Flow<List<ConfessionHistory>>

    @Query("SELECT * FROM confession_history ORDER BY completedAt DESC LIMIT 1")
    fun getLatestConfession(): Flow<ConfessionHistory?>

    @Query("SELECT * FROM confession_history ORDER BY completedAt DESC")
    suspend fun getAllOnce(): List<ConfessionHistory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: ConfessionHistory): Long

    @Query("DELETE FROM confession_history")
    suspend fun deleteAll()
}
