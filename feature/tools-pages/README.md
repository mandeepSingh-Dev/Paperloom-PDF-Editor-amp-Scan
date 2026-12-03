# :feature:tools-pages

The page-structure tools of Phase 8 (canvas `Merge`, `Organize`, `Split`, `Extract`): each tool's own configure screen.
The shared steps of the four-step flow (file picker, Processing, Result, Save as) stay in `:feature:tools`; `:app`
chains them. The PDF work runs in the tools' `ToolProcessor`s in `:core:pdf` (`tools/`), started through
`ToolJobRepository` with the screen's `ToolOptions` (encoded into the Processing route and the WorkManager job).

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature (not even
  `:feature:tools`), `core:data` or `core:pdf`.
- **Used by:** `app` (`mergeScreen(...)` destination; `navigateToPagesTool(tool, files)` from the picker's
  `onFilesPicked` and from Result's "Continue with"; `popPagesToolFlow()` after a run when there was no picker).
- **Routes:** `MergeRoute(documentUris)` — only URIs travel (CLAUDE.md).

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

## Next
- 8B: Extract pages (P8.4) and Split (P8.3) on the `core:pdf` `ExtractProcessor` / `SplitProcessor` (already
  bound); add them to `navigateToPagesTool` and mark them Built in `ToolRegistry`.
- 8C: Page organizer (P8.2).
