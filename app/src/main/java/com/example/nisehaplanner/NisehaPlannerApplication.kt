package com.example.nisehaplanner

import android.app.Application
import com.example.nisehaplanner.data.local.AppDatabase
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.repository.PlannerRepository

class NisehaPlannerApplication : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val userPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository by lazy {
        PlannerRepository(
            this,
            database.sinDao(),
            database.confessionHistoryDao(),
            database.penanceNoteDao(),
            userPreferencesRepository
        )
    }
}
