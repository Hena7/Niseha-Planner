package com.example.nisehaplanner.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sin_items")
data class SinItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val categoryId: Int,
    val categoryNameAm: String,
    val titleAm: String,
    val reflectionQuestionAm: String,
    val explanationAm: String,
    val verseReferenceAm: String,
    val verseTextAm: String,
    val isSelected: Boolean = false,
    val personalNote: String = "",
    val isCustom: Boolean = false,
    val questionnairePart: Int = 3,
    val guideTag: String = "GENERAL",
    val relatedCommandmentAm: String = "",
    val extraReferencesAm: String = ""
)
