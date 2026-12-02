package com.example.nisehaplanner.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.nisehaplanner.data.local.entity.SinItem
import kotlinx.coroutines.flow.Flow

@Dao
interface SinDao {
    @Query("SELECT * FROM sin_items ORDER BY categoryId ASC, id ASC")
    fun getAllSins(): Flow<List<SinItem>>

    @Query("SELECT * FROM sin_items WHERE isCustom = 0 ORDER BY categoryId ASC, id ASC")
    fun getBuiltInSins(): Flow<List<SinItem>>

    @Query("SELECT * FROM sin_items ORDER BY categoryId ASC, id ASC")
    suspend fun getAllSinsOnce(): List<SinItem>

    @Query("SELECT * FROM sin_items WHERE isSelected = 1 ORDER BY categoryId ASC, id ASC")
    fun getSelectedSins(): Flow<List<SinItem>>

    @Query("SELECT * FROM sin_items WHERE id = :id LIMIT 1")
    suspend fun getSinById(id: Int): SinItem?

    @Query("SELECT COUNT(*) FROM sin_items")
    suspend fun getSinCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sins: List<SinItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sin: SinItem): Long

    @Update
    suspend fun update(sin: SinItem)

    @Query("UPDATE sin_items SET isSelected = :isSelected WHERE id = :id")
    suspend fun updateSelection(id: Int, isSelected: Boolean)

    @Query("UPDATE sin_items SET personalNote = :note WHERE id = :id")
    suspend fun updatePersonalNote(id: Int, note: String)

    @Query("""
        UPDATE sin_items
        SET categoryId = :categoryId,
            categoryNameAm = :categoryNameAm,
            titleAm = :titleAm,
            reflectionQuestionAm = :reflectionQuestionAm,
            explanationAm = :explanationAm,
            verseReferenceAm = :verseReferenceAm,
            verseTextAm = :verseTextAm,
            questionnairePart = :questionnairePart,
            guideTag = :guideTag,
            relatedCommandmentAm = :relatedCommandmentAm,
            extraReferencesAm = :extraReferencesAm
        WHERE id = :id AND isCustom = 0
    """)
    suspend fun updatePrepopulatedContent(
        id: Int,
        categoryId: Int,
        categoryNameAm: String,
        titleAm: String,
        reflectionQuestionAm: String,
        explanationAm: String,
        verseReferenceAm: String,
        verseTextAm: String,
        questionnairePart: Int,
        guideTag: String,
        relatedCommandmentAm: String,
        extraReferencesAm: String
    )

    @Query("UPDATE sin_items SET isSelected = 0, personalNote = '' WHERE isCustom = 0")
    suspend fun resetPrepopulatedSins()

    @Query("DELETE FROM sin_items WHERE isCustom = 1")
    suspend fun deleteCustomSins()
}
