# :feature:tools-security

The size & security tools of Phase 9 (canvas `Compress`, `Protect`, `Unlock`): each tool's own configure screen. The
shared steps of the four-step flow (file picker, Processing, Result, Save as) stay in `:feature:tools`; `:app` chains
them. The PDF work runs in the tools' `ToolProcessor`s in `:core:pdf` (`tools/CompressProcessor`, `ProtectProcessor`,
`UnlockProcessor`), started through `ToolJobRepository` with the screen's `ToolOptions`.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature (not even
  `:feature:tools`), `core:data` or `core:pdf`.
- **Used by:** `app` (`compressScreen(...)`, `protectScreen(...)`, `unlockScreen(...)` destinations;
  `navigateToSecurityTool(tool, files)` from the picker's `onFilesPicked` and from Result's "Continue with";
  `popSecurityToolFlow()` after a run when there was no picker).
- **Routes:** `CompressRoute(documentUri)`, `ProtectRoute(documentUri)`, `UnlockRoute(documentUri)` — only URIs travel,
  never bytes or passwords (CLAUDE.md, ADR-010).

## Passwords (ADR-010)
Protect and Unlock never put a password in a route, saved state or `ToolOptions`: on Start the ViewModel calls
`ToolSecretStore.put(password)` (`core:domain`, in-memory implementation in `core:data`) and sends only the returned
handle (`ToolOptions.Protect.secretId` / `ToolOptions.Unlock.secretId`). The processor reads it and drops it after a
successful run. If the app process died in between, the run fails with E21 and the user types the password again.
UI states and events override `toString` so a password never reaches a log.

## Shared
- `common/SecurityToolFile` (name, size, thumbnail) + `loadSecurityToolFile(files, ref)`, `cardInfo(...)` for the
  scaffold's file card, `joinDetails` ("Locked · 1.9 MB").

## Compress (P9.1)
- `compress/CompressUiState` (level, upload limit in MB, estimates, CTA "Compress to ~ 8.4 MB" / "Compress to under
  2 MB", `options` = `ToolOptions.Compress`; with a limit the level is the estimate's `levelFor(target)`),
  `CompressViewModel` (describe + inspect for the card, then `CompressRepository.estimate` in the background — failure
  only hides the sizes), `CompressScreen` / `CompressContent` (kit `ToolScaffold`, three kit `OptionCard`s with sizes,
  "Fit an upload limit" `ChipRow` showing only limits below the file's size, estimates note).

## Protect (P9.2)
- `protect/PasswordStrength` (length + variety score → Too short / Weak / Fair / Strong / Very strong; minimum 6),
  `ProtectUiState` (password, confirm, mismatch after Done or when as long as the password, disabled reasons, AES-128
  switch), `ProtectViewModel` (Start re-checks access, `ToolSecretStore.put`, `ToolOptions.Protect`),
  `ProtectScreen` / `ProtectContent` (kit `PasswordField` ×2, 4-segment meter, "Passwords match", kit `NoticeCard`
  warning, Advanced row with AES-256 / AES-128 `SegmentedControl`).

## Unlock / Remove password (P9.3)
- `unlock/UnlockUiState` (`UnlockKind` OpenPassword / Limits / NoPassword / NotProtected decides the field label,
  note, card line and button), `UnlockViewModel` (inspect without a password to learn the lock; Start checks the typed
  password with `PdfRepository.inspect` — wrong → E22 under the field with a shake; files with limits need a password
  that grants every permission — then `ToolSecretStore.put`, `ToolOptions.Unlock`), `UnlockScreen` / `UnlockContent`
  (file card with Change, kit `PasswordField`, kit `NoticeCard`).

- **Status:** Phase 9 (P9.1 Compress, P9.2 Protect, P9.3 Unlock; session 9A) build-verified and run on the owner's
  phone 2026-12-04, including the Phase 9 "Done when" list.

## Watermark (P12.4)
- **Phase 12 (P12.4, 2026-12-05, not build-verified):** `watermark/` — `WatermarkUiState` (Text / Image,
  `WatermarkPreset` chips, own text, picture, opacity, angle, position, tile, behind; events split into
  `WatermarkTextEvent` / `WatermarkLookEvent`), `WatermarkViewModel` (name and size + `ViewerRepository.open` for the
  preview pages, closed in `onCleared`; access check, then `ToolOptions.Watermark`), `WatermarkScreen` /
  `WatermarkContent` (kit `ToolScaffold`, Photo Picker), `WatermarkPreview` (pager of real pages with the mark placed
  by `core:model` `WatermarkLayout`), `WatermarkControls` (kit `SegmentedControl`, `ChipRow`, `SliderWithValue`,
  `AppSwitch`, `SecondaryButton`, `TextEntryDialog`, 3 × 3 position grid). Route `WatermarkRoute` +
  `watermarkScreen` in `ToolsSecurityNavigation`. Lives here (not a new module) because it has the same shape as the
  Phase 9 tools: one picked PDF → configure → Processing.
- **Phase 12 (P12.5, 2026-12-06, not build-verified):** Adds the Page Numbers route, accessible option grids, live page spreads and
  cover/start controls on ToolScaffold. The ViewModel holds a render session through the viewer repository.
