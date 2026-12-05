# Paperloom — PDF Editor & Scan (Android)

Native Android app, package `com.paperloom.pdf`. Plan: `docs/BUILD_PLAN.md`. Decisions: `docs/decisions/`. Progress: `PROGRESS.md`.

## Start of every session
1. Read `PROGRESS.md` to see the current step ID (e.g. P3.2) and what's next.
2. Read only the plan section and ADRs that step needs.
3. Work on **one step**. Finish it to the Step DoD (`docs/BUILD_PLAN.md` §2), then update `PROGRESS.md` and commit.
   *(Since 2026-12-03 the owner builds and commits, not Claude: see "Owner rules" below and Testing.)*
4. *(2026-12-05)* Follow `docs/WORKFLOW.md`: the shared process Claude Code, Codex and the Android Studio agent all use
   (start checks, the `.md` files to update when a step is done, final reply, recording "build passed"). If another
   tool committed last or left work unfinished, review its diff first.

## Stack
Kotlin · Jetpack Compose · Material 3 · MVVM + Clean Architecture · Hilt · Coroutines/Flow · Navigation Compose (type-safe) · Room · DataStore · WorkManager · PdfBox-Android · platform PdfRenderer · ML Kit.
minSdk 28, target/compile 37, AGP 9.5.3, versions only in `gradle/libs.versions.toml`.

## Rules
- Never delete or break existing code or functionality; only add or modify minimally.
- Module rules (ADR-005): features depend only on `core:ui`, `core:domain`, `core:model`, `core:common`; never on another feature.
- All PDF/file work runs on the IO dispatcher inside repositories; never in a ViewModel or composable.
- One immutable `UiState` per screen; events in, one-off effects out; no logic in composables.
- Repositories return `AppResult`; never throw across layers; always rethrow `CancellationException`.
- Every user-facing error goes through `AppError → UiMessage` with a catalogue code (ADR-006). No raw exception text in UI.
- Pass URIs between screens and workers, never bytes or bitmaps.
- Never log file names, URIs, contents, passwords or PINs (ADR-007). Use `Logger`, not `Log`.
- Every user-facing string in `strings.xml`.
- New tools follow `ToolScaffold`: pick → configure → process → result.
- **Codex hand-over (2026-12-04):** if Claude's usage limit runs out mid-phase, the owner continues in Codex with
  `AGENTS.md`. Keep `AGENTS.md` in step when owner rules here change. When Claude comes back after Codex work, review
  Codex's diff before going on.
- Steps marked *Owner: Android Studio agent* in the plan follow `docs/AGENT_MODE_RULES.md`; Claude reviews the agent's
  diff (PROGRESS.md history included) before the owner commits.
- **Any tool, any step (2026-12-05):** the owner may do any step in Claude Code, Codex (`AGENTS.md`) or the Android
  Studio agent (`docs/AGENT_MODE_RULES.md`), switching at any time; all follow `docs/WORKFLOW.md`. The next tool
  reviews the previous tool's last diff before going on.

## Owner rules (2026-12-04)
The same rules are in `AGENTS.md` §1/§8 and `docs/AGENT_MODE_RULES.md`; change all three files together.
Since 2026-12-05 the shared process is in `docs/WORKFLOW.md` too: change all four files together.
- The owner builds in Android Studio; Claude, Codex and the agent run no Gradle (details under Testing).
- Nobody but the owner commits. Git is used only to look (`git status`, `git diff`, `git log`, `git show`); no
  commit, push, stash, reset, checkout, restore, clean or branch switching.
- No new tests (details under Testing).
- Never delete history from any `.md` file (`PROGRESS.md` included): only add lines or make the smallest edits needed.
- Never delete or break existing code (see Rules above).
- Keep the owner's uncommitted changes: never revert files you didn't write.
- After each phase (or session), ask the owner: **"Did the build pass and does it work on the phone?"** Until they say
  yes, the step stays "not build-verified" in `PROGRESS.md`.
