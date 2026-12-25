package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2-HMAC-SHA256 PIN hasher with constant-time comparison
 * and backward-compatible verification for legacy unsalted/static-salted SHA-256 hashes.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val PREFIX = "pbkdf2"
    private val random = SecureRandom()

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val derived = derive(pin.toCharArray(), salt, ITERATIONS)
        return "$PREFIX$$ITERATIONS$${salt.toHex()}$${derived.toHex()}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (pin.isBlank() || storedHash.isBlank()) return false
        return if (storedHash.startsWith("$PREFIX$")) {
            val parts = storedHash.split("$")
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            val salt = parts[2].hexToBytes() ?: return false
            val expected = parts[3].hexToBytes() ?: return false
            val actual = derive(pin.toCharArray(), salt, iterations)
            MessageDigest.isEqual(actual, expected)
        } else {
            // Legacy static-salt SHA-256 verification so existing local accounts stay accessible
            val legacyDigest = MessageDigest.getInstance("SHA-256")
                .digest("IBOS_SALT:$pin".toByteArray(Charsets.UTF_8))
            val expected = storedHash.hexToBytes() ?: return false
            MessageDigest.isEqual(legacyDigest, expected)
        }
    }

    fun needsRehash(storedHash: String): Boolean = !storedHash.startsWith("$PREFIX$")

    private fun derive(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { i ->
                substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
