# :core:model

Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.

- **Type:** `paperloom.jvm.library`
- **May depend on:** nothing but `kotlinx-serialization-json` (pure Kotlin; encodes `tool/ToolOptions`, session 8A)
- **Used by:** `core:domain`, `core:data`, `core:pdf`, `core:ui`, features
- **Status:** `pdf/PdfDocumentRef` (URI, redacted `toString`), `PdfDocumentInfo` + `PdfPermissions`, `PageSize` (P4.1/P4.2); `file/TempJob` (P4.3); `file/FileEntry`, `FileAccessMode`, `SaveTarget` (P4.4); `library/` records + `settings/AppSettings` (P4.5); `pages/PageOp`, `PagePlan`, `PageSource`, `PlannedPage`, `PageOpsResult` (P4.6); `pdf/PdfThumbnailRequest` (P5.1), `pdf/PdfPageRequest` + `pdf/DocumentPages` (P6.1, viewer page images and layout); `search/SearchQuery`, `NormalizedRect`, `SearchMatch`, `SearchProgress` (P6.5, search in document; text redacted in `toString`); `tool/Tool`, `ToolId` (stable keys = `ToolUsage.toolId`), `ToolGroup`, `AcceptedFiles`, `ToolStatus`, `FileState`, `FileRejection` and `tool/ToolRegistry` (every tool of Phases 8–18 + canvas `Tools`: groups, min/max files, file rules, PRO, built/coming soon, search, recently used, Home popular) (P7.1). Session 8A: `tool/ToolOptions` (None / Merge / Split / Extract, `MergeFile`, `SplitMode`; `encode` / `decode` to one string for routes and WorkManager `Data`; serial names are stored in queued jobs, never rename them); Merge marked Built in `ToolRegistry`.
- **Phase 9:** `ToolOptions.Compress` (`CompressLevel` Light / Balanced / Extreme, optional `targetBytes`),
  `ToolOptions.Protect` (`secretId`, `aes128`) and `ToolOptions.Unlock` (`secretId`) — passwords never go in options,
  only a `ToolSecretStore` handle (ADR-010); `tool/CompressEstimate` (estimated size per level, `levelFor(target)`).
  Compress, Protect and Unlock marked Built in `ToolRegistry`.
