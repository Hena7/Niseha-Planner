package com.example.nisehaplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.nisehaplanner.data.local.dao.ConfessionHistoryDao
import com.example.nisehaplanner.data.local.dao.PenanceNoteDao
import com.example.nisehaplanner.data.local.dao.SinDao
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
import com.example.nisehaplanner.data.local.entity.SinItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [SinItem::class, ConfessionHistory::class, PenanceNote::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sinDao(): SinDao
    abstract fun confessionHistoryDao(): ConfessionHistoryDao
    abstract fun penanceNoteDao(): PenanceNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val populationMutex = Mutex()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sin_items ADD COLUMN questionnairePart INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE sin_items ADD COLUMN guideTag TEXT NOT NULL DEFAULT 'GENERAL'")
                db.execSQL("ALTER TABLE sin_items ADD COLUMN relatedCommandmentAm TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sin_items ADD COLUMN extraReferencesAm TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "niseha_planner_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(DatabaseCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val context: Context
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { database ->
                        populateDatabase(context, database.sinDao())
                    }
                }
            }
        }

        suspend fun checkAndPopulateIfEmpty(context: Context, sinDao: SinDao) {
            populateDatabase(context, sinDao)
        }

        suspend fun populateDatabase(context: Context, sinDao: SinDao) {
            populationMutex.withLock {
                try {
                    val jsonString = context.assets.open("sins_am.json")
                        .bufferedReader()
                        .use { it.readText() }
                    val type = object : TypeToken<List<SinItem>>() {}.type
                    val sins: List<SinItem> = Gson().fromJson(jsonString, type)
                    val sanitizedSins = sins.map {
                        it.copy(
                            personalNote = it.personalNote ?: "",
                            questionnairePart = if (it.questionnairePart in 1..3) it.questionnairePart else 3,
                            guideTag = it.guideTag ?: "GENERAL",
                            relatedCommandmentAm = it.relatedCommandmentAm ?: "",
                            extraReferencesAm = it.extraReferencesAm ?: ""
                        )
                    }
                    if (sinDao.getSinCount() == 0) {
                        sinDao.insertAll(sanitizedSins)
                    } else {
                        sanitizedSins.forEach { sin ->
                            val existing = sinDao.getSinById(sin.id)
                            if (existing == null) {
                                sinDao.insert(sin)
                            } else if (!existing.isCustom) {
                                sinDao.updatePrepopulatedContent(
                                    id = sin.id,
                                    categoryId = sin.categoryId,
                                    categoryNameAm = sin.categoryNameAm,
                                    titleAm = sin.titleAm,
                                    reflectionQuestionAm = sin.reflectionQuestionAm,
                                    explanationAm = sin.explanationAm,
                                    verseReferenceAm = sin.verseReferenceAm,
                                    verseTextAm = sin.verseTextAm,
                                    questionnairePart = sin.questionnairePart,
                                    guideTag = sin.guideTag,
                                    relatedCommandmentAm = sin.relatedCommandmentAm,
                                    extraReferencesAm = sin.extraReferencesAm
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
