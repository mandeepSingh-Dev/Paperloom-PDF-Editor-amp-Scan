# :feature:files

The Files tab: every PDF the file layer can see (P4.4), with first-page thumbnails, filter chips (All, Favourites,
Scans, Downloads, WhatsApp), list/grid toggle, pull to refresh, skeleton loading, empty states and the file-access
prompt (P5.1). Each file's ⋮ opens the actions sheet: Share, Favourite, Rename, Delete, Print, and tool rows that say
"coming soon" until their tools exist (P5.2). Rename validates the name and checks duplicates; Delete hides the file,
offers Undo for 5 s and only then deletes it; scoped-storage confirmations are launched when Android asks (P5.3).

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (NavHost destination for `FilesRoute`; a row tap calls `onOpenPdf`, which opens the viewer, P6.1).
- **Thumbnails:** items carry a `PdfThumbnailRequest` (core:model) as the image model; the app's Coil fetcher renders it.
- **Print:** `PdfPrintAdapter` (in `core:ui` `system/` since P7.6) streams the file into the print spooler through `FileRepository.copyTo`.
- **Status:** P5.1 done; P5.2 + P5.3 done and building (flows not yet tried on a phone).

- **Status update (2026-12-04):** P5.1–P5.3 build-verified and run on the owner's phone 2026-12-04 (the flows
  above that were "not yet tried on a phone" are now tried).
- **Annotate row (P11.3, 2026-12-04, not build-verified):** the actions sheet's Annotate opens the Annotate screen
  (`FilesEffect.OpenViewer(ref, annotate = true)` → `FilesScreen(onOpenAnnotate)`, wired by `:app`). Fill & sign,
  Organize, Protect, Compress, Vault and Info rows still say "coming soon".
- **Phase 12 (P12.2, 2026-12-05, not build-verified):** the actions sheet's "Fill & sign" row opens Fill & Sign with
  the file (`FilesEffect.OpenFillSign` → `FilesScreen(onOpenFillSign)`, wired by `:app`); `FilesScreen`'s message
  branch was folded to one line (same behaviour) to stay within detekt's function length.
- **Phase 13 (P13.1, 2026-12-06, not build-verified):** First run reuses the Files settings launcher and Android 9–10 permission list. The tab retains its existing scoped picker and permission behavior.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Adds multi-select actions, sort and filter, folder navigation, moves and file details.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Adds global search for accessible filenames and built tools, with optional PDF text snippets.

- P17.3 routes the existing Vault action to the authenticated copy or move flow.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds the Trash entry point and recovery snapshots for single and bulk library deletion.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Adds scroll edge fades to the Files list, grid and scrollable state container.
