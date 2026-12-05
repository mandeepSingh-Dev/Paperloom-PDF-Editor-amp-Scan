# Shared step workflow — Claude Code, Codex and Android Studio Agent mode

Added 2026-12-05 at the owner's request. The owner can start or continue any step with any of the three tools, at
any time, and switch between them in the middle of a phase. All three work in exactly the same way, the way Claude
Code worked through Phase 11 (sessions 11A–11E). This file is that shared way of working.

- **Claude Code** reads `CLAUDE.md`, **Codex** reads `AGENTS.md`, and the **Android Studio agent** (Gemini Agent
  mode) reads `docs/AGENT_MODE_RULES.md`. Each of those files points here. Code rules (architecture, UI, KDoc, detekt
  limits) are the same in all three; this file is the step-by-step process and the list of `.md` files to update.
- The tools share nothing but the repository. Everything the next tool needs must be in the files: `PROGRESS.md`
  (status, checklist, session plan, log), `docs/BUILD_PLAN.md` (*As built* lines), module `README.md`s and the code
  (`git diff` / `git log`). Claude Code's own memory is a convenience only; never rely on it for hand-over.
- **Sync rule:** the owner rules and this workflow live in four files: `CLAUDE.md`, `AGENTS.md`,
  `docs/AGENT_MODE_RULES.md` and `docs/WORKFLOW.md`. Whenever one changes, change all four in the same session (any
  tool may do it when the owner asks).

## 1. Owner rules (all tools, never break)

1. Edit files only. **Run no Gradle task** (not even `spotlessApply`); the owner builds in Android Studio and pastes
   only the error lines.
2. **Git only to look:** `git status`, `git diff`, `git log`, `git show`. No commit, push, stash, reset, checkout,
   restore, clean or branch switching. Only the owner commits, with the message the tool gives.
3. **No new tests** (unit, screenshot, instrumented). Don't delete existing ones.
4. **Never delete history from any `.md` file:** only add lines, or make the smallest edit §4 allows (for example
   `[ ]` → `[x]`). Never shorten, merge, rewrite or reorder older text.
