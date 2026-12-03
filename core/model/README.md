# :core:model

Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.

- **Type:** `paperloom.jvm.library`
- **May depend on:** nothing
- **Used by:** `core:domain`, `core:data`, `core:pdf`, `core:ui`, features
- **Status:** `pdf/PdfDocumentRef` (URI, redacted `toString`), `PdfDocumentInfo` + `PdfPermissions`, `PageSize` (P4.1/P4.2); `file/TempJob` (P4.3); `file/FileEntry`, `FileAccessMode`, `SaveTarget` (P4.4); `library/` records + `settings/AppSettings` (P4.5); `pages/PageOp`, `PagePlan`, `PageSource`, `PlannedPage`, `PageOpsResult` (P4.6); `pdf/PdfThumbnailRequest` (P5.1), `pdf/PdfPageRequest` + `pdf/DocumentPages` (P6.1, viewer page images and layout); `search/SearchQuery`, `NormalizedRect`, `SearchMatch`, `SearchProgress` (P6.5, search in document; text redacted in `toString`).
