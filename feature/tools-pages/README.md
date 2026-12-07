# :feature:tools-pages

The page-structure tools of Phase 8 (canvas `Merge`, `Organize`, `Split`, `Extract`): each tool's own configure screen.
The shared steps of the four-step flow (file picker, Processing, Result, Save as) stay in `:feature:tools`; `:app`
chains them. The PDF work runs in the tools' `ToolProcessor`s in `:core:pdf` (`tools/`), started through
`ToolJobRepository` with the screen's `ToolOptions` (encoded into the Processing route and the WorkManager job).

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature (not even
  `:feature:tools`), `core:data` or `core:pdf`.
- **Used by:** `app` (`mergeScreen(...)`, `extractScreen(...)`, `splitScreen(...)`, `organizeScreen(...)` destinations; `navigateToPagesTool(tool, files)` from the picker's
  `onFilesPicked` and from Result's "Continue with"; `popPagesToolFlow()` after a run when there was no picker).
- **Routes:** `MergeRoute(documentUris)`, `ExtractRoute(documentUri)`, `SplitRoute(documentUri)`,
  `OrganizeRoute(documentUri)` — only URIs travel
  (CLAUDE.md).

## Merge (P8.1, session 8A)
- `merge/MergeUiState` (`MergeItem` per file: name, size, pages, range text, error; `PageRangeEditor`; derived CTA
  text "Merge 3 files", disabled reason "Add 1 more file to merge", summary "3 files · 36 pages · about 7.1 MB",
  `options` = `ToolOptions.Merge`), `MergeViewModel` (details read in parallel via `FileRepository.describe` +
  `PdfRepository.inspect`; reorder, remove, page ranges checked with `PageRangeParser` (E43 under the field, shake),
  switches; Start refuses files with an error, re-checks access, then `MergeEffect.Start`), `MergeScreen` /
  `MergeContent` on kit `ToolScaffold` (`scrollable = false`), `MergeComponents.kt` (file card, options card, "Add
  files" pill, page picker sheet), `ListReorder.kt` (drag handle → `Move(from, to)`; TalkBack Move up / Move down),
  `MergePreviews.kt`.
- Order, page selections and switches are kept in memory (not across process death); "Add files" opens a fresh
  picker with the current files preselected, which starts the screen again (selections reset).

## Shared (session 8B)
- `common/PagesToolFile` (name, size, page count, `baseName`, "Report.pdf · 12 pages · 5.8 MB", `page(index, px)` →
  `PdfPageRequest`) and `loadPagesToolFile(files, pdf, ref)` for the single-file tools (Extract, Split; the organizer
  can reuse it).

## Extract pages (P8.4, session 8B)
- `extract/ExtractUiState` (selection as a `Set` of 1-based pages, range text, E43 only after Done / Start, quick
  chip highlight, CTA "Extract 4 pages" / disabled "Select pages to extract", `options` = `ToolOptions.Extract` with
  `PageRangeFormatter` text), `ExtractViewModel` (grid ↔ field sync with `PageRangeParser`; All / Odd / Even / Clear;
  One PDF / One PDF per page; load errors as kit `ErrorView` with Retry / back to the picker; Start re-checks
  access), `ExtractScreen` / `ExtractContent` (`ToolScaffold`, `scrollable = false`, 4-column lazy grid of kit
  `SelectablePageTile`), `ExtractPreviews.kt`.

## Split (P8.3, session 8B)
- `split/SplitUiState` (`SplitChoice` Ranges / EveryN / Single / BySize; "By ranges" kept as cuts so parts always
  cover the file; derived parts, cut marks, range rows, helper line, naming line, CTA "Split into 3 files" /
  "about 3 files" by size; `options` = `ToolOptions.Split`), `SplitViewModel` (opens on two halves; toggle cut,
  "+ Add range" halves the longest part, ✕ joins a part to its neighbour; slider for every N; size chips 1 / 2 / 5 /
  10 MB; Separate PDFs / One ZIP), `SplitScreen` / `SplitContent` (scrolling `ToolScaffold`), `SplitComponents.kt`
  (mode tiles, preview strip with tappable gaps, range rows, helper card), `SplitPreviews.kt`, icons
  `ic_split_*`.

## Page organizer (P8.2, session 8C)
- `organize/OrganizeEngine` (replays the screen's `PageOp` list through `core:domain` `PagePlanner`, adding a stable
  key per page for the grid and drag; copies get new keys), `OrganizeUiState` (op list = undo history, redo list,
  selection by key, drag preview, derived Save / Undo / Redo state, "Report.pdf · 24 pages"), `OrganizeViewModel`
  (rotate right / left / 180°, duplicate, extract = keep only the selection, delete (never the last page), reverse,
  All / Odd / Even / Clear by current position, one drag = one `Move`, TalkBack Move earlier / later, Undo / Redo,
  "Discard changes?" on back, Save re-checks access and sends `ToolOptions.Organize` with `OrganizePages` text),
  `OrganizeScreen` / `OrganizeContent` (own compact layout from the canvas, not `ToolScaffold`: title row with Undo /
  Redo / Save, selection card, 3-column grid of kit `SelectablePageTile` with `rotation`, dark floating dock, "More"
  sheet), `OrganizeComponents.kt`, `GridReorder.kt` (long press → lift, 2-D swap, edge auto-scroll),
  `OrganizePreviews.kt`, icons `ic_undo`, `ic_redo`, `ic_duplicate`, `ic_delete`, `ic_more_horiz`, `ic_rotate_left`,
  `ic_rotate_180`, `ic_reverse`. `core:pdf` `OrganizeProcessor` writes the order once with `PageOpsRepository`.

- **Status:** Phase 8 (P8.1 Merge 8A, P8.3 Split + P8.4 Extract 8B, P8.2 Page organizer 8C) build-verified and run on
  the owner's phone 2026-12-04, including the Phase 8 "Done when" list.

- **Phase 16 (P16.3, 2026-12-07, not build-verified):** Organizer More opens the Insert pages sheet; Processing receives its current page
  order and one blank, PDF, image or scanner insertion.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** Crop previews manual or automatic margins with four page scopes. Resize supports
  six size choices, three content modes and millimetre margins.

- **Phase 16 (P16.5, 2026-12-07, not build-verified):** Added Header & footer preview, PDF Metadata editing and embedded Bookmarks editing.
