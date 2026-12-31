package com.stopsmoking.app.core.backup

import com.stopsmoking.app.core.security.Crypto

/** Why a file cannot be restored; the texts are in core/i18n. */
enum class BackupProblem { NOT_A_BACKUP, NEWER_VERSION, DAMAGED, WRONG_PASSWORD, INVALID }

class BackupException(val problem: BackupProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/**
 * Password-encrypted container: "STSM" | format (1) | iterations (4) | salt (16) | iv (12) |
 * AES-256-GCM ciphertext and tag. The header is authenticated as well, so any changed byte makes
 * decryption fail.
 */
object BackupCrypto {
    const val MIN_PASSWORD = 8
    private val MAGIC = "STSM".encodeToByteArray()
    private const val FORMAT: Byte = 1
    private const val ITERATIONS = 310_000
    private const val SALT = 16
    private const val IV = 12
    private const val HEADER = 4 + 1 + 4 + SALT + IV

    fun encrypt(plain: ByteArray, password: String): ByteArray {
        require(password.length >= MIN_PASSWORD)
        val salt = Crypto.randomBytes(SALT)
        val iv = Crypto.randomBytes(IV)
        val header = MAGIC + FORMAT + ITERATIONS.toBytes() + salt + iv
        return header + Crypto.seal(Crypto.deriveKey(password, salt, ITERATIONS), iv, header, plain)
    }

    fun decrypt(file: ByteArray, password: String): ByteArray {
        if (file.size <= HEADER || !file.copyOf(4).contentEquals(MAGIC)) {
            throw BackupException(BackupProblem.NOT_A_BACKUP)
        }
        if (file[4] != FORMAT) throw BackupException(BackupProblem.NEWER_VERSION)
        val iterations = file.intAt(5)
        // The count comes from an untrusted file: bound it so that it cannot hang the app.
        if (iterations !in 1..2_000_000) throw BackupException(BackupProblem.DAMAGED)
        val salt = file.copyOfRange(9, 9 + SALT)
        val iv = file.copyOfRange(9 + SALT, HEADER)
        val sealed = file.copyOfRange(HEADER, file.size)
        return Crypto.open(Crypto.deriveKey(password, salt, iterations), iv, file.copyOf(HEADER), sealed)
            ?: throw BackupException(BackupProblem.WRONG_PASSWORD)
    }

    // Big-endian, as in the first version of the format.
    private fun Int.toBytes() = ByteArray(4) { (this shr (24 - 8 * it)).toByte() }
    private fun ByteArray.intAt(at: Int) = (0..3).fold(0) { value, i -> (value shl 8) or (this[at + i].toInt() and 0xFF) }
}
