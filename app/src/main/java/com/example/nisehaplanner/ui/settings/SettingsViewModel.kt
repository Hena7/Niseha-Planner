package com.example.nisehaplanner.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.repository.PlannerRepository
import com.example.nisehaplanner.data.security.SecurityManager
import com.example.nisehaplanner.data.security.UnlockResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val securityManager: SecurityManager,
    private val repository: PlannerRepository
) : ViewModel() {

    val hasPasswordSet: StateFlow<Boolean> = securityManager.hasPasswordSet
    val isBiometricEnabled: StateFlow<Boolean> = securityManager.isBiometricEnabled
    val isSessionUnlocked: StateFlow<Boolean> = securityManager.isSessionUnlocked
    val failedAttempts: StateFlow<Int> = securityManager.failedAttempts
    val cooldownEndEpochMillis: StateFlow<Long> = securityManager.cooldownEndEpochMillis
    val requiresSecuritySetupRedirect: StateFlow<Boolean> = securityManager.requiresSecuritySetupRedirect

    val isFlagSecureEnabled: StateFlow<Boolean> = userPreferencesRepository.isFlagSecureEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val fontScale: StateFlow<Float> = userPreferencesRepository.fontScale.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 1.0f
    )

    val themeMode: StateFlow<Int> = userPreferencesRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val isDynamicColorEnabled: StateFlow<Boolean> = userPreferencesRepository.isDynamicColorEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val hasSeenDisclaimer: StateFlow<Boolean?> = userPreferencesRepository.hasSeenDisclaimer.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val loadedAppLanguage: Flow<AppLanguage> = userPreferencesRepository.appLanguage

    val appLanguage: StateFlow<AppLanguage> = userPreferencesRepository.appLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.AMHARIC
    )

    fun setupPassword(password: String): Boolean {
        return securityManager.setupPassword(password)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        securityManager.setBiometricEnabled(enabled)
    }

    fun verifyAndUnlock(password: String): UnlockResult {
        return securityManager.verifyAndUnlock(password)
    }

    fun unlockWithBiometric(): Boolean {
        return securityManager.unlockWithBiometric()
    }

    fun changePassword(currentPassword: String, newPassword: String): UnlockResult {
        return securityManager.changePassword(currentPassword, newPassword)
    }

    fun clearExpiredCooldown() {
        securityManager.clearExpiredCooldown()
    }

    fun wipeAllDataAndResetSecurity(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            securityManager.wipeAllDataAndResetSecurity {
                repository.clearPlaintextDatabaseTables()
            }
            onComplete()
        }
    }

    fun consumeSecuritySetupRedirect() {
        securityManager.consumeSecuritySetupRedirect()
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setFlagSecureEnabled(enabled)
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            userPreferencesRepository.setFontScale(scale)
        }
    }

    fun setThemeMode(mode: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setDynamicColorEnabled(enabled)
        }
    }

    fun markDisclaimerSeen() {
        viewModelScope.launch {
            userPreferencesRepository.setHasSeenDisclaimer(true)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            userPreferencesRepository.setAppLanguage(language)
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(language.code)
            )
        }
    }
}

class SettingsViewModelFactory(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val securityManager: SecurityManager,
    private val repository: PlannerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(userPreferencesRepository, securityManager, repository) as T
    }
}
