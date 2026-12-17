package com.totpvault.app.data.model

import com.totpvault.app.crypto.EncryptedPayload
import com.totpvault.app.crypto.TotpAlgorithm
import kotlinx.serialization.Serializable

/**
 * Persisted TOTP vault record.
 * Structurally incapable of storing plaintext secrets or user passwords.
 */
@Serializable
data class EncryptedTotpEntry(
    val id: String,
    val issuer: String,
    val accountName: String,
    val digits: Int = 6,
    val period: Int = 30,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val encryptedSecret: EncryptedPayload,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class VaultDocument(
    val version: Int = 1,
    val entries: List<EncryptedTotpEntry> = emptyList()
)
