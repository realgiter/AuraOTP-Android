package com.totpvault.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.totpvault.app.crypto.AesGcmCrypto
import com.totpvault.app.crypto.Base32
import com.totpvault.app.crypto.DecryptionFailedException
import com.totpvault.app.crypto.OtpAuthUriParser
import com.totpvault.app.crypto.ParsedOtpAuth
import com.totpvault.app.crypto.TotpAlgorithm
import com.totpvault.app.crypto.TotpGenerator
import com.totpvault.app.data.VaultRepository
import com.totpvault.app.data.model.EncryptedTotpEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class AddFlowStep {
    CLOSED,
    SET_PASSWORD,
    ENTER_KEY
}

data class TotpCardUiModel(
    val entry: EncryptedTotpEntry,
    val isUnlocked: Boolean,
    val rawCode: String? = null,
    val formattedCode: String? = null,
    val remainingSeconds: Int = entry.period,
    val progressFraction: Float = 1f
)

data class VaultUiState(
    val cards: List<TotpCardUiModel> = emptyList(),
    val searchQuery: String = "",
    val addFlowStep: AddFlowStep = AddFlowStep.CLOSED,
    val isEncrypting: Boolean = false,
    val addError: String? = null,
    val decryptTarget: EncryptedTotpEntry? = null,
    val isDecrypting: Boolean = false,
    val decryptError: String? = null,
    val inspectTarget: EncryptedTotpEntry? = null,
    val rawKeyTarget: EncryptedTotpEntry? = null,
    val revealedRawKey: String? = null,
    val deleteTarget: EncryptedTotpEntry? = null,
    val showBackupDialog: Boolean = false,
    val autoLockOnBackground: Boolean = true,
    val darkModeOverride: Boolean? = null,
    val toastMessage: String? = null
) {
    val unlockedCount: Int get() = cards.count { it.isUnlocked }

    val filteredCards: List<TotpCardUiModel>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return cards
            return cards.filter {
                it.entry.issuer.contains(q, ignoreCase = true) ||
                    it.entry.accountName.contains(q, ignoreCase = true)
            }
        }
}

