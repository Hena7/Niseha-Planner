package com.example.nisehaplanner.data.security

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.nio.charset.StandardCharsets

private data class SecurityMetadata(
    val saltBase64: String = "",
    val hashBase64: String = "",
    val isBiometricEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val cooldownEndEpochMillis: Long = 0L
)

sealed class UnlockResult {
    object Success : UnlockResult()
    data class InvalidPassword(val remainingAttempts: Int) : UnlockResult()
    data class CooldownActive(val cooldownEndEpochMillis: Long) : UnlockResult()
}

/**
 * Coordinates password authentication (PBKDF2WithHmacSHA256 + random salt),
 * 5-attempt / 30s lockout cooldown, session auto-lock, and secure wipe.
 */
class SecurityManager(
    private val context: Context,
    private val vaultStore: EncryptedVaultStore
) {

    private val gson = Gson()
    private val metaFile: File
        get() = File(context.filesDir, "niseha_sec.bin")

    private val lock = Any()
    private var metadata: SecurityMetadata = readMetadataLocked()

    private val _hasPasswordSet = MutableStateFlow(metadata.hasConfiguredPassword())
    val hasPasswordSet: StateFlow<Boolean> = _hasPasswordSet.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(metadata.isBiometricEnabled)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _failedAttempts = MutableStateFlow(metadata.failedAttempts)
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    private val _cooldownEndEpochMillis = MutableStateFlow(metadata.cooldownEndEpochMillis)
    val cooldownEndEpochMillis: StateFlow<Long> = _cooldownEndEpochMillis.asStateFlow()

    private val _isSessionUnlocked = MutableStateFlow(!metadata.hasConfiguredPassword())
    val isSessionUnlocked: StateFlow<Boolean> = _isSessionUnlocked.asStateFlow()

    private val _requiresSecuritySetupRedirect = MutableStateFlow(false)
    val requiresSecuritySetupRedirect: StateFlow<Boolean> = _requiresSecuritySetupRedirect.asStateFlow()

    init {
        if (!metadata.hasConfiguredPassword()) {
            vaultStore.unlockFromDisk()
        }
    }

    fun setupPassword(password: String): Boolean {
        if (!CryptoEngine.isValidPassword(password)) return false
        synchronized(lock) {
            val salt = CryptoEngine.generateSalt()
            val hash = CryptoEngine.hashPassword(password, salt)
            metadata = SecurityMetadata(
                saltBase64 = CryptoEngine.encodeBase64(salt),
                hashBase64 = CryptoEngine.encodeBase64(hash),
                isBiometricEnabled = metadata.isBiometricEnabled,
                failedAttempts = 0,
                cooldownEndEpochMillis = 0L
            )
            writeMetadataLocked(metadata)
            publishMetadataLocked()
            vaultStore.unlockFromDisk()
            _isSessionUnlocked.value = true
            _requiresSecuritySetupRedirect.value = false
            return true
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        synchronized(lock) {
            if (!metadata.hasConfiguredPassword() && enabled) return
            metadata = metadata.copy(isBiometricEnabled = enabled)
            writeMetadataLocked(metadata)
            publishMetadataLocked()
        }
    }

    fun verifyAndUnlock(
        password: String,
        nowMillis: Long = System.currentTimeMillis()
    ): UnlockResult {
        synchronized(lock) {
            if (!metadata.hasConfiguredPassword()) {
                vaultStore.unlockFromDisk()
                _isSessionUnlocked.value = true
                return UnlockResult.Success
            }

            if (nowMillis < metadata.cooldownEndEpochMillis) {
                return UnlockResult.CooldownActive(metadata.cooldownEndEpochMillis)
            }

            // If previous cooldown already elapsed, reset counter before checking new attempt
            if (metadata.cooldownEndEpochMillis > 0L && nowMillis >= metadata.cooldownEndEpochMillis) {
                metadata = metadata.copy(failedAttempts = 0, cooldownEndEpochMillis = 0L)
            }

            val matches = CryptoEngine.verifyPassword(
                password = password,
                saltBase64 = metadata.saltBase64,
                expectedHashBase64 = metadata.hashBase64
            )

            if (matches) {
                metadata = metadata.copy(failedAttempts = 0, cooldownEndEpochMillis = 0L)
                writeMetadataLocked(metadata)
                publishMetadataLocked()
                vaultStore.unlockFromDisk()
                _isSessionUnlocked.value = true
                return UnlockResult.Success
            } else {
                val nextAttempts = metadata.failedAttempts + 1
                return if (nextAttempts >= CryptoEngine.MAX_FAILED_ATTEMPTS) {
                    val cooldownUntil = nowMillis + CryptoEngine.LOCKOUT_DURATION_MS
                    metadata = metadata.copy(
                        failedAttempts = nextAttempts,
                        cooldownEndEpochMillis = cooldownUntil
                    )
                    writeMetadataLocked(metadata)
                    publishMetadataLocked()
                    UnlockResult.CooldownActive(cooldownUntil)
                } else {
                    metadata = metadata.copy(failedAttempts = nextAttempts)
                    writeMetadataLocked(metadata)
                    publishMetadataLocked()
                    UnlockResult.InvalidPassword(CryptoEngine.MAX_FAILED_ATTEMPTS - nextAttempts)
                }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        nowMillis: Long = System.currentTimeMillis()
    ): UnlockResult {
        if (!CryptoEngine.isValidPassword(newPassword)) {
            return UnlockResult.InvalidPassword(
                (CryptoEngine.MAX_FAILED_ATTEMPTS - metadata.failedAttempts).coerceAtLeast(0)
            )
        }
        synchronized(lock) {
            val authResult = verifyAndUnlock(currentPassword, nowMillis)
            if (authResult !is UnlockResult.Success) {
                return authResult
            }
            val salt = CryptoEngine.generateSalt()
            val hash = CryptoEngine.hashPassword(newPassword, salt)
            metadata = metadata.copy(
                saltBase64 = CryptoEngine.encodeBase64(salt),
                hashBase64 = CryptoEngine.encodeBase64(hash),
                failedAttempts = 0,
                cooldownEndEpochMillis = 0L
            )
            writeMetadataLocked(metadata)
            publishMetadataLocked()
            return UnlockResult.Success
        }
    }

    fun unlockWithBiometric(nowMillis: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            if (!metadata.hasConfiguredPassword() || !metadata.isBiometricEnabled) return false
            if (nowMillis < metadata.cooldownEndEpochMillis) return false
            metadata = metadata.copy(failedAttempts = 0, cooldownEndEpochMillis = 0L)
            writeMetadataLocked(metadata)
            publishMetadataLocked()
            vaultStore.unlockFromDisk()
            _isSessionUnlocked.value = true
            return true
        }
    }

    fun lockSession() {
        synchronized(lock) {
            if (metadata.hasConfiguredPassword()) {
                _isSessionUnlocked.value = false
                vaultStore.lockInMemory()
            }
        }
    }

    fun clearExpiredCooldown(nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            if (metadata.cooldownEndEpochMillis > 0L && nowMillis >= metadata.cooldownEndEpochMillis) {
                metadata = metadata.copy(failedAttempts = 0, cooldownEndEpochMillis = 0L)
                writeMetadataLocked(metadata)
                publishMetadataLocked()
            }
        }
    }

    suspend fun wipeAllDataAndResetSecurity(wipeDatabaseTables: suspend () -> Unit) {
        wipeDatabaseTables()
        synchronized(lock) {
            vaultStore.wipeVault()
            val file = metaFile
            if (file.exists()) {
                val len = file.length().toInt().coerceAtLeast(0)
                if (len > 0) {
                    file.writeBytes(ByteArray(len))
                }
                file.delete()
            }
            val tmpFile = File(context.filesDir, "niseha_sec.bin.tmp")
            if (tmpFile.exists()) {
                tmpFile.delete()
            }
            metadata = SecurityMetadata()
            publishMetadataLocked()
            _isSessionUnlocked.value = true
            _requiresSecuritySetupRedirect.value = true
        }
    }

    fun consumeSecuritySetupRedirect() {
        _requiresSecuritySetupRedirect.value = false
    }

    private fun publishMetadataLocked() {
        _hasPasswordSet.value = metadata.hasConfiguredPassword()
        _isBiometricEnabled.value = metadata.isBiometricEnabled
        _failedAttempts.value = metadata.failedAttempts
        _cooldownEndEpochMillis.value = metadata.cooldownEndEpochMillis
    }

    private fun SecurityMetadata.hasConfiguredPassword(): Boolean {
        return saltBase64.isNotBlank() && hashBase64.isNotBlank()
    }

    private fun readMetadataLocked(): SecurityMetadata {
        val file = metaFile
        if (!file.exists()) return SecurityMetadata()
        return try {
            val encrypted = file.readBytes()
            if (encrypted.isEmpty()) return SecurityMetadata()
            val key = KeystoreKeyProvider.getOrCreateSecretKey()
            val decrypted = CryptoEngine.decryptAesGcm(encrypted, key)
            val json = String(decrypted, StandardCharsets.UTF_8)
            gson.fromJson(json, SecurityMetadata::class.java) ?: SecurityMetadata()
        } catch (e: Exception) {
            e.printStackTrace()
            SecurityMetadata()
        }
    }

    private fun writeMetadataLocked(meta: SecurityMetadata) {
        val jsonBytes = gson.toJson(meta).toByteArray(StandardCharsets.UTF_8)
        val key = KeystoreKeyProvider.getOrCreateSecretKey()
        val encrypted = CryptoEngine.encryptAesGcm(jsonBytes, key, supplyIv = false)
        val tmpFile = File(context.filesDir, "niseha_sec.bin.tmp")
        tmpFile.writeBytes(encrypted)
        if (!tmpFile.renameTo(metaFile)) {
            metaFile.writeBytes(encrypted)
            tmpFile.delete()
        }
    }
}
