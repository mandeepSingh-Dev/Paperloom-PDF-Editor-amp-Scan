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
- **Phase 11 (P11.2, 2026-12-04, build-verified):** `annotation/` — the in-memory annotation editor, pure Kotlin:
  `AnnotationCommand` (Add / Remove / Update / Group, each with apply + revert), `AnnotationHistory` (undo / redo stacks,
  100 steps, saved marker → unsaved changes), `AnnotationEditor` (document + history + selection; `add`, `update`,
  `deleteSelected`, `undo`, `redo`, `markSaved`, `restored`), `AnnotationSelection.kt` (select, toggle, clear, tap /
  long-press hit), `AnnotationEdits.kt` (`moveSelected`, `resizeSelected`, `erase` — one undo step per gesture),
  `AnnotationHitTest.kt` (near-the-line hits for ink and lines, inside-bounds for the rest).
- **Phase 11 (P11.3, 2026-12-04, not build-verified):** `annotation/PageGeometryRepository` — every page's crop box +
  `/Rotate` as `PageGeometry` (implemented with PdfBox in `core:pdf`, used by `feature:annotate`). `erase(...)` gained
  an optional `erasable` filter (default: ink only, as before); Annotate also lets it wipe shapes.
- **Phase 11 (P11.4, 2026-12-05, not build-verified):** `annotation/AnnotationContentRepository` (page character boxes,
  picture size; implemented in `core:pdf`), `TextMarkupSnapper.kt` (`snapToTextLines`: a drag → one rectangle per text
  line), `AnnotationCopyEdits.kt` (`recolorSelected`, `duplicateSelected`, one undo step each).
- **Phase 11 (P11.5, 2026-12-05, not build-verified):** `annotation/AnnotationWriterRepository` (+
  `AnnotationWriteRequest`, `AnnotationWriteResult`) — write annotations into a copy of a PDF (output file), optional
  flatten, stamp labels passed in from `strings.xml`, skipped-picture count; implemented in `core:pdf`. Used by the P11.6
  save flow.
- **Phase 11 (P11.6, 2026-12-05, not build-verified):** `annotation/AnnotationDraftRepository` (save / load / clear /
  delete Annotate's auto-saved draft; implemented in `core:data`); `AnnotationWriteRequest.sessionTag` (saving the same
  session again replaces its annotations instead of doubling them); `ViewerRepository.refresh` (reread a document after
  the app replaced its bytes; default no-op).
- **Phase 12 (P12.1, 2026-12-05, not build-verified):** `signature/SignatureRepository` (observe / save / set default /
  delete saved signatures as PNG + vector strokes; implemented in `core:data` on top of `SignatureIndexRepository`).
- **Phase 12 (P12.3, 2026-12-05, not build-verified):** `form/FormRepository` (`readFields`: fillable AcroForm fields,
  E23 for a dynamic XFA form; `fill`: changed values into a copy of the PDF, optional flatten, values that can't be
  written counted as skipped; `FormFillRequest` / `FormFillResult`). Implemented in `core:pdf`.
- **Phase 13 (P13.4, 2026-12-06, not build-verified):** `billing/EntitlementRepository.kt` defines Play-neutral offers, ownership, pending state, refresh and restore for feature callers.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Defines OCR inspection for counting image-only PDF pages.

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Exposes a page text and glyph read for Viewer selection.

- **Phase 15 (P15.5, 2026-12-06, not build-verified):** Exposes the embedded document outline and local personal bookmark contracts.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Defines per-page link reads and streaming document-to-document copies.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Defines copying a listed PDF into a user-selected directory tree.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Adds a cancellable uncached snippet contract for explicit library text searches.

- **Phase 16 (P16.1, 2026-12-06, not build-verified):** Defines the read-only embedded annotation inventory contract.

- **Phase 16 (P16.2, 2026-12-07, not build-verified):** The signature repository accepts typed and pen signatures in the same library.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** Crop can request a page's suggested margin bounds through a main-safe preview contract.

- **Phase 16 (P16.5, 2026-12-07, not build-verified):** Metadata and Bookmarks load private PDF snapshots; the private draft handoff uses an opaque handle.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** Conversion Result uses a main-safe contract for reading text and publishing generated images.

- **Phase 17 (P17.1, 2026-12-07, not build-verified):** Vault storage supports preparation and streaming copy operations behind the caller's unlocked session.

- **Phase 17 (P17.2, 2026-12-07, not build-verified):** Vault settings expose a credential repository and share a process-local session gate with file storage.

- P17.3 adds the session-bound random-access PDF and explicit vault export contracts.

- **Phase 18 (Batch A, 2026-12-07, not build-verified):** Adds the local PDF and selection translation contract and TXT export.

- **Phase 18 (Batch B, 2026-12-07, not build-verified):** Defines the read-only image inventory, word counts and document content reports.

- **Phase 18 (Batch C, 2026-12-07, not build-verified):** Defines on-device signing certificate inspection.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Defines the recoverable deletion, restore and retention contract.

## Phase 18 Batch E

ToolHistoryRepository exposes the count of successful runs as a Flow for the post-result review request.

- **Phase 19 (P19.1, 19C, 2026-12-08, not build-verified):** Defines the file-write completion reporter for direct editors.

- **Phase 19 (P19.1, 19D, 2026-12-08, not build-verified):** Defines the verified purchase reporting contract.
