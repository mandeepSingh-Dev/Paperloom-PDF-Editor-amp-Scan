# Rules for Android Studio Agent mode (Gemini)

Steps marked **Owner: Android Studio agent** in `docs/BUILD_PLAN.md` are built by Android Studio's Gemini Agent mode.
Every agent prompt starts with: *"Read docs/AGENT_MODE_RULES.md first and follow it exactly."* These rules sit on top of
`CLAUDE.md`; where they differ, these win for the agent. Added 2026-12-03 after the P6.4 agent commit deleted ~580 lines
of `PROGRESS.md` history.
Updated 2026-12-04: the owner rules here now match `AGENTS.md` (Codex) and `CLAUDE.md` (Claude Code); when an owner
rule changes, change all three files.

## 0. Starter prompt (the owner pastes this)

> Read docs/AGENT_MODE_RULES.md first and follow it exactly. Then read CLAUDE.md and PROGRESS.md and do step PNN.N
> (marked *Owner: Android Studio agent* in docs/BUILD_PLAN.md). Read only that step's section of docs/BUILD_PLAN.md and
> the canvas spec it names. Edit files only: run no Gradle, no git that changes anything, write no tests. When you
> finish, update PROGRESS.md as §1 says and give the final reply in §5, ending with the build-passed question.

## 1. Never lose history or existing code
- **PROGRESS.md:** change only (a) the lines under `## Current status`, (b) your step's checklist line, and (c) one new
  log entry placed directly under `## Log`. Never delete, rewrite, shorten, merge or reorder any other line.
- **docs/BUILD_PLAN.md:** only add one indented `*As built:*` line under your own step. Don't touch other steps or
  sections.
- **README.md files:** only the README of a module you changed, and only add to it (update its Status line).
- **Any other `.md` file** (`docs/canvas/*.md`, `docs/*.md`, …): read only; never edit, shorten or delete it. Added
  2026-12-03.
- Never delete, rename or move existing files, classes, functions, properties, strings, resources or comments. Add new
  ones, or make the smallest change needed to an existing one.
- Don't reformat, re-indent or reorder code you didn't need to change. Change only the lines your task needs.
- **Keep the owner's uncommitted changes.** Files you didn't write may already be changed; leave them alone unless
  your task needs them, and never revert them. Added 2026-12-04.

## 2. Stay in scope
- Change only the files the prompt names, plus new files in the modules it names.
- Don't edit: `gradle/libs.versions.toml`, any `build.gradle.kts` or `settings.gradle.kts`, `AndroidManifest.xml`,
  `lint-baseline.xml`, `detekt-baseline.xml`, `.editorconfig`, `CLAUDE.md`, this file, or anything in `docs/decisions/`.
- Don't add dependencies.
- A feature module never depends on another feature module (ADR-005). PDF and file work stays in repositories on the
  IO dispatcher, never in a ViewModel or composable.
- If the task seems to need a change outside this scope, **stop and say so** instead of doing it.

## 3. Tools and process
- No git commands. No commits.
  - *Clarified 2026-12-04:* git is used only to look (read-only `git status`, `git diff`, `git log`, `git show`);
    nothing that changes the repo (`commit`, `push`, `stash`, `reset`, `checkout`, `restore`, `clean`, branches). Only
    the owner commits, by hand, with the message you give.
- Don't run Gradle tasks or tests, and don't write tests. The owner builds in Android Studio.
  - The owner pastes only the error lines if the build fails; fix those with the smallest change.
- **After every step or phase, ask the owner: "Did the build pass and does it work on the phone?"** Your step stays
  "written, not build-verified" in `PROGRESS.md` until the owner says yes. Added 2026-12-04.
- Keep a live checklist in your replies (`[ ]` to do, `[>]` doing, `[x]` done) for the prompt's tasks.

## 4. Code rules (from CLAUDE.md)
- Every Kotlin file starts with a KDoc header (what, which module/layer, how it's used); KDoc on every class, function
  and property you add.
- One immutable `UiState` per screen; events in, one-off effects out; no logic in composables.
- Repositories return `AppResult`; errors reach the UI only as `AppError → UiMessage` (catalogue codes, ADR-006).
- Every user-facing text in `strings.xml`. Colours, sizes, durations only from `PaperloomTheme` tokens; add a token
  (with KDoc) rather than a literal.
- Every clickable uses `debouncedClickable`; buttons, tiles, cards and chips use `Modifier.pressScale()`; 48 dp touch
  targets; content descriptions on icons.
- Reuse the `core:ui` kit first (list in `docs/BUILD_PLAN.md` "As built"). Screens follow the canvas spec the prompt
  gives (`docs/canvas/<Screen>.md` and/or a screenshot).
- Never log file names, URIs, file contents, passwords or PINs (ADR-007); use `Logger`, never `Log`.
- Detekt limits: ≤ 60 lines per function, ≤ 10 functions per class and per file, ≤ 120 characters per line, at most 2
  `return`s per function, no magic numbers (named constants in a private object), complexity ≤ 14 per function, at
  most 3 conditions per `if`.
- LF line endings. Import order: alphabetical, no unused imports.

## 5. When you finish
- List every file you changed or added, with one sentence each on why.
- State: **"I deleted no lines from PROGRESS.md."**
- Give the phone test plan and the commit message the prompt asks for.

*Full final-reply checklist (2026-12-04, same as `AGENTS.md` §8); your final reply must have all of these:*
1. A list of every file you added or changed, with one sentence each on why.
2. The sentence: **"I deleted no lines from PROGRESS.md or any other .md file."**
3. The build steps for the owner, in order:
   1. Gradle sync, only if a module or dependency was added (you shouldn't add either, §2).
   2. `./gradlew spotlessApply`
   3. `./gradlew spotlessCheck detekt lint assembleDebug assembleRelease test`
4. **Numbered phone test steps** for everything you built (what to tap, and what should happen). Put these in the
   reply itself, not only in `PROGRESS.md`.
5. A ready-to-paste commit message:
   - A first line like `P7.2: Tools hub (session 7C-1, Android Studio agent)`.
   - A short body listing what changed.
   - **No** `Co-Authored-By` line for Claude, since Claude didn't write it. (Claude Code's own messages end with
     `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; Codex's have no Claude line.)
6. The question: **"Did the build pass and does it work on the phone? Paste any error lines."**

## 6. Owner checklist after an agent session
1. Run `git diff --stat`. For `PROGRESS.md`, nearly every change must be `+`; any real deletions → don't commit, ask
   Claude to restore.
2. Build in Android Studio.
3. Tell Claude Code "agent finished <step>". Claude reviews the whole diff and fixes problems; then the owner commits.
