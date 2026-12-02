# :core:data

Repository implementations for files and persistence: MediaStore / All files access and Storage Access Framework (ADR-002), Room, DataStore (Phase 4).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain` (and through it `core:model`, `core:common`)
- **Used by:** `app` only (bound with Hilt); features never depend on it
- **Status (P4.4–P4.5):**
  - `file/`: `ContentFileRepository` (FileRepository) picking `MediaStorePdfSource` (All files access) or `ScopedPdfSource` (persisted picker grants) per call via `AccessModeChecker`; `DownloadsWriter` (MediaStore Downloads on 29+, public folder on 28); `ContentMetadata`; `WriteThrowableMapper`. FileProvider `${applicationId}.fileprovider` with `res/xml/file_paths.xml`; storage permissions in this module's manifest.
  - `db/`: Room `PaperloomDatabase` v1 (recent_files, favorites, reading_positions, signatures, tool_history); schema in `schemas/`; migration policy in its KDoc (no destructive fallback).
  - `library/`: Room repositories for recents, favourites, reading positions, signature index, tool history.
  - `settings/`: `DataStoreSettingsRepository` (Preferences DataStore, corrupt file → defaults).
  - `di/DataModule` binds everything.
