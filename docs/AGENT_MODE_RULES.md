# Rules for Android Studio Agent mode (Gemini)

Steps marked **Owner: Android Studio agent** in `docs/BUILD_PLAN.md` are built by Android Studio's Gemini Agent mode.
Every agent prompt starts with: *"Read docs/AGENT_MODE_RULES.md first and follow it exactly."* These rules sit on top of
`CLAUDE.md`; where they differ, these win for the agent. Added 2026-12-03 after the P6.4 agent commit deleted ~580 lines
of `PROGRESS.md` history.
Updated 2026-12-04: the owner rules here now match `AGENTS.md` (Codex) and `CLAUDE.md` (Claude Code); when an owner
rule changes, change all three files.
**Updated 2026-12-05 (owner):** the agent may start or continue **any** step at any time (not only steps marked
*Owner: Android Studio agent*) and works exactly like Claude Code and Codex. The shared process — how to start,
which `.md` files to update when a step or phase is done, the final reply, and how to record "build passed" — is in
**`docs/WORKFLOW.md`**: read it every session. `docs/WORKFLOW.md` is the fourth rules file: change `CLAUDE.md`,
`AGENTS.md`, this file and `docs/WORKFLOW.md` together. Where an older line below differs from `docs/WORKFLOW.md`,
the workflow file wins.

## 0. Starter prompt (the owner pastes this)

Any step, any time (2026-12-05; use this one by default):

> Read docs/AGENT_MODE_RULES.md and docs/WORKFLOW.md first and follow them exactly. Then read CLAUDE.md and
> PROGRESS.md. Check `git status` and `git log` (read-only); if another tool left work unfinished or committed last,
> review it first. Then do the next step PROGRESS.md names (one step per session). Edit files only: run no Gradle, no
> git that changes anything, write no tests. When you finish, update every .md file docs/WORKFLOW.md §4 lists
> (PROGRESS.md, BUILD_PLAN *As built*, module READMEs), give the final reply in §5 and ask me whether the build passed.

The owner attaches the step's canvas screens with that prompt: the `<Name>.dc.html` files and screenshots that
`docs/CANVAS_SCREENS.md` lists for the step (e.g. P11.6: `SaveOptions`, `DiscardDialog`). Added 2026-12-05.

Record a passed build (after the owner tested):

> Read docs/AGENT_MODE_RULES.md and docs/WORKFLOW.md. Build passed and it works on the phone (commit <hash>). Record
> it in the .md files as docs/WORKFLOW.md §6 says, adding lines only, and give me the "verified" commit message.

Older prompt (for a step marked *Owner: Android Studio agent*, still valid):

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
- *Updated 2026-12-05:* when a step is finished the agent updates the same `.md` files Claude Code and Codex do
  (`docs/WORKFLOW.md` §4): in `PROGRESS.md` a new **Latest** line at the top of `## Current status`, its session plan
  line, an indented line under its checklist line and one log entry under `## Log`; the *As built* line in BUILD_PLAN;
  a line in each changed module's README. When the owner confirms the build, it records that as WORKFLOW §6 says. The
  four rule files (`CLAUDE.md`, `AGENTS.md`, this file, `docs/WORKFLOW.md`) are edited only when the owner changes a
  rule, and then all four together. Every edit adds lines (or is the smallest edit WORKFLOW names).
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
- *Updated 2026-12-05:* like Codex, the agent may add `settings.gradle.kts` / `app/build.gradle.kts` lines and a
  README when the step adds a new module (then tell the owner to run Gradle sync). New libraries or versions in
  `libs.versions.toml`, the baselines and `.editorconfig` still need the owner's OK first.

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
- *Added 2026-12-05:* start every session as `docs/WORKFLOW.md` §2 says (read-only `git status` / `git log`; finish
  or review another tool's work first; one step per session; session id = next letter in the phase, with your tool
  name: `(session 11F, Android Studio agent)`). Build on existing code and grep every symbol before finishing (§3).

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
4. *2026-12-05:* the review in 3. is no longer required before every commit: if the build passes and the phone test
   works, tell the agent so it records it (`docs/WORKFLOW.md` §6) and commit. Whichever tool comes next reviews the
   agent's last commit first (WORKFLOW §2).
