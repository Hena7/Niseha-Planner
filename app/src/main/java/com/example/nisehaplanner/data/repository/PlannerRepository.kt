package com.example.nisehaplanner.data.repository

import android.content.Context
import com.example.nisehaplanner.data.local.AppDatabase
import com.example.nisehaplanner.data.local.dao.ConfessionHistoryDao
import com.example.nisehaplanner.data.local.dao.PenanceNoteDao
import com.example.nisehaplanner.data.local.dao.SinDao
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class PlannerRepository(
    private val context: Context,
    private val sinDao: SinDao,
    private val confessionHistoryDao: ConfessionHistoryDao,
    private val penanceNoteDao: PenanceNoteDao,
    val userPreferencesRepository: UserPreferencesRepository
) {
    init {
        CoroutineScope(Dispatchers.IO).launch {
            AppDatabase.checkAndPopulateIfEmpty(context, sinDao)
        }
    }

    val allSins: Flow<List<SinItem>> = sinDao.getAllSins()
    val selectedSins: Flow<List<SinItem>> = sinDao.getSelectedSins()
    val latestConfession: Flow<ConfessionHistory?> = confessionHistoryDao.getLatestConfession()
    val confessionHistory: Flow<List<ConfessionHistory>> = confessionHistoryDao.getAllHistory()
    val penanceNotes: Flow<List<PenanceNote>> = penanceNoteDao.getAllPenanceNotes()

    suspend fun updateSinSelection(sinId: Int, isSelected: Boolean) {
        sinDao.updateSelection(sinId, isSelected)
    }

    suspend fun updatePersonalNote(sinId: Int, note: String) {
        sinDao.updatePersonalNote(sinId, note)
    }

    suspend fun addCustomSin(
        titleAm: String,
        categoryId: Int,
        categoryNameAm: String,
        personalNote: String
    ): Long {
        val customSin = SinItem(
            categoryId = categoryId,
            categoryNameAm = categoryNameAm,
            titleAm = titleAm,
            reflectionQuestionAm = "የግል ንስሐ ማስታወሻ",
            explanationAm = "በእርስዎ የተጨመረ የግል የንስሐ ኃጢአት/ማስታወሻ።",
            verseReferenceAm = "",
            verseTextAm = "",
            isSelected = true,
            personalNote = personalNote,
            isCustom = true
        )
        return sinDao.insert(customSin)
    }

    suspend fun completeAndClearConfession() {
        val now = System.currentTimeMillis()
        confessionHistoryDao.insert(ConfessionHistory(completedAt = now))
        sinDao.resetPrepopulatedSins()
        sinDao.deleteCustomSins()
    }

    suspend fun addPenanceNote(titleAm: String): Long {
        val penanceNote = PenanceNote(titleAm = titleAm)
        return penanceNoteDao.insert(penanceNote)
    }

    suspend fun updatePenanceCompletionStatus(id: Int, isCompleted: Boolean) {
        penanceNoteDao.updateCompletionStatus(id, isCompleted)
    }

    suspend fun deletePenanceNote(penanceNote: PenanceNote) {
        penanceNoteDao.delete(penanceNote)
    }
}
