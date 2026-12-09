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
- **Phase 10 (P10.2):** the Create sheet follows canvas `CreateSheet` ("Create PDF": Scan document, Images to PDF,
  Text to PDF — "later update" until Phase 18 —, Blank PDF, Import from device; gradient icon square, subtitle,
  chevron). Quick actions, tool chips and Create rows now open their tool when `ToolRegistry` marks it Built
  (`HomeEffect.OpenTool` → `HomeScreen(onOpenTool)`, `:app` decides picker vs tool screen); the rest still show
  "later update". Import opens the system picker (`OpenDocument`, PDFs), keeps access and opens the viewer.
- **Status:** P5.4 done and build-verified (owner, 2026-12-03).

- **Status update (2026-12-04):** P5.4 and the Phase 10 Create sheet / Import changes build-verified and run on the
  owner's phone 2026-12-04.
- **Phase 13 (P13.5, 2026-12-06, not build-verified):** The Home PRO action opens the app paywall, and Pro tool entries reach the registry gate even while their tools are in development.
- **Phase 13 (P13.6, 2026-12-06, not build-verified):** Home supplies an optional content slot below Recent. The app owns native ad loading and consent and leaves the slot empty when ads are unavailable.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Opens global search from the Home header.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds Hindi resources for Home.

## Phase 18 Batch E

Home shows available pinned tools in saved order and routes taps and long presses to the app navigation host.

- **Notification permission (2026-12-09, not build-verified):** Home hosts the notification disclaimer and Settings offers Android notification permission recovery.

- **Phase 5 (P5.4, 2026-12-09, not build-verified):** Adds Open PDF to the first-use hero, more shortcuts, and a subtle Create PDF backdrop blur.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Crossfades the reading card and eases the Create PDF backdrop blur.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Applies the shared scroll edge fade to the Home viewport.
