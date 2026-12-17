# AuraOTP — Zero-Plaintext Per-Entry Encrypted Android TOTP Authenticator

**English** | [简体中文](README.zh-CN.md)

[![Android CI](https://github.com/realgiter/AuraOTP-Android/actions/workflows/android-ci.yml/badge.svg)](https://github.com/realgiter/AuraOTP-Android/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](https://github.com/realgiter/AuraOTP-Android/releases)

A native **Kotlin + Jetpack Compose** TOTP (RFC 6238) authenticator for Android with an Apple-inspired frosted glass interface, built around **zero-plaintext persistence** and **per-entry independent password encryption**.

> **Offline by design**: AuraOTP requests **no network permission (`INTERNET`)**, stores zero passwords or password hashes, and never writes plaintext TOTP secrets to disk.

---

## Screenshots

| Light Mode | Dark Mode | On-Disk Ciphertext Inspection | Unlocked Raw Key (In-Memory) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home-light.png" width="210" alt="Light Mode" /> | <img src="docs/screenshots/home-dark.png" width="210" alt="Dark Mode" /> | <img src="docs/screenshots/ciphertext-inspect.png" width="210" alt="Ciphertext Inspection" /> | <img src="docs/screenshots/raw-key-reveal.png" width="210" alt="Raw Key Viewer" /> |

*(All accounts and keys shown above are synthetic demo fixtures.)*

---

## Why AuraOTP?

Most authenticators either store secrets unencrypted, sync them to a cloud account, or protect the entire vault with a single master password—meaning one unlock exposes every account at once.

**AuraOTP** is designed for isolating high-value accounts:
- Every TOTP entry has its **own independent password**, **independent 16-byte random Salt**, and **12-byte random GCM IV**.
- Unlocking one card decrypts **only that card in RAM**—all other entries remain encrypted ciphertext.
- You can inspect the exact on-disk ciphertext (`Salt`, `IV`, `AES-GCM ciphertext + tag`) directly from any card to verify zero-plaintext storage.

---

## Core Security Architecture

1. **Per-Entry Independent Encryption (No Master Password)**
   - Key derivation: `PBKDF2WithHmacSHA256` (**120,000 iterations**, 256-bit key).
   - Authenticated encryption: `AES-256-GCM` (128-bit auth tag) with each entry's unique UUID bound as **AAD** to prevent cross-entry ciphertext swapping or tampering.
   - No password hash is stored; wrong passwords fail GCM tag authentication directly.
2. **Two-Step Add Flow (Password First → Key in RAM)**
   - **Step 1**: Set the independent password for the new entry (staged strictly in an in-memory `CharArray`).
   - **Step 2**: Enter the remark and Base32 secret (or paste a standard `otpauth://totp/...` URI for auto-parsing).
   - On save, encryption happens in memory, **only ciphertext is written atomically to disk**, and temporary key/password buffers are immediately zeroed (`fill(0)`).
3. **In-Memory Decryption & Auto-Lock**
   - Cards stay locked by default. Tapping a locked card prompts for its independent password and decrypts the secret bytes strictly in RAM to generate live TOTP codes (`SHA-1 / SHA-256 / SHA-512`, `6 / 8 digits`).
   - Supports single-card lock, one-tap **Lock All**, and automatic memory zeroing when the app moves to the background.
   - Enables Android `FLAG_SECURE` (blocks screenshots and recents previews), `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+ sensitive clipboard hiding), and disables Android cloud/device backups (`allowBackup="false"`).
4. **Ciphertext Transparency & Unlocked Raw Key Viewer**
   - Tap the eye icon on any card to inspect the exact encrypted fields stored on disk.
   - Once a card is decrypted, a blue **Key** button appears (also accessible inside the ciphertext dialog) to temporarily reconstruct and view/copy the original Base32 key in memory. Closing the dialog, locking the card, backgrounding the app, or deleting the entry clears it immediately.
5. **Zero-Plaintext Encrypted Backup & Restore**
   - Export and merge-import encrypted `.json` backups via Android Storage Access Framework (no storage permissions required) with automatic UUID deduplication.

---

## Download

- **Prebuilt APK**: Download the latest APK from [GitHub Releases](https://github.com/realgiter/AuraOTP-Android/releases).
- **CI Artifacts**: Every push to `main` runs unit tests and builds `AuraOTP-Android-APK` in [GitHub Actions](https://github.com/realgiter/AuraOTP-Android/actions).

---

## Build & Test Locally

- **Requirements**: Android Studio Ladybug+ (or JDK 17 + Android SDK 35)
- Open the repository root in Android Studio, or run from the terminal:

```bash
# Run unit tests (crypto, RFC 6238 vectors, Base32 round-trip, zero-plaintext storage)
./gradlew testDebugUnitTest

# Build Debug APK (outputs to app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug
```

---

## License

This project is licensed under the [MIT License](LICENSE).
