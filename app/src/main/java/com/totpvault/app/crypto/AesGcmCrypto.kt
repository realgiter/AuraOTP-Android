package com.totpvault.app.crypto

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class DecryptionFailedException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Pure in-memory AES-256-GCM authenticated encryption with PBKDF2-HMAC-SHA256 key derivation.
 *
 * Security properties:
 * - Each record generates its own cryptographically random 16-byte salt and 12-byte GCM nonce (IV).
 * - Password is never persisted or hashed to disk; GCM authentication tag verifies correctness.
 * - Derived key bytes and PBEKeySpec password buffers are zeroed immediately in finally blocks.
 * - Optional AAD binds ciphertext to its entry ID to prevent cross-record swapping.
 */
object AesGcmCrypto {
    const val CIPHER_NAME = "AES-256-GCM"
    const val KDF_NAME = "PBKDF2WithHmacSHA256"
    const val DEFAULT_ITERATIONS = 120_000

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun encrypt(
        plaintext: ByteArray,
        password: CharArray,
        aad: ByteArray = ByteArray(0),
        iterations: Int = DEFAULT_ITERATIONS
    ): EncryptedPayload {
        require(plaintext.isNotEmpty()) { "Plaintext must not be empty" }
        require(password.isNotEmpty()) { "Password must not be empty" }
        require(iterations >= 10_000) { "KDF iterations too low" }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val keyBytes = deriveKey(password, salt, iterations)

        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            if (aad.isNotEmpty()) {
                cipher.updateAAD(aad)
            }
            val ciphertext = cipher.doFinal(plaintext)

            val encoder = Base64.getEncoder()
            EncryptedPayload(
                cipher = CIPHER_NAME,
                kdf = KDF_NAME,
                iterations = iterations,
                saltBase64 = encoder.encodeToString(salt),
                ivBase64 = encoder.encodeToString(iv),
                ciphertextBase64 = encoder.encodeToString(ciphertext)
            )
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(
        payload: EncryptedPayload,
        password: CharArray,
        aad: ByteArray = ByteArray(0)
    ): ByteArray {
        require(password.isNotEmpty()) { "Password must not be empty" }

        val decoder = Base64.getDecoder()
        val salt = decoder.decode(payload.saltBase64)
        val iv = decoder.decode(payload.ivBase64)
        val ciphertext = decoder.decode(payload.ciphertextBase64)
        val keyBytes = deriveKey(password, salt, payload.iterations)

        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            if (aad.isNotEmpty()) {
                cipher.updateAAD(aad)
            }
            cipher.doFinal(ciphertext)
        } catch (e: AEADBadTagException) {
            throw DecryptionFailedException("密码错误或密文校验失败", e)
        } catch (e: Exception) {
            throw DecryptionFailedException("解密失败：${e.message}", e)
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_NAME)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
