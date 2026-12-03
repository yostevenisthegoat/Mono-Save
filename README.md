<div align="center">

<img src="app/src/main/res/drawable/img_launcher_emblem.jpg" alt="Mono Save logo" width="92" />

# 📱 Mono Save

**Save anything. Find everything.**

A private, offline-first personal digital library and screenshot organizer for Android.

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84)](#%EF%B8%8F-tech-stack--requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)](#%EF%B8%8F-tech-stack--requirements)
[![Version](https://img.shields.io/badge/Version-1.0.0-B8A9FF)](#-quick-download--installation)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/yostevenisthegoat/Mono-Save?label=Latest%20APK)](https://github.com/yostevenisthegoat/Mono-Save/releases/latest)

</div>

---

## 📖 About The App

Mono Save is an offline-first Android application for saving, organizing, searching, and rediscovering links, screenshots, and screen recordings in one private local library.

People frequently save recipes, tutorials, articles, products, and travel ideas across multiple social apps and websites, alongside hundreds of screenshots stored on their device. Finding a specific item later often requires digging through separate app histories and unsearchable image galleries.

Mono Save solves this by bringing everything into a fast, structured personal library on your device:

- **Private & offline-first:** All saved items, notes, tags, collections, and search indexes stay locally on your device with no account, login, or cloud sync required.
- **Instant rediscovery:** Offline full-text search indexes titles, URLs, personal notes, tags, and text extracted from screenshots via on-device OCR.
- **No monetization hooks:** Zero advertisements, zero subscriptions, and no gated features.

---

## ✨ Core Features

### Saving & Link Intelligence
- **Android Sharesheet & Text Selection:** Save links, snippets, images, and videos directly from any app via `ACTION_SEND`, `ACTION_SEND_MULTIPLE`, and `ACTION_PROCESS_TEXT`.
- **Quick Save Sheet:** In-app Quick Save bottom sheet with one-tap clipboard URL detection.
- **Platform Detection & URL Normalization:** Recognizes links from YouTube, TikTok, Instagram, Facebook, Reddit, X, Pinterest, and websites while stripping common tracking parameters.
- **Metadata & Availability Checks:** Fetches titles, descriptions, and cached preview thumbnails when online, and checks whether saved links remain reachable.

### Collections & Organization
- **System Collections:** Built-in `Inbox`, `Favorites`, `Read Later`, `Watch Later`, `Screenshots`, and `Archived`.
- **Smart Rule Collections:** Dynamic views including `All TikTok Links`, `All YouTube Videos`, `All Screenshots`, `All Food Content`, `Recently Saved`, `Recently Viewed`, and `Unsorted Items`.
- **Custom & Nested Collections:** Create collections with custom icons, accent colors, parent-child nesting, smart filter rules, and optional private vault locking.
- **Multi-Select & Rich Metadata:** Bulk move, archive, or delete items; pin to Home, mark favorites or read/watched status, and attach personal notes and tags.

### Screenshots & On-Device Intelligence
- **Permission-Minimized Access:** Uses Android Photo Picker (`PickMultipleVisualMedia`) and Storage Access Framework (`OpenDocumentTree`) folder linking—never requesting broad `READ_MEDIA_*` or `READ_EXTERNAL_STORAGE` permissions.
- **Offline OCR & Auto-Categorization:** Uses bundled Google ML Kit Text Recognition and Image Labeling with keyword/confidence rules to extract searchable text and categorize captures automatically.
- **Scheduled Folder Scans:** Periodic background folder scanning via WorkManager.
- **Duplicate Review:** Detects exact SHA-256 matches and visually similar captures via perceptual hashing for explicit user review before deletion.

### Search, Timeline, Reminders & Security
- **Offline FTS4 Full-Text Search:** Search across titles, URLs, domains, descriptions, personal notes, tags, and screenshot OCR text with type, platform, category, and archive filters.
- **Chronological Timeline & Statistics:** Browse saves grouped by date with date-jump navigation, plus an in-app Statistics view (`This Week`, `This Month`, `All Time`) and WorkManager-scheduled reminders.
- **App Lock & Private Vault:** PBKDF2 security PIN, `BiometricPrompt` fingerprint/face unlock, inactivity auto-lock, and `AndroidKeyStore` AES-256-GCM payload encryption.
- **Backup & Export:** Versioned ZIP backup and restore (including cached thumbnails and duplicate preview) plus exports to JSON, CSV, and Netscape HTML bookmarks.
- **Adaptive Material 3 UI:** Supports Dark (with lavender accents), Light, and System themes, bundled typography (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`), and responsive phone and tablet layouts.

---

## 📥 Quick Download & Installation

- **Direct APK Download (Latest Release):** https://github.com/yostevenisthegoat/Mono-Save/releases/latest/download/MonoSave-v1.0.0.apk
- **All GitHub Releases:** https://github.com/yostevenisthegoat/Mono-Save/releases/latest

> Automated builds publish the newest `MonoSave-v<version>.apk` asset to GitHub Releases on every push to `main` via `.github/workflows/build-apk.yml`.

### How to Install on Android

1. Open the [Latest Release](https://github.com/yostevenisthegoat/Mono-Save/releases/latest) page (or tap the direct APK download link above) on your Android device (Android 7.0 / API 24 or higher).
2. Download `MonoSave-v1.0.0.apk` (or the latest `.apk` listed under **Assets**).
3. Open the downloaded `.apk` file. When prompted by Android, tap **Settings** and enable **Allow from this source** (Install unknown apps) for your browser or file manager.
4. Return to the prompt and tap **Install**.
5. Launch **Mono Save** from your home screen or app drawer.

### Building from Source (Developers)

1. Clone the repository:
   ```bash
   git clone https://github.com/yostevenisthegoat/Mono-Save.git
   cd Mono-Save
   ```
2. Open in Android Studio (JDK 17 recommended for Gradle / AGP 9.1.1) and sync Gradle, or build directly:
   ```bash
   gradle :app:assembleDebug --stacktrace --no-daemon
   gradle :app:testDebugUnitTest
   ```

---

## 🛠️ Tech Stack & Requirements

| Component | Details |
| :--- | :--- |
| **Android Compatibility** | Android 7.0 Nougat+ (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`) |
| **Language & UI** | Kotlin `2.4.21`, Jetpack Compose (BOM `2024.09.00`), Material 3, Window Size Class |
| **Architecture** | MVVM + Repository pattern, Coroutines, Flow / `StateFlow`, Navigation Compose (`2.8.9`) |
| **Database & Storage** | Room (`2.7.0`, KSP `2.3.14`) with FTS4 search, DataStore Preferences (`1.1.7`), DocumentFile (`1.1.0`) |
| **Background & ML** | WorkManager (`2.10.1`), Google ML Kit Text Recognition (`16.0.1`) & Image Labeling (`17.0.9`) |
| **Security & Media** | AndroidX Biometric (`1.1.0`), `AndroidKeyStore` AES-256-GCM, PBKDF2 PIN, Coil (`2.7.0`), OkHttp (`4.10.0`) |
| **Build Toolchain** | Gradle `9.3.1`, Android Gradle Plugin `9.1.1`, `kotlinx-serialization-json` (`1.11.0`) |
| **Testing** | JUnit 4 (`4.13.2`), Robolectric (`4.16.1`), Kotlinx Coroutines Test (`1.10.2`) |

---

## 📄 License

Mono Save is licensed under the [Apache License 2.0](LICENSE).

For contribution guidelines, changelog history, community standards, and security reporting, see [CONTRIBUTING.md](CONTRIBUTING.md), [CHANGELOG.md](CHANGELOG.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md).
