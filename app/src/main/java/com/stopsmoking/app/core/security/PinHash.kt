package com.stopsmoking.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Salted PBKDF2 hash; the PIN itself is never stored. */
class PinHash private constructor(private val salt: ByteArray, private val hash: ByteArray) {

    fun matches(pin: String): Boolean = MessageDigest.isEqual(hash, derive(pin, salt))

    fun encoded(): String = Base64.getEncoder().let { "${it.encodeToString(salt)}:${it.encodeToString(hash)}" }

    companion object {
        const val PIN_LENGTH = 6
        private const val ITERATIONS = 120_000

        fun create(pin: String): PinHash {
            require(pin.length == PIN_LENGTH && pin.all(Char::isDigit))
            val salt = ByteArray(16).also(SecureRandom()::nextBytes)
            return PinHash(salt, derive(pin, salt))
        }

        fun decode(text: String): PinHash {
            val (salt, hash) = text.split(':').map(Base64.getDecoder()::decode)
            return PinHash(salt, hash)
        }

        private fun derive(pin: String, salt: ByteArray): ByteArray =
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256))
                .encoded
    }
}
