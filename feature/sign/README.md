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
- **Phase 12 (P12.3, 2026-12-05, not build-verified):** form fill (session 12C, Claude Code; canvas `FormFill`), in
  package `form/` with its own route `FormFillRoute(documentUri, passwordId)` (`navigateToFormFill`, `formFillScreen`;
  `:app` opens it after the picker). Top bar "Fill form" with clear; banner "This PDF has N fillable fields"; pages
  (kit `PdfPageImage`) with opaque tinted field boxes (`FormFieldLayer`; focused = indigo ring + glow; text, ticks,
  radio dots in ink black); the bar above the keyboard (`FormFieldBar`: the focused field's editor — text box with
  Next, date with calendar + format, tick switch, radio hint, drop-down row — then ↑ / ↓, "Field 3 of 6 · 2 required
  left", Done). Done checks required fields once (focus + snackbar; Done again saves anyway), then the save sheet
  (`FormOverlays`: overwrite / copy "<name>_filled", "Flatten form" off by default). State `FormFillUiState`, events
  `FormEditEvent` (pure reducers in `FormFillEdits.kt`) / `FormSaveEvent`; helpers through `FormFillHost`:
  `FormFillLoader` (viewer + `FormRepository.readFields`, E23 for XFA), `FormSaveFlow` + `FormSaver` (fill → saveCopy →
  viewer refresh). Reads / writes also `FormRepository` (`core:domain`). Drawables `ic_form_*`. No new module or
  library; no tests (owner rule).

- **Phase 16 (P16.2, 2026-12-07, not build-verified):** The Type signature editor previews four styles and three inks. Saved text signatures
  use the existing library, management and PDF placement flow.

- **Phase 19 (P19.1, 19C, 2026-12-08, not build-verified):** Reports completed Fill & Sign and Form Fill write results.
