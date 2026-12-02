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
            if (sinDao.getSinCount() == 0) {
                populateDatabase(context, sinDao)
            }
        }

        suspend fun populateDatabase(context: Context, sinDao: SinDao) {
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
                sinDao.insertAll(sanitizedSins)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
