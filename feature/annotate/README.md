# :feature:annotate

The Annotate screen of Phase 11 (canvas `Annotate`). **P11.3 drawing layer** (session 11C, 2026-12-04): every page in
a zoomable list with a drawing canvas on top — Pen, Highlighter, Shapes (rectangle, ellipse, line, arrow) and Eraser,
the canvas colour row (six inks), a thickness slider in points, Undo / Redo. Two fingers always pan and zoom; with the
Hand tool one finger scrolls. Text and Note (P11.4) show "come in a later update". Annotations are **in memory only**
in this step: leaving with drawings asks "Discard your annotations?". Writing them into the PDF is P11.5, the Save
sheet / discard dialog / auto-saved draft P11.6.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature,
  `core:data` or `core:pdf`.
- **Used by:** `app` (`annotateScreen(...)` destination; `navigateToAnnotate(ref, passwordId)` from the viewer's
  Annotate dock button, the Files actions sheet's Annotate row and the Tools hub's Annotate tile after the picker).
- **Route:** `AnnotateRoute(documentUri, passwordId)` — the URI and, from the viewer, a `ToolSecretStore` handle for a
  protected file's password (ADR-010). Never the password itself.
- **Reads:** `ViewerRepository` (holds the render session for the page images, page sizes), `PageGeometryRepository`
  (crop box + `/Rotate` per page, PdfBox in `core:pdf`), `RememberedPasswordRepository` + `ToolSecretStore`
  (password). Writes nothing yet.

## How it fits together
- `AnnotateViewModel` → one immutable `AnnotateUiState` holding P11.2's `AnnotationEditor` (document + undo history).
  `AnnotateEdits.kt` turns each finished gesture into one editor change (= one undo step).
- `AnnotatePages.kt` — the `LazyColumn` zoomed with kit `PageListZoomState` (`graphicsLayer` around the centre, like the
  viewer). The two-finger handler runs in the Initial pass and consumes touches once a second finger is down.
- `AnnotationLayer.kt` — a `Canvas` over each page. Touches arrive in the page's unscaled layout pixels at any zoom (the
  layer transform applies to input too), so P11.1's `CoordinateMapper` with a `PageViewport(0, 0, width / displayedWidth)`
  turns them into page points; strokes are stored in page space and drawn with the canvas scaled to points.
- `LiveGesture.kt` — the gesture under the finger (preview), sent once on finger up; `AnnotationDrawing.kt` paints
  stored and live annotations (round caps / joins, highlighter at 40 % opacity, arrow head 28° wings).
- `AnnotateToolbar.kt` — shape chips (kit `ChipRow`), colour dots, slider, tool buttons; `AnnotateScreen.kt` — top bar,
  body, discard dialog.

- **Status (2026-12-04):** P11.3 written, **not build-verified** (session 11C, Claude Code).

- **P11.4 Text markup & objects (2026-12-05, not build-verified, session 11D, Claude Code):**
  - Highlight tool chips: Marker (P11.3 freehand ink, still the default) / Highlight / Underline / Strikethrough. The
    markup kinds snap to text lines: the first drag on a page loads its character boxes (`AnnotateContentLoader` →
    `core:domain` `AnnotationContentRepository`, PdfBox in `core:pdf`), `snapToTextLines` (`core:domain`) merges the
    characters between start and end per line; preview snaps live, finger up adds one `TextMarkup`.
  - Text tool: tap → kit `TextEntryDialog` → a `FreeText` box (slider = font size, 8–36 pt). Note tool chips: Note
    (dialog → `StickyNote`), Approved / Rejected / Draft / Confidential stamps (placed at once), Picture (system photo
    picker → `Image` in the picture's own shape). New objects are selected and switch to Hand.
  - Hand tool = select: tap selects (tap a selected text box / note to edit it), long press adds / removes from the
    selection; drag inside the selection moves it, a corner handle resizes it (pictures keep their shape); one undo step
    per drag (`LiveEdit.kt`, `SelectionInput.kt`). Selection bar (`SelectionBar.kt`): Edit, Copy, Delete, Done; the
    colour row recolours the selection.
  - Files: `AnnotateObjects.kt` (choices, text entry, `ObjectLayout` page-point sizes), `AnnotateObjectEvents.kt`,
    `AnnotateSelection.kt`, `AnnotatePlacement.kt`, `AnnotateTextEdits.kt`, `AnnotateContentLoader.kt`,
    `ObjectGeometry.kt`, `ObjectDrawing.kt`, `LiveEdit.kt`, `SelectionInput.kt`, `SelectionBar.kt`.
  - Still in memory only (writer P11.5, save flow P11.6).
- **P11.6 Save flow (session 11F, 2026-12-05, Claude Code, not build-verified):** Save pill with unsaved dot, save
  options sheet (overwrite / save as copy to `Download/Paperloom`, file name, flatten), "Save your changes?" dialog (Save /
  Discard / Keep editing), auto-saved draft every 10 s with a restore dialog after a crash.
  - Files: `AnnotateSaver.kt` (repository chain, `AnnotateRepositories`), `AnnotateSaveEvents.kt`, `AnnotateSaveFlow.kt`
    (+ `AnnotateHost`), `AnnotateDrafts.kt`, `AnnotateSaveUi.kt`.
  - Depends on the new `core:domain` `AnnotationDraftRepository` and `ViewerRepository.refresh`; still only on core
    modules (ADR-005).

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Opens at the Viewer selection and applies an undoable text highlight after draft handling.

- **Phase 16 (P16.1, 2026-12-06, not build-verified):** Adds the annotation list, reusable stamp picker, custom colour picker and page-aware note editor.

- **Phase 19 (P19.1, 19C, 2026-12-08, not build-verified):** Reports the completed annotation write result.
