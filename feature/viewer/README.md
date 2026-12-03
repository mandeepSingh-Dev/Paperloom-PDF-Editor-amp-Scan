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
- **Not wired yet:** Search (P6.5), Bookmark, More, and the dock's Pages (P6.4), Outline, Annotate (Phase 11), Sign
  (Phase 12), Reader show "comes in a later update". Password-protected files show the E21 error until P6.3.
- **Status:** P6.1 written, not build-verified (2026-12-03).
