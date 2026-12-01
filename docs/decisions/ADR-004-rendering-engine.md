# ADR-004 — PDF rendering and editing engines

**Status:** Accepted · 2026-12-01

## Decision
- **Rendering (page bitmaps, thumbnails):** Android platform `android.graphics.pdf.PdfRenderer`, hidden behind a `PageRenderer` interface in `core:pdf`.
- **Reading structure and editing (merge, split, encrypt, annotations, forms, text extraction):** **PdfBox-Android**, behind repository interfaces in `core:domain`.
- **Scanning / OCR / translation:** Google ML Kit (on-device).

## Why
- `PdfRenderer` is built in (no APK size, no native libraries) and fast enough for a reader.
- PdfBox-Android is the most complete free Java PDF editing library for Android (Apache 2.0 licence).
- Keeping both behind interfaces means either can be replaced (for example by `androidx.pdf` or a PDFium binding) without touching features.

## Known limits (must be handled)
- `PdfRenderer` can't open encrypted files → decrypt with PdfBox to a temp file first, delete it on close.
- Form fields and some annotations render differently across Android versions with `PdfRenderer`. After saving annotations/forms, the viewer shows PdfBox-generated appearance streams, so output looks right everywhere.
- PdfBox-Android follows PDFBox 2.0.x and is slower and memory-heavier than native engines → `MemoryUsageSetting.setupTempFileOnly()` for heavy jobs, never on the main thread.
- PdfBox doesn't shape Devanagari: text-writing features stay Latin-only in v1.

## Review trigger
If Phase 6 can't hit "first page < 1 s on a 300-page file" or rendering bugs pile up, write a new ADR evaluating a PDFium-based renderer.
