package com.totpvault.app.crypto

/**
 * RFC 4648 Base32 codec for TOTP shared secrets.
 * Ignores whitespace, hyphens, and trailing '=' padding on decode,
 * and encodes raw secret bytes back to canonical uppercase Base32 without padding.
 */
object Base32 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun normalize(input: String): String =
        input.uppercase()
            .replace(" ", "")
            .replace("-", "")
            .replace("\n", "")
            .replace("\r", "")
            .trimEnd('=')

    fun isValid(input: String): Boolean {
        val clean = normalize(input)
        if (clean.length < 2) return false
        return clean.all { it in ALPHABET }
    }

    fun encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        val output = StringBuilder(((bytes.size * 8) + 4) / 5)
        var buffer = 0
        var bitsLeft = 0

        for (byte in bytes) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bitsLeft += 8

            while (bitsLeft >= 5) {
                bitsLeft -= 5
                output.append(ALPHABET[(buffer ushr bitsLeft) and 0x1F])
                buffer = buffer and ((1 shl bitsLeft) - 1)
            }
        }

        if (bitsLeft > 0) {
            output.append(ALPHABET[(buffer shl (5 - bitsLeft)) and 0x1F])
        }

        return output.toString()
    }

    fun decode(input: String): ByteArray {
        val clean = normalize(input)
        require(clean.isNotEmpty()) { "TOTP 密钥不能为空" }

        val outputLength = (clean.length * 5) / 8
        require(outputLength > 0) { "TOTP 密钥长度无效" }

        val result = ByteArray(outputLength)
        var buffer = 0
        var bitsLeft = 0
        var outIndex = 0

        for (char in clean) {
            val value = ALPHABET.indexOf(char)
            require(value >= 0) { "TOTP 密钥包含无效的 Base32 字符: '$char'" }

            buffer = (buffer shl 5) or value
            bitsLeft += 5

            if (bitsLeft >= 8) {
                bitsLeft -= 8
                if (outIndex < result.size) {
                    result[outIndex++] = ((buffer ushr bitsLeft) and 0xFF).toByte()
                }
            }
        }

        return result
    }
}
