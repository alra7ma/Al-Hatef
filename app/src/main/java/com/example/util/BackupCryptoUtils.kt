package com.example.util

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Real AES-256-GCM encryption utility with PBKDF2 key derivation for password-protected
 * local JSON backups. Zero third-party dependencies.
 */
object BackupCryptoUtils {
    private const val MAGIC = "ALHATEF_ENC_V1:"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 10_000
    private const val KEY_BITS = 256

    fun encrypt(plainText: String, password: String): String {
        if (password.isBlank()) return plainText
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(SALT_LEN + IV_LEN + ciphertext.size)
        System.arraycopy(salt, 0, combined, 0, SALT_LEN)
        System.arraycopy(iv, 0, combined, SALT_LEN, IV_LEN)
        System.arraycopy(ciphertext, 0, combined, SALT_LEN + IV_LEN, ciphertext.size)
        return MAGIC + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun isEncrypted(content: String): Boolean = content.trimStart().startsWith(MAGIC)

    fun decrypt(payload: String, password: String): String {
        val trimmed = payload.trim()
        if (!trimmed.startsWith(MAGIC)) return trimmed
        val raw = Base64.decode(trimmed.removePrefix(MAGIC), Base64.NO_WRAP)
        require(raw.size > SALT_LEN + IV_LEN) { "ملف مشفّر تالف" }
        val salt = raw.copyOfRange(0, SALT_LEN)
        val iv = raw.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ciphertext = raw.copyOfRange(SALT_LEN + IV_LEN, raw.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val bytes = factory.generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
