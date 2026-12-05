# Rules for Codex (and any other coding agent) — Paperloom

Codex reads this file automatically. It is the hand-over file for when Claude Code's usage limit runs out partway
through a phase. Added 2026-12-04 at the owner's request. These rules sit on top of `CLAUDE.md`: read `CLAUDE.md` too.
Where the two differ, this file wins for Codex.

**Updated 2026-12-05 (owner):** Codex may start or continue **any** step at any time, not only when Claude's limit
runs out, and works exactly like Claude Code and the Android Studio agent. The shared process — how to start, which
`.md` files to update when a step is done, the final reply, and how to record "build passed" — is in
**`docs/WORKFLOW.md`**: read it every session. Where an older line below differs from `docs/WORKFLOW.md`, the
workflow file wins.

## 0. How to start a Codex session (the owner pastes this)

Any step, any time (2026-12-05; use this one by default):

> Read AGENTS.md, docs/WORKFLOW.md, CLAUDE.md and PROGRESS.md first and follow them exactly. Check `git status` and
> `git log` (read-only); if another tool left work unfinished or committed last, review it first. Then do the next
> step PROGRESS.md names (one step per session). Edit files only: run no Gradle, no git that changes anything, write
> no tests. When you finish, update every .md file docs/WORKFLOW.md §4 lists, give the final reply in §5 and ask me
> whether the build passed.

The owner attaches the step's canvas screens with that prompt: the `<Name>.dc.html` files and screenshots that
`docs/CANVAS_SCREENS.md` lists for the step (e.g. P11.6: `SaveOptions`, `DiscardDialog`). Added 2026-12-05.

Record a passed build (after the owner tested):

> Read AGENTS.md and docs/WORKFLOW.md. Build passed and it works on the phone (commit <hash>). Record it in the .md
> files as docs/WORKFLOW.md §6 says, adding lines only, and give me the "verified" commit message.

Older prompts (still valid):

Start a new phase:

> Read AGENTS.md, CLAUDE.md and PROGRESS.md first and follow AGENTS.md exactly. Then do the next step that PROGRESS.md
> names (Phase NN, step PNN.N). Read only that step's section of docs/BUILD_PLAN.md and the ADRs it needs. Edit files
> only: run no Gradle, no git, write no tests. When you finish, update PROGRESS.md as AGENTS.md §6 says, then ask me
> whether the build passed.

Continue a phase Claude left half done:

> Read AGENTS.md, CLAUDE.md and PROGRESS.md first and follow AGENTS.md exactly. Claude Code stopped partway through
> Phase NN. Run `git status` and `git diff` (read-only) to see what is already written, read the newest PROGRESS.md
> log entry, then finish the remaining steps of Phase NN. Don't redo or rewrite work that is already there.

Fix build errors (the owner pastes the error lines after this):

> Read AGENTS.md first. The Android Studio build failed with these errors. Fix only these, with the smallest change,
> then tell me to build again:

Phone feedback:

> Read AGENTS.md first. Build passed. On the phone, this is wrong: … Fix it, then tell me to build again.

## 1. Owner rules (never break these)

1. **Don't commit.** No `git commit`, `git push`, `git stash`, `git reset`, `git checkout`, `git restore`,
   `git clean` or branch switching. Only read-only git: `git status`, `git diff`, `git log`, `git show`. The owner
   commits by hand with the message you give.
2. **Don't build.** Run no Gradle task (`./gradlew` anything, including `spotlessApply`). The owner builds in Android
   Studio and pastes only the error lines. You fix them.
3. **Don't write tests** (unit, screenshot or instrumented) in any phase. Don't delete existing tests either.
4. **Never lose history.** In `PROGRESS.md` and every other `.md` file, only add lines or change the few lines §6
   names. Never delete, shorten, merge, rewrite or reorder older text. Don't touch `docs/decisions/` unless the step
   adds a new ADR.
5. **Never delete or break existing code.** Add new code, or make the smallest change needed to existing code. Don't
   rename, move or delete files, classes, functions, strings or resources. Don't reformat, re-indent or reorder lines
   you didn't need to change.
6. **Keep the owner's uncommitted changes.** `git status` may show files you didn't write. Leave them alone unless
   your step needs them, and never revert them.
7. **After every phase (or session), ask the owner: "Did the build pass and does it work on the phone?"** The step
   stays "written, not build-verified" in `PROGRESS.md` until the owner says yes. When they say yes, update
   `PROGRESS.md` (§6) to "build-verified and run on a phone <date>".
8. **Privacy:** never log, print or send file names, URIs, file contents, passwords or PINs (ADR-007). Use `Logger`,
   never `android.util.Log` or `println`.
