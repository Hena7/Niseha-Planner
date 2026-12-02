package com.example.nisehaplanner.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.nisehaplanner.data.local.entity.PenanceNote
import kotlinx.coroutines.flow.Flow

@Dao
interface PenanceNoteDao {
    @Query("SELECT * FROM penance_notes ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllPenanceNotes(): Flow<List<PenanceNote>>

    @Query("SELECT * FROM penance_notes ORDER BY isCompleted ASC, createdAt DESC")
    suspend fun getAllOnce(): List<PenanceNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(penanceNote: PenanceNote): Long

    @Update
    suspend fun update(penanceNote: PenanceNote)

    @Delete
    suspend fun delete(penanceNote: PenanceNote)

    @Query("UPDATE penance_notes SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletionStatus(id: Int, isCompleted: Boolean)

    @Query("DELETE FROM penance_notes")
    suspend fun deleteAll()
}
