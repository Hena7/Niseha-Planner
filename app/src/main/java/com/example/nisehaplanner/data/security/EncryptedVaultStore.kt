package com.example.nisehaplanner.data.security

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.nio.charset.StandardCharsets

data class CustomSinPayload(
    val id: Int,
    val categoryId: Int,
    val categoryNameAm: String,
    val titleAm: String,
    val personalNote: String,
    val isSelected: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class PenanceNotePayload(
    val id: Int,
    val titleAm: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class VaultPayload(
    val selectedBuiltInIds: Set<Int> = emptySet(),
    val builtInNotes: Map<Int, String> = emptyMap(),
    val customSins: List<CustomSinPayload> = emptyList(),
    val penanceNotes: List<PenanceNotePayload> = emptyList(),
    val confessionHistoryTimestamps: List<Long> = emptyList(),
    val nextCustomSinId: Int = -1,
    val nextPenanceId: Int = 1
)

/**
 * Stores all sensitive user confession data encrypted at rest with Android Keystore AES-256-GCM.
 */
class EncryptedVaultStore(private val context: Context) {

    private val gson = Gson()
    private val vaultFile: File
        get() = File(context.filesDir, "niseha_vault.bin")

    private val lock = Any()
    private val _vaultState = MutableStateFlow(VaultPayload())
    val vaultState: StateFlow<VaultPayload> = _vaultState.asStateFlow()

    fun unlockFromDisk() {
        synchronized(lock) {
            _vaultState.value = readFromDiskLocked()
        }
    }

    fun lockInMemory() {
        synchronized(lock) {
            _vaultState.value = VaultPayload()
        }
    }

    fun updateVault(transform: (VaultPayload) -> VaultPayload): VaultPayload {
        synchronized(lock) {
            val current = if (vaultFile.exists() && _vaultState.value == VaultPayload()) {
                readFromDiskLocked()
            } else {
                _vaultState.value
            }
            val updated = transform(current)
            writeToDiskLocked(updated)
            _vaultState.value = updated
            return updated
        }
    }

    fun wipeVault() {
        synchronized(lock) {
            val file = vaultFile
            if (file.exists()) {
                val len = file.length().toInt().coerceAtLeast(0)
                if (len > 0) {
                    file.writeBytes(ByteArray(len))
                }
                file.delete()
            }
            val tmpFile = File(context.filesDir, "niseha_vault.bin.tmp")
            if (tmpFile.exists()) {
                tmpFile.delete()
            }
            _vaultState.value = VaultPayload()
        }
    }

    private fun readFromDiskLocked(): VaultPayload {
        val file = vaultFile
        if (!file.exists()) return VaultPayload()
        return try {
            val encrypted = file.readBytes()
            if (encrypted.isEmpty()) return VaultPayload()
            val key = KeystoreKeyProvider.getOrCreateSecretKey()
            val decrypted = CryptoEngine.decryptAesGcm(encrypted, key)
            val json = String(decrypted, StandardCharsets.UTF_8)
            val parsed = gson.fromJson(json, VaultPayload::class.java)
            sanitize(parsed)
        } catch (e: Exception) {
            e.printStackTrace()
            VaultPayload()
        }
    }

    private fun writeToDiskLocked(payload: VaultPayload) {
        val jsonBytes = gson.toJson(payload).toByteArray(StandardCharsets.UTF_8)
        val key = KeystoreKeyProvider.getOrCreateSecretKey()
        val encrypted = CryptoEngine.encryptAesGcm(jsonBytes, key, supplyIv = false)
        val tmpFile = File(context.filesDir, "niseha_vault.bin.tmp")
        tmpFile.writeBytes(encrypted)
        if (!tmpFile.renameTo(vaultFile)) {
            vaultFile.writeBytes(encrypted)
            tmpFile.delete()
        }
    }

    private fun sanitize(parsed: VaultPayload?): VaultPayload {
        if (parsed == null) return VaultPayload()
        return VaultPayload(
            selectedBuiltInIds = parsed.selectedBuiltInIds ?: emptySet(),
            builtInNotes = parsed.builtInNotes ?: emptyMap(),
            customSins = parsed.customSins ?: emptyList(),
            penanceNotes = parsed.penanceNotes ?: emptyList(),
            confessionHistoryTimestamps = parsed.confessionHistoryTimestamps ?: emptyList(),
            nextCustomSinId = if (parsed.nextCustomSinId < 0) parsed.nextCustomSinId else -1,
            nextPenanceId = if (parsed.nextPenanceId > 0) parsed.nextPenanceId else 1
        )
    }
}
