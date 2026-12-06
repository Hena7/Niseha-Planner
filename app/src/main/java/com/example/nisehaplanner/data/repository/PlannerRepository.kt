package com.example.nisehaplanner.data.repository

import android.content.Context
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.local.AppDatabase
import com.example.nisehaplanner.data.local.dao.ConfessionHistoryDao
import com.example.nisehaplanner.data.local.dao.PenanceNoteDao
import com.example.nisehaplanner.data.local.dao.SinDao
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.preferences.localizedContextFor
import com.example.nisehaplanner.data.security.CustomSinPayload
import com.example.nisehaplanner.data.security.EncryptedVaultStore
import com.example.nisehaplanner.data.security.PenanceNotePayload
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class PlannerRepository(
    private val context: Context,
    private val sinDao: SinDao,
    private val confessionHistoryDao: ConfessionHistoryDao,
    private val penanceNoteDao: PenanceNoteDao,
    val userPreferencesRepository: UserPreferencesRepository,
    private val vaultStore: EncryptedVaultStore
) {
    private val tigrinyaBuiltInsById: Map<Int, SinItem> by lazy {
        loadLocalizedSinsAsset("sins_ti.json")
    }

    init {
        CoroutineScope(Dispatchers.IO).launch {
            AppDatabase.checkAndPopulateIfEmpty(context, sinDao)
            migrateLegacyPlaintextIfNeeded()
        }
    }

    private fun loadLocalizedSinsAsset(assetName: String): Map<Int, SinItem> {
        return runCatching {
            val jsonString = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<SinItem>>() {}.type
            val items: List<SinItem> = Gson().fromJson(jsonString, type) ?: emptyList()
            items.associateBy { it.id }
        }.getOrElse { emptyMap() }
    }

    val allSins: Flow<List<SinItem>> = combine(
        sinDao.getBuiltInSins(),
        vaultStore.vaultState,
        userPreferencesRepository.appLanguage
    ) { builtInSins, vault, language ->
        val tiById = if (language == AppLanguage.TIGRINYA) {
            tigrinyaBuiltInsById
        } else {
            emptyMap()
        }
        val localizedContext = context.localizedContextFor(language)
        val defaultCategoryName = localizedContext.getString(R.string.category_thought_word_deed)
        val customQuestion = localizedContext.getString(R.string.custom_sin_question)
        val customExplanation = localizedContext.getString(R.string.custom_sin_explanation)

        val mappedBuiltIns = builtInSins.map { sin ->
            val localized = tiById[sin.id]
            val baseSin = if (localized != null) {
                sin.copy(
                    categoryNameAm = localized.categoryNameAm,
                    titleAm = localized.titleAm,
                    reflectionQuestionAm = localized.reflectionQuestionAm,
                    explanationAm = localized.explanationAm,
                    verseReferenceAm = localized.verseReferenceAm,
                    verseTextAm = localized.verseTextAm,
                    relatedCommandmentAm = localized.relatedCommandmentAm.orEmpty(),
                    extraReferencesAm = localized.extraReferencesAm.orEmpty()
                )
            } else {
                sin
            }
            baseSin.copy(
                isSelected = sin.id in vault.selectedBuiltInIds,
                personalNote = vault.builtInNotes[sin.id].orEmpty()
            )
        }
        val mappedCustoms = vault.customSins.map { custom ->
            SinItem(
                id = custom.id,
                categoryId = custom.categoryId,
                categoryNameAm = if (custom.categoryId == 2) defaultCategoryName else custom.categoryNameAm,
                titleAm = custom.titleAm,
                reflectionQuestionAm = customQuestion,
                explanationAm = customExplanation,
                verseReferenceAm = "",
                verseTextAm = "",
                isSelected = custom.isSelected,
                personalNote = custom.personalNote,
                isCustom = true
            )
        }
        (mappedBuiltIns + mappedCustoms).sortedWith(
            compareBy<SinItem> { it.categoryId }.thenBy { it.id }
        )
    }

    val selectedSins: Flow<List<SinItem>> = allSins.map { list ->
        list.filter { it.isSelected }
    }

    val confessionHistory: Flow<List<ConfessionHistory>> = vaultStore.vaultState.map { vault ->
        vault.confessionHistoryTimestamps
            .sortedDescending()
            .mapIndexed { index, timestamp ->
                ConfessionHistory(id = index + 1, completedAt = timestamp)
            }
    }

    val latestConfession: Flow<ConfessionHistory?> = confessionHistory.map { list ->
        list.firstOrNull()
    }

    val penanceNotes: Flow<List<PenanceNote>> = vaultStore.vaultState.map { vault ->
        vault.penanceNotes
            .sortedWith(compareBy<PenanceNotePayload> { it.isCompleted }.thenByDescending { it.createdAt })
            .map { note ->
                PenanceNote(
                    id = note.id,
                    titleAm = note.titleAm,
                    isCompleted = note.isCompleted,
                    createdAt = note.createdAt
                )
            }
    }

    suspend fun updateSinSelection(sinId: Int, isSelected: Boolean) {
        vaultStore.updateVault { vault ->
            if (sinId < 0) {
                vault.copy(
                    customSins = vault.customSins.map { custom ->
                        if (custom.id == sinId) custom.copy(isSelected = isSelected) else custom
                    }
                )
            } else {
                val nextSelected = if (isSelected) {
                    vault.selectedBuiltInIds + sinId
                } else {
                    vault.selectedBuiltInIds - sinId
                }
                vault.copy(selectedBuiltInIds = nextSelected)
            }
        }
    }

    suspend fun updatePersonalNote(sinId: Int, note: String) {
        vaultStore.updateVault { vault ->
            if (sinId < 0) {
                vault.copy(
                    customSins = vault.customSins.map { custom ->
                        if (custom.id == sinId) custom.copy(personalNote = note) else custom
                    }
                )
            } else {
                val nextNotes = vault.builtInNotes.toMutableMap()
                if (note.isBlank()) {
                    nextNotes.remove(sinId)
                } else {
                    nextNotes[sinId] = note
                }
                vault.copy(builtInNotes = nextNotes)
            }
        }
    }

    suspend fun addCustomSin(
        titleAm: String,
        categoryId: Int,
        categoryNameAm: String,
        personalNote: String
    ): Long {
        var assignedId = -1
        vaultStore.updateVault { vault ->
            assignedId = vault.nextCustomSinId
            val customSin = CustomSinPayload(
                id = assignedId,
                categoryId = categoryId,
                categoryNameAm = categoryNameAm,
                titleAm = titleAm,
                personalNote = personalNote,
                isSelected = true
            )
            vault.copy(
                customSins = vault.customSins + customSin,
                nextCustomSinId = assignedId - 1
            )
        }
        return assignedId.toLong()
    }

    suspend fun completeAndClearConfession() {
        val now = System.currentTimeMillis()
        vaultStore.updateVault { vault ->
            vault.copy(
                selectedBuiltInIds = emptySet(),
                builtInNotes = emptyMap(),
                customSins = emptyList(),
                confessionHistoryTimestamps = vault.confessionHistoryTimestamps + now
            )
        }
        clearPlaintextDatabaseTables()
    }

    suspend fun addPenanceNote(titleAm: String): Long {
        var assignedId = 1
        vaultStore.updateVault { vault ->
            assignedId = vault.nextPenanceId
            val item = PenanceNotePayload(
                id = assignedId,
                titleAm = titleAm,
                isCompleted = false,
                createdAt = System.currentTimeMillis()
            )
            vault.copy(
                penanceNotes = vault.penanceNotes + item,
                nextPenanceId = assignedId + 1
            )
        }
        return assignedId.toLong()
    }

    suspend fun updatePenanceCompletionStatus(id: Int, isCompleted: Boolean) {
        vaultStore.updateVault { vault ->
            vault.copy(
                penanceNotes = vault.penanceNotes.map { note ->
                    if (note.id == id) note.copy(isCompleted = isCompleted) else note
                }
            )
        }
    }

    suspend fun deletePenanceNote(penanceNote: PenanceNote) {
        vaultStore.updateVault { vault ->
            vault.copy(
                penanceNotes = vault.penanceNotes.filterNot { it.id == penanceNote.id }
            )
        }
    }

    suspend fun clearPlaintextDatabaseTables() {
        sinDao.resetPrepopulatedSins()
        sinDao.deleteCustomSins()
        penanceNoteDao.deleteAll()
        confessionHistoryDao.deleteAll()
    }

    private suspend fun migrateLegacyPlaintextIfNeeded() {
        val legacySins = sinDao.getAllSinsOnce()
        val legacySelectedBuiltIn = legacySins.filter { !it.isCustom && it.isSelected }.map { it.id }.toSet()
        val legacyNotes = legacySins.filter { !it.isCustom && it.personalNote.isNotBlank() }
            .associate { it.id to it.personalNote }
        val legacyCustoms = legacySins.filter { it.isCustom }
        val legacyPenance = penanceNoteDao.getAllOnce()
        val legacyHistory = confessionHistoryDao.getAllOnce()

        val hasLegacyData = legacySelectedBuiltIn.isNotEmpty() ||
            legacyNotes.isNotEmpty() ||
            legacyCustoms.isNotEmpty() ||
            legacyPenance.isNotEmpty() ||
            legacyHistory.isNotEmpty()

        if (!hasLegacyData) return

        vaultStore.updateVault { vault ->
            var nextCustomId = vault.nextCustomSinId
            val migratedCustoms = legacyCustoms.map { legacy ->
                val id = nextCustomId
                nextCustomId -= 1
                CustomSinPayload(
                    id = id,
                    categoryId = legacy.categoryId,
                    categoryNameAm = legacy.categoryNameAm,
                    titleAm = legacy.titleAm,
                    personalNote = legacy.personalNote,
                    isSelected = legacy.isSelected
                )
            }
            var nextPenanceId = vault.nextPenanceId
            val migratedPenance = legacyPenance.map { legacy ->
                val id = nextPenanceId
                nextPenanceId += 1
                PenanceNotePayload(
                    id = id,
                    titleAm = legacy.titleAm,
                    isCompleted = legacy.isCompleted,
                    createdAt = legacy.createdAt
                )
            }
            vault.copy(
                selectedBuiltInIds = vault.selectedBuiltInIds + legacySelectedBuiltIn,
                builtInNotes = vault.builtInNotes + legacyNotes,
                customSins = vault.customSins + migratedCustoms,
                penanceNotes = vault.penanceNotes + migratedPenance,
                confessionHistoryTimestamps = (vault.confessionHistoryTimestamps + legacyHistory.map { it.completedAt }).distinct(),
                nextCustomSinId = nextCustomId,
                nextPenanceId = nextPenanceId
            )
        }

        clearPlaintextDatabaseTables()
    }
}
