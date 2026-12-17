package com.totpvault.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.totpvault.app.crypto.ParsedOtpAuth
import com.totpvault.app.crypto.TotpAlgorithm
import com.totpvault.app.data.model.EncryptedTotpEntry
import com.totpvault.app.ui.theme.LocalAuraGlass

@Composable
private fun GlassDialogContainer(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val glass = LocalAuraGlass.current
    val shape = RoundedCornerShape(28.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(glass.glassBorderTop, glass.glassBorderBottom)
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(shape)
                .background(glass.glassDialogSurface)
                .border(1.dp, borderBrush, shape)
                .padding(22.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun glassTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalAuraGlass.current.inputFill,
    unfocusedContainerColor = LocalAuraGlass.current.inputFill,
    focusedBorderColor = LocalAuraGlass.current.accentBlue,
    unfocusedBorderColor = LocalAuraGlass.current.divider,
    focusedTextColor = LocalAuraGlass.current.textPrimary,
    unfocusedTextColor = LocalAuraGlass.current.textPrimary,
    focusedLabelColor = LocalAuraGlass.current.accentBlue,
    unfocusedLabelColor = LocalAuraGlass.current.textSecondary,
    cursorColor = LocalAuraGlass.current.accentBlue
)

/**
 * Step 1 of Add Flow: Set independent encryption password FIRST (strictly in RAM).
 */
@Composable
fun AddStep1PasswordDialog(
    errorMessage: String?,
    onConfirmPassword: (CharArray, CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val strengthScore = remember(password) {
        var score = 0
        if (password.length >= 6) score++
        if (password.length >= 10) score++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        score
    }

    GlassDialogContainer(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Step pill
            FrostedGlassPill(
                backgroundColor = glass.accentBlue.copy(alpha = 0.14f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "步骤 1 / 2 · 先设置独立加密密码",
                    color = glass.accentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "为新条目设置专属密码",
                color = glass.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "每条数据使用独立密码进行 AES-256-GCM 加密。此密码仅暂存于内存，不落盘、不存哈希，遗忘将无法恢复。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("独立加密密码") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "切换密码可见性",
                            tint = glass.textSecondary
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            if (password.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeColor = when (strengthScore) {
                        0, 1 -> glass.accentRed
                        2 -> glass.accentAmber
                        else -> glass.accentEmerald
                    }
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx < strengthScore.coerceAtLeast(1)) activeColor
                                    else glass.divider
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (strengthScore) {
                            0, 1 -> "较弱"
                            2 -> "中等"
                            3 -> "较强"
                            else -> "强"
                        },
                        color = activeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("再次确认密码") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onConfirmPassword(password.toCharArray(), confirmPassword.toCharArray())
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    color = glass.accentRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("取消", color = glass.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onConfirmPassword(password.toCharArray(), confirmPassword.toCharArray())
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text("下一步：输入 Key", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Step 2 of Add Flow: Enter only Remark and TOTP Key while password is already staged in RAM.
 */
@Composable
fun AddStep2KeyDialog(
    isEncrypting: Boolean,
    errorMessage: String?,
    onParseUri: (String) -> ParsedOtpAuth?,
    onBack: () -> Unit,
    onSave: (
        issuer: String,
        accountName: String,
        secretBase32: String,
        digits: Int,
        period: Int,
        algorithm: TotpAlgorithm
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    var remark by remember { mutableStateOf("") }
    var secretBase32 by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var digits by remember { mutableIntStateOf(6) }
    var period by remember { mutableIntStateOf(30) }
    var algorithm by remember { mutableStateOf(TotpAlgorithm.SHA1) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    GlassDialogContainer(onDismissRequest = { if (!isEncrypting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            FrostedGlassPill(
                backgroundColor = glass.accentEmerald.copy(alpha = 0.14f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = glass.accentEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "步骤 2 / 2 · 密码已在内存就绪",
                        color = glass.accentEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "输入备注与密钥",
                color = glass.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "保存时将在内存中完成 AES-256-GCM 加密，落盘仅存密文。",
                color = glass.textSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("备注（如 GitHub、谷歌账号）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(16.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = secretBase32,
                onValueChange = { raw ->
                    val parsed = onParseUri(raw)
                    if (parsed != null) {
                        secretBase32 = parsed.secretBase32
                        if (remark.isBlank()) {
                            remark = parsed.issuer
                        }
                        digits = parsed.digits
                        period = parsed.period
                        algorithm = parsed.algorithm
                    } else {
                        secretBase32 = raw
                    }
                },
                label = { Text("TOTP 密钥（Key）") },
                singleLine = true,
                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!isEncrypting) {
                            onSave(remark, "", secretBase32, digits, period, algorithm)
                        }
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = { showSecret = !showSecret }) {
                        Icon(
                            imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "切换密钥可见性",
                            tint = glass.textSecondary
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    color = glass.accentRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBack,
                    enabled = !isEncrypting
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = glass.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("重设密码", color = glass.textSecondary)
                }

                Button(
                    onClick = {
                        onSave(remark, "", secretBase32, digits, period, algorithm)
                    },
                    enabled = !isEncrypting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    if (isEncrypting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("加密中...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("加密并保存密文", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> OptionRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val glass = LocalAuraGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = glass.textSecondary, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, text) ->
                val active = value == selected
                FrostedGlassPill(
                    backgroundColor = if (active) glass.accentBlue else glass.inputFill,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    onClick = { onSelect(value) }
                ) {
                    Text(
                        text = text,
                        color = if (active) Color.White else glass.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Single-entry decryption dialog: unlocks ONLY the tapped card in memory.
 */
@Composable
fun DecryptEntryDialog(
    entry: EncryptedTotpEntry,
    isDecrypting: Boolean,
    errorMessage: String?,
    onDecrypt: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    var password by remember(entry.id) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(entry.id) {
        focusRequester.requestFocus()
    }

    GlassDialogContainer(onDismissRequest = { if (!isDecrypting) onDismiss() }) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IssuerAvatar(issuer = entry.issuer, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.issuer,
                        color = glass.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (entry.accountName.isNotBlank() && entry.accountName != entry.issuer) {
                        Text(
                            text = entry.accountName,
                            color = glass.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "请输入该卡片的独立解密密码。解密仅在内存中进行，绝不写入存储。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("输入独立解密密码") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!isDecrypting) onDecrypt(password.toCharArray())
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "切换密码可见性",
                            tint = glass.textSecondary
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    color = glass.accentRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDecrypting
                ) {
                    Text("取消", color = glass.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onDecrypt(password.toCharArray()) },
                    enabled = !isDecrypting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    if (isDecrypting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("校验中...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("内存中解密", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Transparency modal allowing the user to inspect the exact on-disk ciphertext payload.
 */
@Composable
fun InspectCiphertextDialog(
    entry: EncryptedTotpEntry,
    isUnlocked: Boolean,
    onRevealRawKeyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    val payload = entry.encryptedSecret

    GlassDialogContainer(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = glass.accentEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "本地存储密文核验",
                    color = glass.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "以下为「${entry.issuer}」实际落盘的全部加密字段，不包含任何原始 Key 明文或密码。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
            CipherField("加密算法", payload.cipher)
            CipherField("密钥派生 (KDF)", "${payload.kdf} (${payload.iterations} 次迭代)")
            CipherField("随机盐值 (Salt / Base64)", payload.saltBase64)
            CipherField("随机向量 (IV / Base64)", payload.ivBase64)
            CipherField("AES-GCM 密文 + 认证标签", payload.ciphertextBase64)
            CipherField("TOTP 参数", "${entry.digits} 位 · ${entry.period} 秒 · ${entry.algorithm.displayName}")

            if (isUnlocked) {
                Spacer(modifier = Modifier.height(10.dp))
                FrostedGlassPill(
                    backgroundColor = glass.accentBlue.copy(alpha = if (glass.isDark) 0.22f else 0.12f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onRevealRawKeyClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = glass.accentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "该卡片已在内存中解密 · 点击查看原始 Key",
                            color = glass.accentBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = glass.accentRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("删除条目", color = glass.accentRed)
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue)
                ) {
                    Text("关闭")
                }
            }
        }
    }
}

/**
 * In-memory raw Base32 key viewer shown ONLY after the card has been decrypted.
 */
@Composable
fun RevealRawKeyDialog(
    entry: EncryptedTotpEntry,
    rawKey: String,
    onCopyKey: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    var showPlainKey by remember(entry.id, rawKey) { mutableStateOf(true) }

    GlassDialogContainer(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IssuerAvatar(issuer = entry.issuer, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.issuer,
                        color = glass.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (entry.accountName.isNotBlank() && entry.accountName != entry.issuer) {
                            "${entry.accountName} · 原始 TOTP 密钥"
                        } else {
                            "原始 TOTP 密钥（Base32）"
                        },
                        color = glass.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            FrostedGlassPill(
                backgroundColor = glass.accentAmber.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = glass.accentAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "仅内存临时还原 · 锁定即清除",
                        color = glass.accentAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "此原始 Key 仅由当前内存中的解密数据临时编码展示，绝不写入本地存储。请妥善保管，避免被他人窥视。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(glass.inputFill)
                    .border(1.dp, glass.divider, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "原始密钥 (Base32)",
                        color = glass.textTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    IconButton(
                        onClick = { showPlainKey = !showPlainKey },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (showPlainKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPlainKey) "隐藏原始 Key" else "显示原始 Key",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (showPlainKey) {
                    SelectionContainer {
                        Text(
                            text = rawKey,
                            color = glass.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.4.sp,
                            lineHeight = 24.sp
                        )
                    }
                } else {
                    Text(
                        text = "•".repeat(rawKey.length.coerceAtMost(32)),
                        color = glass.textTertiary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        lineHeight = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            CipherField("TOTP 参数", "${entry.digits} 位 · ${entry.period} 秒 · ${entry.algorithm.displayName}")

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("关闭", color = glass.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onCopyKey(entry.issuer, rawKey) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("复制原始 Key", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CipherField(label: String, value: String) {
    val glass = LocalAuraGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(glass.inputFill)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = glass.textTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = glass.textPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 16.sp
        )
    }
}

@Composable
fun DeleteConfirmDialog(
    entry: EncryptedTotpEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    GlassDialogContainer(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "删除「${entry.issuer}」？",
                color = glass.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "将永久移除该条目的本地密文并清空内存状态，删除后无法撤销。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("取消", color = glass.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentRed)
                ) {
                    Text("确认删除", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BackupVaultDialog(
    entryCount: Int,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalAuraGlass.current
    GlassDialogContainer(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FolderZip,
                    contentDescription = null,
                    tint = glass.accentBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "密文备份与恢复",
                    color = glass.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "当前共 $entryCount 条记录。导出文件仅包含各条目的 AES-256-GCM 密文与盐值/IV，绝不含原始密钥或密码；换机导入后使用原独立密码即可解密。",
                color = glass.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onExportClick,
                enabled = entryCount > 0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentBlue),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Upload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (entryCount > 0) "一键打包导出（$entryCount 条密文）" else "暂无可导出的记录",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            FrostedGlassPill(
                backgroundColor = glass.inputFill,
                contentPadding = PaddingValues(vertical = 13.dp),
                onClick = onImportClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = glass.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "从备份文件恢复（智能合并去重）",
                        color = glass.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("关闭", color = glass.textSecondary)
                }
            }
        }
    }
}
