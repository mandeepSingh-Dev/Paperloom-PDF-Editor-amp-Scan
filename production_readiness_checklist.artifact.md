# 🚀 Google Play Store Publishing Checklist
**App Title:** Paperloom: PDF Editor & Scanner
**Package Name:** `com.paperloom.pdf`
**Target Architecture:** Android (Kotlin, Jetpack Compose, Material 3, Hilt, Clean Architecture)

---

## 📋 Table of Contents
1. [Phase 1: App Manifest & Scoped Storage Hygiene](#phase-1-app-manifest--scoped-storage-hygiene)
2. [Phase 2: Production Release Build & Signing Key & Secret Security](#phase-2-production-release-build--signing-key--secret-security)
3. [Phase 3: AdMob, Billing, Firebase & Privacy Compliance](#phase-3-admob-billing-firebase--privacy-compliance)
4. [Phase 4: Multi-Language & Resource Audit](#phase-4-multi-language--resource-audit)
5. [Phase 5: Play Console Store Listing & Graphics](#phase-5-play-console-store-listing--graphics)
6. [Phase 6: Google Play Policy Questionnaires](#phase-6-google-play-policy-questionnaires)
7. [Phase 7: Testing & Release Strategy](#phase-7-testing--release-strategy)

---

## Phase 1: App Manifest & Scoped Storage Hygiene

- [ ] **Application ID Verification**: Confirm `applicationId = "com.paperloom.pdf"` in `app/build.gradle.kts`.
- [ ] **Version Code & Name**:
  - `versionCode = 1`
  - `versionName = "1.0"` (or "1.0.0")
- [ ] **Target & Compile SDK**:
  - `compileSdk = 37`
  - `targetSdk = 37`
  - `minSdk = 28` (Android 9.0+).
- [ ] **Permissions & Hygiene**:
  - `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />` (Android 13+ notification permission pre-prompted via UI education).
  - Scoped Storage (`MediaStore` & SAF) used for PDF and file management across Android 11+ without broad `MANAGE_EXTERNAL_STORAGE` unless required by user choice.
- [ ] **FileProvider Authority Check**:
  - Verify `FileProvider` in `AndroidManifest.xml` authority (`${applicationId}.fileprovider`) matches production package name for secure PDF sharing and signing workflows.
- [ ] **App Shortcuts & Market URLs**:
  - Verify static shortcuts in `res/xml/shortcuts.xml`.
  - Ensure `AppReviewDialog.kt` and settings links point to `market://details?id=com.paperloom.pdf`.

---

## Phase 2: Production Release Build, Signing Key & Secret Security

- [ ] **Check All Keys Are Not Exposing (Secret Hygiene)**:
  - Verify `.jks` signing keystore files, passwords (`keystore.properties`), and CI environment variables (`PAPERLOOM_KEYSTORE_FILE`, `PAPERLOOM_KEYSTORE_PASSWORD`, `PAPERLOOM_KEY_ALIAS`, `PAPERLOOM_KEY_PASSWORD`) are **never committed** to git (`.gitignore` includes `keystore.properties`, `*.jks`, `local.properties`).
  - Verify Google Play licensing public keys, API credentials, and production AdMob/Firebase secrets are supplied via secure Gradle properties or environment variables, never hardcoded in source code or resource XML files.
  - Run a git audit (`git status`, `git diff`) to ensure no sensitive tokens or private keys are tracked in version control.
- [ ] **Generate Production Signing Key (.jks) / Keystore Backup**:
  - Configure `keystore.properties` or CI environment variables securely.
  - **CRITICAL**: Securely back up your `.jks` keystore file. Losing this key will prevent uploading future app updates!
- [ ] **Configure Build Types & R8 ProGuard**:
  - Confirm `isMinifyEnabled = true` and `isShrinkResources = true` in release build type.
  - Ensure `proguard-rules.pro` and keep rules correctly retain PdfBox, ML Kit, Tink, Room, and Kotlin Serialization reflection.
- [ ] **Build Production App Bundle (.aab)**:
  - Run the Gradle build task:
    ```bash
    ./gradlew app:bundleRelease
    ```
  - Locate output bundle at: `app/build/outputs/bundle/release/app-release.aab`.

---

## Phase 3: AdMob, Billing, Firebase & Privacy Compliance

- [ ] **Production AdMob & UMP IDs**:
  - Configure live production AdMob App ID (`paperloomAdMobAppId`), Native Ad ID, and Result Ad ID via Gradle properties or `local.properties`.
  - Set up User Messaging Platform (UMP) consent form (GDPR/CCPA) in the AdMob console.
- [ ] **`app-ads.txt` Setup**:
  - Publish your official AdMob `app-ads.txt` snippet on your developer website.
- [ ] **Google Play Billing Setup**:
  - Configure live subscription IDs (`paperloomPlaySubscriptionId`), monthly/yearly base plans, and trial offers in Google Play Console and `app/build.gradle.kts`.
  - Verify 3-day purchase acknowledgment handling.
- [ ] **Firebase Production Config**:
  - Place production `google-services.json` into `:app`.
  - Verify Firebase Crashlytics & Analytics (with privacy guards: no file names, URIs, or passwords logged per ADR-007).

---

## Phase 4: Multi-Language & Resource Audit

- [ ] **Localized Strings Files**:
  - Verify `strings.xml` in `res/values/` and all localized language subfolders, specifically **Hindi (`values-hi`)** per-app language selection and store listing copy.
- [ ] **App Name & Brand Localization**:
  - `<string name="app_name">Paperloom: PDF Editor &amp; Scanner</string>` present across resource configurations.

---

## Phase 5: Play Console Store Listing & Graphics

- [ ] **App Title**: *Paperloom: PDF Editor & Scanner* (30 characters max).
- [ ] **Short Description** (80 characters max):
  > *"Scan, edit, sign, convert, and secure your PDFs offline with ease."*
- [ ] **Full Description**: Detail core features:
  - Advanced PDF Viewer, Dark Mode, Read Aloud & Bookmarks.
  - Document Scanning, OCR Text Recognition & PDF Translation.
  - Signatures (Type & Draw), Annotations, Stamps & Form Filling.
  - Page Organization (Merge, Split, Crop, Rotate, Insert, Extract Images).
  - Secure Vault with Tink Encryption, PIN & Biometric Lock.
- [ ] **App Icon & Feature Graphic**:
  - App Icon: `512 x 512 px` (PNG/JPEG, max 1MB).
  - Feature Graphic: `1024 x 500 px` (PNG/JPEG, max 1MB).
- [ ] **Phone & Tablet Screenshots**:
  - 2 to 8 screenshots highlighting Home, Viewer, Tools, Annotate, and Vault.
- [ ] **Privacy Policy URL**:
  - Hosted URL accessible on your developer website or GitHub Pages (adhering to ADR-007 privacy standards).

---

## Phase 6: Google Play Policy Questionnaires

- [ ] **Data Safety Declaration**:
  - **Crash Logs & Performance**: Collected for diagnostic purposes (Firebase Crashlytics).
  - **App Activity & Analytics**: Collected for product improvement (Firebase Analytics).
  - **Device Identifiers**: Collected for advertising/analytics (Google AdMob).
  - **Encryption**: Data encrypted in transit (HTTPS/TLS) and locally at rest (Tink-encrypted Vault).
- [ ] **Ads Declaration**: Select **"Yes, my app contains ads"**.
- [ ] **App Access**: Select **"All features are available without special access"** (Vault and biometric features are user-controlled locally).
- [ ] **Target Audience**: Select target age group (e.g., 13+ or Everyone).
- [ ] **Content Rating (IARC)**: Complete questionnaire to receive official regional ratings.

---

## Phase 7: Testing & Release Strategy

- [ ] **Internal & Closed Testing Tracks**:
  - Upload `app-release.aab` to **Google Play Console > Testing > Internal testing**.
  - Test core flows on physical devices:
    1. Cold start & onboarding wizard.
    2. PDF Library search, sorting, multi-select batch actions.
    3. Document Scanner & OCR Text Recognition.
    4. PDF Viewer (Dark mode, outline, read aloud).
    5. Editing tools (Merge, Split, Compress, Crop, Insert pages).
    6. Annotate & Sign (Drawing/typing signatures, stamps).
    7. Encrypted Vault (PIN, biometrics, recovery code, screenshot protection).
    8. Billing paywall & trial activation.
- [ ] **Production Launch**:
  - Promote verified build to **Production** with a staged rollout (e.g., 20% -> 50% -> 100%) to monitor crash-free rates above 99.5%.


---

## Development master switch and release gates

- [ ] **Debug default** — Install or restart the debug app. Confirm Development Pro mode starts off and a Free user still sees the Pro requirement when opening OCR from Tools.
- [ ] **Debug override** — Enable the switch in Settings. Open OCR from Tools or the viewer, enable searchable Scan output, and try other supported Pro actions such as Digital Signature and Vault import. Verify access checks use the simulated entitlement and ordinary prerequisites still apply.
- [ ] **Debug ads** — Start with sample ads eligible, enable the switch, then verify Home and Result banners/native placements disappear and the explicit Result-exit interstitial does not show. Repeat with an ad already loaded.
- [ ] **Reversibility** — Turn the switch off and verify actual Play ownership drives tool access and ads again. Restart the app process and confirm the switch resets. Verify no purchase, trial, acknowledgement or entitlement-cache entry was created by the override.
- [ ] **Release isolation** — Install a clean, signed Free release build. Confirm no debug menu or switch appears, OCR and searchable Scan require actual Pro, and Debug settings cannot carry over to release. Verify Result and Home ads obey consent and Remote Config.
- [ ] **Release billing** — With a Play license tester, verify real purchase, Restore, pending purchase and refund behavior. Confirm verified Pro suppresses all ads and Free access returns after a verified revocation.
- [ ] **Release build artifacts** — Inspect the merged resources for absence of the debug switch strings and check the Play testing track against the same signed AAB version you intend to ship.

