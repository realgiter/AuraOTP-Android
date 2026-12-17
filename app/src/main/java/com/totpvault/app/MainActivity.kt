package com.totpvault.app

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.totpvault.app.data.FileVaultRepository
import com.totpvault.app.ui.VaultScreen
import com.totpvault.app.ui.VaultViewModel
import com.totpvault.app.ui.theme.AuraOtpTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: VaultViewModel by viewModels {
        val vaultFile = File(filesDir, "totp_vault_encrypted.json")
        VaultViewModel.Factory(FileVaultRepository(vaultFile))
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            writeBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            readBackupFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Prevent screenshots and recent-apps thumbnail leaks of unlocked TOTP codes.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = uiState.darkModeOverride ?: isSystemInDarkTheme()

            AuraOtpTheme(darkTheme = darkTheme) {
                VaultScreen(
                    uiState = uiState,
                    isDarkTheme = darkTheme,
                    viewModel = viewModel,
                    onCopyCode = { issuer, code ->
                        copySensitiveText("TOTP - $issuer", code)
                        viewModel.showToast("已复制「$issuer」验证码")
                    },
                    onCopyRawKey = { issuer, rawKey ->
                        copySensitiveText("TOTP Key - $issuer", rawKey)
                        viewModel.showToast("已复制「$issuer」原始 Key")
                    },
                    onExportBackup = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportBackupLauncher.launch("AuraOTP_backup_$stamp.json")
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream")
                        )
                    }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    private fun writeBackupToUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                val backupJson = viewModel.buildBackupJson()
                val count = viewModel.uiState.value.cards.size
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(backupJson.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("无法打开目标文件写入")
                }
                viewModel.onExportSucceeded(count)
            } catch (e: Exception) {
                viewModel.onBackupError("导出备份失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun readBackupFromUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("无法读取所选文件")
                }
                viewModel.importBackupJson(rawJson)
            } catch (e: Exception) {
                viewModel.onBackupError("读取备份失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun copySensitiveText(label: String, value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
    }
}
