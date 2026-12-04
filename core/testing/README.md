# :core:testing

Test helpers shared by all modules: fakes for repository interfaces, coroutine test rules, screenshot test setup and the golden PDF corpus (P2.4, P2.5).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain` (exposed as `api` so tests see models and interfaces)
- **Used by:** test source sets only (`testImplementation` / `androidTestImplementation`)
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.

## What's here (Session 2B)
- `MainDispatcherRule`, `TestDispatcherProvider` — coroutine test setup.
- `fake/RecordingLogger` — fake `Logger`; future repository fakes go in `fake/` as `Fake<Name>`.
- `screenshot/captureVariants(name) { ... }` — Roborazzi screenshots in light/dark × font 1.0/2.0.
  Record: `./gradlew :<module>:recordRoborazziDebug`. Modules apply `paperloom.android.screenshot`.
- `corpus/CorpusFile` — golden PDF corpus in `src/main/resources/corpus/` (generated, committed).
  Regenerate: `PAPERLOOM_GENERATE_CORPUS=1 ./gradlew :core:testing:testDebugUnitTest --tests "*GenerateCorpusTest"`.
- `robolectric.properties` pins Robolectric to SDK 36 for every module's tests.

- **Status update (2026-12-04):** no longer empty (see "What's here"). Owner rule 2026-12-02: no new tests are written
  in any phase; existing tests stay and still run in the owner's build.
