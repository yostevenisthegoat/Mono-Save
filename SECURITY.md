# Security Policy

## Supported Versions

Mono Save is currently in initial release development (`1.0.0`). Security fixes apply to the latest development branch and the most recent published release once available.

| Version | Supported |
| :--- | :--- |
| `1.0.0` (current source) | Yes |

## Security Architecture Overview

Mono Save stores user data locally on-device with the following implemented controls:

- **No Cloud Backend or Accounts:** Saved links, notes, OCR text, collections, and thumbnails reside locally in the app's Room database and internal storage.
- **Vault & App Lock:** Security PINs are hashed using PBKDF2 (`PBKDF2WithHmacSHA256`), biometric unlock delegates to AndroidX `BiometricPrompt`, and private collection payloads use `AndroidKeyStore`-backed AES-256-GCM encryption (`VaultCryptoManager`).
- **Permission Minimization:** Media imports use Android Photo Picker (`PickMultipleVisualMedia`) and Storage Access Framework (`OpenDocumentTree`) instead of broad external storage permissions.
- **Backup Confidentiality:** Exported ZIP backups (`BackupExportManager`) include `manifest.json` and thumbnails; private encrypted item payloads remain encrypted inside the archive, while JSON/CSV/HTML exports exclude private items.
- **No Formal External Audit:** This project has not undergone an independent third-party security audit.

## Reporting a Vulnerability

Please **do not** disclose security vulnerabilities in public GitHub issues or pull requests.

To report a potential vulnerability privately:

1. Navigate to the repository's **Security** tab on GitHub.
2. Select **Advisories** -> **Report a vulnerability** (GitHub Private Vulnerability Reporting).
3. Provide:
   - Affected component (e.g., `VaultCryptoManager`, `BackupExportManager`, `AndroidManifest`, or UI lock flow).
   - Steps to reproduce or proof of concept.
   - Potential impact and any suggested remediation.

If Private Vulnerability Reporting is not yet enabled on the repository, open a brief issue asking a maintainer to enable private advisories or share a secure contact channel before posting sensitive details.

### Disclosure Expectations

- Reports are acknowledged as soon as a maintainer reviews them.
- Please allow reasonable time to investigate, implement a fix, and publish an updated release before public disclosure.
- Never include personal credentials, signing keys, or user library archives in vulnerability reports.
