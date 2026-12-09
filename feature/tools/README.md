# :feature:tools

The four-step tool framework (Phase 7): pick → configure → process → result. Session 7A built the first two steps:

- **File picker (P7.3, canvas `FilePicker`):** `ToolPickerRoute(toolKey, preselectedUris)`. Driven by the tool's rules
  from `ToolRegistry` (core:model): single select opens the tool on tap; multi select shows gradient order badges and
  "Next · N selected" (disabled with "Select N more files" below `minFiles`; a snackbar at `maxFiles`). Tabs Recent
  (Room recents) / All PDFs (`FileRepository.listPdfs`) / Browse (folders from that listing + "Phone storage & other
  apps" = system picker, whose files are kept with `keepAccess` and listed under "Picked from storage"). Tools with
  file rules (Unlock: protected only; Protect: unprotected only) check files in the background (`FileEligibility` →
  `PdfRepository.inspect`, 200 per pass, cached) and grey out rows with the reason.
- **Generic configure screen (P7.4):** `ToolConfigureRoute(toolKey, documentUris)` on kit `ToolScaffold`: tool title
  with the group glow, selected-file card ("3 files" for multi) with Change (back to the picker, keeping its
  selection), inline catalogue error that shakes, sticky button in the group gradient. Unbuilt tools show the button
  disabled with "… comes in a later update.". Meant for tools without options (7B's dummy Copy PDF) and as the
  stand-in until a tool's own screen exists.

- **Processing (P7.5 + P7.8, canvas `Processing`, `ErrorState`):** `ToolProcessingRoute(toolKey, documentUris)`.
  `ProcessingViewModel` starts the job through `ToolJobRepository` (core:domain; WorkManager in core:work) and keeps
  its id in saved state, so rotation and process death find the same job. Mesh background, progress ring with %,
  step text, step list, "you can leave the app" tip, Cancel / ✕ with a "Stop …?" confirmation. Failures show the
  catalogue message in `ErrorView` (Retry = new job, Report = code-only share, Choose another file = picker). Asks for
  the Android 13+ notification permission once. Success → `onFinished(tool, inputs, outputs)` (`:app` removes the
  flow with `popToolFlow` and opens Result; until P7.6 it opened the viewer).

- **Result (P7.6, canvas `Result`):** `ToolResultRoute(toolKey, inputUris, outputUris)`. `ResultViewModel` reads each
  output's name / size / pages (and the input's size for "24.6 MB → 7.9 MB · 68% smaller" on one-in, one-out runs).
  Soft animated success glow, green tick that pops in (still with "Remove animations"), "Done!", one card per output
  (thumbnail, name, "24 pages · Not saved yet", Rename = kit `FileNameDialog`; Open / Share; Save to / Print / Delete
  with confirmation), "Continue with" chips (Protect, Fill & sign, Page numbers, Merge, Compress minus the tool that ran;
  only multi-select tools after a multi-output run; Copy PDF first after a developer tool) and "Back to home".
  Open / Share / Print / Rename act on the saved copy once there is one. Delete removes the working copy and a copy
  saved from this screen to a new place, never the user's original. Share / print use `core:ui` `system/`.
- **Save as sheet (P7.7, canvas `SaveAs`):** `SaveAsSheet` + `SaveAsViewModel` (own ViewModel on the Result entry,
  reset per opening). New copy: name field (kit `FileNameField`, default = the output's `{name}_{tool}` name),
  conflict check in `Download/Paperloom` (`FileRepository.findInDownloads`) with Keep both / Replace, folder row
  "Save to · Download/Paperloom" that opens the system "Save to…" picker instead. Replace original: only for one-in,
  one-out runs on a `content://` input. Writes with `FileRepository.saveCopy`; Android 9 asks for the storage
  permission first. Reports `SaveAsEffect.Saved` to the Result screen (card + snackbar).

- **Tools hub (P7.2, canvas `Tools`):** `ToolsHubRoute` + `ToolsHubScreen` + `ToolsHubViewModel`. Search field (English keywords + localized names), category chips (All + 5 tool groups), Recently used section (at most 4 tools coloured by group), 4-column tool cards per section, coming-soon snackbar for unavailable tools, navigation to file picker for available tools.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (`ToolsHubRoute` on `ToolsRoute`, `toolPickerScreen` / `toolConfigureScreen` destinations, `navigateToToolPicker`,
  `navigateToToolConfigure`, `returnToToolPicker`, `toolProcessingScreen`, `navigateToToolProcessing`, `popToolFlow`,
  `toolResultScreen`, `navigateToToolResult`). Debug builds have "Try tool: Copy PDF / Copy PDF (fails)" on the
  Settings tab (the P7.3 "Try file picker" shortcuts were removed in 7D).
- **Reads:** `RecentFilesRepository`, `FileRepository` (listPdfs, describe, keepAccess, checkAccess; P7.6/P7.7:
  shareableUri, copyTo, rename, delete, saveCopy, findInDownloads), `PdfRepository.inspect`, `ToolJobRepository` (P7.5),
  `ToolHistoryRepository` (P7.2).
- **Depends on (extra):** `androidx.core:core-ktx` (`toUri()` in Save as).
- **Hooks for later steps:** P7.2 Tools hub goes in this module (read `ToolRegistry.all / inGroup / search /
  recentlyUsed`, `ToolHistoryRepository.observeRecentlyUsedTools`, `ToolUi.kt` for names/icons/colours; open a tool
  with the app's `navigateToToolPicker`, show "coming soon" for `!tool.isAvailable`). P7.5 Processing: `:app`'s
  `onStart` in `PaperloomNavHost.toolDestinations`. Tool features (`feature:tools-pages` …) build their own configure
  screens on `ToolScaffold` and `:app` routes picked files to them by `ToolId`.
- **Status:** P7.3 + P7.4 written 2026-12-03 (session 7A), build-verified 2026-12-03. P7.5 + P7.8 written
  2026-12-03 (session 7B), build-verified 2026-12-03. P7.2 written 2026-12-03 (session 7C-1), build-verified
  2026-12-03. P7.6 + P7.7 written 2026-12-03 (session 7C-2, Claude Code), build-verified and phone-tested 2026-12-03.
  Session 8A (2026-12-03): `ToolProcessingRoute` gained `options` (encoded `ToolOptions`, "" = none);
  `navigateToToolProcessing(tool, files, options)`; `ProcessingViewModel` decodes it into `ToolJobRequest.options`
  (also on Retry); `popToolFlow()` now returns whether it removed anything, so `:app` can remove a tool feature's own
  configure route (Merge in `feature:tools-pages`) instead. Not build-verified.
  Session 8B (2026-12-04): Result handles a ZIP output (Split's "One ZIP"): `ResultFile.isZip`; its card shows only
  Share (as `application/zip`) and Delete, no Rename; no "Continue with" chips for a run with a ZIP. Not
  build-verified.
  7D (2026-12-03): debug picker shortcuts removed, Phase 7 "Done when" checked.

- **Status update (2026-12-04):** everything above (Phase 7, and the Phase 8 additions marked "Not build-verified")
  is build-verified and run on the owner's phone 2026-12-04.
- **Phase 13 (P13.2, 2026-12-06, not build-verified):** Save as reads the default new-copy destination. Ask every time opens the system picker and cancellation re-enables the sheet.
- **Phase 13 (P13.5, 2026-12-06, not build-verified):** Tools forwards Pro entries to the app gate; unreleased Free tools retain their existing coming-soon feedback.

- **Phase 15 (P15.4, 2026-12-06, not build-verified):** Improves text contrast for empty tool search results and the before/after size comparison.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** Processing hands its original options back to the NavHost so Result can use the chosen destination.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds Hindi resources for tool browsing, picking, processing and results.

## Phase 18 Batch E

The Tools grid forwards long presses to Tool info. On Android 13+, the processing screen can present notification education before optionally opening the native permission dialog.

- **Phase 14 (P14.3, 2026-12-08, not build-verified):** Result actions grow with the font size and the success gradient uses a dark foreground.

- **P20.2 (20B, 2026-12-08, not build-verified):** Exposes a single Result banner slot once file details are ready.

- **Phase 20 (P20.3, 2026-12-08, not build-verified):** Separates an explicit Result close from automatic navigation after the last accessible output disappears.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Applies the shared scroll edge fade to the Tools hub.
