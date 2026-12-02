package com.example.nisehaplanner.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "penance_notes")
data class PenanceNote(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titleAm: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
