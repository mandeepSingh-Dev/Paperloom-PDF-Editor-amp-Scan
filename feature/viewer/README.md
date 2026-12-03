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
- **Not wired yet:** Search (P6.5), Bookmark, More, and the dock's Outline, Annotate (Phase 11), Sign
  (Phase 12), Reader show "comes in a later update".
- **Status:** P6.1, P6.3, P6.4, P6.6 written, not build-verified (2026-12-03).
