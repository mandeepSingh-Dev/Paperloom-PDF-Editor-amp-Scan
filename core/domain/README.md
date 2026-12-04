# :core:domain

Repository interfaces and shared use cases. Pure Kotlin so business rules are unit-tested on the JVM. Implementations live in `core:data` and `core:pdf`.

- **Type:** `paperloom.jvm.library`
- **May depend on:** `core:model`, `core:common`
- **Used by:** features, `core:data`, `core:pdf`, `core:work`, `core:billing`
- **Status:** `pdf/PdfRepository` (P4.1), `file/TempFileManager` (P4.3), `file/FileRepository` (P4.4; P7.7 added `findInDownloads` with a default body), `library/*Repository` + `settings/SettingsRepository` (P4.5), `pages/PagePlanner` + `pages/PageOpsRepository` (P4.6), `viewer/ViewerRepository` (P6.1: open/close a document for the viewer, page sizes; optional password since P6.3; implemented in `core:pdf`), `viewer/RememberedPasswordRepository` (P6.3: encrypted "remember for this file" passwords; implemented in `core:data`), `viewer/DocumentSearchRepository` (P6.5: search in document as a progress `Flow`; implemented in `core:pdf`). Fakes in `core:testing/fake` exist only for P4.1/P4.3 contracts. Session 8A: `tool/ToolJobRequest.options` and `ToolRunInput.options` (`core:model` `ToolOptions`, default `None`), so a tool's configure settings reach its processor.
- **Phase 9:** `tool/ToolSecretStore` (in-memory handle → password for Protect / Unlock jobs, ADR-010; implemented in
  `core:data`), `tool/CompressRepository` (Compress screen estimates; implemented in `core:pdf`).

- **Status update (2026-12-04):** everything above built, build-verified and run on the owner's phone 2026-12-04
  (Phases 0–10).
