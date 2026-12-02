package com.example.nisehaplanner

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.nisehaplanner.data.local.AppDatabase
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.repository.PlannerRepository
import com.example.nisehaplanner.data.security.EncryptedVaultStore
import com.example.nisehaplanner.data.security.SecurityManager

class NisehaPlannerApplication : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val userPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val vaultStore by lazy { EncryptedVaultStore(this) }
    val securityManager by lazy { SecurityManager(this, vaultStore) }
    val repository by lazy {
        PlannerRepository(
            this,
            database.sinDao(),
            database.confessionHistoryDao(),
            database.penanceNoteDao(),
            userPreferencesRepository,
            vaultStore
        )
    }

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    // Auto-lock session and clear decrypted vault from memory when app enters background
                    securityManager.lockSession()
                }
            }
        )
    }
}
