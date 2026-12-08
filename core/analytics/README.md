# :core:analytics

Crash reporting and privacy-safe analytics behind an `Analytics` interface; no-op in debug and tests (ADR-007, ADR-008).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:common`
- **Used by:** `app`
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.

- **Status update (2026-12-04):** still empty; no BUILD_PLAN step has filled it yet.

- **P19.1 (2026-12-08, not build-verified):** Owns the typed usage analytics contract used by the app and core:work.
