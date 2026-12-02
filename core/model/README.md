# :core:model

Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.

- **Type:** `paperloom.jvm.library`
- **May depend on:** nothing
- **Used by:** `core:domain`, `core:data`, `core:pdf`, `core:ui`, features
- **Status:** `pdf/PdfDocumentRef` (URI, redacted `toString`), `PdfDocumentInfo` + `PdfPermissions`, `PageSize` (P4.1/P4.2); `file/TempJob` (P4.3).
