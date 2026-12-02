package com.example.nisehaplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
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

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "niseha_planner_db"
                )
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
                            personalNote = it.personalNote ?: ""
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
                                    verseTextAm = sin.verseTextAm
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
