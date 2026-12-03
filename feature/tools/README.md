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

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (`toolPickerScreen` / `toolConfigureScreen` destinations, `navigateToToolPicker`,
  `navigateToToolConfigure`, `returnToToolPicker`). Debug builds have "Try file picker: Merge / Compress / Unlock" on
  the Settings tab until the hub exists.
- **Reads:** `RecentFilesRepository`, `FileRepository` (listPdfs, describe, keepAccess, checkAccess), `PdfRepository.inspect`.
- **Hooks for later steps:** P7.2 Tools hub goes in this module (read `ToolRegistry.all / inGroup / search /
  recentlyUsed`, `ToolHistoryRepository.observeRecentlyUsedTools`, `ToolUi.kt` for names/icons/colours; open a tool
  with the app's `navigateToToolPicker`, show "coming soon" for `!tool.isAvailable`). P7.5 Processing: `:app`'s
  `onStart` in `PaperloomNavHost.toolDestinations`. Tool features (`feature:tools-pages` …) build their own configure
  screens on `ToolScaffold` and `:app` routes picked files to them by `ToolId`.
- **Status:** P7.3 + P7.4 written 2026-12-03 (session 7A); not build-verified.
