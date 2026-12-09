# :core:ui

Design system: theme tokens, motion system (debounced clicks, press scale, animated mesh gradient, transitions), reusable components, `ErrorView`/`EmptyView` and `UiMessage` rendering (Phase 3, ADR-009).

- **Type:** `paperloom.android.library.compose`
- **May depend on:** `core:common`, `core:model`
- **Used by:** `app`, every feature
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.
- **Tool framework (P7.1–P7.4):** `tool/ToolUi.kt` maps the pure model to looks: `ToolGroup.category` (1:1 to
  `ToolCategory`), `ToolGroup.labelRes` / `.gradient`, `ToolId.labelRes` / `.iconRes` (`ic_tool_*` drawables, canvas
  paths), `FileRejection.labelRes`; strings in `strings_tools.xml`. Components `ToolScaffold` (+ `ToolCta`,
  `SelectedFileInfo`; the configure layout every tool uses) and `PickerFileRow` (order badge, disabled reason).
  `PrimaryButton` / `StickyBottomCta` take an optional `gradient` (tool group colours).
- **Result & Save as (P7.6 / P7.7):** `system/PdfSystemActions.kt` (`sharePdf`, `printPdf`, `PDF_MIME_TYPE`) and
  `system/PdfPrintAdapter` (moved here from `feature:files`, which now imports it; Files keeps its own `sharePdf`).
  `FileNameField` (the name field with fixed `.pdf`, extracted from `FileNameDialog`, which now uses it). Tokens:
  `gradients.success` / `successGlow`, sizes `resultGlowHeight`, `resultSuccessBadge`, `resultSuccessIcon`,
  `resultSuccessHalo`, `resultContinueIcon`; strings `share_pdf_*`, `print_pdf_failed`, `file_name_label`.
- **Merge (P8.1, session 8A):** tokens `PaperloomMotion.LIFTED_SCALE` (drag-to-reorder lift, also for the page
  organizer), sizes `mergeRowHeight`, `mergeOrderBadge`.
