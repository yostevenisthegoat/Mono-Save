<div align="center">

<img src="app/src/main/res/drawable/img_launcher_emblem.jpg" alt="Mono Save icon" width="88" />

# Mono Save

**Save anything. Find everything.**

A private, offline-first personal digital library and screenshot organizer for Android.

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84)](#technology-stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)](#technology-stack)
[![Version](https://img.shields.io/badge/Version-1.0.0-B8A9FF)](#download)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Status](https://img.shields.io/badge/Status-Active%20Development-blue)](#about)

</div>

---

## Download

**Latest Version:** `v1.0.0` (source version; see status below)  
**Minimum Android Version:** Android 7.0 Nougat (API 24)  
**Target SDK:** API 36  
**Releases Page:** `https://github.com/USERNAME/REPOSITORY/releases/latest` *(replace `USERNAME/REPOSITORY` once published)*

> **No APK release is available yet. Check back when the first release is published.**

When a release is published manually via GitHub Releases, the APK asset will be attached directly under the release assets (following the naming convention `MonoSave-v<version>.apk`) and linked here:

- **Direct APK Download:** Unavailable until the first release asset is uploaded (`https://github.com/USERNAME/REPOSITORY/releases/latest/download/MonoSave-v1.0.0.apk`)
- **All Releases:** `https://github.com/USERNAME/REPOSITORY/releases`

### Release History

No tagged APK releases have been published yet. See [CHANGELOG.md](CHANGELOG.md) for current development status.

---

## About

Mono Save is an offline-first Android application for collecting, organizing, searching, and revisiting saved links, screenshots, and screen recordings in one private local library.

People frequently save recipes, tutorials, articles, products, and travel ideas across multiple social apps and websites, alongside hundreds of screenshots stored in device folders. Finding a specific item later often means digging through separate app histories and unsearchable image galleries.

Mono Save solves this by centralizing links and captured media on your device:

- **Privacy-first & offline:** All items, notes, tags, collections, and search indexes live locally on your device. No account, login, telemetry, or cloud sync is required.
- **Zero-clutter discovery:** Full-text search indexes titles, URLs, personal notes, and text extracted offline from screenshots.
- **No monetization hooks:** No advertisements, subscriptions, or gated features.

Mono Save is designed purely as a personal organizer—it is not a social network, video streamer, or media downloader.

---

## Features

### Saving & Link Intelligence
- **Android Sharesheet & Text Selection:** Save links, text snippets, images, and videos directly from other apps via `ACTION_SEND`, `ACTION_SEND_MULTIPLE`, and `ACTION_PROCESS_TEXT`.
- **Quick Save Sheet:** In-app Quick Save bottom sheet with one-tap clipboard URL detection.
- **Platform Detection & URL Normalization:** Recognizes links from YouTube, TikTok, Instagram, Facebook, Reddit, X, Pinterest, and general websites, stripping common tracking query parameters.
- **Metadata & Availability Checks:** Fetches local title, description, and cached preview thumbnails when online, and checks whether saved URLs remain reachable.

### Collections & Organization
- **Built-in System Collections:** `Inbox`, `Favorites`, `Read Later`, `Watch Later`, `Screenshots`, and `Archived`.
- **Smart Rule Collections:** Dynamic views including `All TikTok Links`, `All YouTube Videos`, `All Screenshots`, `All Food Content`, `Recently Saved`, `Recently Viewed`, and `Unsorted Items`.
- **Custom & Nested Collections:** Create custom collections with icons, accent colors, parent-child nesting, custom smart filter rules, and optional private vault protection.
- **Item Management:** Pin items to Home, mark favorites or read/watched status, add tags and personal notes, and perform bulk move, archive, or delete actions.

### Screenshots & On-Device Intelligence
- **Permission-Minimized Import:** Uses Android's zero-permission Photo Picker (`PickMultipleVisualMedia`) and persistent Storage Access Framework (`OpenDocumentTree`) folder links—never requesting broad `READ_MEDIA_*` or `READ_EXTERNAL_STORAGE` permissions.
- **Offline OCR & Auto-Categorization:** Uses bundled Google ML Kit Text Recognition and Image Labeling combined with keyword and confidence rules to extract searchable text and suggest categories (such as Technology, Food, Travel, Gaming, Memes, Receipts, Documents, or Unsorted).
- **Scheduled Folder Scans:** Periodic background scanning of linked SAF folders via WorkManager.
- **Duplicate Review:** Detects exact SHA-256 matches and visually similar captures via perceptual hashing, presenting groups for explicit user review before deletion.

### Search, Timeline & Reminders
- **Offline Full-Text Search:** Powered by Room FTS4 across titles, URLs, domains, descriptions, personal notes, tags, and screenshot OCR text, with type, platform, category, and archive filters plus local search history.
- **Chronological Timeline:** Groups saved items by date buckets (`Today`, `Yesterday`, `This Week`, `Earlier This Month`, month/year) with date-picker jump navigation.
- **Similar Content Suggestions:** Surfaces related saved items on the item detail screen.
- **Scheduled Reminders & Statistics:** WorkManager-backed reminder notifications and an in-app Statistics view (`This Week`, `This Month`, `All Time`) with a 7-day saving activity chart, top categories, platform breakdown, and local storage usage.

### Security, Backup & Adaptive UI
- **App Lock & Private Vault:** PBKDF2 security PIN, `BiometricPrompt` fingerprint/face unlock, configurable inactivity auto-lock, and `AndroidKeyStore` AES-256-GCM payload encryption for private items.
- **Backup & Portable Export:** Versioned ZIP backup and restore (including `manifest.json`, cached thumbnails, and pre-restore duplicate preview) plus exports to JSON, CSV, and Netscape HTML bookmarks.
- **Adaptive Material 3 Interface:** Supports Dark (with lavender accents), Light, and System themes, bundled typography (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`), bottom navigation on phones, and a navigation sidebar with two-pane Home layout on tablets.

---

## Screenshots

No verified device screenshots have been added to the repository yet.

Once screenshots are captured from an Android device or emulator, place them in `docs/screenshots/` and reference them in this section.

---

## Installation

### Installing from GitHub Releases (Users)

1. Open the GitHub Releases page: `https://github.com/USERNAME/REPOSITORY/releases/latest`
2. Under **Assets**, download the `.apk` file (when a release is available).
3. On your Android device (Android 7.0+), open the downloaded APK file. If prompted, enable **Install unknown apps** for your browser or file manager in Android Settings.
4. Confirm the installation prompt.
5. Open **Mono Save** from your app launcher.

### Building from Source (Developers)

#### Prerequisites
- Android Studio (with Android SDK API 36 installed)
- JDK 11 or newer
- Android SDK Platform 36 and Build-Tools

#### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/USERNAME/REPOSITORY.git
   cd REPOSITORY
   ```
2. Open the project in Android Studio and allow Gradle to sync dependencies.
3. Optional environment configuration:
   - The app builds and runs with no API keys required. If configuring custom environment values for the Secrets Gradle Plugin, copy `.env.example` to `.env` (never commit `.env`).
   - Debug builds use `debug.keystore` as configured in `app/build.gradle.kts`. Release builds read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables.
4. Build a debug APK or run unit tests from the command line:
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```
   *(If `./gradlew` lacks execute permission on Linux/macOS, run `chmod +x gradlew` first, or use an existing local `gradle` installation.)*
5. Run the `:app` configuration in Android Studio on an emulator or physical device running Android 7.0 (API 24) or higher.

---

## Technology Stack

| Component | Details |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` |
| **UI Framework** | Jetpack Compose (Compose BOM `2024.09.00`), Material 3, Material 3 Window Size Class |
| **Architecture** | MVVM + Repository pattern with Coroutines & `StateFlow` |
| **Navigation** | Navigation Compose (`2.8.9`) with type-safe `@Serializable` routes |
| **Local Persistence** | Room (`2.7.0`, KSP `2.3.14`) with FTS4 full-text search; DataStore Preferences (`1.1.7`) |
| **Background Tasks** | WorkManager (`2.10.1`) |
| **On-Device ML** | Google ML Kit Text Recognition (`16.0.1`) & Image Labeling (`17.0.9`) |
| **Security** | AndroidX Biometric (`1.1.0`), `AndroidKeyStore` AES-256-GCM, PBKDF2 PIN hashing |
| **Networking & Media** | OkHttp (`4.10.0`), Coil Compose (`2.7.0`), AndroidX DocumentFile (`1.1.0`) |
| **Serialization** | `kotlinx-serialization-json` (`1.11.0`) |
| **Testing** | JUnit 4 (`4.13.2`), Robolectric (`4.16.1`), Kotlinx Coroutines Test (`1.10.2`) |
| **Build System** | Gradle `9.3.1`, Android Gradle Plugin `9.1.1`, Java 11 compatibility |
| **Android SDK** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36` |

---

## Project Structure

```text
.
├── .github/
│   ├── ISSUE_TEMPLATE/        # Bug report & feature request templates
│   └── PULL_REQUEST_TEMPLATE.md
├── app/
│   ├── build.gradle.kts       # App module configuration & dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── data/      # Room database, DAO, DataStore prefs, backup/export, repository
│       │   │   ├── domain/    # Models, URL recognizer, metadata fetcher, OCR analyzer, vault crypto
│       │   │   ├── ui/        # Compose screens, components, navigation, theme, ViewModel
│       │   │   └── worker/    # ReminderWorker & ScreenshotScanWorker
│       │   └── res/           # Fonts, drawables, adaptive launcher icon, XML configs
│       └── test/              # JUnit & Robolectric unit tests
├── gradle/
│   ├── libs.versions.toml     # Gradle version catalog
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── CHANGELOG.md
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
├── LICENSE
└── SECURITY.md
```

---

## Contributing

Contributions, bug reports, and feature suggestions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening an issue or submitting a pull request.

For security vulnerability disclosures, see [SECURITY.md](SECURITY.md).

---

## License

Mono Save is licensed under the [Apache License 2.0](LICENSE).
