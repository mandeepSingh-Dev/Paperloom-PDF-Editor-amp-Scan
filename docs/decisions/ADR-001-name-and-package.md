# ADR-001 — App name and package

**Status:** Accepted · 2026-12-01

## Decision
- Working name: **Paperloom**
- Play Store title: **Paperloom: PDF Editor & Scan** (29 of 30 characters)
- Application ID / namespace: **`com.paperloom.pdf`** (already set in `app/build.gradle.kts`)
- Debug builds use `applicationIdSuffix = ".debug"` (Phase 1) so they install next to the store build.

## Why
The application ID can never change after the first Play upload. `com.paperloom.pdf` is already in the project and doesn't depend on buying a domain.

## Consequences
- Before the first upload, check that the name isn't taken on Play and doesn't clash with a trademark.
- Root Gradle project name changed to `Paperloom` in P1.1 (typesafe project accessors reject spaces and `&`). Cosmetic only.