- Every final reply gives numbered phone test steps in the reply itself (not only in `PROGRESS.md`) and a
  ready-to-paste commit message. Claude's commit messages end with
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; Codex's and the agent's have no Claude line.

## UI & components (ADR-009)
- **Screens follow the design canvas** (`docs/BUILD_PLAN.md` §1a): each step names its canvas screens; read only those `.dc.html` files; looks from the canvas, behaviour from the plan.
  `docs/CANVAS_SCREENS.md` (2026-12-05) lists them per step, so the owner knows which files to attach for Codex or the agent.
- **Reuse first.** Anything used on 2+ screens is a component in `core:ui`. Check the component gallery before writing new UI.
  The canvas UI kit (Phase 4K, list under "As built" in `docs/BUILD_PLAN.md`) already covers the bottom bar, title bars,
  section headers, file/folder rows, PDF thumbnails, chips, quick-action tiles, the continue-reading hero, PRO badges,
  sheet actions, settings rows, search field, tool grid, tool header and selected-file card. Feature steps list theirs as `*Kit:*`.
- Use only theme tokens (`PaperloomTheme.colors / spacing / gradients / motion`); no hard-coded colours, sizes or durations.
- **Every clickable uses `debouncedClickable` / `rememberDebouncedOnClick`.**
- Buttons, tiles, cards and chips use `Modifier.pressScale()`.
- Hero headers, paywall and success screens use `AnimatedMeshGradient`.
- Errors shake (`Modifier.shake`), loading uses `shimmer`/`SkeletonLoader`, state changes crossfade, screens use the shared NavHost transitions.
- All motion respects the system "Remove animations" setting.
- Each component: stateless API, `Modifier` param, light + dark `@Preview`, gallery entry, screenshot test, 48 dp targets, content descriptions.

## Code documentation (every file)
- **File header:** every Kotlin / Gradle Kotlin file starts with a KDoc block saying what the file is for, which layer/module it belongs to, and how it's used.
- **KDoc on every public or internal class, function and property:** what it does, parameters, return value, and errors/`AppError` codes it can produce.
- **Comment complex logic inline:** explain *why* (not just what) for algorithms, coordinate math, threading, caching, edge cases and workarounds (include the Android version or bug it works around).
- Each module has a `README.md`: purpose, what may depend on it, what it may depend on.
- Keep comments accurate: when changing code, update its comments in the same change.

## Testing
- Unit tests for every ViewModel, use case and repository function; PDF code against the golden corpus in `core:testing`.
- Screenshot test for every component and screen (light/dark, font scale 1.0 and 2.0).
- **Owner rule (2026-12-02): don't write new tests** (unit, screenshot, instrumented) in any phase; this overrides the two test bullets above and the Step DoD. Still run the full check below.
- **Code quality (P1.4):** run `./gradlew spotlessApply` before committing; `spotlessCheck detekt lint` must pass. Existing findings live in `lint-baseline.xml` / `detekt-baseline.xml` per module; never add new entries to hide a fresh issue — fix it. Spotless ignores some `.editorconfig` changes: rule overrides (kdoc off, Compose CompositionLocal allowlist) also live in the `overrides` map in the root `build.gradle.kts` — change both.
- **Owner rule (2026-12-03): the owner builds, not Claude.** Claude writes and edits the files, updates `PROGRESS.md`, runs **no** Gradle command and doesn't commit, then tells the owner to build in Android Studio. The owner pastes only error lines if it fails; Claude fixes them. The step is "not build-verified" until the owner confirms. This overrides the next bullet.
- **Claude builds and tests after every step** (owner's instruction, 2026-12-01): run `spotlessCheck detekt lint assembleDebug assembleRelease test`, fix failures, and only then mark the step done in `PROGRESS.md`. If a build can't be run, mark the step "not build-verified".
