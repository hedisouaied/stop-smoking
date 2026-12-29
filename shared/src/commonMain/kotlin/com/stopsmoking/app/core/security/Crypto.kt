package com.stopsmoking.app.core.security

/**
 * The three primitives the app needs, from the cryptography built into each system. Both sides give
 * the same bytes, so a backup made on Android opens on an iPhone and the other way round.
 */
expect object Crypto {
    fun randomBytes(size: Int): ByteArray

    /** PBKDF2 with HMAC-SHA256 over the UTF-8 password; 32 bytes. */
    fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray

    /** AES-256-GCM; returns the ciphertext followed by the 16-byte tag. */
    fun seal(key: ByteArray, iv: ByteArray, header: ByteArray, plain: ByteArray): ByteArray

    /** Reverses [seal]; null when the key is wrong or any byte was changed. */
    fun open(key: ByteArray, iv: ByteArray, header: ByteArray, sealed: ByteArray): ByteArray?
}