9. **Every final reply** has numbered phone test steps (in the reply itself, not only in `PROGRESS.md`) and a
   ready-to-paste commit message (§8). Commit-message attribution: Claude Code's messages end with
   `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; Codex's and the Android Studio agent's messages have no
   Claude line.

*Sync note (2026-12-04):* the same owner rules are in `CLAUDE.md` (Claude Code) and `docs/AGENT_MODE_RULES.md`
(Android Studio agent). When an owner rule changes, change all three files.
*Sync note (2026-12-05):* `docs/WORKFLOW.md` is the fourth file: change all four together.

## 2. Where things are

- `PROGRESS.md`: the current phase and step, what is next, and the full history log (newest entry first under `## Log`).
- `docs/BUILD_PLAN.md`: the plan. §2 is the Step Definition of Done, §4 is error handling, §6 has the feature phases
  with each step (`P11.3` etc.), and §8 has the quality bars. Read only the section your step needs.
- `docs/decisions/ADR-*.md`: architecture decisions (modules ADR-005, errors ADR-006, privacy ADR-007, design ADR-009,
  passwords ADR-010).
- **Design canvas:** the screens live in a claude.ai artifact that Codex can't open. Use, in this order:
  `docs/canvas/<Screen>.md` if it exists → a screenshot the owner pastes → the step's text in BUILD_PLAN plus the look
  of the nearest existing screen (e.g. build a new tool screen like `MergeScreen` / `ImagesToPdfScreen`). If you
  can't tell how a screen should look, ask the owner for a screenshot instead of guessing. Write any difference in
  `PROGRESS.md`.
- Each module has a `README.md` (purpose, what may depend on it, what it depends on, status).
- Versions only in `gradle/libs.versions.toml`.

## 3. Architecture rules

- Kotlin · Jetpack Compose · Material 3 · MVVM + Clean Architecture · Hilt · Coroutines/Flow · type-safe Navigation
  Compose · Room · DataStore · WorkManager · PdfBox-Android · PdfRenderer · ML Kit. minSdk 28, target/compile 37.
- **Modules (ADR-005):** a feature module depends only on `core:ui`, `core:domain`, `core:model`, `core:common`, never
  on another feature module. `:app` wires the features together (`PaperloomNavHost`).
- **IO:** all PDF and file work runs on the IO dispatcher inside repositories / processors in `core:pdf` or
  `core:data`; never in a ViewModel or composable.
- **Screens:** one immutable `UiState` per screen (`@Immutable data class`), events in, one-off effects out, through
  `BaseViewModel<State, Event, Effect>`. No logic in composables.
- **Errors:** repositories return `AppResult`; never throw across layers; always rethrow `CancellationException`.
  Every user-facing error goes `AppError → toUiMessage()` with a catalogue code (ADR-006). No raw exception text in the UI.
- Pass URIs between screens and workers, never bytes or bitmaps. Tool options travel as `ToolOptions` (kotlinx
  serialization) through route → WorkManager `ToolWorker` → processor; keep WorkManager `Data` under 10 KB.
- New tools follow `ToolScaffold`: pick → configure → process → result. Register them in `ToolRegistry`.
- Hide user data in `toString()` overrides of states/events that hold names, URIs or passwords.
- New module: add it to `settings.gradle.kts` and `app/build.gradle.kts`, give it a `README.md`, and tell the owner to
  run **Gradle sync** before building.

## 4. UI rules (ADR-009)

- **Reuse first:** check the `core:ui` kit (list under "As built" in BUILD_PLAN Phase 4K and the later phases) before
  writing new UI. Anything used on 2+ screens becomes a `core:ui` component (stateless, `Modifier` param, light + dark
  `@Preview`, gallery entry, content descriptions, 48 dp targets).
- Theme tokens only: `PaperloomTheme.colors / gradients / motion / typography / textStyles / spacing / sizes /
  radii / elevation`. No hard-coded colours, sizes, durations or strings. Add a token (with KDoc) rather than a literal. **Check which token object a value is
  on before using it.** For example, the 48 dp touch target is `PaperloomTheme.spacing.minTouchTarget`, not
  `sizes.minTouchTarget`. Grep the theme files to confirm.
- Every clickable uses `debouncedClickable` / `rememberDebouncedOnClick`. Buttons, tiles, cards and chips use
  `Modifier.pressScale()`.
- Hero headers, paywall and success screens use `AnimatedMeshGradient`. Errors shake (`Modifier.shake`). Loading uses
  `shimmer` / `SkeletonLoader`. State changes crossfade. Screens use the shared NavHost transitions. All motion
  respects the system "Remove animations" setting.
- Every user-facing string goes in the module's `res/values/strings.xml` (plurals in `<plurals>`).
- Loading, empty, error and success states all exist and have `@Preview`s.
- TalkBack labels on interactive elements; touch targets ≥ 48 dp.

## 5. Code documentation and style (every file you add or change)

- **File header:** every Kotlin / Gradle Kotlin file starts with a KDoc block saying what the file is for, which
  layer/module it belongs to, and how it is used.
- **KDoc on every public or internal class, function and property:** what it does, its parameters (`@param`), its
  return value (`@return`), and the errors / `AppError` codes it can produce. Data class properties use `@property`.
- **Inline comments for complex logic:** explain *why*, not just what, for algorithms, coordinate math, threading,
  caching, edge cases and workarounds (name the Android version or bug a workaround is for).
