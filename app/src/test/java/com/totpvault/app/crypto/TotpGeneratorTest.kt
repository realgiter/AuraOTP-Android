package com.totpvault.app.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpGeneratorTest {

    // Official RFC 6238 Appendix B test vectors
    private val rfcSha1Secret = "12345678901234567890".toByteArray(Charsets.US_ASCII)
    private val rfcSha256Secret = "12345678901234567890123456789012".toByteArray(Charsets.US_ASCII)
    private val rfcSha512Secret =
        "1234567890123456789012345678901234567890123456789012345678901234".toByteArray(Charsets.US_ASCII)

    @Test
    fun rfc6238_testVectors_sha1_sha256_sha512() {
        assertEquals(
            "94287082",
            TotpGenerator.generateCode(rfcSha1Secret, timeMillis = 59_000L, periodSeconds = 30, digits = 8, algorithm = TotpAlgorithm.SHA1)
        )
        assertEquals(
            "46119246",
            TotpGenerator.generateCode(rfcSha256Secret, timeMillis = 59_000L, periodSeconds = 30, digits = 8, algorithm = TotpAlgorithm.SHA256)
        )
        assertEquals(
            "90693936",
            TotpGenerator.generateCode(rfcSha512Secret, timeMillis = 59_000L, periodSeconds = 30, digits = 8, algorithm = TotpAlgorithm.SHA512)
        )
        assertEquals(
            "89005924",
            TotpGenerator.generateCode(rfcSha1Secret, timeMillis = 1234567890_000L, periodSeconds = 30, digits = 8, algorithm = TotpAlgorithm.SHA1)
        )
    }

    @Test
    fun base32_decodesWithSpacesHyphensAndLowercase() {
        val decoded = Base32.decode("jbsw-y3dp ehpk 3pxp===")
        assertEquals("Hello!\u00DE\u00AD\u00BE\u00EF", String(decoded, Charsets.ISO_8859_1))
        assertTrue(Base32.isValid("JBSWY3DPEHPK3PXP"))
    }

    @Test
    fun base32_encodesRfc4648VectorsAndRoundTrips() {
        assertEquals("", Base32.encode(ByteArray(0)))
        assertEquals("MY", Base32.encode("f".toByteArray(Charsets.US_ASCII)))
        assertEquals("MZXQ", Base32.encode("fo".toByteArray(Charsets.US_ASCII)))
        assertEquals("MZXW6", Base32.encode("foo".toByteArray(Charsets.US_ASCII)))
        assertEquals("MZXW6YQ", Base32.encode("foob".toByteArray(Charsets.US_ASCII)))
        assertEquals("MZXW6YTB", Base32.encode("fooba".toByteArray(Charsets.US_ASCII)))
        assertEquals("MZXW6YTBOI", Base32.encode("foobar".toByteArray(Charsets.US_ASCII)))
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", Base32.encode(rfcSha1Secret))

        val original = "JBSWY3DPEHPK3PXP"
        assertEquals(original, Base32.encode(Base32.decode("jbsw-y3dp ehpk 3pxp===")))
    }

    @Test
    fun otpAuthUriParser_parsesStandardTotpUri() {
        val uri = "otpauth://totp/GitHub:alice%40example.com?secret=JBSWY3DPEHPK3PXP&issuer=GitHub&algorithm=SHA256&digits=6&period=30"
        val parsed = OtpAuthUriParser.parse(uri)
        assertNotNull(parsed)
        assertEquals("GitHub", parsed?.issuer)
        assertEquals("alice@example.com", parsed?.accountName)
        assertEquals("JBSWY3DPEHPK3PXP", parsed?.secretBase32)
        assertEquals(TotpAlgorithm.SHA256, parsed?.algorithm)
        assertEquals(6, parsed?.digits)
        assertEquals(30, parsed?.period)
    }
}
