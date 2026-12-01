package com.example.ledgerapp.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

class SecureStorageKey(context: Context) {
    private val keyFile = File(context.filesDir, "secure-store/database-key")

    fun getOrCreate(): ByteArray {
        return try {
            val wrappingKey = getOrCreateWrappingKey()
            if (keyFile.exists()) {
                decrypt(wrappingKey, keyFile.readBytes())
            } else {
                val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
                encryptAndSave(wrappingKey, passphrase)
                passphrase
            }
        } catch (error: GeneralSecurityException) {
            throw SecureStorageException(
                "Encrypted account data could not be unlocked. Your data has not been deleted.",
                error,
            )
        } catch (error: IOException) {
            throw SecureStorageException(
                "Secure account storage could not be accessed. Check device storage and try again.",
                error,
            )
        }
    }

    private fun getOrCreateWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null)
        if (existingKey != null) {
            return existingKey as? SecretKey
                ?: throw GeneralSecurityException("Stored database wrapping key is invalid.")
        }

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }

    private fun encryptAndSave(wrappingKey: SecretKey, passphrase: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, wrappingKey)
        }
        val storedKey = ByteArrayOutputStream().use { output ->
            output.write(cipher.iv)
            output.write(cipher.doFinal(passphrase))
            output.toByteArray()
        }
        val parent = keyFile.parentFile ?: throw IOException("Secure storage directory is unavailable.")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Secure storage directory could not be created.")
        }
        val temporaryFile = File(parent, "${keyFile.name}.tmp")
        FileOutputStream(temporaryFile).use { output ->
            output.write(storedKey)
            output.fd.sync()
        }
        if (!temporaryFile.renameTo(keyFile)) {
            temporaryFile.delete()
            throw IOException("Database key could not be saved.")
        }
    }

    private fun decrypt(wrappingKey: SecretKey, storedKey: ByteArray): ByteArray {
        if (storedKey.size <= GCM_IV_LENGTH) {
            throw GeneralSecurityException("Stored database key is incomplete.")
        }
        val iv = storedKey.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = storedKey.copyOfRange(GCM_IV_LENGTH, storedKey.size)
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
            doFinal(ciphertext)
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "account_book_database_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_LENGTH = 128
    }
}
