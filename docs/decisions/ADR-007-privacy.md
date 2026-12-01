# ADR-007 — Privacy and data handling

**Status:** Accepted · 2026-12-01

## Principle
**User files never leave the device.** All PDF processing, scanning, OCR and translation is on-device.

## What may leave the device
| SDK | Data | Purpose | Data safety form |
|-----|------|---------|------------------|
| Crash reporting (Firebase Crashlytics) | Crash traces, device model, OS version, app version, error codes | Stability | Crash logs, diagnostics |
| Privacy-safe analytics (ADR-008) | Event names + tool id + error code | Product decisions | App interactions |
| Google Play Billing | Purchase tokens (handled by Google) | Payments | Purchase history |
| ML Kit | Model downloads; Google may collect usage stats | Scanning, OCR, translation | Per ML Kit's disclosure |
| AdMob (optional, P13.6) | Advertising ID, consent state | Ads (free users only) | Device IDs, ads |

## Never collected or logged
File names, paths, URIs, file contents, extracted text, passwords, PINs, signatures, account emails.

## Technical rules
- Release logging goes through `Logger` with redaction (P1.7); `Log.*` calls are banned by lint.
- Passwords "remembered for a file" and vault keys use a Keystore-backed key with Tink (not the deprecated `EncryptedSharedPreferences`).
- `android:allowBackup` rules exclude caches, temp files, vault and signature storage.
- FileProvider exposes only the share/export cache folder.
- Ads, if used, load only after the UMP consent form.

## Consequences
The privacy policy (P14.6) is written from this table, and the Data safety form must match it exactly.
