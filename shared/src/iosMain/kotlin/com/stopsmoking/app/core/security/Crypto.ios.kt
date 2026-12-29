@file:OptIn(ExperimentalForeignApi::class, DelicateCryptographyApi::class)

package com.stopsmoking.app.core.security

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.providers.cryptokit.CryptoKit
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

actual object Crypto {
    actual fun randomBytes(size: Int): ByteArray = ByteArray(size).also { bytes ->
        val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
        check(status == errSecSuccess) { "No secure random numbers available" }
    }

    actual fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray = ByteArray(32).also { key ->
        val status = key.usePinned { out ->
            salt.usePinned {
                CCKeyDerivationPBKDF(
                    kCCPBKDF2, password, password.encodeToByteArray().size.convert(),
                    it.addressOf(0).reinterpret(), salt.size.convert(),
                    kCCPRFHmacAlgSHA256, iterations.convert(),
                    out.addressOf(0).reinterpret(), key.size.convert(),
                )
            }
        }
        check(status == kCCSuccess) { "Key derivation failed: $status" }
    }

    actual fun seal(key: ByteArray, iv: ByteArray, header: ByteArray, plain: ByteArray): ByteArray =
        cipher(key).encryptWithIvBlocking(iv, plain, header)

    actual fun open(key: ByteArray, iv: ByteArray, header: ByteArray, sealed: ByteArray): ByteArray? =
        // CryptoKit reports a wrong key and a changed file with the same error.
        runCatching { cipher(key).decryptWithIvBlocking(iv, sealed, header) }.getOrNull()

    private fun cipher(key: ByteArray) = CryptographyProvider.CryptoKit.get(AES.GCM)
        .keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, key).cipher()
}
