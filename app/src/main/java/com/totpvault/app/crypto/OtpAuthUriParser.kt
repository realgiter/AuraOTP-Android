package com.totpvault.app.crypto

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class ParsedOtpAuth(
    val issuer: String,
    val accountName: String,
    val secretBase32: String,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val digits: Int = 6,
    val period: Int = 30
)

/**
 * Pure JVM/Kotlin parser for standard `otpauth://totp/...` URIs.
 */
object OtpAuthUriParser {

    fun parse(rawUri: String): ParsedOtpAuth? {
        val trimmed = rawUri.trim()
        if (!trimmed.startsWith("otpauth://", ignoreCase = true)) return null

        return runCatching {
            val uri = URI(trimmed)
            if (!uri.host.equals("totp", ignoreCase = true)) return null

            val params = parseQuery(uri.rawQuery.orEmpty())
            val secret = params["secret"]?.trim().orEmpty()
            if (!Base32.isValid(secret)) return null

            val rawLabel = uri.rawPath.orEmpty().removePrefix("/")
            val decodedLabel = decode(rawLabel)

            val labelIssuer: String
            val accountName: String
            val colonIdx = decodedLabel.indexOf(':')
            if (colonIdx >= 0) {
                labelIssuer = decodedLabel.substring(0, colonIdx).trim()
                accountName = decodedLabel.substring(colonIdx + 1).trim()
            } else {
                labelIssuer = ""
                accountName = decodedLabel.trim()
            }

            val queryIssuer = params["issuer"]?.trim().orEmpty()
            val finalIssuer = queryIssuer.ifEmpty { labelIssuer }.ifEmpty { "未命名服务" }
            val finalAccount = accountName.ifEmpty { finalIssuer }

            val algorithm = TotpAlgorithm.fromUriParam(params["algorithm"])
            val digits = params["digits"]?.toIntOrNull()?.takeIf { it == 6 || it == 8 } ?: 6
            val period = params["period"]?.toIntOrNull()?.takeIf { it in 10..120 } ?: 30

            ParsedOtpAuth(
                issuer = finalIssuer,
                accountName = finalAccount,
                secretBase32 = Base32.normalize(secret),
                algorithm = algorithm,
                digits = digits,
                period = period
            )
        }.getOrNull()
    }

    private fun parseQuery(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        return rawQuery.split("&")
            .mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) null
                else {
                    val key = decode(pair.substring(0, eq)).lowercase()
                    val value = decode(pair.substring(eq + 1))
                    key to value
                }
            }
            .toMap()
    }

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