class VaultViewModel(
    private val repository: VaultRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    // Ephemeral in-memory map: entryId -> decrypted raw secret bytes. NEVER persisted.
    private val unlockedSecrets = mutableMapOf<String, ByteArray>()

    // Staged password from Step 1 of Add Flow. Held strictly in RAM and zeroed immediately after use.
    private var stagedAddPassword: CharArray? = null

    private var entries: List<EncryptedTotpEntry> = emptyList()
    private var tickerJob: Job? = null

    init {
        viewModelScope.launch {
            entries = repository.loadEntries()
            refreshCards(System.currentTimeMillis())
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        _uiState.update { it.copy(darkModeOverride = !currentlyDark) }
    }

    fun toggleAutoLockOnBackground() {
        _uiState.update {
            val next = !it.autoLockOnBackground
            it.copy(
                autoLockOnBackground = next,
                toastMessage = if (next) "已开启切后台自动清空内存锁定" else "已关闭切后台自动锁定"
            )
        }
    }

    // ---- Two-Step Add Flow: Step 1 (Password FIRST) -> Step 2 (Key & Encrypt in RAM) ----

    fun startAddFlow() {
        clearStagedPassword()
        _uiState.update {
            it.copy(
                addFlowStep = AddFlowStep.SET_PASSWORD,
                addError = null,
                isEncrypting = false
            )
        }
    }

    fun confirmAddStep1Password(password: CharArray, confirmPassword: CharArray) {
        try {
            if (password.isEmpty()) {
                _uiState.update { it.copy(addError = "请输入该条数据的独立加密密码") }
                return
            }
            if (!password.contentEquals(confirmPassword)) {
                _uiState.update { it.copy(addError = "两次输入的密码不一致") }
                return
            }

            clearStagedPassword()
            stagedAddPassword = password.copyOf()
            _uiState.update {
                it.copy(
                    addFlowStep = AddFlowStep.ENTER_KEY,
                    addError = null
                )
            }
        } finally {
            password.fill('\u0000')
            confirmPassword.fill('\u0000')
        }
    }

    fun backToAddStep1Password() {
        clearStagedPassword()
        _uiState.update {
            it.copy(
                addFlowStep = AddFlowStep.SET_PASSWORD,
                addError = null
            )
        }
    }

    fun cancelAddFlow() {
        clearStagedPassword()
        _uiState.update {
            it.copy(
                addFlowStep = AddFlowStep.CLOSED,
                addError = null,
                isEncrypting = false
            )
        }
    }

    fun parseOtpAuthUri(raw: String): ParsedOtpAuth? = OtpAuthUriParser.parse(raw)

    fun saveEncryptedEntry(
        issuer: String,
        accountName: String,
        secretBase32: String,
        digits: Int,
        period: Int,
        algorithm: TotpAlgorithm
    ) {
        val passwordSnapshot = stagedAddPassword?.copyOf()
        if (passwordSnapshot == null || passwordSnapshot.isEmpty()) {
            _uiState.update {
                it.copy(
                    addFlowStep = AddFlowStep.SET_PASSWORD,
                    addError = "加密密码状态已失效，请重新设置密码"
                )
            }
            return
        }

        val cleanIssuer = issuer.trim()
        val cleanAccount = accountName.trim()
        if (cleanIssuer.isEmpty()) {
            passwordSnapshot.fill('\u0000')
            _uiState.update { it.copy(addError = "请填写备注名称") }
            return
        }
        if (!Base32.isValid(secretBase32)) {
            passwordSnapshot.fill('\u0000')
            _uiState.update { it.copy(addError = "TOTP 密钥格式无效，请输入有效的 Base32 密钥") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isEncrypting = true, addError = null) }
            val entryId = UUID.randomUUID().toString()
            var secretBytes: ByteArray? = null

            try {
                val encryptedEntry = withContext(Dispatchers.Default) {
                    secretBytes = Base32.decode(secretBase32)
                    val payload = AesGcmCrypto.encrypt(
                        plaintext = requireNotNull(secretBytes),
                        password = passwordSnapshot,
                        aad = entryId.toByteArray(Charsets.UTF_8)
                    )
                    EncryptedTotpEntry(
                        id = entryId,
                        issuer = cleanIssuer,
                        accountName = cleanAccount,
                        digits = digits,
                        period = period,
                        algorithm = algorithm,
                        encryptedSecret = payload,
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                }

                // Persist strictly the encrypted payload to disk; keep newly added entry locked.
                entries = repository.addEntry(encryptedEntry)
                refreshCards(System.currentTimeMillis())

                _uiState.update {
                    it.copy(
                        addFlowStep = AddFlowStep.CLOSED,
                        isEncrypting = false,
                        addError = null,
                        toastMessage = "已用独立密码完成 AES-256-GCM 加密，仅密文落盘"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isEncrypting = false,
                        addError = "加密失败：${e.message ?: "未知错误"}"
                    )
                }
            } finally {
                secretBytes?.fill(0)
                passwordSnapshot.fill('\u0000')
                clearStagedPassword()
            }
        }
    }

    // ---- Single-Entry In-Memory Decryption ----

    fun requestDecrypt(entry: EncryptedTotpEntry) {
        _uiState.update {
            it.copy(
                decryptTarget = entry,
                decryptError = null,
                isDecrypting = false
            )
        }
    }

    fun dismissDecryptDialog() {
        _uiState.update {
            it.copy(
                decryptTarget = null,
                decryptError = null,
                isDecrypting = false
            )
        }
    }

    fun decryptEntry(password: CharArray) {
        val target = _uiState.value.decryptTarget
        if (target == null) {
            password.fill('\u0000')
            return
        }
        if (password.isEmpty()) {
            password.fill('\u0000')
            _uiState.update { it.copy(decryptError = "请输入该卡片的解密密码") }
            return
        }

        val passwordCopy = password.copyOf()
        password.fill('\u0000')

        viewModelScope.launch {
            _uiState.update { it.copy(isDecrypting = true, decryptError = null) }
            try {
                val decryptedBytes = withContext(Dispatchers.Default) {
                    AesGcmCrypto.decrypt(
                        payload = target.encryptedSecret,
                        password = passwordCopy,
                        aad = target.id.toByteArray(Charsets.UTF_8)
                    )
                }
                unlockedSecrets.put(target.id, decryptedBytes)?.fill(0)
                refreshCards(System.currentTimeMillis())
                ensureTickerRunning()

                _uiState.update {
                    it.copy(
                        decryptTarget = null,
                        isDecrypting = false,
                        decryptError = null,
                        toastMessage = "已在内存中解密「${target.issuer}」"
                    )
                }
            } catch (_: DecryptionFailedException) {
                _uiState.update {
                    it.copy(
                        isDecrypting = false,
                        decryptError = "密码错误，AES-GCM 认证校验未通过"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDecrypting = false,
                        decryptError = "解密失败：${e.message ?: "未知错误"}"
                    )
                }
            } finally {
                passwordCopy.fill('\u0000')
            }
        }
    }

    // ---- Locking, Inspection & Deletion ----

    fun lockEntry(entryId: String) {
        unlockedSecrets.remove(entryId)?.fill(0)
        if (unlockedSecrets.isEmpty()) {
            stopTicker()
        }
        refreshCards(System.currentTimeMillis())
        _uiState.update {
            if (it.rawKeyTarget?.id == entryId) {
                it.copy(rawKeyTarget = null, revealedRawKey = null)
            } else {
                it
            }
        }
    }

    fun lockAll() {
        unlockedSecrets.values.forEach { it.fill(0) }
        unlockedSecrets.clear()
        clearStagedPassword()
        stopTicker()
        refreshCards(System.currentTimeMillis())
        _uiState.update {
            it.copy(
                addFlowStep = if (it.addFlowStep != AddFlowStep.CLOSED) AddFlowStep.CLOSED else it.addFlowStep,
                decryptTarget = null,
                decryptError = null,
                rawKeyTarget = null,
                revealedRawKey = null
            )
        }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.autoLockOnBackground && (unlockedSecrets.isNotEmpty() || stagedAddPassword != null)) {
            lockAll()
        }
    }

    fun inspectEntry(entry: EncryptedTotpEntry) {
        _uiState.update { it.copy(inspectTarget = entry) }
    }

    fun dismissInspectDialog() {
        _uiState.update { it.copy(inspectTarget = null) }
    }

    fun requestRevealRawKey(entry: EncryptedTotpEntry) {
        val secretBytes = unlockedSecrets[entry.id]
        if (secretBytes == null) {
            _uiState.update { it.copy(toastMessage = "请先解密「${entry.issuer}」后再查看原始 Key") }
            return
        }
        val rawBase32Key = Base32.encode(secretBytes)
        _uiState.update {
            it.copy(
                inspectTarget = null,
                rawKeyTarget = entry,
                revealedRawKey = rawBase32Key
            )
        }
    }

    fun dismissRawKeyDialog() {
        _uiState.update {
            it.copy(
                rawKeyTarget = null,
                revealedRawKey = null
            )
        }
    }

    fun requestDelete(entry: EncryptedTotpEntry) {
        _uiState.update { it.copy(deleteTarget = entry) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            unlockedSecrets.remove(target.id)?.fill(0)
            if (unlockedSecrets.isEmpty()) {
                stopTicker()
            }
            entries = repository.deleteEntry(target.id)
            refreshCards(System.currentTimeMillis())
            _uiState.update {
                it.copy(
                    deleteTarget = null,
                    inspectTarget = if (it.inspectTarget?.id == target.id) null else it.inspectTarget,
                    rawKeyTarget = if (it.rawKeyTarget?.id == target.id) null else it.rawKeyTarget,
                    revealedRawKey = if (it.rawKeyTarget?.id == target.id) null else it.revealedRawKey,
                    toastMessage = "已删除「${target.issuer}」"
                )
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // ---- Encrypted Backup Export & Merge-Import ----

    fun openBackupDialog() {
        _uiState.update { it.copy(showBackupDialog = true) }
    }

    fun dismissBackupDialog() {
        _uiState.update { it.copy(showBackupDialog = false) }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun onExportSucceeded(count: Int) {
        _uiState.update {
            it.copy(
                showBackupDialog = false,
                toastMessage = "已打包导出 $count 条密文记录（零明文）"
            )
        }
    }

    fun onBackupError(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            try {
                val result = repository.importBackupJson(rawJson)
                entries = result.entries
                refreshCards(System.currentTimeMillis())
                val msg = when {
                    result.importedCount == 0 && result.skippedCount == 0 -> "备份文件中没有可恢复的记录"
                    result.importedCount == 0 -> "所有 ${result.skippedCount} 条记录均已存在"
                    result.skippedCount == 0 -> "已恢复 ${result.importedCount} 条密文记录"
                    else -> "已恢复 ${result.importedCount} 条，跳过 ${result.skippedCount} 条已存在"
                }
                _uiState.update {
                    it.copy(
                        showBackupDialog = false,
                        toastMessage = msg
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(toastMessage = e.message ?: "导入备份失败")
                }
            }
        }
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive && unlockedSecrets.isNotEmpty()) {
                refreshCards(System.currentTimeMillis())
                delay(100L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun refreshCards(nowMillis: Long) {
        val models = entries.map { entry ->
            val secretBytes = unlockedSecrets[entry.id]
            if (secretBytes != null) {
                val rawCode = TotpGenerator.generateCode(
                    secretBytes = secretBytes,
                    timeMillis = nowMillis,
                    periodSeconds = entry.period,
                    digits = entry.digits,
                    algorithm = entry.algorithm
                )
                TotpCardUiModel(
                    entry = entry,
                    isUnlocked = true,
                    rawCode = rawCode,
                    formattedCode = TotpGenerator.formatCode(rawCode),
                    remainingSeconds = TotpGenerator.remainingSeconds(nowMillis, entry.period),
                    progressFraction = TotpGenerator.progressFraction(nowMillis, entry.period)
                )
            } else {
                TotpCardUiModel(
                    entry = entry,
                    isUnlocked = false
                )
            }
        }
        _uiState.update { it.copy(cards = models) }
    }

    private fun clearStagedPassword() {
        stagedAddPassword?.fill('\u0000')
        stagedAddPassword = null
    }

    override fun onCleared() {
        super.onCleared()
        lockAll()
    }

    class Factory(private val repository: VaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VaultViewModel(repository) as T
        }
    }
}
