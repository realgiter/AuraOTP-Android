# AuraOTP — 零明文独立加密 Android TOTP 验证器

[English](README.md) | **简体中文**

[![Android CI](https://github.com/realgiter/AuraOTP-Android/actions/workflows/android-ci.yml/badge.svg)](https://github.com/realgiter/AuraOTP-Android/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](https://github.com/realgiter/AuraOTP-Android/releases)

原生 **Kotlin + Jetpack Compose** 开发的 Android TOTP（RFC 6238）动态口令验证器，采用类 Apple / iOS 精致毛玻璃卡片质感，核心聚焦**零明文落盘**与**每条记录独立密码加密**。

> **彻底离线**：不申请任何网络权限（无 `INTERNET` 权限），不保存密码或密码哈希，绝不向磁盘写入任何明文 TOTP 密钥。

---

## 界面预览

| 浅色毛玻璃 | 深色极光 | 本地存储密文核验 | 解密后查看原始 Key |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home-light.png" width="210" alt="浅色模式" /> | <img src="docs/screenshots/home-dark.png" width="210" alt="深色模式" /> | <img src="docs/screenshots/ciphertext-inspect.png" width="210" alt="密文核验弹窗" /> | <img src="docs/screenshots/raw-key-reveal.png" width="210" alt="查看原始 Key 弹窗" /> |

*（以上截图均为虚拟演示账号与公开测试密钥，不含任何真实数据。）*

---

## 核心安全设计

1. **每条数据独立密码（无主密码，不做批量解锁）**：
   - 每条 TOTP 记录使用独立密码、独立随机 16 字节 Salt 和 12 字节 GCM IV，并绑定条目唯一 ID 作为 **AAD**，防止密文被跨条目替换或篡改。
   - 不保存密码校验哈希；解密时密码错误将直接触发 AES-GCM 认证校验失败。
2. **先设密码 → 再输 Key（全程纯内存）**：
   - **步骤 1**：先在弹窗中设置该条目的专属加密密码（仅暂存内存 `CharArray`）。
   - **步骤 2**：再输入备注与 Base32 密钥（或直接粘贴标准 `otpauth://totp/...` 链接自动解析）。
   - 点击保存后在内存中通过 **PBKDF2-HMAC-SHA256（120,000 次迭代）+ AES-256-GCM** 完成加密，**落盘仅原子写入密文**，临时密码与原始密钥立即覆写清零（`fill(0)`）。
3. **纯内存解密与自动锁定**：
   - 首页卡片默认锁定，点击单张卡片后弹出专属解密弹窗，密码校验通过后仅在内存中临时计算动态码与圆环倒计时，绝不将明文写入存储。
   - 支持单卡立即锁定、顶部一键全锁、切后台自动清零内存锁定。
   - 默认启用 `FLAG_SECURE` 防截屏/防最近任务预览、剪贴板敏感标记（Android 13+）及禁用云备份（`allowBackup="false"`）。
4. **本地密文可核验 & 解密后查看原始 Key**：
   - 每张卡片均提供「查看本地密文」按钮，可直接核验落盘的 Salt、IV 与 AES-GCM 密文。
   - 卡片解密后，右上角会出现蓝色「钥匙」按钮（密文核验弹窗内也提供快捷入口），可仅在内存中临时查看并复制还原后的原始 Base32 Key；关闭弹窗、锁定、切后台或删除条目时自动清除。
5. **纯密文备份导出与合并恢复**：
   - 通过 Android 系统 SAF 文件选择器导出和导入纯密文 `.json` 备份（无需存储权限），导入时按 UUID 自动去重合并。

---

## 下载安装

- **直接下载 APK**：前往 [GitHub Releases](https://github.com/realgiter/AuraOTP-Android/releases) 下载已编译的 APK。
- **CI 自动构建**：每次推送至 `main` 分支均会在 [GitHub Actions](https://github.com/realgiter/AuraOTP-Android/actions) 自动跑完单元测试并产出 `AuraOTP-Android-APK`。

---

## 本地构建与测试

- **环境要求**：Android Studio Ladybug+（或 JDK 17 + Android SDK 35）
- 使用 Android Studio 打开项目根目录，或在终端执行：

```bash
# 运行单元测试（AES-GCM 加解密、RFC 6238 测试向量、Base32 编解码往返、零明文存储校验）
./gradlew testDebugUnitTest

# 编译 Debug APK（输出至 app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug
```

---

## 开源协议

本项目采用 [MIT License](LICENSE) 开源。
