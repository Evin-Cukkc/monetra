package com.monetra.app.utils

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN hashing: PBKDF2-HMAC-SHA256 with a random 16-byte salt per PIN and a high iteration count.
 * Stored format: "iterations:saltBase64:hashBase64". Comparison is constant-time.
 */
object PinHasher {
    const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    fun hash(pin: String, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun encode(pin: String): String {
        val salt = newSalt()
        val b64 = Base64.getEncoder()
        return "$ITERATIONS:${b64.encodeToString(salt)}:${b64.encodeToString(hash(pin, salt))}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        return try {
            val dec = Base64.getDecoder()
            MessageDigest.isEqual(hash(pin, dec.decode(parts[1]), iterations), dec.decode(parts[2]))
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
