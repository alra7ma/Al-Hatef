package com.example.util

import android.util.Base64
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Real AES-256-GCM encryption utility with PBKDF2-HMAC-SHA256 key derivation for password-protected
 * local JSON backups. Zero third-party dependencies.
 * Writes V2 (100,000 iterations) and seamlessly decrypts legacy V1 (10,000 iterations).
 */
object BackupCryptoUtils {
    private const val MAGIC_PREFIX = "ALHATEF_ENC_V"
    private const val MAGIC_V1 = "ALHATEF_ENC_V1:"
    private const val MAGIC_V2 = "ALHATEF_ENC_V2:"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_LEN = 16
    private const val ITERATIONS_V1 = 10_000
    private const val ITERATIONS_V2 = 100_000
    private const val KEY_BITS = 256

    fun encrypt(plainText: String, password: String): String {
        if (password.isBlank()) return plainText
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        var ciphertext: ByteArray? = null
        var combined: ByteArray? = null
        return try {
            val key = deriveKey(password, salt, ITERATIONS_V2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            combined = ByteArray(SALT_LEN + IV_LEN + ciphertext.size)
            System.arraycopy(salt, 0, combined, 0, SALT_LEN)
            System.arraycopy(iv, 0, combined, SALT_LEN, IV_LEN)
            System.arraycopy(ciphertext, 0, combined, SALT_LEN + IV_LEN, ciphertext.size)
            MAGIC_V2 + Base64.encodeToString(combined, Base64.NO_WRAP)
        } finally {
            salt.fill(0)
            iv.fill(0)
            ciphertext?.fill(0)
            combined?.fill(0)
        }
    }

    fun isEncrypted(content: String): Boolean {
        val t = content.trimStart()
        return t.startsWith(MAGIC_PREFIX)
    }

    fun decrypt(payload: String, password: String): String {
        val trimmed = payload.trim()
        val (encoded, iterations) = when {
            trimmed.startsWith(MAGIC_V2) -> trimmed.removePrefix(MAGIC_V2) to ITERATIONS_V2
            trimmed.startsWith(MAGIC_V1) -> trimmed.removePrefix(MAGIC_V1) to ITERATIONS_V1
            trimmed.startsWith(MAGIC_PREFIX) -> throw IllegalArgumentException("إصدار التشفير غير مدعوم في هذه النسخة")
            else -> return trimmed
        }
        require(password.isNotBlank()) { "أدخل كلمة مرور فك التشفير" }
        require(encoded.isNotBlank()) { "ملف مشفّر تالف" }
        val raw = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }
            .getOrElse { throw IllegalArgumentException("ملف مشفّر تالف") }
        require(raw.size >= SALT_LEN + IV_LEN + GCM_TAG_LEN) { "ملف مشفّر تالف" }
        val salt = raw.copyOfRange(0, SALT_LEN)
        val iv = raw.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ciphertext = raw.copyOfRange(SALT_LEN + IV_LEN, raw.size)
        return try {
            val key = deriveKey(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: GeneralSecurityException) {
            throw IllegalArgumentException("كلمة المرور غير صحيحة أو الملف المشفّر تالف")
        } finally {
            salt.fill(0)
            iv.fill(0)
            ciphertext.fill(0)
            raw.fill(0)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        var bytes: ByteArray? = null
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            bytes = factory.generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
            bytes?.fill(0)
        }
    }
}
