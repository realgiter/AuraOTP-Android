package com.totpvault.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.totpvault.app.ui.components.AddStep1PasswordDialog
import com.totpvault.app.ui.components.AddStep2KeyDialog
import com.totpvault.app.ui.components.AuraAmbientBackground
import com.totpvault.app.ui.components.BackupVaultDialog
import com.totpvault.app.ui.components.DecryptEntryDialog
import com.totpvault.app.ui.components.DeleteConfirmDialog
import com.totpvault.app.ui.components.FrostedGlassCard
import com.totpvault.app.ui.components.FrostedGlassPill
import com.totpvault.app.ui.components.InspectCiphertextDialog
import com.totpvault.app.ui.components.RevealRawKeyDialog
import com.totpvault.app.ui.components.TotpVaultCard
import com.totpvault.app.ui.theme.LocalAuraGlass
import kotlinx.coroutines.delay

@Composable
fun VaultScreen(
    uiState: VaultUiState,
    isDarkTheme: Boolean,
    viewModel: VaultViewModel,
    onCopyCode: (issuer: String, code: String) -> Unit,
    onCopyRawKey: (issuer: String, rawKey: String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val glass = LocalAuraGlass.current

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2600L)
            viewModel.consumeToast()
        }
    }

    AuraAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                // Top Header Bar (iOS Large Title aesthetic)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AuraOTP",
                            color = glass.textPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp
                        )
                        Text(
                            text = "零明文 · 每条独立 AES-256 加密",
                            color = glass.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Lock All button when at least one card is unlocked in RAM
                        AnimatedVisibility(visible = uiState.unlockedCount > 0) {
                            FrostedGlassPill(
                                backgroundColor = glass.accentRed.copy(alpha = if (glass.isDark) 0.25f else 0.14f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = {
                                    viewModel.lockAll()
                                    viewModel.showToast("已锁定全部卡片并清零内存")
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "全部锁定",
                                        tint = glass.accentRed,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "全锁 (${uiState.unlockedCount})",
                                        color = glass.accentRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Backup & Restore button
                        FrostedGlassPill(
                            contentPadding = PaddingValues(9.dp),
                            onClick = { viewModel.openBackupDialog() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = "密文备份与恢复",
                                tint = glass.accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Background auto-lock shield toggle
                        FrostedGlassPill(
                            contentPadding = PaddingValues(9.dp),
                            onClick = { viewModel.toggleAutoLockOnBackground() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "切后台自动锁定开关",
                                tint = if (uiState.autoLockOnBackground) glass.accentEmerald else glass.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Light/Dark mode toggle
                        FrostedGlassPill(
                            contentPadding = PaddingValues(9.dp),
                            onClick = { viewModel.toggleDarkMode(isDarkTheme) }
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "切换深浅模式",
                                tint = glass.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Search Bar (shown when there are entries)
                if (uiState.cards.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "搜索服务或账号...",
                                color = glass.textTertiary,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = glass.textTertiary,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清空搜索",
                                        tint = glass.textTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glass.glassPillBg,
                            unfocusedContainerColor = glass.glassPillBg,
                            focusedBorderColor = glass.accentBlue.copy(alpha = 0.6f),
                            unfocusedBorderColor = glass.glassBorderBottom,
                            focusedTextColor = glass.textPrimary,
                            unfocusedTextColor = glass.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Content: Empty State or Frosted Card List
                if (uiState.cards.isEmpty()) {
                    EmptyVaultState(
                        onAddClick = viewModel::startAddFlow,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(
                            items = uiState.filteredCards,
                            key = { it.entry.id }
                        ) { card ->
                            TotpVaultCard(
                                card = card,
                                onUnlockClick = { viewModel.requestDecrypt(card.entry) },
                                onCopyCode = onCopyCode,
                                onLockClick = { viewModel.lockEntry(card.entry.id) },
                                onRevealRawKeyClick = { viewModel.requestRevealRawKey(card.entry) },
                                onInspectClick = { viewModel.inspectEntry(card.entry) },
                                onDeleteClick = { viewModel.requestDelete(card.entry) }
                            )
                        }
                    }
                }
            }

            // Floating Glass "+ 添加密钥" Pill Button
            FrostedGlassPill(
                backgroundColor = glass.accentBlue,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                onClick = viewModel::startAddFlow,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "添加密钥",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Floating Frosted Glass Toast Pill
            AnimatedVisibility(
                visible = uiState.toastMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 20.dp, end = 20.dp)
            ) {
                FrostedGlassPill(
                    backgroundColor = glass.glassDialogSurface,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = uiState.toastMessage.orEmpty(),
                        color = glass.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    // ---- Modal Dialogs ----

    when (uiState.addFlowStep) {
        AddFlowStep.SET_PASSWORD -> {
            AddStep1PasswordDialog(
                errorMessage = uiState.addError,
                onConfirmPassword = viewModel::confirmAddStep1Password,
                onDismiss = viewModel::cancelAddFlow
            )
        }

        AddFlowStep.ENTER_KEY -> {
            AddStep2KeyDialog(
                isEncrypting = uiState.isEncrypting,
                errorMessage = uiState.addError,
                onParseUri = viewModel::parseOtpAuthUri,
                onBack = viewModel::backToAddStep1Password,
                onSave = viewModel::saveEncryptedEntry,
                onDismiss = viewModel::cancelAddFlow
            )
        }

        AddFlowStep.CLOSED -> Unit
    }

    uiState.decryptTarget?.let { target ->
        DecryptEntryDialog(
            entry = target,
            isDecrypting = uiState.isDecrypting,
            errorMessage = uiState.decryptError,
            onDecrypt = viewModel::decryptEntry,
            onDismiss = viewModel::dismissDecryptDialog
        )
    }

    uiState.inspectTarget?.let { target ->
        val isUnlocked = uiState.cards.any { it.entry.id == target.id && it.isUnlocked }
        InspectCiphertextDialog(
            entry = target,
            isUnlocked = isUnlocked,
            onRevealRawKeyClick = { viewModel.requestRevealRawKey(target) },
            onDeleteClick = { viewModel.requestDelete(target) },
            onDismiss = viewModel::dismissInspectDialog
        )
    }

    val rawKeyTarget = uiState.rawKeyTarget
    val revealedRawKey = uiState.revealedRawKey
    if (rawKeyTarget != null && revealedRawKey != null) {
        RevealRawKeyDialog(
            entry = rawKeyTarget,
            rawKey = revealedRawKey,
            onCopyKey = onCopyRawKey,
            onDismiss = viewModel::dismissRawKeyDialog
        )
    }

    uiState.deleteTarget?.let { target ->
        DeleteConfirmDialog(
            entry = target,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDeleteDialog
        )
    }

    if (uiState.showBackupDialog) {
        BackupVaultDialog(
            entryCount = uiState.cards.size,
            onExportClick = onExportBackup,
            onImportClick = onImportBackup,
            onDismiss = viewModel::dismissBackupDialog
        )
    }
}

@Composable
private fun EmptyVaultState(
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalAuraGlass.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 64.dp),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(26.dp),
            onClick = onAddClick
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FrostedGlassPill(
                    backgroundColor = glass.accentBlue.copy(alpha = 0.14f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = glass.accentBlue,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "纯密文 TOTP 保险库",
                    color = glass.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "添加时先设置独立密码，再录入密钥。\n全程在内存中完成 AES-256-GCM 加密，\n落盘仅保存密文，解密同样仅在内存进行。",
                    color = glass.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                FrostedGlassPill(
                    backgroundColor = glass.accentBlue.copy(alpha = if (glass.isDark) 0.25f else 0.12f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "点击添加第一条加密密钥",
                        color = glass.accentBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
