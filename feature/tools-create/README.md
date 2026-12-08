# :feature:tools-create

The create & scan tools of Phase 10 (canvas `ImagesToPdf`, `Scan`; Blank PDF from the Home Create sheet `CreateSheet`).
These tools start from pictures or nothing, not from a PDF: they skip the file picker (`minFiles = 0`) and open straight
from Home / the Tools hub. `:app` chains them to the shared Processing and Result screens of `:feature:tools`. The PDF
work runs in `:core:pdf` (`tools/ImagePdfProcessor` for Images to PDF and Scan, `tools/BlankPdfProcessor`), started
with the screen's `ToolOptions` and **no input files** (picture URIs travel inside the options).

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005), plus ML Kit Document Scanner
  (`libs.mlkit.document.scanner`, Google Play services). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (`imagesToPdfScreen(...)`, `scanScreen(...)`, `blankPdfScreen(...)` destinations;
  `navigateToCreateTool(tool)` from Home, the Create sheet and the Tools hub; `popCreateToolFlow()` after a run).
- **Routes:** `ImagesToPdfRoute`, `ScanRoute`, `BlankPdfRoute` (no arguments).

## Shared (`common/`)
- `PictureItem` / `PictureEdit` — a picture with a stable key and its edits (rotation, crop, filter); list helpers.
- `PictureEditDialog` — full-screen crop / rotate editor (kit `PhotoView` + `CropFrame`).
- `DocumentScanner` — `rememberDocumentScanner(onPages, onCancelled, onUnavailable)` around ML Kit's scanner.
- `SettingRow` — label over a kit `SegmentedControl`.

## Images to PDF (P10.1)
Android Photo Picker (images only, no permission, up to 50), a 3-column grid of kit `NumberedImageTile`s with
long-press drag (kit reorderable grid), tap to crop / rotate, Page size (Fit image / A4 / Letter), Margin, Quality and
an "about 3.4 MB" estimate. Start sends `ToolOptions.ImagesToPdf`.

## Scan (P10.3)
Opens Google's scanner on entry (full mode, gallery import, up to 50 pages), then Scan review (always dark): rename
(E06 checks), thumbnails + "Scan more", five filters, Page size / Quality, Rotate · Crop · Retake · Reorder · Delete,
discard confirmation. Done sends `ToolOptions.Scan`. Without Play services: E60 with "Make a PDF from photos". The
OCR switch stays hidden until Phase 15.

## Blank PDF (P10.2)
A4 / Letter, Portrait / Landscape, 1–50 pages. Start sends `ToolOptions.BlankPdf`.

## Privacy (ADR-007)
UI states, events and effects override `toString` so names and URIs never reach a log. Photo Picker grants are
temporary: after process death a queued run can fail with E02, and the user picks again.

- **Status:** Phase 10 (P10.1 Images to PDF, P10.2 Blank PDF, P10.3 Scan; session 10A) written 2026-12-04, then
  build-verified and run on the owner's phone 2026-12-04, including the Phase 10 "Done when" list.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Adds OCR setup and the Pro searchable-PDF switch in Scan review.

- **Phase 15 (P15.4, 2026-12-06, not build-verified):** Matches full-screen picture editing and Scan reorder window icons to the app appearance.

- **Phase 16 (P16.3, 2026-12-07, not build-verified):** The app reuses the existing document scanner for one-page insertion in Organizer.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** Added PDF to images configuration and a specialized Result for image export and text preview.

- **P20.2 (20B, 2026-12-08, not build-verified):** Exposes a conversion Result banner slot before the output actions, after the output is ready.
