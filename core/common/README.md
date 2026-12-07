# :core:common

Pure-Kotlin building blocks shared by every layer: `AppResult`, `AppError`, `ErrorCode`, `UiText`, `DispatcherProvider` and the `Logger` facade (P2.1, P2.2, P1.7).

- **Type:** `paperloom.jvm.library`
- **May depend on:** nothing (Kotlin stdlib and coroutines only)
- **Used by:** every other module
- **Status:** result/error framework, dispatchers, `UiText`, logging (P1.7–P2.2), `pagerange/PageRangeParser` (P3.2) and `pagerange/PageRangeFormatter` (pages → "1-3,7", session 8B), `file/FileNameValidator` (P4.4), `time/TimeSource` (P4.5).

- **Status update (2026-12-04):** everything above built, build-verified and run on the owner's phone 2026-12-04
  (Phases 0–10).

- **Phase 17 (P17.2, 2026-12-07, not build-verified):** The catalogue covers invalid vault recovery codes and locked vault operations.
