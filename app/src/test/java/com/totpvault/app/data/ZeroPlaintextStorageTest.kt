package com.totpvault.app.data

import com.totpvault.app.crypto.AesGcmCrypto
import com.totpvault.app.crypto.Base32
import com.totpvault.app.crypto.DecryptionFailedException
import com.totpvault.app.crypto.TotpAlgorithm
import com.totpvault.app.crypto.TotpGenerator
import com.totpvault.app.data.model.EncryptedTotpEntry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ZeroPlaintextStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun persistedVaultFile_neverContainsPlaintextSecretOrPassword() = runTest {
        val vaultFile = tempFolder.newFile("totp_vault_encrypted.json")
        val repository = FileVaultRepository(vaultFile)

        val rawBase32Secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val userPassword = "MyIndependentCardPassword#99"
        val entryId = "test-entry-1"

        val secretBytes = Base32.decode(rawBase32Secret)
        val payload = AesGcmCrypto.encrypt(
            plaintext = secretBytes,
            password = userPassword.toCharArray(),
            aad = entryId.toByteArray(Charsets.UTF_8),
            iterations = 20_000
        )
        secretBytes.fill(0)

        val entry = EncryptedTotpEntry(
            id = entryId,
            issuer = "GitHub",
            accountName = "dev@example.com",
            digits = 8,
            period = 30,
            algorithm = TotpAlgorithm.SHA1,
            encryptedSecret = payload
        )
        repository.addEntry(entry)

        // Verify disk contents contain ZERO raw secret and ZERO password
        val diskText = vaultFile.readText(Charsets.UTF_8)
        assertFalse("Disk file must never contain Base32 secret", diskText.contains(rawBase32Secret))
        assertFalse("Disk file must never contain raw secret ASCII", diskText.contains("12345678901234567890"))
        assertFalse("Disk file must never contain user password", diskText.contains(userPassword))

        // Reload and verify in-memory decryption produces RFC 6238 expected OTP
        val reloaded = repository.loadEntries().single()
        val decrypted = AesGcmCrypto.decrypt(
            payload = reloaded.encryptedSecret,
            password = userPassword.toCharArray(),
            aad = reloaded.id.toByteArray(Charsets.UTF_8)
        )
        val code = TotpGenerator.generateCode(
            secretBytes = decrypted,
            timeMillis = 59_000L,
            periodSeconds = 30,
            digits = 8,
            algorithm = TotpAlgorithm.SHA1
        )
        assertEquals(rawBase32Secret, Base32.encode(decrypted))
        decrypted.fill(0)
        assertEquals("94287082", code)

        // Independent password check: another password must fail
        assertThrows(DecryptionFailedException::class.java) {
            AesGcmCrypto.decrypt(
                payload = reloaded.encryptedSecret,
                password = "AnotherEntryPassword".toCharArray(),
                aad = reloaded.id.toByteArray(Charsets.UTF_8)
            )
        }
    }

    @Test
    fun backupExportAndImport_preservesZeroPlaintextAndDeduplicates() = runTest {
        val sourceRepo = FileVaultRepository(tempFolder.newFile("source_vault.json"))
        val targetRepo = FileVaultRepository(tempFolder.newFile("target_vault.json"))

        val secretA = "JBSWY3DPEHPK3PXP"
        val passA = "1111"
        val entryA = EncryptedTotpEntry(
            id = "entry-a",
            issuer = "GitHub",
            accountName = "",
            encryptedSecret = AesGcmCrypto.encrypt(
                plaintext = Base32.decode(secretA),
                password = passA.toCharArray(),
                aad = "entry-a".toByteArray(Charsets.UTF_8),
                iterations = 20_000
            )
        )
        sourceRepo.addEntry(entryA)

        val backupJson = sourceRepo.exportBackupJson()
        assertFalse("Backup JSON must never contain plaintext key", backupJson.contains(secretA))
        assertFalse("Backup JSON must never contain password", backupJson.contains(passA))

        // First import into fresh target device
        val firstImport = targetRepo.importBackupJson(backupJson)
        assertEquals(1, firstImport.importedCount)
        assertEquals(0, firstImport.skippedCount)

        // Second import deduplicates automatically
        val secondImport = targetRepo.importBackupJson(backupJson)
        assertEquals(0, secondImport.importedCount)
        assertEquals(1, secondImport.skippedCount)

        // Restored entry decrypts with its original independent password
        val restored = targetRepo.loadEntries().single()
        val decrypted = AesGcmCrypto.decrypt(
            payload = restored.encryptedSecret,
            password = passA.toCharArray(),
            aad = restored.id.toByteArray(Charsets.UTF_8)
        )
        assertEquals(Base32.decode(secretA).toList(), decrypted.toList())
    }
}
