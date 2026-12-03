# Progress log

> Handoff file between sessions and laptops. Update at the end of every step, then commit and push.
> Start a new session with: *"Read CLAUDE.md and PROGRESS.md and continue."*

## Current status
- **Phase:** 6 — Viewer
- **Last done:** P6.4 Thumbnails — written 3 Dec 2026, not build-verified by the owner in Android Studio yet.
- **Next step:** Session 6C: P6.5 Search in document (Claude). Owner tests P6.1–P6.4 + P6.6 on a phone.
- **Owner rule (2026-12-03):** Claude edits files only and runs no Gradle builds; it tells the owner when to build in
  Android Studio, fixes pasted errors, and doesn't commit. Use a fresh session per step.
- **Owner rule (2026-12-02):** don't write new tests (unit, screenshot, instrumented) in any phase; still run the full
  build check. This overrides the test parts of CLAUDE.md and the Step DoD.
- **Branch:** `main`

## Open decisions
None.

## Dropped screens
None. (Every canvas screen is assigned to a step in BUILD_PLAN; record here any screen dropped on purpose, with the reason.)

## Session plan (steps grouped to save usage; one full check per session)
- 2A: P2.1 + P2.2 + P2.3 ✅ · 2B: P2.4 + P2.5 ✅
- 3A: P3.1 + P3.1b ✅ · 3B: P3.2 + P3.3 ✅ · 3C: P3.4 + P3.5 ✅
- 3D (before Phase 5): record screenshot baselines on CI (open item from 3C)
- 4A: P4.1 + P4.2 + P4.3 ✅ · 4B: P4.4 ✅ · 4C: P4.5 + P4.6 ✅ (4B and 4C done in one session at the owner's request)
- 4K (canvas UI kit): P4K.1 ✅ · P4K.2 ✅ · P4K.3 ✅ · P4K.4 ✅ · P4K.5 ✅ (one step per session, 2–3 Dec)
- 5A: P5.1 ✅ · 5B: P5.2 + P5.3 ✅ · 5C: P5.4 ✅
- 6A: P6.1 ✅ · P6.2 ✅ (Android Studio agent) — build-verified 2026-12-03
- 6B: P6.3 + P6.6 ✅ (build-verified 2026-12-03) · 6C: P6.4 ✅ (written 3 Dec 2026) + P6.5 (next)
- Later: Phase 9 in one session; Phase 11 stays one step per session.

## Phase 6 checklist
- [x] P6.1 Viewer core (build-verified 2026-12-03; not tried on a phone)
- [x] P6.2 Open from other apps (build-verified 2026-12-03; not tried on a phone)
- [x] P6.3 Password dialog (build-verified 2026-12-03; not tried on a phone)
- [x] P6.4 Thumbnails (written 3 Dec 2026, not build-verified)
- [ ] P6.5 Search in document
- [x] P6.6 Error states (build-verified 2026-12-03; not tried on a phone)

## Phase 5 checklist
- [x] P5.1 Files screen (not tried on a phone)
- [x] P5.2 File actions sheet (built; share/print not yet checked on a phone)
- [x] P5.3 Rename & Delete (built; rename/delete/undo not yet checked on a phone)
- [x] P5.4 Home

## Phase 4K checklist (canvas UI kit)
- [x] P4K.1 Token check & tool groups
- [x] P4K.2 App chrome (bottom bar, FAB, title bar, section header)
- [x] P4K.3 Library pieces (PDF thumbnail, file row/card, filter chips, quick-action tile, continue-reading card, PRO badge)
- [x] P4K.4 Sheets, lists & forms
- [x] P4K.5 Gallery & app shell

## Phase 4 checklist
- [x] P4.1 PDF engine
- [x] P4.2 Page renderer (real rendering not run on a device yet)
- [x] P4.3 Temp files
- [x] P4.4 File layer (not tried on a phone)
- [x] P4.5 Persistence (migration tests not written — owner rule)
- [x] P4.6 Page operations engine (output not yet checked in Chrome/other apps)

## Phase 3 checklist
- [x] P3.1 Tokens (fonts still system fallback — see log)
- [x] P3.1b Motion & interaction system
- [x] P3.2 Basic components
- [x] P3.3 Containers & feedback
- [x] P3.4 Content components
- [x] P3.5 Gallery & screenshot tests, error demo (**open:** record baselines on CI)

## Phase 2 checklist
- [x] P2.1 Core types
- [x] P2.2 Error framework (error demo screen → shown in the component gallery, P3.5)
- [x] P2.3 Navigation contracts
- [x] P2.4 Test infrastructure
- [x] P2.5 Test PDF collection (real-world samples still owed, see log)

## Phase 0 checklist
- [x] P0.1 Name & package — ADR-001 (`com.paperloom.pdf`)
- [x] P0.2 File-access strategy — ADR-002 (All files access + no-permission fallback)
- [x] P0.3 Min SDK — ADR-003 (28; target 37)
- [x] P0.4 Rendering engine — ADR-004 (PdfRenderer + PdfBox behind interfaces)
- [x] P0.5 Error catalogue — ADR-006
- [x] P0.6 Privacy stance — ADR-007
- [x] P0.7 Analytics events — ADR-008
- [x] P0.8 Repo setup — CLAUDE.md, PROGRESS.md, docs/
- [x] Extra: Design system & motion — ADR-009 (debounced clicks, press scale, mesh gradient, transitions)

## Phase 1 checklist
- [x] P1.1 Project & modules
- [x] P1.2 Dependencies
- [x] P1.3 Build variants
- [x] P1.4 Code quality
- [x] P1.5 CI (GitHub Actions)
- [x] P1.6 Debug safety nets (gallery menu entry moved to P3.5)
- [x] P1.7 Logging

## Log

### P6.4 — Thumbnails (3 Dec 2026)
- **Status:** Written, not build-verified (owner rule: Claude edits files only; owner builds in Android Studio).
- **What was built (files):**
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerThumbnails.kt` (3-column page grid overlay with current page outlined, organize button, and top bar).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerUiState.kt` (`showThumbnails`, `jumpToPage`).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerEvent.kt` (`OpenThumbnails`, `ThumbnailsClosed`, `PageJumpRequested`, `JumpHandled`).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerViewModel.kt` (handlers for opening, closing, and jumping to pages).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerScreen.kt` (`ViewerThumbnails` overlay, `BackHandler` for grid, `LaunchedEffect` for list jump, clickable `PageIndicator` pill).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerScreenPreviews.kt` (thumbnails preview).
  - `feature/viewer/src/main/res/values/strings.xml` (thumbnails strings).
  - `core/ui/src/main/kotlin/com/paperloom/pdf/core/ui/theme/PaperloomDimens.kt` (P6.4 size tokens).
  - `docs/BUILD_PLAN.md`, `PROGRESS.md`, `feature/viewer/README.md`.
- **Wiring:** Opened from dock's "Pages" item or by tapping the "1 / 3" page pill. Tapping a thumbnail jumps the document to that page and closes the grid. System Back closes the grid first.
- **Differences from the canvas:** Bookmark badges omitted (bookmarks come in Phase 15); Organize button shows the existing `viewer_soon` snackbar (organizer is P8.2).
- **Follow-ups:** Owner builds in Android Studio and tests on a phone; next step P6.5 Search in document.
