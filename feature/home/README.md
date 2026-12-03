# :feature:home

The Home tab (P5.4, canvas `Main` / `HomeDark`): greeting header with the PRO button and Search, the "Continue
reading" card (last opened document + its saved page from Room), four quick actions (Scan, Images, Merge, Compress),
the Recent card (recently opened files; until the viewer records any, the newest PDFs on the phone), popular tool
chips and the Create button, which opens a placeholder Create sheet.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (NavHost destination for `HomeRoute`; "See all" switches to the Files tab through a callback).
- **Reads:** `RecentFilesRepository`, `ReadingPositionRepository`, `FileRepository.listPdfs` (all in `core:domain`).
- **Thumbnails:** rows carry a `PdfThumbnailRequest` (core:model); the app's Coil fetcher renders it.
- **Opening files (P6.1):** "Continue" and Recent rows open the viewer through the `onOpenPdf` callback (NavHost).
- **Not wired yet:** quick actions, popular tools, PRO, Search and Create options show "comes in a later
  update" until their phases (tools 7–12, paywall 13, search 15).
- **Status:** P5.4 done and build-verified (owner, 2026-12-03).
