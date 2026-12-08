# :core:pdf

PDF engine: PdfBox-Android operations, page rendering with `PdfRenderer`, `CoordinateMapper`, `TempFileManager`, `PageOps` engine (Phase 4, ADR-004).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain`
- **Used by:** `app`, `core:work`; features never depend on it
- **Status (P4.1–P4.3, P4.6):** P4.6 adds `pages/PdfBoxPageOpsRepository` + `PageTreeRebuilder` (in-place page-tree rebuild, re-protects encrypted output).
  - `PdfEngine.initialize()` (PdfBox resources; called from `PaperloomApplication`).
  - `PdfBoxRepository` → `PdfRepository.inspect` (page count, encryption, permissions, XFA, signed). Header sniff (E10, empty → E20), zero-page check (damaged → E20, valid empty → E27).
  - `error/pdfCatching {}` + `PdfThrowableMapper` (InvalidPassword → E21/E22, PdfBox-thrown parse errors → E20, else default mapping).
  - `render/PageRenderer` + `PlatformPageRenderer` (platform `PdfRenderer`; encrypted/unreadable files go through a PdfBox-decrypted temp copy, deleted on close), `RenderSizeCalculator` (64 MB pixel cap).
  - `cache/BitmapMemoryCache` (1/8 heap, 4–96 MB, `onTrimMemory`), `cache/ThumbnailDiskCache` (SHA-256 names, 50 MB LRU).
  - `temp/CacheTempFileManager` (`<cacheDir>/paperloom-temp/job-*`; stale cleanup on start, low-storage purge < 256 MB).
  - Hilt: `di/PdfModule`. `PageRenderer` lives here (Android `Bitmap`); features never call it (see P6.1 below).
  - P6.1: `render/RenderSessionCache` (ref-counted shared sessions: the viewer holds a document, page fetches use it;
    one idle session kept) + `render/SessionViewerRepository` → `ViewerRepository` (core:domain: open = hold + read all
    page sizes, close = release in the background). The app's Coil `PdfPageFetcher` renders `PdfPageRequest`s on the cache.
  - P6.5: `search/PdfBoxDocumentSearchRepository` → `DocumentSearchRepository` (core:domain). `PageTextExtractor`
    (`PDFTextStripper` recording each glyph's box, normalised to the rotated crop box), `PageText`, `PageTextMatcher`
    (case / whole word, one rect per line, snippets). Keeps the last document's page text; page text is never logged.
  - Session 8A (Phase 8 groundwork): `tools/` page-tool processors, bound `@IntoSet` in `di/PageToolsModule`:
    `MergeProcessor` (P8.1: per-file page selection, `PDFMergerUtility.appendDocument` into a temp-file-backed
    document, blank page between, `A4Fitter`, one bookmark per file), `SplitProcessor` (ranges / every N / single
    pages / by size with re-cut of oversized parts; separate PDFs or one ZIP), `ExtractProcessor` (one PDF or one per
    page). Shared: `ToolDocuments` (open with checks; owner-password-only files are saved once without encryption into
    the job folder, E25 when page assembly is forbidden, E21 for files needing a password), `PageSubsetWriter`
    (shallow page copies via `PageTreeRebuilder.copyOf`, now internal), `PageToolSupport` (`runPageTool`, `describeAll`).
  - Phase 9 (size & security): `tools/CompressProcessor` (P9.1: images above the level's dpi cap scaled down and
    re-encoded as JPEG by `tools/compress/ImageRecompressor`, shared images once; raw content streams deflated;
    `/Thumb` dropped; "fit an upload limit" tries stronger `CompressProfile`s until it fits; E42 when not smaller,
    the original is kept), `tools/ProtectProcessor` (P9.2: AES-256 / AES-128 standard security, the password is open
    and owner password), `tools/UnlockProcessor` (P9.3: owner password removes all security; open password only
    keeps the limits), `tools/PdfProtection` (protect / `keepLimits`), `tools/compress/PageImageWalker` (page and
    form XObject images) and `tools/compress/PdfBoxCompressRepository` → `CompressRepository` (estimates from up to 4
    sampled images). Bound in `di/SecurityToolsModule`; passwords come from `ToolSecretStore` (ADR-010).
    `runPageTool` gained `passwordSupplied` (E22 instead of E21 for a typed password).
- **Phase 10 (create & scan):** `tools/ImagePdfProcessor` (Images to PDF and Scan: one JPEG page per picture;
  `tools/create/PictureLoader` decodes only the needed region with `BitmapRegionDecoder` + `inSampleSize`, applies EXIF,
  the user's turn, crop and filter, one bitmap at a time, document in temp files via `PdfMemory.heavy`; E20 for an
  unreadable picture, E41 for bad options), `tools/create/PicturePageLayout` (Fit image / A4 / Letter, margins,
  landscape for wide pictures), `tools/BlankPdfProcessor`. Bound in `di/CreateToolsModule`.
- **R8:** PdfBox keep rules live in `app/src/main/keepRules/pdfbox.keep` (the app is the only R8 consumer). Update them there if this module adds reflection or resources.

- **Status update (2026-12-04):** everything above (Phases 4, 6, 8, 9, 10) built, build-verified and run on the
  owner's phone 2026-12-04.
- **Phase 11 (P11.3, 2026-12-04, not build-verified):** `annotation/PdfBoxPageGeometryRepository` — reads each page's
  crop box (falls back to the media box, then US Letter, for a box with no area) and `/Rotate` on IO, scratch files in a
  temp job ended right after. Bound in `di/PdfModule`. Used by the Annotate screen.
- **Phase 11 (P11.4, 2026-12-05, not build-verified):** `annotation/PdfBoxAnnotationContentRepository` — one page's
  character boxes for text markup (the viewer search's `PageTextExtractor`, boxes only, never text) and a picture's size
  from its header + EXIF orientation. Bound in `di/PdfModule`.
- **Phase 11 (P11.5, 2026-12-05, not build-verified):** `annotation/write/` — `PdfBoxAnnotationWriterRepository`
  writes Annotate's annotations into a copy of the PDF (temp job, original untouched): one PDF annotation per kind
  (Ink, Square, Circle, Line, Highlight / Underline / StrikeOut, FreeText, Text, Stamp; pictures as Stamps) with its
  own appearance stream drawn in page space (`/BBox`) and mapped by the page → PDF `/Matrix`, so rotated and cropped
  pages need no special cases; optional flatten into the page content; pictures embedded as JPEG (`PictureLoader`);
  encrypted files protected again (AES-256). Text: Helvetica for WinAnsi, else embedded subsets of Liberation Sans
  (bundled with PdfBox-Android) and, per missing character, a `/system/fonts` TrueType font (`AnnotationFonts`).
  Looks copied from `feature:annotate` into `AnnotationLook` (change both together). `PDPage.toGeometry` in
  `annotation/PdfBoxPageGeometryRepository.kt` is now internal (shared). Bound in `di/PdfModule`.
- **Phase 11 (P11.6, 2026-12-05, not build-verified):** `render/RenderSessionCache.refresh` (reopen a held session in
  place after the app replaced the file; idle sessions just close) and `SessionViewerRepository.refresh`; the annotation
  writer names annotations `paperloom-<session tag>-<id>` and removes an earlier save's ones first
  (`annotationNamePrefix`, `removeEarlierSave`).
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** `annotation/write/TransparentPicture.kt`
  (`embedTransparentPicture`): an `Annotation.Image` marked `transparent` (a signature PNG) is decoded as ARGB and
  embedded with `LosslessFactory` (colour + `/SMask` alpha) instead of JPEG on white, so the page shows around the ink;
  `PdfBoxAnnotationWriterRepository` now also injects `DocumentSourceResolver` for it.
- **Phase 12 (P12.3, 2026-12-05, not build-verified):** `form/` — `PdfBoxFormRepository` → `FormRepository` (temp job +
  `pdfCatching`; dynamic XFA → E23; static XFA forms are filled as AcroForms and lose their XFA copy on save; E25 when
  filling is forbidden; protected files protected again), `FormFieldReader` (field kinds, date detection from
  `AFDate_FormatEx` scripts or "date" / "dob" names, widget boxes through `PDPage.toGeometry`, tick box / radio "on"
  values as PdfBox's `PDButton` expects them), `FormFieldWriter` (`setValue` with `/NeedAppearances` off so
  appearance streams are built; refused values skipped; flatten with per-field appearance refresh). Bound in the new
  `di/FormModule`.
- **Phase 12 (P12.4, 2026-12-05, not build-verified):** `tools/WatermarkProcessor` (opens the input like the page
  tools via `ToolDocuments`, embeds a picture once with `embedTransparentPicture`, stamps every page, saves
  `{name}_watermarked.pdf`) and `tools/watermark/WatermarkStamp` (one extra content stream per page, appended or
  prepended for over / behind, `ExtGState` opacity, shown-page → user-space matrix per `/Rotate`, Helvetica-Bold text
  with non-WinAnsi characters as "?"). Bound in the new `di/StampToolsModule`.
- **Phase 12 (P12.5, 2026-12-06, not build-verified):** Writes the numbered PDF copy through the stamping processor set, sharing Watermark’s
  visible crop-box transform so labels stay upright on rotated pages.
- **Phase 13 (P13.2, 2026-12-06, not build-verified):** The thumbnail disk cache reports its size and checks explicit deletion while coordinating with thumbnail writes.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Runs bundled OCR on image-only pages, preserves page content and embeds searchable text for PDFs and scans.

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Extracts selectable page text and checks PDF permissions.

- **Phase 15 (P15.5, 2026-12-06, not build-verified):** Reads PDF outline trees with bounded traversal and resolves local page destinations.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Reads clickable PDF links and resolves local destinations.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Reports first-page dimensions, PDF version and form fields to the library.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Searches one page at a time for bounded library snippets without retaining an index.

- **Phase 16 (P16.1, 2026-12-06, not build-verified):** Reads embedded annotation metadata and writes standard, dynamic and custom stamp appearances.

- **Phase 16 (P16.3, 2026-12-07, not build-verified):** Organizer insertion uses PageOps, converting photos and scans to a job-private PDF first.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** Crop updates visible boxes and uses bounded rasters only for detection. Resize transforms page
  streams and common annotation coordinates while preserving vector content.

- **Phase 16 (P16.5, 2026-12-07, not build-verified):** Document edit worker stamps page bands, edits or removes document Info/XMP, and rewrites embedded outlines.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** PDF conversion writes a page-at-a-time raster ZIP or plain and page-marked UTF-8 text results.

- P17.3 adds in-memory vault previews with a private Android proxy file descriptor.

- **Phase 18 (Batch A, 2026-12-07, not build-verified):** Adds local ML Kit translation and the Text to PDF and Clean up workers.

- **Phase 18 (Batch B, 2026-12-07, not build-verified):** Implements embedded-image PNG output, grayscale PDF conversion, OCR reuse and PDF reports.

- **Phase 18 (Batch C, 2026-12-07, not build-verified):** Adds detached CMS signing using bundled Bouncy Castle and the four other Batch C PDF operations.

- **Phase 14 (P14.2, 2026-12-08, not build-verified):** Bounds fallback photo decoding before cropping.
