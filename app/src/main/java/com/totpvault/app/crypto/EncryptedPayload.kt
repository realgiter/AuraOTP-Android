package com.totpvault.app.crypto

import kotlinx.serialization.Serializable

/**
 * The ONLY cryptographic representation of a TOTP secret ever persisted to disk.
 * Contains strictly ciphertext and non-secret parameters (salt, IV, KDF metadata).
 * Plaintext secret bytes and user passwords are NEVER stored here.
 */
@Serializable
data class EncryptedPayload(
    val cipher: String = AesGcmCrypto.CIPHER_NAME,
    val kdf: String = AesGcmCrypto.KDF_NAME,
    val iterations: Int = AesGcmCrypto.DEFAULT_ITERATIONS,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String
)