5. **Never delete or break existing code.** Add, or change the fewest lines needed. Never revert files you didn't
   write (the owner's uncommitted changes stay).
6. Privacy (ADR-007): never log file names, URIs, contents, passwords or PINs; use `Logger`.
7. Every final reply ends with the question **"Did the build pass and does it work on the phone?"**. Until the
   owner says yes, the step stays "written, not build-verified".

## 2. Starting a session

1. Read your rules file, then this file, then `PROGRESS.md` `## Current status` (the newest **Latest** line is at the
   top) and the newest entry under `## Log`.
2. Look at the repository with read-only git: `git status`, `git log --oneline -5`, and `git diff` if anything is
   uncommitted.
   - **Work another tool left unfinished** (uncommitted files, or the newest log entry says "partly done"): read its
     log entry and diff, then finish it. Don't redo or rewrite what is already there.
   - **The last commit came from another tool** (Codex, the agent or Claude Code): review its diff (`git show <commit>`)
     before going on, and fix real problems you find (say so in your log entry).
3. Take the step `PROGRESS.md` names as next (or the one the owner names). Phase 11 and later: **one step per
   session.** Read only that step's section of `docs/BUILD_PLAN.md`, the ADRs it needs and the canvas screens it names
   (`docs/canvas/<Screen>.md`, `.dc.html`, or a screenshot from the owner; Codex and the agent can't open claude.ai).
   **`docs/CANVAS_SCREENS.md`** lists, per step, which `<Name>.dc.html` files + screenshots the owner attaches. If a
   step needs a screen and none is attached (and no `docs/canvas/<Screen>.md` exists), ask the owner for those files
   by name before building the UI.
4. **Session id:** the next letter in the phase, whatever tool did the last one (11E Claude Code → 11F Codex → 11G
   agent). Write the tool's name next to it everywhere: `(session 11F, Codex)`.
5. Keep a live checklist in your replies: `[ ]` to do, `[>]` doing, `[x]` done.

## 3. Doing the step

- **Build on what is there; don't rebuild it.** Before writing anything, grep for existing classes, kit components,
  repositories and patterns to reuse (e.g. the loader / temp-job pattern in `core:pdf`, the `core:ui` kit). The plan's
  *As built* lines and the module READMEs say what exists.
- Follow every code rule in your rules file (they match `CLAUDE.md`): modules (ADR-005), IO in repositories,
  `AppResult` + `AppError → UiMessage` (ADR-006), one `UiState` per screen, strings in `strings.xml`, theme tokens,
  KDoc file header and KDoc on every public / internal declaration, ≤ 120 characters per line, detekt limits.
- Scope: what the plan lists for this step. Anything else you notice goes under **Follow-ups** in the log entry, not
  into the code.
- New module: add it to `settings.gradle.kts` and `app/build.gradle.kts`, give it a `README.md`, and tell the owner to
  run **Gradle sync** first. No new library or version without asking the owner.
- **Before finishing:** re-read every file you wrote and grep every symbol you use (classes, functions, tokens,
  string names, library APIs) to confirm it exists with that exact name and package. Most past build failures were
  names that don't exist. Check line lengths.

## 4. The `.md` files every finished step updates (all tools, adding lines only)

1. **`PROGRESS.md`**
   - `## Current status`: add one new line at the **top** of the list:
     `- **Latest (<date>, session NNX, <tool>):** **PNN.N <name> written, not build-verified, not committed**
     (Gradle sync needed or not). <what to build / test>. Next: **PNN.N+1 <name>** in a fresh session.`
     Leave every older line as it is.
   - The session plan (the list of `- NNX (<tool>): …` lines): add your line after the last one, ending
     "— written <date>, not build-verified."
   - `## Phase NN checklist`: under your step's `- [ ] PNN.N <name>` line add one indented line
     `(<tool>, NNX) — written <date>, not build-verified; <phone test owed / no screen>.` If the phase has no
     checklist yet, add one above the previous phase's checklist.
   - `## Log`: one new entry **directly under `## Log`** (newest first), shaped like the entries below it:
     `### <date> — PNN.N <name> (session NNX, <tool>)` with **Status**, **Canvas** (what was taken, what differs),
     **Decisions**, **What was built** (by module, every file), **Follow-ups (not this step)**, **Phone test** (numbered
     steps) and **Commit message**; plus **"Done when"** steps when the phase ends.
2. **`docs/BUILD_PLAN.md`**: one indented `*As built (NNX, <date>, not build-verified):*` line under your step. Nothing
   else in the plan.
3. **`README.md` of every module you changed**: add one `- **Phase NN (PNN.N, <date>, not build-verified):** …` line
   (what was added, what it is for).
4. **The four rule files** (`CLAUDE.md`, `AGENTS.md`, `docs/AGENT_MODE_RULES.md`, `docs/WORKFLOW.md`): only when the
   owner changes a rule or the workflow, and then all four together (see the sync rule above).
5. **`docs/decisions/`**: a new ADR only when the step makes an architecture decision; never edit old ADRs except to
   add a dated "Update" line.

## 5. The final reply (all tools)

1. Every file added or changed, one sentence each.
2. **"I deleted no lines from PROGRESS.md or any other .md file."** (`[ ]` → `[x]` style edits from §6 excepted.)
3. Build steps: Gradle sync only if a module or dependency was added → `./gradlew spotlessApply` →
   `./gradlew spotlessCheck detekt lint assembleDebug assembleRelease test` (or Build in Android Studio).
4. **Numbered phone test steps** in the reply itself (what to tap, what should happen); "Done when" steps if the phase
   ends. A step without a screen says so and gives a smoke test.
5. A ready-to-paste commit message: first line `PNN.N: <name> (session NNX, <tool>)`, a short body, and the
   attribution: Claude Code ends with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; Codex and the agent
   add **no** Claude line.
6. The question: **"Did the build pass and does it work on the phone? Paste any error lines."**

## 6. After the owner answers

- **Build failed:** fix only the pasted errors with the smallest change. Add one line to your log entry:
  `- **Build fix <date>:** <what was wrong, what changed>.` Then ask the build question again.
- **Phone feedback:** fix it, add `- **Phone fix <date>:** …` to the log entry, ask again.
- **"Build passed and works on the phone":** record it, adding lines only:
  - after your **Latest** status line: `→ ✅ Build passed and works on the phone <date> (owner); committed as
    `<hash>` (if known). PNN.N done; next is PNN.N+1 <name> in a fresh session.`
  - your checklist line: `[ ]` → `[x]`, plus an indented `✅ Build passed and works on the phone <date> (owner).`
  - your session plan line: append `→ ✅ build passed and works on the phone <date> (owner).`
  - your log entry, right after **Status**: `- **Update <date>:** owner confirms build passed and it works on the
    phone; PNN.N done; next is PNN.N+1.`
  - give a second commit message: `PNN.N: verified — build passed and works on the phone (session NNX, <tool>)`.

## 7. Owner checklist (any tool)

1. `git diff --stat`: nearly every `.md` change must be `+`. Real deletions in `PROGRESS.md` → don't commit; ask the
   tool (or another one) to restore them from `git show HEAD:PROGRESS.md`.
2. Gradle sync if the reply says so, then build in Android Studio; paste only error lines.
3. Run the phone test steps; tell the tool "build passed and works on phone" so it records it (§6).
4. Commit with the given message(s).
5. Switching tools: start the next one with its starter prompt (`AGENTS.md` §0 for Codex, `docs/AGENT_MODE_RULES.md`
   §0 for the agent, or "Read CLAUDE.md and PROGRESS.md and continue." for Claude Code). It reviews the previous tool's
   work first (§2).