- **Keep comments accurate:** when you change code, update its comments in the same change.
- Update the `README.md` of every module you change (add to it; update its Status line).
- **Detekt / lint limits** (the owner's build fails otherwise, and baselines must not grow):
  - At most 120 characters per line.
  - At most 60 lines per function.
  - At most 10 functions per class and per file (split into more files when needed).
  - At most 2 `return`s per function, and at most 3 conditions per `if`.
  - Cyclomatic complexity at most 14 per function.
  - No magic numbers: use named constants in a private object / companion.
  - No unused imports or parameters. Imports are alphabetical, with LF line endings.
  - Composables are PascalCase and take a `modifier: Modifier = Modifier` parameter.
- Never add entries to `lint-baseline.xml` or `detekt-baseline.xml`; fix the issue instead.
- Before you finish, re-read every file you wrote for unresolved references. Check that each imported or used symbol
  really exists, with that exact name and package, by grepping the repo. Most past build failures were names that
  don't exist.

## 6. Updating PROGRESS.md (only these places)

*Updated 2026-12-05:* follow `docs/WORKFLOW.md` §4 (when the step is written) and §6 (when the owner confirms the
build). In short: a new **Latest** line at the top of `## Current status` (older status lines stay untouched), your
session plan line, an indented line under your checklist line, one log entry under `## Log`, the *As built* line in
BUILD_PLAN, and a line in each changed module's README. The list below is the older version of the same rule.

1. `## Current status`: update **Phase**, **Last done** and **Next step**. Keep the older "Before that: …" lines
   (add, don't delete).
2. Your step's checklist line(s) under `## Phase NN checklist`: `[ ]` → note "written <date>, not build-verified". Only
   after the owner confirms the build and phone test, change it to `[x]` with "build-verified and run on a phone <date>".
   If the phase has no checklist yet, add one above the previous phase's checklist.
3. The session plan line for your session (e.g. `- 11A (Codex): P11.1 …`).
4. **One new log entry directly under `## Log`** (newest first), in the same shape as the entries below it:
   `### <date> — PNN.N <name> (session NNX, Codex)` with **Status**, **Design**, **What was built** (by module),
   **Deviations from the plan/canvas**, **Phone test steps**, **"Done when" steps** (if the phase ends) and **Commit
   message**.
5. In `docs/BUILD_PLAN.md`, only add one indented `*As built:*` line under each step you did.

Never touch any other line of `PROGRESS.md`.

## 7. Work process

- One phase per session at most. Phases 11+ are one step per session unless `PROGRESS.md` says otherwise.
- Keep a live checklist in your replies: `[ ]` to do, `[>]` doing, `[x]` done.
- Change only the files your step needs (plus new files in the modules it names). Don't add dependencies or edit
  `libs.versions.toml`, `.editorconfig`, the baselines or `CLAUDE.md` unless the step truly needs it. If it does, say
  so first.
- If something is unclear, or seems to need a change outside the step, **stop and ask the owner**.
- Steps marked *Owner: Android Studio agent* in BUILD_PLAN follow `docs/AGENT_MODE_RULES.md` instead.
- *2026-12-05:* that mark is now only a suggestion: Codex, Claude Code and the agent may each do any step, all with
  `docs/WORKFLOW.md`. When Codex starts after another tool, it reviews that tool's last diff first (WORKFLOW §2).

## 8. When you finish a session (your final reply must have all of these)

1. A list of every file you added or changed, with one sentence each on why.
2. The sentence: **"I deleted no lines from PROGRESS.md or any other .md file."**
3. The build steps for the owner, in order:
   1. Gradle sync, only if a module or dependency was added.
   2. `./gradlew spotlessApply`
   3. `./gradlew spotlessCheck detekt lint assembleDebug assembleRelease test`
4. **Numbered phone test steps** for everything you built (what to tap, and what should happen), plus the phase's
   "Done when" steps if the phase ends. Put these in the reply itself, not only in `PROGRESS.md`.
5. A ready-to-paste commit message:
   - A first line like `Phase 11: CoordinateMapper (session 11A, Codex)`.
   - A short body listing what changed.
   - **No** `Co-Authored-By` line for Claude, since Claude didn't write it.
6. The question: **"Did the build pass and does it work on the phone? Paste any error lines."**

## 9. Owner checklist after a Codex session

1. Run `git diff --stat`. Nearly every `PROGRESS.md` change must be `+`; if it shows real deletions, don't commit, and
   ask Codex or Claude to restore them.
2. Build in Android Studio (Gradle sync first if a module was added). Paste any error lines to Codex.
3. Run the phone test steps, then tell Codex "build passed and works on phone", so it marks the step verified.
4. Commit with the given message.
5. When Claude Code is back, start with: *"Read CLAUDE.md and PROGRESS.md and continue. Codex did <steps>; review its
   diff (`git show <commit>`) before going on."*
6. *2026-12-05:* to switch to the Android Studio agent instead, use its starter prompt in `docs/AGENT_MODE_RULES.md`
   §0. Whichever tool comes next reviews the previous one's work first (`docs/WORKFLOW.md` §2 and §7).
