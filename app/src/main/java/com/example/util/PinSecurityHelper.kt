package com.example.util

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.ceil

object PinSecurityHelper {
    private const val PREFIX = "PBKDF2"
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 30_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val PREFS_NAME = "alhatef_pin_guard"
    private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
    private const val KEY_LOCKOUT_UNTIL_MS = "lockout_until_ms"
    private const val MAX_LOCKOUT_MS = 300_000L

    private val secureRandom = SecureRandom()

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = pbkdf2(pin, salt, ITERATIONS, KEY_BITS)
        return "$PREFIX$$ITERATIONS$${bytesToHex(salt)}$${bytesToHex(derived)}"
    }

    fun verifyPinHash(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return if (storedHash.startsWith("$PREFIX$")) {
            val parts = storedHash.split('$')
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..200_000 } ?: return false
            val salt = hexToBytes(parts[2]) ?: return false
            val expected = hexToBytes(parts[3]) ?: return false
            val actual = runCatching { pbkdf2(pin, salt, iterations, expected.size * 8) }.getOrNull() ?: return false
            MessageDigest.isEqual(actual, expected)
        } else {
            val legacyCandidate = ArabicPhoneUtils.sha256(pin).toByteArray(Charsets.UTF_8)
            val legacyExpected = storedHash.toByteArray(Charsets.UTF_8)
            MessageDigest.isEqual(legacyCandidate, legacyExpected)
        }
    }

    fun needsUpgrade(storedHash: String): Boolean =
        storedHash.isNotBlank() && !storedHash.startsWith("$PREFIX$")

    internal fun calculateLockoutDurationMs(failedAttempts: Int): Long = when {
        failedAttempts >= 15 -> 300_000L
        failedAttempts >= 10 -> 120_000L
        failedAttempts >= 5 -> 30_000L
        else -> 0L
    }

    @Synchronized
    fun remainingLockoutSec(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val untilMs = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        val remainingMs = (untilMs - nowMs).coerceIn(0L, MAX_LOCKOUT_MS)
        return if (remainingMs == 0L) 0 else ceil(remainingMs / 1000.0).toInt()
    }

    @Synchronized
    fun recordFailure(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockMs = calculateLockoutDurationMs(attempts)
        val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
        if (lockMs > 0L) {
            editor.putLong(KEY_LOCKOUT_UNTIL_MS, nowMs + lockMs)
        }
        editor.commit()
        return if (lockMs > 0L) ceil(lockMs / 1000.0).toInt() else 0
    }

    @Synchronized
    fun resetGuard(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL_MS)
            .commit()
    }

    private fun pbkdf2(pin: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hex = "0123456789abcdef"
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = hex[v ushr 4]
            out[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(out)
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToIntOrNull(16) ?: return null
            val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
