# :feature:sign

Fill & Sign of Phase 12 (canvas `Sign`). **P12.1 signature pad** (session 12A, 2026-12-05): the "Your signatures"
sheet — saved signatures as tiles (default badge, selection border), Manage (tap = make default, ✕ = delete after a
dialog), a dashed Add tile, the drawing pad with a velocity-based pen and black / blue / red ink, Clear and "Save
signature". Saved signatures are a transparent PNG plus vector strokes in app-private storage. Placing a signature on
a page is P12.2 (`SignPlacement`); form fill is P12.3.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature,
  `core:data` or `core:pdf`.
- **Used by:** `app` (`signScreen(...)` destination; `navigateToSign()` from the Tools hub, Home's Sign chip and
  Result's "Continue with").
- **Route:** `SignRoute` (no arguments in P12.1; P12.2 adds the document URI).
  Since P12.2: `SignRoute(documentUri: String? = null, passwordId: String? = null)`; `navigateToSign(document,
  passwordId)` opens placement, `navigateToSign()` the signatures-only mode.
- **Reads / writes:** `SignatureRepository` (`core:domain`; files in `filesDir/signatures/` and the Room index, all in
  `core:data` on IO).

## How it fits together
- `SignViewModel` → one immutable `SignUiState` (saved list, selection, sheet / Manage flags, pad strokes, ink,
  saving, delete dialog). `SignEvent` in, `SignEffect` (close, snackbar) out.
- `SignaturePad.kt` — paper-white pad (white in both themes). The stroke under the finger stays in the composition and
  is sent once on finger up (`StrokeFinished`); every touch is consumed so the sheet never drags while drawing.
- `VelocityPen.kt` — pure pen maths: each point's width moves 30 % of the way towards a speed-based target between
  `sizes.signaturePenMin` and `signaturePenMax`.
- `SignatureInk.kt` — draws strokes segment by segment (mean width, round caps), the same look as the stored PNG
  (`core:data` `SignaturePng`); `drawSignatureFitted` scales a saved drawing into a tile.
- `SignatureTiles.kt`, `SignatureSheet.kt`, `SignScreen.kt` — the sheet pieces and the screen; `SignPreviews.kt` light /
  dark previews.

## History
- **Phase 12 (P12.1, 2026-12-05, not build-verified):** module created (session 12A, Claude Code). **Gradle sync
  needed.** No screenshot or unit tests (owner rule).
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** signature placement (session 12B, Claude Code; canvas
  `SignPlacement`). With a document the screen shows its pages (`SignPageList`, kit `PdfPageImage`) with a
  `PlacementLayer` per page (kit `PhotoView` per signature; dashed box, corner handles, red ✕), the dark dock
  (`SignDock`: Signatures, Apply to all pages, Done) and the save options sheet (`SignSaveUi`). State: `SignUiState.doc`
  (`SignDocumentState`); events `SignPlaceEvent` / `SignSaveEvent`; pure maths in `SignPlacements.kt` (locked ratio,
  kept on the page, all-pages expansion). Helpers through `SignHost`: `SignDocumentLoader` (viewer + geometry,
  password from the route handle or remembered), `SignPlacementFlow` (PNG size via `AnnotationContentRepository`),
  `SignSaveFlow` + `SignSaver` (P11.5 writer with transparent pictures, flattened by default → overwrite or copy).
  Reads / writes since P12.2 also: `ViewerRepository`, `PageGeometryRepository`, `RememberedPasswordRepository`,
  `ToolSecretStore`, `AnnotationContentRepository`, `AnnotationWriterRepository`, `FileRepository`,
  `TempFileManager` (all `core:domain`). No new module or library; no tests (owner rule).
