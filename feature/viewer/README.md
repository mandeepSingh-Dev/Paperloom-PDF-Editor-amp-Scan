# :feature:viewer

The PDF viewer (Phase 6, canvas `Viewer`). P6.1 "Viewer core": all pages in a `LazyColumn`, pinch zoom (up to 5×) and
double-tap zoom (2.5× / fit width), sideways pan while zoomed, "1 / 3" page pill, fast-scroll handle with a "Page N"
bubble, immersive mode (a tap hides the top bar, dock, pill, handle and the system bars), last page and zoom
remembered per document, and only the visible pages ± 2 rendered.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (`viewerScreen(...)` destination; Files and Home open it through NavHost callbacks with
  `navigateToViewer(ref)`).
- **Route:** `ViewerRoute(documentUri)` — only the URI travels (CLAUDE.md). P6.2 (open from other apps) will use it too.
- **Reads / writes:** `ViewerRepository` (opens the document, holds its render session, page sizes), `FileRepository.describe`
  (name + size for the top bar), `ReadingPositionRepository` (page + zoom, saved 0.6 s after scrolling settles and on
  pause), `RecentFilesRepository.recordOpened` (with page count → Home's Continue reading and Recent cards).
- **Page images:** `PdfPageRequest` (core:model) handed to the kit's `PdfPageImage`; the app's Coil `PdfPageFetcher` renders
  it on the session `RenderSessionCache` (core:pdf) keeps open while the viewer holds the document.
- **Password-protected files (P6.3, canvas `Password`):** `DocumentUnlocker` tries the password that already worked,
  then the remembered one (`RememberedPasswordRepository`), else shows `ViewerPasswordDialog` (kit `PasswordField`,
  wrong password → shake + E22 text, "Remember for this file" opt-in, Cancel leaves). The render session decrypts to a
  temp copy, deleted as soon as the viewer lets go.
- **Thumbnails (P6.4, canvas `Thumbnails`):** `ViewerThumbnails` full-screen overlay showing all pages in a 3-column
  vertical grid (`LazyVerticalGrid`), current page outlined in primary colour with strong page number, others muted.
  Tapping a thumbnail jumps straight to that page (`listState.scrollToItem`) and closes the grid. Opened from the
  dock's "Pages" item or by tapping the "1 / 3" page pill (`PageIndicator` made clickable with debouncedClickable + pressScale).
  System Back closes the grid first via `BackHandler`. Organize pill on top bar shows `viewer_soon`.
- **Errors (P6.6):** every open failure fills the screen through kit `ErrorView`; Retry reloads, Enter password opens the
  dialog, Report shares a code-only report (`shareErrorReport`, core:ui), other actions leave the viewer. A single page
  that fails to render shows "Couldn't show this page · Tap to try again" in its sheet instead of a full-screen error.
- **Search (P6.5, canvas `ViewerSearch`):** the top bar's Search opens search mode. `DocumentSearcher` owns
  `SearchUiState` and runs `DocumentSearchRepository` (300 ms after typing stops; chips and Try again at once) with the
  password that opened the file (`DocumentUnlocker.openPassword`); the ViewModel copies it into `ViewerUiState.search`
  and scrolls to the current match when the user moves to one. `ViewerSearch.kt`: search bar (back, field, "2 of 6",
  ↑/↓) and non-modal results sheet ("6 results in 3 pages", Aa / Whole word, rows with "P. 4" and a snippet);
  `SearchHighlights.kt`: yellow / orange boxes over each page, inside the zoom layer. Scanned PDFs show the E26 message
  with "Run OCR" (comes in Phase 15). System back closes search. Page text is released when the viewer closes.
- **Not wired yet:** Bookmark, More, and the dock's Outline, Annotate (Phase 11), Sign (Phase 12), Reader show
  "comes in a later update".
- **Status:** P6.1–P6.6 build-verified (2026-12-03); not tried on a phone yet.

- **Status update (2026-12-04):** P6.1–P6.6 run on the owner's phone 2026-12-04 (no longer "not tried on a phone").
- **Annotate button (P11.3, 2026-12-04, not build-verified):** the dock's Annotate opens the Annotate screen
  (`feature:annotate`) through `ViewerEffect.OpenAnnotate` → `ViewerScreen(onAnnotate)` → `viewerScreen(onAnnotate)`,
  which `:app` wires. A protected file's open password travels as a short-lived `ToolSecretStore` handle (ADR-010).
  Bookmark, More, Outline, Sign and Reader still show "comes in a later update".
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** the dock's Sign button opens Fill & Sign (`feature:sign`)
  through `ViewerEffect.OpenSign` → `ViewerScreen(onSign)` → `viewerScreen(onSign)`, with the same `ToolSecretStore`
  password handle as Annotate.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Opens OCR with the currently viewed PDF from the image-only search prompt.

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Selects PDF words with handles and a magnifier, with Copy, Highlight and Share actions.

- **Phase 15 (P15.3, 2026-12-06, not build-verified):** Adds Reader swatches, scrolling modes and window-scoped brightness and keep-awake.

- **Phase 15 (P15.5, 2026-12-06, not build-verified):** Adds a Contents overlay, personal bookmark toggle and tab, and page jumps in every reading layout.

- **Phase 15 (P15.6, 2026-12-06, not build-verified):** Reader starts offline narrated playback with sentence highlights, speed/voice controls, and a private Android media notification.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Adds an anchored More menu, view rotation, PDF page jumps and full-address web confirmation.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Opens text search results on the supplied page while ordinary opens restore reading position.

- **Phase 18 (Batch A, 2026-12-07, not build-verified):** Adds on-device translation as a viewer selection action using an in-memory handle.

- **Phase 18 (Batch C, 2026-12-07, not build-verified):** Opens confirmed single-recipient email links in Android.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds Hindi resources for the PDF viewer.

- **Phase 19 (P19.1, 19D, 2026-12-08, not build-verified):** Exposes displayed document error codes to the app for opt-in reporting.
