# :core:work

Background processing for tools (P7.5): the "process" step of pick → configure → process → result.

- **`ToolWorker`** (`@HiltWorker`, WorkManager): one job per tool run. Expedited, promotes itself to a foreground service
  (`dataSync` type, declared in this module's manifest for Android 14+), creates a temp job folder (P4.3), runs the tool's
  `ToolProcessor`, publishes progress, moves outputs to `ToolOutputStore`, and always ends the temp job (cancel and
  failure leave no partial file). Re-runs from the start after process death; after 3 interrupted attempts it fails
  with E44.
- **`ToolJobReporter`** / **`ToolNotifications`**: progress notification with Cancel; "finished / couldn't finish"
  notification only when no app screen is visible; tool history (`ToolHistoryRepository`).
- **`ToolOutputStore`**: `<filesDir>/outputs/tool-results/<job id>/` (shared via the FileProvider `outputs/` path);
  unsaved results are deleted after 7 days.
- **`WorkManagerToolJobRepository`**: implements `core:domain` `ToolJobRepository` (start / observe / cancel).
- **`copy/CopyPdfProcessor`**: the developer Copy PDF / Copy PDF (fails) tools (session 7B), deliberately slow.
- New tools add a `ToolProcessor` with `@Binds @IntoSet` in their own module (Phase 8 page tools: `core:pdf`
  `di/PageToolsModule`).
- **Tool options (session 8A):** `ToolJobRequest.options` (`core:model` `ToolOptions`) is stored in the job input as
  one encoded string (`ToolWorkData` key `options`) and handed to the processor in `ToolRunInput.options`; unreadable
  options fail the job with E41. `ToolOutputStore` also accepts a `.zip` output name (Split's "one ZIP").

- **Type:** `paperloom.android.library` + Hilt
- **May depend on:** `core:domain` (and through it `core:model`, `core:common`), `core:ui` (tool names and step texts
  for notifications only).
- **Used by:** `app` (Hilt graph, `HiltWorkerFactory` in `PaperloomApplication`).
- **Status:** P7.5 written 2026-12-03 (session 7B); not build-verified.

- **Status update (2026-12-04):** P7.5 build-verified and run on a phone 2026-12-03; the Phase 8 tool-options
  additions build-verified and run on the owner's phone 2026-12-04.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** The output store preserves TXT in addition to ZIP and PDF for the conversion results.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Schedules private Trash expiry with WorkManager.

- **P19.1 (2026-12-08, not build-verified):** ToolJobReporter records tool execution outcomes for opt-in Analytics.
