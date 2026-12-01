# :core:testing

Test helpers shared by all modules: fakes for repository interfaces, coroutine test rules, screenshot test setup and the golden PDF corpus (P2.4, P2.5).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain` (exposed as `api` so tests see models and interfaces)
- **Used by:** test source sets only (`testImplementation` / `androidTestImplementation`)
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.
