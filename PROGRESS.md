# Progress log

> Handoff file between sessions and laptops. Update at the end of every step, then commit and push.
> Start a new session with: *"Read CLAUDE.md and PROGRESS.md and continue."*

## Current status
- **Phase:** 0 — Decisions & architecture blueprint
- **Current step:** P0.2 waiting for the owner's decision (ADR-002 file access)
- **Next step:** P1.1 Project & modules (can start now; ADR-002 only affects P4.4 onwards)
- **Branch:** `main`

## Open decisions
| ID | Question | Recommendation | Status |
|----|----------|----------------|--------|
| ADR-002 | File access: All files access with fallback (A) or no broad permission (B)? | A with B fallback | Waiting for owner |

## Phase 0 checklist
- [x] P0.1 Name & package — ADR-001 (`com.paperloom.pdf`)
- [ ] P0.2 File-access strategy — ADR-002 (Proposed)
- [x] P0.3 Min SDK — ADR-003 (28; target 37)
- [x] P0.4 Rendering engine — ADR-004 (PdfRenderer + PdfBox behind interfaces)
- [x] P0.5 Error catalogue — ADR-006
- [x] P0.6 Privacy stance — ADR-007
- [x] P0.7 Analytics events — ADR-008
- [x] P0.8 Repo setup — CLAUDE.md, PROGRESS.md, docs/
- [x] Extra: Design system & motion — ADR-009 (debounced clicks, press scale, mesh gradient, transitions)

## Log
### 2026-12-01 — Phase 0
- Added `docs/BUILD_PLAN.md` (rev 2), ADR-001…009, `CLAUDE.md`, this file.
- Project state: Android Studio template only (single `app` module, default theme). No feature code yet.
- Notes for Phase 1: move JVM target 11 → 17 (ADR-003); add `.debug` suffix; create modules from ADR-005.
