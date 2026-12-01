# Progress log

> Handoff file between sessions and laptops. Update at the end of every step, then commit and push.
> Start a new session with: *"Read CLAUDE.md and PROGRESS.md and continue."*

## Current status
- **Phase:** 1 — Project skeleton, build & CI
- **Last done:** P1.1 Project & modules
- **Next step:** P1.2 Dependencies (Hilt, Navigation, Room, DataStore, WorkManager, PdfBox, ML Kit, Timber, LeakCanary, crash reporting)
- **Branch:** `main`

## Open decisions
None.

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
- [ ] P1.2 Dependencies
- [ ] P1.3 Build variants (debug suffix, release signing)
- [ ] P1.4 Code quality (ktlint/Spotless, Detekt, Lint)
- [ ] P1.5 CI (GitHub Actions)
- [ ] P1.6 Debug safety nets (StrictMode, LeakCanary)
- [ ] P1.7 Logging (Logger facade with redaction)

## Log
### 2026-12-01 — P1.1 Project & modules
- `build-logic/` included build with convention plugins: `paperloom.android.application`,
  `.android.application.compose`, `.android.library`, `.android.library.compose`,
  `.android.feature`, `.jvm.library`. Constants in `ProjectConfig.kt` (compile/target 37, min 28, Java 17).
- 10 empty core modules (ADR-005), each with a documented `build.gradle.kts` and `README.md`.
  Pure Kotlin: `core:common`, `core:model`, `core:domain`. Android: `ui`, `data`, `pdf`, `work`, `billing`, `analytics`, `testing`.
- `app` now uses the convention plugins and depends on all core modules; JVM target moved 11 → 17.
- Typesafe project accessors on (`projects.core.domain`); root project renamed to `Paperloom` (accessors reject spaces).
- Added a "Code documentation" section to `CLAUDE.md` (file headers, KDoc, comments on complex logic, module READMEs).
- Verified: `assembleDebug`, `assembleRelease` (R8, unsigned until P1.3) and `test` all pass.
- Gotcha: catalog plugin aliases where one name is a prefix of another (`...application` and `...application.compose`)
  can't be read with `.get()` inside build-logic; plugin ids are written as strings there.

### 2026-12-01 — Phase 0
- Added `docs/BUILD_PLAN.md` (rev 2), ADR-001…009, `CLAUDE.md`, this file.
- Project state: Android Studio template only (single `app` module, default theme). No feature code yet.
- Notes for Phase 1: move JVM target 11 → 17 (ADR-003); add `.debug` suffix; create modules from ADR-005.
