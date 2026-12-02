package com.example.nisehaplanner.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "confession_history")
data class ConfessionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val completedAt: Long,
    val confessionNotes: String = ""
)
