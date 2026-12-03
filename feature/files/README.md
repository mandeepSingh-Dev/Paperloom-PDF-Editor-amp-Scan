# :feature:files

The Files tab: every PDF the file layer can see (P4.4), with first-page thumbnails, filter chips (All, Favourites,
Scans, Downloads, WhatsApp), list/grid toggle, pull to refresh, skeleton loading, empty states and the file-access
prompt (P5.1). File actions, rename and delete arrive in P5.2–P5.3.

- **Type:** `paperloom.android.feature`
- **May depend on:** `core:ui`, `core:domain`, `core:model`, `core:common` (ADR-005). Never another feature, `core:data` or `core:pdf`.
- **Used by:** `app` (NavHost destination for `FilesRoute`).
- **Thumbnails:** items carry a `PdfThumbnailRequest` (core:model) as the image model; the app's Coil fetcher renders it.
- **Status:** P5.1 done (not tried on a phone yet).
