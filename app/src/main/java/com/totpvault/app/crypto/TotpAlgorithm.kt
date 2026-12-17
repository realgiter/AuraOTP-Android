package com.totpvault.app.crypto

import kotlinx.serialization.Serializable

@Serializable
enum class TotpAlgorithm(val jcaName: String, val displayName: String) {
    SHA1("HmacSHA1", "SHA-1"),
    SHA256("HmacSHA256", "SHA-256"),
    SHA512("HmacSHA512", "SHA-512");

    companion object {
        fun fromUriParam(value: String?): TotpAlgorithm = when (value?.uppercase()?.replace("-", "")) {
            "SHA256" -> SHA256
            "SHA512" -> SHA512
            else -> SHA1
        }
    }
}
