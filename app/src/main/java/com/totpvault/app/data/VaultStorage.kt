package com.totpvault.app.data

import com.totpvault.app.data.model.EncryptedTotpEntry
import com.totpvault.app.data.model.VaultDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class BackupImportResult(
    val importedCount: Int,
    val skippedCount: Int,
    val entries: List<EncryptedTotpEntry>
)

interface VaultRepository {
    suspend fun loadEntries(): List<EncryptedTotpEntry>
    suspend fun addEntry(entry: EncryptedTotpEntry): List<EncryptedTotpEntry>
    suspend fun deleteEntry(id: String): List<EncryptedTotpEntry>
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(rawJson: String): BackupImportResult
}

/**
 * Persists strictly encrypted vault records as JSON inside app-private internal storage.
 * Uses atomic temp-file replacement to prevent corruption on unexpected termination.
 */
class FileVaultRepository(
    private val vaultFile: File
) : VaultRepository {

    private val mutex = Mutex()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun loadEntries(): List<EncryptedTotpEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readDocumentLocked().entries
        }
    }

    override suspend fun addEntry(entry: EncryptedTotpEntry): List<EncryptedTotpEntry> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readDocumentLocked()
                val updated = current.entries + entry
                writeDocumentLocked(current.copy(entries = updated))
                updated
            }
        }

    override suspend fun deleteEntry(id: String): List<EncryptedTotpEntry> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readDocumentLocked()
                val updated = current.entries.filterNot { it.id == id }
                writeDocumentLocked(current.copy(entries = updated))
                updated
            }
        }

    override suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = readDocumentLocked()
            json.encodeToString(current)
        }
    }

    override suspend fun importBackupJson(rawJson: String): BackupImportResult =
        withContext(Dispatchers.IO) {
            val parsed = try {
                json.decodeFromString<VaultDocument>(rawJson)
            } catch (e: Exception) {
                throw IllegalArgumentException("备份文件格式无效，不是有效的 AuraOTP 密文备份", e)
            }

            val validIncoming = parsed.entries.filter { entry ->
                entry.id.isNotBlank() &&
                    entry.issuer.isNotBlank() &&
                    entry.encryptedSecret.saltBase64.isNotBlank() &&
                    entry.encryptedSecret.ivBase64.isNotBlank() &&
                    entry.encryptedSecret.ciphertextBase64.isNotBlank()
            }

            if (parsed.entries.isNotEmpty() && validIncoming.isEmpty()) {
                throw IllegalArgumentException("备份文件密文字段不完整或已损坏")
            }

            mutex.withLock {
                val current = readDocumentLocked()
                val existingIds = current.entries.mapTo(mutableSetOf()) { it.id }
                val toAdd = mutableListOf<EncryptedTotpEntry>()
                var skipped = 0

                for (item in validIncoming) {
                    if (existingIds.add(item.id)) {
                        toAdd += item
                    } else {
                        skipped++
                    }
                }

                val updated = current.entries + toAdd
                if (toAdd.isNotEmpty()) {
                    writeDocumentLocked(current.copy(entries = updated))
                }
                BackupImportResult(
                    importedCount = toAdd.size,
                    skippedCount = skipped,
                    entries = updated
                )
            }
        }

    private fun readDocumentLocked(): VaultDocument {
        if (!vaultFile.exists() || vaultFile.length() == 0L) {
            return VaultDocument()
        }
        return runCatching {
            json.decodeFromString<VaultDocument>(vaultFile.readText(Charsets.UTF_8))
        }.getOrElse {
            VaultDocument()
        }
    }

    private fun writeDocumentLocked(document: VaultDocument) {
        vaultFile.parentFile?.mkdirs()
        val tempFile = File(vaultFile.parentFile, "${vaultFile.name}.tmp")
        val serialized = json.encodeToString(document)
        tempFile.writeText(serialized, Charsets.UTF_8)
        if (!tempFile.renameTo(vaultFile)) {
            tempFile.copyTo(vaultFile, overwrite = true)
            tempFile.delete()
        }
    }
}
