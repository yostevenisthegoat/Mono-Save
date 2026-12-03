# Contributing to Mono Save

Thank you for your interest in contributing to **Mono Save**. This document explains how to report issues, propose improvements, set up a local development environment, submit pull requests, and manage manual releases.

All contributors and maintainers are expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md).

---

## Reporting Bugs

Before opening a bug report:

1. Search existing issues to avoid duplicates.
2. Verify whether the issue reproduces on the latest commit or release.
3. Use the **Bug Report** issue template and include:
   - App version (`versionName` / `versionCode`) and device Android version.
   - Clear reproduction steps.
   - Expected behavior vs. actual behavior.
   - Relevant logs or stack traces (with any personal URLs, notes, or file paths removed).

---

## Suggesting Features

Mono Save is designed around a privacy-first, offline-first personal library without accounts, ads, telemetry, or cloud lock-in.

When proposing a feature using the **Feature Request** issue template:

- Describe the concrete user problem you are trying to solve.
- Explain how the proposal fits Mono Save's local-only, permission-minimized design.
- Avoid proposals that require broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`), mandatory user accounts, or analytics tracking.

---

## Development Environment Setup

### Requirements
- Android Studio with **Android SDK API 36** (`compileSdk = 36`, `targetSdk = 36`)
- **JDK 11** or higher
- **Gradle 9.3.1** (via wrapper) and **Android Gradle Plugin 9.1.1**

### Setup Steps
1. Fork and clone the repository.
2. Open the project root in Android Studio and wait for Gradle sync.
3. Keep `gradle.properties` and `app/build.gradle.kts` signing configurations untouched. Never commit `.env`, `local.properties`, keystores, or build outputs (`.apk`, `.aab`).
4. Verify your local build and tests before making changes:
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```

---

## Coding Conventions

- **Language & Style:** Write Kotlin following the official Kotlin style (`kotlin.code.style=official` in `gradle.properties`).
- **UI & Design System:** Use Jetpack Compose and Material 3 components styled through `MonoTheme.colors` and `MaterialTheme` tokens rather than hardcoded hex values inside composables.
- **Architecture:** Follow MVVM + Repository separation (`data`, `domain`, `ui`, `worker`) and keep files focused and modular.
- **Concurrency:** Use Kotlin Coroutines, `Flow`, and `StateFlow` with lifecycle-aware collection (`collectAsStateWithLifecycle`).
- **Accessibility & Testing:** Provide meaningful `contentDescription` values for interactive controls, preserve `>= 48.dp` touch targets, and assign `Modifier.testTag(...)` identifiers to primary interactive elements.
- **Permissions & Privacy:** Never introduce broad gallery/storage permissions or background tracking. Use Android Photo Picker and Storage Access Framework (`DocumentFile`) for user media access.
- **Dependencies:** Only add dependencies to `gradle/libs.versions.toml` when strictly necessary, and justify new libraries in your pull request.

---

## Submitting Pull Requests

1. Create a focused branch from the default branch for a single fix or feature.
2. Keep changes scoped—avoid unrelated formatting or refactoring diffs.
3. Update `CHANGELOG.md` under `[Unreleased]` with accurate, specific descriptions of what changed, or explain the scope in your PR description.
4. Run unit tests and confirm a clean debug build (`:app:assembleDebug` and `:app:testDebugUnitTest`).
5. Fill out the Pull Request template completely, including screenshots or recordings for UI changes.

---

## Manual GitHub Release Process (Maintainers)

Mono Save uses **manual GitHub Releases** for APK distribution. Automated APK build or release workflows are intentionally not used.

### Release Naming & Versioning
- **Semantic Versioning (`MAJOR.MINOR.PATCH`):**
  - `PATCH`: Bug fixes and minor corrections.
  - `MINOR`: New backward-compatible features.
  - `MAJOR`: Breaking changes.
  - Do not bump the app version solely for documentation updates.
- **Release Title:** `Mono Save v<version>` (for example, `Mono Save v1.0.0`)
- **Tag Name:** `v<version>` (for example, `v1.0.0`)
- **APK Asset Filename:** `MonoSave-v<version>.apk` (for example, `MonoSave-v1.0.0.apk`)

### Release Steps
1. Verify all features and tests pass on the release commit (`:app:testDebugUnitTest` and device/emulator verification).
2. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Update `CHANGELOG.md` to move entries from `[Unreleased]` into a dated release section (`## [<version>] - YYYY-MM-DD`).
4. Build the signed APK locally using the configured release signing environment (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and rename the output APK to `MonoSave-v<version>.apk`. Never commit APK files or keystores into Git.
5. Open the repository's **Releases** page on GitHub and click **Draft a new release**.
6. Set the tag (`v<version>`) and release title (`Mono Save v<version>`).
7. Upload `MonoSave-v<version>.apk` as a release asset.
8. Write release notes using only relevant sections from:
   - **What's New**
   - **Improvements**
   - **Bug Fixes**
   - **Technical Changes**
9. Publish the release, update `README.md` Download links if the filename or version changed, and verify the direct APK download URL works.
