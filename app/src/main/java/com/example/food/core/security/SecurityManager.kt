package com.example.food.core.security

import android.content.Context
import android.util.Base64
import com.example.food.data.model.AuthToken
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class SecurityManager(context: Context) {

    private val prefs = context.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val ITERATIONS = 10_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_BYTES = 16
    }

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = pbkdf2(password, salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$saltB64:$hashB64"
    }

    fun verifyPassword(password: String, hash: String): Boolean {
        val parts = hash.split(":")
        return if (parts.size == 2) {
            try {
                val salt = Base64.decode(parts[0], Base64.NO_WRAP)
                val expected = Base64.decode(parts[1], Base64.NO_WRAP)
                val actual = pbkdf2(password, salt)
                MessageDigest.isEqual(expected, actual)
            } catch (_: Exception) {
                false
            }
        } else {
            // Backwards-compatible fallback for legacy unsalted SHA-256 hex hashes
            val legacyBytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
            val legacyHex = legacyBytes.fold("") { str, it -> str + "%02x".format(it) }
            MessageDigest.isEqual(legacyHex.toByteArray(), hash.toByteArray())
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Simulates JWT generation: base64(userId:role:expiry)
     */
    fun generateSimulatedToken(userId: String, role: String, expiryMinutes: Int): String {
        val expiry = System.currentTimeMillis() + (expiryMinutes.toLong() * 60_000L)
        val payload = "$userId:$role:$expiry"
        return Base64.encodeToString(payload.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeSimulatedToken(token: String): Map<String, String>? {
        return try {
            val decoded = String(Base64.decode(token, Base64.DEFAULT))
            val parts = decoded.split(":")
            if (parts.size == 3) {
                mapOf(
                    "userId" to parts[0],
                    "role" to parts[1],
                    "expiry" to parts[2]
                )
            } else null
        } catch (e: Exception) {
            null
        }
    }

    fun isTokenExpired(token: String): Boolean {
        val payload = decodeSimulatedToken(token) ?: return true
        val expiry = payload["expiry"]?.toLongOrNull() ?: 0L
        return System.currentTimeMillis() > expiry
    }

    fun saveTokens(tokens: AuthToken, sessionId: String? = null) {
        prefs.edit().apply {
            putString("access_token", tokens.accessToken)
            putString("refresh_token", tokens.refreshToken)
            putLong("token_expiry", tokens.expiryTimestamp)
            if (sessionId != null) putString("session_id", sessionId)
            apply()
        }
    }

    fun getSessionId(): String? = prefs.getString("session_id", null)

    fun getTokens(): AuthToken? {
        val access = prefs.getString("access_token", null) ?: return null
        val refresh = prefs.getString("refresh_token", null) ?: return null
        val expiry = prefs.getLong("token_expiry", 0L)
        return AuthToken(access, refresh, expiry)
    }

    fun clearTokens() {
        prefs.edit().clear().apply()
    }
}
