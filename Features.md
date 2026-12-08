# Paperloom — Feature Catalog & Specifications

This document catalogs all features implemented across Paperloom, categorized by domain.

---

## 1. Document Reading & Viewing
- **PDF Viewer & Reader:** High-performance continuous vertical, horizontal, and single-page scrolling powered by PdfRenderer / PdfBox-Android. Includes smooth zoom, pan, night/sepia/dark reading modes, brightness control, and keep-screen-on.
- **Outline & Table of Contents:** Expandable embedded PDF outline and structured chapter navigation.
- **Bookmarks & Page Marking:** Persist personal bookmarks and return to marked pages instantly.
- **Text Selection & Search:** Drag-and-drop text handles, magnifier, copy text, share text, and global/in-document text search.
- **Read Aloud (TTS):** Offline Android Text-to-Speech playback with sentence highlighting, adjustable reading speed, voice selection, and foreground media-session notification controls.
- **OCR (Optical Character Recognition):** On-device ML Kit OCR supporting Latin and Devanagari (Hindi) scripts, generating searchable invisible text layers on scanned PDFs.

---

## 2. File Management & Library
- **Library & Local File Discovery:** Automatically discovers PDFs from Downloads, WhatsApp, and device storage with scoped picker fallbacks.
- **Multi-Select & Batch Actions:** Batch selection for merging, deleting, moving, and sharing multiple PDF files.
- **Sorting & Filtering:** Sort files by name, date, size, or type; filter by recent or favorites.
- **Folder Navigation:** Nested folder views, custom move destinations, and detailed file property inspection (size, page count, permissions, encryption status).
- **Private 30-Day Trash:** Soft delete files with restore and permanent deletion options.

---

## 3. Document Creation & Scanning
- **Document Scanner:** ML Kit Document Scanner integration featuring automatic edge detection, perspective correction, cropping, and contrast enhancement.
- **Camera Capture:** Multi-page document capture session from device camera.
- **Images to PDF Converter:** Batch select photos/images from gallery or device storage to compile into a single PDF document.
- **Text to PDF:** Convert plain text files (`.txt`) into cleanly formatted and paginated PDF documents.

---

## 4. Page Structure Tools
- **Merge PDF:** Combine multiple PDF files into a single document with drag-and-drop reordering.
- **Split PDF:** Split large PDF files into smaller documents by selecting page ranges or individual pages.
- **Compress PDF:** Reduce PDF file size by compressing embedded images and optimizing streams.
- **Rotate Pages:** Rotate individual pages or entire PDF documents (90°, 180°, 270°).
- **Reorder Pages:** Visually rearrange the order of pages within a PDF.
- **Delete Pages:** Remove unwanted pages from a document.
- **Extract Pages:** Extract specific pages into a brand new PDF file.
- **Insert Pages:** Insert blank pages, pages from another PDF, or scanned images into an existing document.
- **Crop & Resize:** Adjust CropBox margins and resize pages to standard formats (A4, Letter, Legal, custom).
- **Header & Footer / Bates Numbering:** Add custom headers, footers, page numbers, and sequential Bates stamping.

---

## 5. Security & Protection
- **Password Protection (Encryption):** Encrypt PDFs with strong passwords (AES encryption backed by Android Keystore and Tink).
- **Decrypt / Remove Password:** Remove password protection from decrypted PDFs.
- **Watermarking:** Apply custom text or image watermarks across PDF pages.
- **Private Vault:** Encrypted local secure storage protected by Android Keystore, completely isolated from system gallery, standard Files app, and cloud backups. App lock with PIN and strong biometrics.
- **Metadata Sanitization:** Clear XMP metadata and hidden details from PDF files.

---

## 6. Annotation, Signing & Forms
- **Annotation & Inking:** Highlight text, underline, strike-through, and freehand drawing / stylus inking using Jetpack Ink.
- **Note Editor:** Add sticky notes and comment bubbles attached to specific pages.
- **Signatures & Stamping:** Draw, type, or import digital signatures and custom stamps. Local signature library persistence.
- **Digital Signatures (PKCS#12):** Local `.p12` certificate signing and detached CMS signature generation verifiable in Adobe Acrobat.

---

## 7. Advanced Utilities
- **Translation:** On-device ML Kit offline text translation with mobile data download prompts.
- **Extraction (Images & Text):** Extract embedded images as PNGs or export PDF text content to `.txt`.
- **Word & Character Count:** Compute exact word and character counts across PDF text.

---

## 8. Monetization & Settings
- **Google Play Billing:** Monthly, yearly (with 7-day trial), and lifetime Pro subscriptions with purchase receipt verification, offline entitlement caching, and restore purchases.
- **AdMob Integration:** Banner, native, and interstitial ads with European User Messaging Platform (UMP) GDPR/consent management. Pro subscribers enjoy an ad-free experience.
- **Theme & Appearance:** Light, dark, and system theme switching conforming to Material 3 design tokens.
- **Localization:** Multi-language support (English and Hindi UI and store listings).
- **Open Source Licenses:** Dedicated viewer for third-party open-source licenses (Apache 2.0 / PdfBox).

---

## 9. Backend, Analytics & Infrastructure (Firebase & Play Console)
- **Firebase Analytics:** Privacy-safe custom event tracking for user journeys and tool usage.
- **Firebase Remote Config:** Dynamic flag management for enabling/disabling ads, feature rollouts, and force-update prompts.
- **Firebase Cloud Messaging (FCM):** Opt-in push notifications for updates and tips.
- **Firebase Crashlytics:** Crash reporting with de-obfuscation symbol (ProGuard/R8 mapping) uploads for 99.5%+ stability.
- **Firebase App Check:** Security attestation protecting backend resources.
- **Firebase Performance Monitoring:** App startup and trace monitoring.
- **AdMob Unit Registration:** Dedicated ad unit IDs configured for production and testing.
- **Security & Key Protection:** Strict checks ensuring API keys and credentials are never exposed in source control or logs.
- **System Integration & Gallery Testing:** Comprehensive validation that exported/edited PDFs appear correctly in the system gallery and external file managers (not just inside the app).
- **Store Assets & Presentation:** Professional App Icon, 6-8 store screenshots, Feature Graphic, Privacy Policy URL, Terms & Conditions, and tailored store promotional video.
- **Legacy Compatibility:** Full permission checks and runtime handling tested across older Android versions (API 28+).
