# :core:pdf

PDF engine: PdfBox-Android operations, page rendering with `PdfRenderer`, `CoordinateMapper`, `TempFileManager`, `PageOps` engine (Phase 4, ADR-004).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain`
- **Used by:** `app`, `core:work`; features never depend on it
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.
- **R8:** PdfBox keep rules live in `app/src/main/keepRules/pdfbox.keep` (the app is the only R8 consumer). Update them there if this module adds reflection or resources.
