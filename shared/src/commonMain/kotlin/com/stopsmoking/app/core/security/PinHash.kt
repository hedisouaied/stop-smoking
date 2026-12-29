package com.stopsmoking.app.core.security

import kotlin.io.encoding.Base64

/** Salted PBKDF2 hash; the PIN itself is never stored. */
class PinHash private constructor(private val salt: ByteArray, private val hash: ByteArray) {

    fun matches(pin: String): Boolean = sameBytes(hash, derive(pin, salt))

    fun encoded(): String = "${Base64.encode(salt)}:${Base64.encode(hash)}"

    companion object {
        const val PIN_LENGTH = 6
        private const val ITERATIONS = 120_000

        fun create(pin: String): PinHash {
            require(pin.length == PIN_LENGTH && pin.all(Char::isDigit))
            val salt = Crypto.randomBytes(16)
            return PinHash(salt, derive(pin, salt))
        }

        fun decode(text: String): PinHash {
            val (salt, hash) = text.split(':').map { Base64.decode(it) }
            return PinHash(salt, hash)
        }

        private fun derive(pin: String, salt: ByteArray): ByteArray =
            Crypto.deriveKey(pin, salt, ITERATIONS)

        /** Takes the same time wherever the first difference is. */
        private fun sameBytes(a: ByteArray, b: ByteArray): Boolean =
            a.size == b.size && a.indices.fold(0) { diff, i -> diff or (a[i].toInt() xor b[i].toInt()) } == 0
    }
}
