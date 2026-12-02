package com.example.nisehaplanner

import com.example.nisehaplanner.data.security.CryptoEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator

class CryptoEngineTest {

    @Test
    fun passwordLengthValidation_enforces4To8Characters() {
        assertFalse(CryptoEngine.isValidPassword(""))
        assertFalse(CryptoEngine.isValidPassword("123"))
        assertTrue(CryptoEngine.isValidPassword("1234"))
        assertTrue(CryptoEngine.isValidPassword("pass12"))
        assertTrue(CryptoEngine.isValidPassword("12345678"))
        assertFalse(CryptoEngine.isValidPassword("123456789"))
    }

    @Test
    fun pbkdf2Hashing_usesRandomSaltAndVerifiesCorrectPassword() {
        val salt1 = CryptoEngine.generateSalt()
        val salt2 = CryptoEngine.generateSalt()
        assertFalse(salt1.contentEquals(salt2))

        val hash1 = CryptoEngine.hashPassword("niseha1", salt1)
        val hash2 = CryptoEngine.hashPassword("niseha1", salt2)
        assertFalse(hash1.contentEquals(hash2))

        val salt1B64 = CryptoEngine.encodeBase64(salt1)
        val hash1B64 = CryptoEngine.encodeBase64(hash1)

        assertTrue(CryptoEngine.verifyPassword("niseha1", salt1B64, hash1B64))
        assertFalse(CryptoEngine.verifyPassword("niseha2", salt1B64, hash1B64))
        assertFalse(CryptoEngine.verifyPassword("", salt1B64, hash1B64))
    }

    @Test
    fun aes256Gcm_roundTripsAmharicTextAndDetectsTampering() {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey = keyGen.generateKey()

        val plaintext = "የግል የንስሐ ማስታወሻ እና ቀኖና".toByteArray(StandardCharsets.UTF_8)
        val encrypted1 = CryptoEngine.encryptAesGcm(plaintext, secretKey, supplyIv = true)
        val encrypted2 = CryptoEngine.encryptAesGcm(plaintext, secretKey, supplyIv = true)

        assertNotEquals(
            CryptoEngine.encodeBase64(encrypted1),
            CryptoEngine.encodeBase64(encrypted2)
        )

        val decrypted = CryptoEngine.decryptAesGcm(encrypted1, secretKey)
        assertArrayEquals(plaintext, decrypted)
        assertEquals("የግል የንስሐ ማስታወሻ እና ቀኖና", String(decrypted, StandardCharsets.UTF_8))

        // Tamper last byte and verify GCM authentication tag rejects it
        val tampered = encrypted1.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        var threwTagError = false
        try {
            CryptoEngine.decryptAesGcm(tampered, secretKey)
        } catch (_: AEADBadTagException) {
            threwTagError = true
        }
        assertTrue(threwTagError)
    }
}
