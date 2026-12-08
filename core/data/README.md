# :core:data

Repository implementations for files and persistence: MediaStore / All files access and Storage Access Framework (ADR-002), Room, DataStore (Phase 4).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain` (and through it `core:model`, `core:common`)
- **Used by:** `app` only (bound with Hilt); features never depend on it
- **Status (P4.4–P4.5):**
  - `file/`: `ContentFileRepository` (FileRepository) picking `MediaStorePdfSource` (All files access) or `ScopedPdfSource` (persisted picker grants) per call via `AccessModeChecker`; `DownloadsWriter` (MediaStore Downloads on 29+, public folder on 28; P7.7 adds `find` for `FileRepository.findInDownloads`, the Save as conflict check); `ContentMetadata`; `WriteThrowableMapper`. FileProvider `${applicationId}.fileprovider` with `res/xml/file_paths.xml`; storage permissions in this module's manifest.
  - `db/`: Room `PaperloomDatabase` v1 (recent_files, favorites, reading_positions, signatures, tool_history); schema in `schemas/`; migration policy in its KDoc (no destructive fallback).
  - `library/`: Room repositories for recents, favourites, reading positions, signature index, tool history.
  - `settings/`: `DataStoreSettingsRepository` (Preferences DataStore, corrupt file → defaults).
  - `security/` (P6.3): `TinkRememberedPasswordRepository` — "Remember for this file" passwords, AES-256-GCM via a Tink keyset whose master key lives in the Android Keystore (ADR-007; not the deprecated `EncryptedSharedPreferences`). Own DataStore file `remembered_passwords`, keyed by SHA-256 of the URI (no URIs stored there). Dependency `tink-android`.
  - `security/InMemoryToolSecretStore` (Phase 9, ADR-010): `ToolSecretStore` in process memory only (random UUID
    handles, 30-minute expiry), so Protect / Unlock passwords never reach WorkManager's database or saved state.
  - `di/DataModule` binds everything.

- **Status update (2026-12-04):** everything above built, build-verified and run on the owner's phone 2026-12-04
  (Phases 0–10).
- **Phase 11 (P11.6, 2026-12-05, not build-verified):** `annotation/FileAnnotationDraftRepository` — Annotate's
  auto-saved draft in `filesDir/annotation-drafts/<sha-256 of URI>/` (`draft.json` via temp file + rename, copies of
  placed pictures, drafts older than 7 days pruned); bound in the new `di/AnnotationDataModule`.
- **Phase 12 (P12.1, 2026-12-05, not build-verified):** `signature/FileSignatureRepository` — saved signatures in
  `filesDir/signatures/` (`sig-<UUID>.png` transparent and cropped to the ink, drawn by `signature/SignaturePng`, plus
  `sig-<UUID>.json` strokes; temp file + rename; registered in the P4.5 Room index); bound in the new
  `di/SignatureDataModule`.

- **Phase 15 (P15.3, 2026-12-06, not build-verified):** Stores Reader preferences in DataStore and defaults cleanly for existing installations.

- **Phase 15 (P15.5, 2026-12-06, not build-verified):** Persists per-document personal bookmarks using hashed keys in existing Preferences DataStore.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Streams a PDF into the Android save picker target.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Creates completed directory copies before the Files move flow can request source deletion.

- **Phase 16 (P16.1, 2026-12-06, not build-verified):** Stores custom stamp text and recent ARGB colours in Settings DataStore.

- **Phase 16 (P16.2, 2026-12-07, not build-verified):** Typed signatures use the existing private index and cropped transparent PNG writer.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** Conversion Result reads a bounded text preview and streams image ZIP entries to MediaStore or SAF.

- **Phase 17 (P17.1, 2026-12-07, not build-verified):** The vault uses device-wrapped Tink streaming ciphertext for records and an authenticated DataStore
  readiness marker. Keyset, records and state live outside backups and FileProvider.

- **Phase 17 (P17.2, 2026-12-07, not build-verified):** Vault credentials are encrypted and committed atomically. PIN and recovery retries persist across
  restarts; biometrics prove access with an Android Keystore auth-per-use key.

- P17.3 adds seekable ciphertext reading and authenticated staging for explicit exports.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Stores complete private recovery copies and restores them into Downloads/Paperloom.

## Phase 18 Batch E

DataStore persists Home pins, the acknowledged release version and the Play review attempt flag. Room counts successful tool runs using the existing schema.

- **P19.1 (2026-12-08, not build-verified):** Persists Share usage data in the existing settings DataStore.

- **Phase 19B (2026-12-08, not build-verified):** The existing DataStore persists opt-in Paperloom updates.
