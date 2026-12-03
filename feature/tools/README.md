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
  the Android 13+ notification permission once. Success → `onFinished(tool, outputs)` (`:app` opens the viewer until
  P7.6's Result screen exists).

- **Tools hub (P7.2, canvas `Tools`):** `ToolsHubRoute` + `ToolsHubScreen` + `ToolsHubViewModel`. Search field (English keywords + localized names), category chips (All + 5 tool groups), Recently used section (at most 4 tools coloured by group), 4-column tool cards per section, coming-soon snackbar for unavailable tools, navigation to file picker for available tools.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (`ToolsHubRoute` on `ToolsRoute`, `toolPickerScreen` / `toolConfigureScreen` destinations, `navigateToToolPicker`,
  `navigateToToolConfigure`, `returnToToolPicker`, `toolProcessingScreen`, `navigateToToolProcessing`, `popToolFlow`). Debug builds have "Try file picker: Merge / Compress / Unlock" on
  the Settings tab until the hub exists.
- **Reads:** `RecentFilesRepository`, `FileRepository` (listPdfs, describe, keepAccess, checkAccess), `PdfRepository.inspect`,
  `ToolJobRepository` (P7.5), `ToolHistoryRepository` (P7.2).
- **Hooks for later steps:** P7.2 Tools hub goes in this module (read `ToolRegistry.all / inGroup / search /
  recentlyUsed`, `ToolHistoryRepository.observeRecentlyUsedTools`, `ToolUi.kt` for names/icons/colours; open a tool
  with the app's `navigateToToolPicker`, show "coming soon" for `!tool.isAvailable`). P7.5 Processing: `:app`'s
  `onStart` in `PaperloomNavHost.toolDestinations`. Tool features (`feature:tools-pages` …) build their own configure
  screens on `ToolScaffold` and `:app` routes picked files to them by `ToolId`.
- **Status:** P7.3 + P7.4 written 2026-12-03 (session 7A), build-verified 2026-12-03. P7.5 + P7.8 written
  2026-12-03 (session 7B); not build-verified. P7.2 written 2026-12-03 (session 7C-1); not build-verified.
