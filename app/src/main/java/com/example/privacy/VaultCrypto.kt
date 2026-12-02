package com.example.privacy

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Provides salted slow password hashing (PBKDF2WithHmacSHA256) and exponential
 * lockout calculation for Ghost Vault. Never stores plaintext credentials or notification OTPs.
 */
object VaultCrypto {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltBase64(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hashSecret(secret: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return derived.toHex()
    }

    fun verifySecret(candidate: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashSecret(candidate, saltHex).hexToBytes()
        val expected = expectedHashHex.hexToBytes()
        return MessageDigest.isEqual(actual, expected)
    }

    fun computeLockoutMs(failedAttempts: Int, nowMs: Long = System.currentTimeMillis()): Long {
        if (failedAttempts < 3) return 0L
        val exponent = (failedAttempts - 3).coerceAtMost(5)
        val cooldownSeconds = 15L shl exponent // 15s, 30s, 60s, 120s, 240s, 480s
        return nowMs + cooldownSeconds * 1000L
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val clean = trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
