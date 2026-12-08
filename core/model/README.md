# :core:model

Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.

- **Type:** `paperloom.jvm.library`
- **May depend on:** nothing but `kotlinx-serialization-json` (pure Kotlin; encodes `tool/ToolOptions`, session 8A)
- **Used by:** `core:domain`, `core:data`, `core:pdf`, `core:ui`, features
- **Status:** `pdf/PdfDocumentRef` (URI, redacted `toString`), `PdfDocumentInfo` + `PdfPermissions`, `PageSize` (P4.1/P4.2); `file/TempJob` (P4.3); `file/FileEntry`, `FileAccessMode`, `SaveTarget` (P4.4); `library/` records + `settings/AppSettings` (P4.5); `pages/PageOp`, `PagePlan`, `PageSource`, `PlannedPage`, `PageOpsResult` (P4.6); `pdf/PdfThumbnailRequest` (P5.1), `pdf/PdfPageRequest` + `pdf/DocumentPages` (P6.1, viewer page images and layout); `search/SearchQuery`, `NormalizedRect`, `SearchMatch`, `SearchProgress` (P6.5, search in document; text redacted in `toString`); `tool/Tool`, `ToolId` (stable keys = `ToolUsage.toolId`), `ToolGroup`, `AcceptedFiles`, `ToolStatus`, `FileState`, `FileRejection` and `tool/ToolRegistry` (every tool of Phases 8–18 + canvas `Tools`: groups, min/max files, file rules, PRO, built/coming soon, search, recently used, Home popular) (P7.1). Session 8A: `tool/ToolOptions` (None / Merge / Split / Extract, `MergeFile`, `SplitMode`; `encode` / `decode` to one string for routes and WorkManager `Data`; serial names are stored in queued jobs, never rename them); Merge marked Built in `ToolRegistry`.
- **Phase 9:** `ToolOptions.Compress` (`CompressLevel` Light / Balanced / Extreme, optional `targetBytes`),
  `ToolOptions.Protect` (`secretId`, `aes128`) and `ToolOptions.Unlock` (`secretId`) — passwords never go in options,
  only a `ToolSecretStore` handle (ADR-010); `tool/CompressEstimate` (estimated size per level, `levelFor(target)`).
  Compress, Protect and Unlock marked Built in `ToolRegistry`.
