package com.totpvault.app.crypto

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 / RFC 4226 Time-Based One-Time Password (TOTP) generator.
 * Operates strictly on in-memory secret bytes without any disk I/O.
 */
object TotpGenerator {

    fun generateCode(
        secretBytes: ByteArray,
        timeMillis: Long = System.currentTimeMillis(),
        periodSeconds: Int = 30,
        digits: Int = 6,
        algorithm: TotpAlgorithm = TotpAlgorithm.SHA1
    ): String {
        require(secretBytes.isNotEmpty()) { "Secret bytes must not be empty" }
        require(periodSeconds > 0) { "Period must be positive" }
        require(digits in 6..8) { "Digits must be between 6 and 8" }

        val counter = Math.floorDiv(timeMillis / 1000L, periodSeconds.toLong())
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()

        val mac = Mac.getInstance(algorithm.jcaName)
        mac.init(SecretKeySpec(secretBytes, algorithm.jcaName))
        val hash = mac.doFinal(counterBytes)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary =
            ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)

        val modulo = 10.0.pow(digits).toInt()
        val otp = binary % modulo
        return otp.toString().padStart(digits, '0')
    }

    fun formatCode(code: String): String = when (code.length) {
        6 -> "${code.substring(0, 3)} ${code.substring(3, 6)}"
        8 -> "${code.substring(0, 4)} ${code.substring(4, 8)}"
        else -> code
    }

    fun remainingSeconds(
        timeMillis: Long = System.currentTimeMillis(),
        periodSeconds: Int = 30
    ): Int {
        val elapsedSeconds = Math.floorMod(timeMillis / 1000L, periodSeconds.toLong()).toInt()
        return periodSeconds - elapsedSeconds
    }

    /**
     * Smooth remaining fraction in (0f, 1f] for fluid circular ring animation.
     */
    fun progressFraction(
        timeMillis: Long = System.currentTimeMillis(),
        periodSeconds: Int = 30
    ): Float {
        val periodMs = periodSeconds * 1000L
        val elapsedMs = Math.floorMod(timeMillis, periodMs)
        return ((periodMs - elapsedMs).toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
    }
}
