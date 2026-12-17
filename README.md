# AuraOTP — 零明文独立加密 Android TOTP 验证器

原生 Kotlin + Jetpack Compose 开发的 Android TOTP 动态口令验证器，采用类 Apple / iOS 精致毛玻璃卡片质感。

## 核心安全设计

1. **每条数据独立密码**：没有主密码，也不做批量解锁。每条 TOTP 记录使用独立密码、独立随机 16 字节 Salt 和 12 字节 IV，并绑定条目 ID 作为 GCM AAD。
2. **先设密码 → 再输 Key（全程纯内存）**：
   - 步骤 1：先在弹窗中设置该条目的专属加密密码（仅暂存内存 `CharArray`）。
   - 步骤 2：再输入服务名、账号与 Base32 密钥（或粘贴 `otpauth://totp/...` 链接）。
   - 点击保存后在内存中通过 **PBKDF2-HMAC-SHA256 (120,000 次迭代) + AES-256-GCM** 加密，**落盘仅写入密文**，密码与原始密钥立即覆写清零（`fill(0)`）。
3. **纯内存解密与自动锁定**：
   - 首页卡片默认锁定，点击单张卡片后弹出独立解密弹窗，密码校验通过后仅在内存中临时计算动态码与圆环倒计时，绝不将明文写入存储。
   - 支持单卡立即锁定、顶部一键全锁、切后台自动清零内存锁定。
   - 默认启用 `FLAG_SECURE` 防截屏/防最近任务预览、剪贴板敏感标记（Android 13+）及禁用云备份（`allowBackup="false"`）。
4. **本地密文可核验 & 解密后查看原始 Key**：
   - 每张卡片均提供「查看本地密文」按钮，可直接查看落盘的 Salt、IV 与 AES-GCM 密文。
   - 卡片解密后，右上角会出现蓝色「钥匙」按钮（密文核验弹窗内也提供快捷入口），可仅在内存中临时查看并复制还原后的原始 Base32 Key；关闭弹窗、锁定、切后台或删除条目时自动清除。

## 构建与运行

- 环境要求：Android Studio Ladybug+（或 JDK 17 + Android SDK 35）
- 使用 Android Studio 打开项目根目录
- 运行单元测试：`./gradlew testDebugUnitTest`
- 编译 Debug APK：`./gradlew assembleDebug`
- 也可在仓库 **Actions** 页面下载每次自动构建生成的 `AuraOTP-Android-APK`（或在 **Releases** 页面下载标签发布版）

## 开源协议

本项目采用 [MIT License](LICENSE) 开源。