- **Phase 10:** `tool/ImagePage` (picture URI + rotation, `CropRect`, `ScanFilter`; `MAX_PAGES` = 50 keeps the options
  under WorkManager's 10 KB `Data` limit), `PdfPageSize` (Fit image / A4 / Letter), `PageMargin`, `ImageQuality`,
  `ScanFilter` (colour matrices); `ToolOptions.ImagesToPdf` (`"images_to_pdf"`), `ToolOptions.Scan` (`"scan"`, name
  redacted in `toString`), `ToolOptions.BlankPdf` (`"blank_pdf"`, `BLANK_MAX_PAGES` = 50). Scan, Images to PDF and
  Blank PDF marked Built in `ToolRegistry` (all `minFiles = 0`: no picker, picture URIs travel in the options).

- **Status update (2026-12-04):** everything above built, build-verified and run on the owner's phone 2026-12-04
  (Phases 0–10).
- **Phase 11 (P11.1, 2026-12-04, build-verified):** `geometry/` — `PageRotation` (folds any `/Rotate`),
  `PdfPoint` / `PdfRect` (PDF user space, y up), `PagePoint` / `PageRect` (displayed crop box after `/Rotate`, y down),
  `ScreenPoint`, `PageGeometry` (PDF ↔ page), `PageViewport` (page ↔ screen at the current zoom and scroll,
  `forZoomedList` for the viewer) and `CoordinateMapper` (chains them). Here, not in `core:pdf`, so features can use it.
- **Phase 11 (P11.2, 2026-12-04, build-verified):** `annotation/` — `Annotation` (sealed, `@Serializable`: `Ink`,
  `Shape`, `TextMarkup`, `FreeText`, `StickyNote`, `Stamp`, `Image`; all in page space; text and URIs hidden in
  `toString`), `AnnotationId`, `InkKind` / `ShapeKind` / `MarkupKind` / `StampKind`, `AnnotationDocument` (drawing order,
  never-reused ids; the P11.6 draft format — never rename serial names) and `translated` / `fittedTo` (move, resize).
  `geometry/` point and rect types are now `@Serializable`.
- **P11.3 (2026-12-04, not build-verified):** `ToolRegistry` marks Annotate `Built` (Tools hub → picker → Annotate).
- **P11.4 (2026-12-05, not build-verified):** `annotation/PictureSize` (a placed picture's shown size) and the transforms
  `withColor` (recolour) and `withId` (copy).
- **Phase 11 (P11.6, 2026-12-05, not build-verified):** `annotation/AnnotationDraft` (session tag + annotations) and
  `AnnotationDraftCodec` (one JSON string and back, with the module's kotlinx JSON) — Annotate's auto-saved draft,
  stored by `core:data`.
- **Phase 12 (P12.1, 2026-12-05, not build-verified):** `signature/SignatureDrawing` (`SignaturePoint` with its own pen
  width, `SignatureStroke`, `SignatureDrawing` + `bounds()`, `SignatureDrawingCodec` — the vector half of a saved
  signature; never rename serial names) and `signature/StoredSignature` (index record + drawing + PNG `file://` URI).
  `ToolRegistry` marks Fill & Sign `Built`.
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** `Annotation.Image` gains `transparent` (default false, so
  older drafts still read): true keeps a picture's alpha when written — used for signature PNGs placed by Fill & Sign.
- **Phase 12 (P12.3, 2026-12-05, not build-verified):** `form/FormField.kt` (`FormField`, `FormFieldKind` text / date /
  tick box / radio / drop-down, `FormWidget` with its page and box as a `NormalizedRect`, `FormChoice`; every value a
  string, `toString` hides values) and `form/FormDateFormat` (Acrobat date formats such as "mm/dd/yyyy" → `java.time`
  pattern, Latin digits; region default). `ToolRegistry` marks Form fill `Built`.
- **Phase 12 (P12.4, 2026-12-05, not build-verified):** `tool/Watermark.kt` (`WatermarkPosition` nine spots,
  `WatermarkSize`, `WatermarkPoint`, `WatermarkLayout`: text / picture size as fractions of the page's shorter side,
  defaults, angle chips, and `centres` for one copy or a brick-tiled grid; shared by the Watermark preview and the PDF
  writer so both place it the same) and `ToolOptions.Watermark` (`@SerialName("watermark")`; text, picture URI,
  opacity, angle, position, tile, behind, colour; `toString` hides text and URI). `ToolRegistry` marks Watermark
  `Built`.
- **Phase 12 (P12.5, 2026-12-06, not build-verified):** Adds serializable Page Numbers settings and shared labels, positions, proportions and ink.
  Marks Page Numbers built in the registry.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Adds OCR script and worker options and activates the OCR tool in the registry.

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Adds a redacted page text and glyph model for selection.

- **Phase 15 (P15.3, 2026-12-06, not build-verified):** Adds Reader colour, scroll and optional brightness preferences alongside keep-screen-on.

- **Phase 15 (P15.5, 2026-12-06, not build-verified):** Adds a redacted model for a PDF outline heading, nesting level and local destination.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Adds displayed PDF link rectangles with local page and redacted web targets.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Extends the PDF inspection model with version, first-page size and form presence.

- **Phase 16 (P16.1, 2026-12-06, not build-verified):** Adds annotation inventory entries, stamp wording and reusable annotation presets.

- **Phase 16 (P16.2, 2026-12-07, not build-verified):** Added an optional private typed signature payload and a platform font style enum.
  Stroke-only signatures retain their existing serialized format.

- **Phase 16 (P16.3, 2026-12-07, not build-verified):** Insert pages jobs carry an organizer order, slot and source kind; files use input refs.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** Crop scope and resize settings serialize through the existing tool options.

- **Phase 16 (P16.5, 2026-12-07, not build-verified):** Document edit drafts model six page slots, metadata fields and original/proposed outline rows.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** PDF raster settings define image encoding, DPI and the preferred Result export location.

- **Phase 17 (P17.1, 2026-12-07, not build-verified):** Vault readiness and encrypted-record metadata are shared as private-storage domain values.

- **Phase 18 (Batch A, 2026-12-07, not build-verified):** Registers the three Batch A tools and their typed worker options.

- **Phase 18 (Batch B, 2026-12-07, not build-verified):** Registers all four tools and adds grayscale and embedded-image worker settings.

- **Phase 18 (Batch C, 2026-12-07, not build-verified):** Registers the five Pro tools with typed options and in-memory handles for private settings.

## Phase 18 Batch E

AppSettings carries ordered pinned tool keys, the acknowledged release version and the review attempt flag, with defaults for older installs.

- **P19.1 (2026-12-08, not build-verified):** AppSettings has the opt-in usage sharing flag.

- **Phase 19B (2026-12-08, not build-verified):** AppSettings now includes opt-in Paperloom updates.
