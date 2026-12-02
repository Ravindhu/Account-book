package com.example.ledgerapp.backup

import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(message: String) : Exception(message)

/**
 * Backup file layout: magic "ABK1" | 16-byte salt | 12-byte IV | AES-256-GCM ciphertext.
 * The key comes from the user's password through PBKDF2-HMAC-SHA256.
 */
object BackupCrypto {
    private val MAGIC = "ABK1".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private val random = SecureRandom()

    fun encrypt(plain: ByteArray, password: String): ByteArray {
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keyFrom(password, salt), GCMParameterSpec(TAG_BITS, iv))
        val body = cipher.doFinal(plain)
        return MAGIC + salt + iv + body
    }

    fun decrypt(data: ByteArray, password: String): ByteArray {
        val header = MAGIC.size + SALT_BYTES + IV_BYTES
        if (data.size <= header || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw BackupException("This file is not an Account Book backup.")
        }
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT_BYTES)
        val iv = data.copyOfRange(MAGIC.size + SALT_BYTES, header)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keyFrom(password, salt), GCMParameterSpec(TAG_BITS, iv))
        return try {
            cipher.doFinal(data, header, data.size - header)
        } catch (error: AEADBadTagException) {
            throw BackupException("Wrong password, or the backup file is damaged.")
        }
    }

    private fun keyFrom(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
