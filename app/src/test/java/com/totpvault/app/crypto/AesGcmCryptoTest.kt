package com.totpvault.app.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AesGcmCryptoTest {

    @Test
    fun encryptAndDecrypt_roundTrip_succeeds() {
        val secret = "JBSWY3DPEHPK3PXP".toByteArray(Charsets.UTF_8)
        val password = "EntrySpecificPassword!2026".toCharArray()
        val aad = "entry-uuid-001".toByteArray(Charsets.UTF_8)

        val payload = AesGcmCrypto.encrypt(
            plaintext = secret,
            password = password,
            aad = aad,
            iterations = 20_000
        )
        val decrypted = AesGcmCrypto.decrypt(
            payload = payload,
            password = password,
            aad = aad
        )

        assertArrayEquals(secret, decrypted)
    }

    @Test
    fun decrypt_withWrongPassword_throwsDecryptionFailedException() {
        val secret = "TOP_SECRET_TOTP_BYTES".toByteArray(Charsets.UTF_8)
        val payload = AesGcmCrypto.encrypt(
            plaintext = secret,
            password = "CorrectPassword".toCharArray(),
            aad = "entry-1".toByteArray(Charsets.UTF_8),
            iterations = 20_000
        )

        assertThrows(DecryptionFailedException::class.java) {
            AesGcmCrypto.decrypt(
                payload = payload,
                password = "WrongPassword".toCharArray(),
                aad = "entry-1".toByteArray(Charsets.UTF_8)
            )
        }
    }

    @Test
    fun decrypt_withMismatchedAad_throwsDecryptionFailedException() {
        val secret = "TOP_SECRET_TOTP_BYTES".toByteArray(Charsets.UTF_8)
        val password = "SamePassword".toCharArray()
        val payload = AesGcmCrypto.encrypt(
            plaintext = secret,
            password = password,
            aad = "entry-A".toByteArray(Charsets.UTF_8),
            iterations = 20_000
        )

        assertThrows(DecryptionFailedException::class.java) {
            AesGcmCrypto.decrypt(
                payload = payload,
                password = password,
                aad = "entry-B".toByteArray(Charsets.UTF_8)
            )
        }
    }

    @Test
    fun encrypt_sameInputTwice_producesUniqueSaltIvAndCiphertext() {
        val secret = "IDENTICAL_SECRET".toByteArray(Charsets.UTF_8)
        val password = "SamePassword".toCharArray()

        val first = AesGcmCrypto.encrypt(secret, password, iterations = 20_000)
        val second = AesGcmCrypto.encrypt(secret, password, iterations = 20_000)

        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.ivBase64, second.ivBase64)
        assertNotEquals(first.ciphertextBase64, second.ciphertextBase64)
    }
}
