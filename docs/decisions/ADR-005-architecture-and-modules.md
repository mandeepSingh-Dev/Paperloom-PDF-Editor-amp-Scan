# ADR-005 — Architecture and module graph

**Status:** Accepted · 2026-12-01

## Decision
MVVM + Clean Architecture, multi-module, Hilt for DI, Coroutines/Flow, Jetpack Compose + Material 3, type-safe Navigation Compose. Full module map and dependency rules are in `docs/BUILD_PLAN.md` §3.

## Modules (created empty in Phase 1)
```
app
build-logic          (convention plugins)
core:common          core:model          core:domain
core:ui              core:data           core:pdf
core:work            core:billing        core:analytics
core:testing
feature:*            (added in the phase that needs them)
```

## Rules
1. Features depend only on `core:ui`, `core:domain`, `core:model`, `core:common` — never on each other, never on `core:data` / `core:pdf` directly.
2. `core:domain` and `core:model` are pure Kotlin.
3. One immutable `UiState` per screen + events in + one-off effects out. Composables hold no business logic.
4. ViewModels use use cases and the injected `DispatcherProvider`; no `Context`, files or PdfBox.
5. All PDF/file work runs on IO inside repositories.
6. Pass URIs / file references between screens and workers, never bytes or bitmaps.
7. Shared UI lives in `core:ui` (ADR-009).

## Why
- Fast incremental builds and clear ownership as the app grows to 60+ tools.
- Pure-Kotlin domain is quick to unit-test.
- Interfaces between layers let tests use fakes and let engines be swapped (ADR-004).

## Consequences
- Slightly more setup in Phase 1 (convention plugins), paid back from Phase 5 onwards.
- Later: add a Gradle check that fails the build if a feature depends on another feature.
