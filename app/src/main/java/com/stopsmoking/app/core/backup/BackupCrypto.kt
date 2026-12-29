package com.stopsmoking.app.core.backup

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Password-encrypted container: "STSM" | format (1) | iterations (4) | salt (16) | iv (12) |
 * AES-256-GCM ciphertext and tag. The header is authenticated as well, so any changed byte makes
 * decryption fail.
 */
object BackupCrypto {
    const val MIN_PASSWORD = 8
    private val MAGIC = "STSM".toByteArray()
    private const val FORMAT: Byte = 1
    private const val ITERATIONS = 310_000
    private const val HEADER = 4 + 1 + 4 + 16 + 12

    fun encrypt(plain: ByteArray, password: String): ByteArray {
        require(password.length >= MIN_PASSWORD)
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val header = ByteBuffer.allocate(HEADER)
            .put(MAGIC).put(FORMAT).putInt(ITERATIONS).put(salt).put(iv).array()
        val cipher = cipher(Cipher.ENCRYPT_MODE, password, salt, iv, ITERATIONS, header)
        return header + cipher.doFinal(plain)
    }

    fun decrypt(file: ByteArray, password: String): ByteArray {
        if (file.size <= HEADER || !file.copyOf(4).contentEquals(MAGIC)) {
            throw BackupException("This is not a Stop Smoking backup file.")
        }
        val buffer = ByteBuffer.wrap(file).position(4) as ByteBuffer
        if (buffer.get() != FORMAT) throw BackupException("This backup was made by a newer version of the app.")
        val iterations = buffer.getInt()
        // The count comes from an untrusted file: bound it so that it cannot hang the app.
        if (iterations !in 1..2_000_000) throw BackupException("This backup file is damaged.")
        val salt = ByteArray(16).also(buffer::get)
        val iv = ByteArray(12).also(buffer::get)
        return try {
            cipher(Cipher.DECRYPT_MODE, password, salt, iv, iterations, file.copyOf(HEADER))
                .doFinal(file, HEADER, file.size - HEADER)
        } catch (e: GeneralSecurityException) {
            throw BackupException("Wrong password, or the backup file is damaged.", e)
        }
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray, iterations: Int, header: ByteArray): Cipher {
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, iterations, 256)).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            updateAAD(header)
        }
    }
}