- **Extract + Split (P8.4, P8.3, session 8B):** new kit component `SelectablePageTile` (page image, check circle,
  number; Extract's grid, the organizer next; gallery "Page tiles"); `PdfThumbnail` gained `contentScale` (default
  Crop; Fit for page grids) and takes a `PdfPageRequest` to show any page; `sharePdf(…, mimeType)` +
  `ZIP_MIME_TYPE` (Split's ZIP output); sizes `pageTileCheck`, `pageTileCheckGlyph`, `splitModeTileHeight`,
  `splitStripPageWidth/Height`, `splitCutMarkWidth/Height`, `splitRangeDot`, `splitRangeBoxWidth/Height`; string
  `page_tile_description`.
- **Size & security (Phase 9):** new kit component `NoticeCard` (`NoticeTone` Info / Success / Warning; Protect's
  warning, Unlock's note; gallery "Size & security"), `OptionCard` gained `value` / `valueLoading` (Compress's
  estimated size per level, shimmer while estimating), icon `ic_warning`, sizes `optionValueWidth`,
  `strengthBarHeight`, `noticeIcon`.
- **Create & scan (Phase 10):** kit components `PhotoView` (one picture with rotation, crop and `ScanFilter`, Coil
  request capped at `PhotoViewDefaults` pixels, shimmer while loading), `CropFrame` (crop rectangle with corner and
  move grips, dims outside), `NumberedImageTile` (picture tile with order badge, optional ✕ and TalkBack actions),
  `ReorderableGrid` (long-press drag reorder for `LazyVerticalGrid`: `rememberReorderableGridState`,
  `reorderableGridItem` / `reorderableGridHandle`, auto-scroll); sizes `imageTile*`, `cropHandle*`, `scanThumb*`,
  `scanFilterPreview`, `createRow*`. No gallery entries or screenshot tests added (owner rule: no new tests).

- **Status update (2026-12-04):** no longer empty: theme, motion, components (Phase 3), canvas UI kit (Phase 4K) and
  the additions above; all built, build-verified and run on the owner's phone 2026-12-04 (Phases 0–10).
- **Annotate (P11.3, 2026-12-04, not build-verified):** `component/PageListZoomState` (zoom + sideways pan of a scaled
  page list, the viewer's model with configurable limits; the viewer keeps its own `ViewerZoomState` for now),
  `theme/PaperloomInks` → `PaperloomTheme.inks` (the six Annotate ink colours, highlighter and eraser-trail opacity;
  page content, same in light and dark), sizes `annotateSwatch`, `annotateSwatchGap`, `annotateSwatchRing`,
  `annotateToolButton`, `annotateToolIcon`, `annotateEraserRadius`. No gallery entry or screenshot test (owner rule).
- **Annotate objects (P11.4, 2026-12-05, not build-verified):** `component/TextEntryDialog` (multi-line text dialog on the
  `AppDialog` card; gallery entry "Text entry (P11.4)"), `PaperloomInks.paper`, sizes `annotateHandle`,
  `annotateSelectionStroke`, `annotateSelectionDash`, `textEntryMinHeight`. No screenshot test (owner rule).
- **Annotate save flow (P11.6, 2026-12-05, not build-verified):** sizes `annotateSavePill`, `annotateSaveDot`,
  `annotateSaveDotRing`, `saveChangesIcon` (canvas `Annotate`, `DiscardDialog`). No new component (the dialogs and the
  pill live in `feature:annotate`); no screenshot test (owner rule).
- **Signature pad (P12.1, 2026-12-05, not build-verified):** `PaperloomInks.signatureSwatches` (black / blue / red,
  canvas `Sign`), `signatureGuide`, `signatureHint`; `BrandPalette.SignatureRed` / `SignatureGuide`; sizes
  `signaturePadHeight`, `signatureTile`, `signatureTileWidth`, `signatureInkDot`, `signatureBadge`, `signaturePenMin`,
  `signaturePenMax`, `signatureBaseline`. No new component (the pad and tiles live in `feature:sign`); no screenshot
  test (owner rule).
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** sizes `signatureRemove` (the red ✕ on a placed signature)
  and `signatureDockDot` (the ink dot on the placement dock). No new component; no screenshot test (owner rule).
- **Phase 12 (P12.3, 2026-12-05, not build-verified):** inks `formText`, `formField`, `formFieldBorder`,
  `FORM_FIELD_FILL_OPACITY`, `FORM_FOCUS_GLOW_OPACITY` (form fields on the white page, same in both themes) and sizes
  `formFocusGlow`, `formFieldCorner`. No new component; no screenshot test (owner rule).
- **Phase 12 (P12.4, 2026-12-05, not build-verified):** ink `watermark` (canvas rose `#E11D48`, `BrandPalette.
  WatermarkRose`; also sent to the PDF as ARGB) and sizes `watermarkPreviewHeight`, `watermarkPositionDot`. No new
  component; no screenshot test (owner rule).
- **Phase 12 (P12.5, 2026-12-06, not build-verified):** Adds Page Numbers preview dimensions, emerald page ink and the emerald-to-sky gradient.
- **Phase 13 (P13.1, 2026-12-06, not build-verified):** The shared `StartupMark` and first-run dimension and gradient tokens style the branded startup screens. The mark appears in the debug gallery.
- **Phase 13 (P13.3, 2026-12-06, not build-verified):** SettingsRow can show an optional supporting subtitle within the row, as used by About license entries and shown in the debug gallery.

- **Phase 15 (P15.3, 2026-12-06, not build-verified):** Exposes Reader colour tokens and optional PDF bitmap treatment.

- **Phase 15 (P15.4, 2026-12-06, not build-verified):** Maps Material surface roles to Paperloom colours and adds full-screen dialog icon contrast.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Lets the shared FileRow highlight a matched filename.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** The Crop screen reuses the page preview and crop frame with a bounded preview-height token.

- **Phase 17 (P17.2, 2026-12-07, not build-verified):** E83 and E84 give localized recovery and vault-session error feedback.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds shared Hindi tool names, actions and error messages.

## Phase 18 Batch E

Tool grid tiles accept an optional long-press action with an accessibility label for Tool info.

- **Phase 14 (P14.1, 2026-12-08, not build-verified):** PdfPageImage exposes a semantics marker after the base image loads.

- **Phase 14 (P14.3, 2026-12-08, not build-verified):** Adds top-bar headings, wrapping quick-action labels, and a Result success foreground token.

- **Phase 5 (P5.4, 2026-12-09, not build-verified):** Adds the first-use reading hero variant and Home sheet blur token.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Refines shared push, pop and bottom-tab transitions with reduced-motion support.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Adds a shared, motion-aware vertical scroll edge fade.
