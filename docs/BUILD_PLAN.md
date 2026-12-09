# Paperloom — Production Build Plan (Android) · Revision 2

> Revised 1 Dec 2026; **rev 2.1 (2 Dec 2026):** screens mapped to the design canvas (§1a), new Phase 4K (canvas UI kit), canvas items in the Step DoD.
> **rev 2.2 (3 Dec 2026):** Phase 4K done; "as built" component list in Phase 4K; feature steps name the kit components they use (`*Kit:*`); owner's no-new-tests rule noted in the Step DoD.
> **rev 2.3 (4 Dec 2026):** Phases 0–10 built and phone-tested by the owner on 2026-12-04; owner build/commit rules
> and the Codex hand-over (`AGENTS.md`) noted in §2 and §10. Notes only; no plan text removed.
> Supersedes "Paperloom — Phased Build Plan (Android)" (rev 1) and the earlier short phase list.
> Every screen and feature from rev 1 is kept. What changed is the **order**, the **size of each phase**, and a set of
> **engineering phases** (architecture, error handling, testing, CI, release hardening) that a product company would do
> before and alongside the features.

---

## 0. What changed from rev 1, and why

| # | Change | Why |
|---|--------|-----|
| 1 | New **Phase 0: Decisions & architecture blueprint** (no code) | Several rev 1 choices can't be changed later (package name, file-access strategy, min SDK, module graph). Decide them once, in writing. |
| 2 | **File access strategy moved from Phase 5 to Phase 0** | Rev 1 Phase 1 lists *all PDFs on the phone* through MediaStore. On Android 11+ MediaStore **does not return PDFs created by other apps** (WhatsApp, Gmail, Downloads) unless the app has *All files access* (`MANAGE_EXTERNAL_STORAGE`). That decides how the Files screen, Rename, Delete and Trash work, so it must be settled before Phase 1, not at launch. |
| 3 | Rev 1 Phase 0 split into **4 phases** (skeleton+CI, architecture contracts, design system, data & PDF core) | Each one is reusable by everything after it, and each one is big enough to deserve its own "Done when" gate. |
| 4 | **Error-handling framework** is its own step, built before any feature | Rev 1 mentions error codes E01–E10 in Phase 1 but has no shared mechanism. Without one, every screen invents its own `try/catch` and messages. |
| 5 | **CI, R8 release build, LeakCanary and StrictMode from day one** (rev 1 had them at the end of Phase 5) | PdfBox + R8 breaks in ways you only see in a release build. Finding it in week 10 is expensive; finding it in week 1 is free. |
| 6 | **Golden PDF test corpus** in Phase 2 | WhatsApp-forwarded, government-form, scanned, encrypted, rotated, cropped, corrupt and 300-page PDFs, used by every tool's tests. |
| 7 | Reader phase split into **Library** and **Viewer** | Rev 1 Phase 1 had 10 screens and 10 steps; too much for one gate. |
| 8 | Top tools split into **3 smaller phases** (page structure, size & security, create & scan) | Smaller gates, and each group shares code (page structure tools all use the page-operation engine). |
| 9 | Edit & sign split into **Annotation engine** and **Sign, forms & stamping** | Rev 1 itself calls this the hardest phase. The coordinate mapper and annotation writer must be rock solid before signing and forms are built on them. |
| 10 | New **Release hardening & beta** phase before v1.0 | Performance budgets, accessibility audit, privacy review, baseline profiles, low-RAM testing and closed testing get real time instead of one bullet. |
| 12 | **Rev 2.1:** design canvas as visual source (§1a), **Phase 4K canvas UI kit** before Phase 5, every feature step names its canvas screens | 95 canvas screens share a small set of pieces (bottom bar, file rows, tiles, sheets). Building those once makes each screen mostly assembly and keeps them identical. |
| 11 | Technical corrections (section 9) | `EncryptedSharedPreferences` is deprecated; soft-delete of other apps' files needs a system confirmation; foreground-service types on Android 14/15; AdMob needs a consent form; Play purchases must be acknowledged. |

**Honest effort impact:** rev 1 estimated 6–8 weeks to v1.0. With the engineering phases, expect **10–12 weeks** for one developer working with Claude Code. The extra time is front-loaded and makes every later phase faster and much less buggy.

---

## 1. Phase overview

| Phase | Name | Screens | Effort | Release |
|-------|------|---------|--------|---------|
| 0 | Decisions & architecture blueprint | 0 | 1–2 days | — |
| 1 | Project skeleton, build & CI | 0 | 2–3 days | — |
| 2 | Architecture contracts & error handling | 0 | 3–4 days | — |
| 3 | Design system & component gallery | 0 | 4–5 days | — |
| 4 | Data, file & PDF core | 0 | 4–5 days | — |
| 4K | Canvas UI kit (shared screen pieces) — **done 3 Dec 2026** | 0 | 2–3 days | — |
| 5 | Library (find & manage PDFs) | 5 | 5–6 days | — |
| 6 | Viewer (read any PDF) | 5 | 6–8 days | internal test |
| 7 | Four-step tool framework | 5 | 4–5 days | — |
| 8 | Tools A — page structure | 4 | 5–6 days | — |
| 9 | Tools B — size & security | 3 | 4–5 days | — |
| 10 | Tools C — create & scan | 3 | 4–5 days | — |
| 11 | Annotation engine & Annotate | 3 | 8–10 days | — |
| 12 | Sign, forms & stamping | 5 | 6–8 days | — |
| 13 | First run, settings & monetisation | 8 | 5–7 days | — |
| 14 | Release hardening, beta & launch | 0 | 6–8 days | **v1.0** |
| 15 | Reading & library upgrades | 14 | 2–3 weeks | v1.1 |
| 16 | Page, annotation & convert tools | 13 | 2–3 weeks | v1.2 |
| 17 | Security & vault | 5 | 1–1.5 weeks | v1.3 |
| 18 | Extra tools, settings pages & polish | 22 | 3–4 weeks | v1.4 (batches) |
| 19 | Firebase services | Settings and optional update gate | — | After Phase 18 |
| 20 | AdMob placements and controls | Home and Result | — | After Phase 19 |

*As built (2026-12-04):* Phases 0–10 (with 4K) are built, build-verified in Android Studio and tested on the owner's
phone (owner, 2026-12-04: every phase so far, including each "Done when" list). Phase 11 is next. Current step and
history: `PROGRESS.md`.

Every step below has an ID such as **P8.2**. Use these IDs in `PROGRESS.md` and to start sessions:
*"Continue Paperloom. Read CLAUDE.md and PROGRESS.md. Do P8.2."*

## 1a. Design canvas (visual source of truth)

- **Canvas:** "PDF App — Premium UI Screens (v1)", https://claude.ai/code/artifact/5866ed11-691d-4ede-b42c-4595f5295e64
  — 95 phone screens (390×844), one file per screen: `project/<Name>.dc.html` (index: `project/canvas.json`).
- **How a session reads a screen:** Artifact tool, `action: "read"`, `path: "project/<Name>.dc.html"` (several at once with
  `paths`). Each step below lists its screens as `Name` = that file without `.dc.html`, e.g. `Files` → `project/Files.dc.html`.
- **What to take from it:** layout, hierarchy, copy, which component goes where, colours/gradients (already tokens in P3.1),
  states shown. **What not to take:** sample data (file names, sizes, counts), prototype links (some point at stand-in
  screens, e.g. Split → Merge), HTML/CSS mechanics. Build with `core:ui` components and theme tokens, never hard-coded values.
- **If the canvas and this plan disagree** on behaviour, the plan wins; on looks, the canvas wins. Note the difference in `PROGRESS.md`.
- **Every canvas screen is assigned below.** All 95: 41 in Phases 5–13 (v1.0), 54 in Phases 15–18. A screen dropped on
  purpose is recorded in `PROGRESS.md` under "Dropped screens".

---

## 2. Working method (how each session runs)

1. **One step per session.** Start a fresh session for each step ID.
2. **Give only the spec section you need**, plus the step's canvas screens (§1a); read only those `.dc.html` files.
3. **Point at existing code:** "Build Split like `MergeScreen`, using `ToolScaffold`."
4. **The session isn't finished until the Step DoD (below) passes.** Then commit, update `PROGRESS.md`, push.
5. **Phase gate:** don't start the next phase until the phase's *Done when* list passes **on a real phone**.

*As built (owner rules, 2026-12-03 / 2026-12-04):* step 4's "commit, push" is now the owner's job. Claude Code, Codex
and the Android Studio agent edit files and update `PROGRESS.md` only: they run no Gradle, write no new tests, use git
only to look, never delete history from any `.md` file, keep the owner's uncommitted changes, and end each session
with numbered phone test steps, a ready-to-paste commit message and the question "Did the build pass and does it
work on the phone?". The owner builds in Android Studio and commits. A step stays "not build-verified" until the
owner says yes. Full rules: `CLAUDE.md` (Claude Code), `AGENTS.md` (Codex), `docs/AGENT_MODE_RULES.md` (agent).
6. **Codex hand-over (2026-12-04):** if Claude Code's usage limit runs out partway through a phase, Codex can take over
   a step (or finish a half-done phase) by following `AGENTS.md`, which has the starter prompts (§0). When Claude Code
   comes back, it reviews Codex's diff before going on.
7. **Agent steps:** steps marked *Owner: Android Studio agent* follow `docs/AGENT_MODE_RULES.md`; Claude reviews the
   agent's diff before the owner commits.

### Step Definition of Done (applies to every feature step)

- [ ] Builds in **debug and release (R8)**; CI is green
- [ ] **Matches its canvas screens** (listed in the step, §1a): same layout, hierarchy and copy, built from `core:ui` + tokens; differences written in `PROGRESS.md`
- [ ] Light **and** dark versions look right (the canvas shows light; dark uses the P3.1 dark scheme, reference `HomeDark`)
- [ ] Uses only `core:ui` components and theme tokens; no hard-coded colours, sizes or strings
- [ ] Any UI piece used on 2+ screens was extracted to `core:ui`; clicks debounced; motion from motion tokens
- [ ] Every failure path shows a catalogue message (section 4); no raw exception text reaches the user
- [ ] Loading, empty, error and success states all exist and have `@Preview`s
- [ ] Unit tests for the ViewModel and any repository/use case functions it added; PDF code tested against the golden corpus
- [ ] Screenshot test for each new screen (light + dark, font scale 1.0 and 2.0)
  - **Owner rule (2 Dec 2026): no new tests in any phase** — skip the two test items above, but still run the full check (`spotlessCheck detekt lint assembleDebug assembleRelease test`). See `PROGRESS.md`.
- [ ] TalkBack labels on interactive elements; touch targets ≥ 48dp
- [ ] No file names, file contents or passwords in logs
- [ ] `PROGRESS.md` updated (done, next, open questions)

---

## 3. Target architecture

### 3.1 Module graph

```
app                         → wires everything: DI graph, NavHost, Application, intent filters
build-logic/                → Gradle convention plugins (android-library, compose, hilt, feature, test)

core:common                 → AppResult, AppError, ErrorCode, UiText, DispatcherProvider, Logger (pure Kotlin + tiny Android)
core:model                  → domain models: PdfDocumentRef, PageRange, Tool, ToolId, FileEntry … (pure Kotlin)
core:domain                 → repository interfaces + shared use cases (pure Kotlin)
core:ui                     → theme tokens, components, ErrorView/EmptyView, UiMessage rendering, previews
core:data                   → Room, DataStore, MediaStore/SAF file layer, repository implementations
core:pdf                    → PdfBox engine, page renderer, CoordinateMapper, TempFileManager, PageOps engine
core:work                   → ToolWorker, progress reporting, foreground notifications
core:billing                → Play Billing wrapper, EntitlementRepository
core:analytics              → crash reporting + privacy-safe event tracking (no-op in debug)
core:testing                → fakes, test dispatchers, golden PDF corpus, screenshot test rules

feature:home  feature:files  feature:viewer  feature:tools (hub + framework)
feature:tools-pages  feature:tools-security  feature:tools-create  feature:annotate
feature:sign  feature:settings  feature:paywall  feature:onboarding  (later: feature:vault, feature:ocr …)
```

### 3.2 Dependency rules (enforced in code review and, later, with a Gradle check)

- `feature:*` → may depend on `core:ui`, `core:domain`, `core:model`, `core:common`. **Never on another feature** and never directly on `core:data`/`core:pdf`.
- `core:data` and `core:pdf` **implement** interfaces from `core:domain`. Hilt binds them in `app`.
- `core:domain` and `core:model` are pure Kotlin (no Android imports), so they're fast to unit-test.
- Navigation between features goes through route contracts declared in each feature's `api` package and assembled in `app`.

### 3.3 Layer pattern inside a feature

```
Screen (Composable, stateless)  ←  UiState (immutable data class)
        │ events                         ▲
        ▼                                │ StateFlow
ViewModel  ── calls ──▶  UseCase ── calls ──▶  Repository (interface)
   │ one-off effects (navigate, snackbar) via Channel → collected once
```

- `UiState` is one immutable data class per screen; the screen renders it and sends events back. No logic in composables.
- ViewModels never touch `Context`, files, PdfBox or `Dispatchers` directly; they use use cases and the injected `DispatcherProvider`.
- All PDF and file work runs on the IO dispatcher **inside repositories**.
- Pass **URIs / file references between screens and tools, never bytes or Bitmaps.**

---

## 4. Error-handling standard (built in P2.2, used everywhere)

### 4.1 Types

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    val code: ErrorCode            // E01…E99, shown small to the user for support
    val cause: Throwable?          // for logs/crash reports only, never shown
    // examples:
    data class FileNotFound(...)       : AppError   // moved or deleted
    data class PermissionLost(...)     : AppError   // persisted URI permission revoked
    data class Corrupt(...)            : AppError
    data class PasswordRequired(...)   : AppError
    data class WrongPassword(...)      : AppError
    data class OutOfMemory(...)        : AppError
    data class StorageFull(...)        : AppError
    data class Unsupported(val reason: UnsupportedReason) : AppError  // XFA, signed-and-locked, etc.
    data class FeatureUnavailable(...) : AppError   // e.g. scanner without Play services
    data class Network(...)            : AppError   // model downloads, billing
    data class Unknown(...)            : AppError
}
```

### 4.2 Rules

1. **Repositories never throw across a layer boundary.** They wrap work in one helper, e.g. `pdfCatching { … }`, which maps `IOException`, `FileNotFoundException`, `SecurityException`, `InvalidPasswordException`, `OutOfMemoryError`, `ENOSPC`, PdfBox parse errors and so on to `AppError`.
2. **`CancellationException` is always rethrown**, never turned into an error.
3. **One mapper** turns `AppError` into a `UiMessage(title, body, primaryAction, secondaryAction, code)` using string resources. Actions are typed: `Retry`, `ChooseAnotherFile`, `EnterPassword`, `OpenSettings`, `FreeUpSpace`, `Report`.
4. Messages are plain language and say what the user can do next. Example (E05, storage full): *"Not enough space to save. Free up about 40 MB and try again."* — never *"IOException: ENOSPC"*.
5. **Where errors appear:** whole-screen failures → `ErrorView`; failed actions on a working screen → snackbar with action; destructive or blocking choices → `AppDialog`. One component each, from `core:ui`.
6. **Report** prepares app version, device model, Android version, error code and a sanitized stack trace. **Never the file, file name or password.**
7. Usage events may include catalogue error codes when analytics is enabled. Crashlytics setup is tracked in P19.4.
8. The rev 1 catalogue **E01–E10 is kept** and extended in ranges: E01–E19 file & storage, E20–E39 PDF content, E40–E59 tools, E60–E69 scanner/OCR/ML, E70–E79 billing, E80–E89 security/vault, E90–E99 unknown/internal.

---

## 5. Engineering phases (0–4)

### Phase 0 — Decisions & architecture blueprint (no code)

Write the answers into `docs/decisions/` as short ADRs (Architecture Decision Records), one page each.

- **P0.1 Name & package.** Confirm *Paperloom* and `com.paperloom.pdf` vs `app.paperloom.pdf`. The package can never change after publishing.
- **P0.2 File-access strategy** (most important decision). **Decided: A with B as fallback** (ADR-002). Options were:
  - **A. All files access** (`MANAGE_EXTERNAL_STORAGE`): Files screen shows every PDF on the phone, like most popular PDF apps. Requires a Play Console permission declaration (document-management use); approval is likely but not guaranteed, and you need a fallback.
  - **B. No broad permission:** library = files the user opened, shared to the app, scanned, created, or in folders they granted via the system folder picker. Simpler approval, weaker "find every PDF" experience.
  - Recommended: **A with B as the built-in fallback** (if the user refuses, or Play rejects, the app still fully works).
- **P0.3 Min SDK.** Decided: **28** (Android 9), as already set in the project; compile/target SDK 37. See ADR-003.
- **P0.4 Rendering engine.** Platform `PdfRenderer` (rev 1) vs `androidx.pdf` vs a PDFium binding. Write down the choice and the limits (form-field and annotation rendering differ between engines and Android versions).
- **P0.5 Error catalogue.** Fill section 4.2 rule 8 with every code and its message.
- **P0.6 Privacy stance.** Files never leave the device. List every SDK that sends data (crash reporting, ML Kit, billing, ads) for the Data safety form.
- **P0.7 Analytics events.** Short list, no personal data: `tool_started`, `tool_succeeded`, `tool_failed(code)`, `paywall_shown`, `purchase_completed`.
- **P0.8 Repo setup.** Git repo, `CLAUDE.md` (rules + module map + component names), `PROGRESS.md`, this plan in `docs/`.

**Done when:** all ADRs written and agreed; `CLAUDE.md` and `PROGRESS.md` pushed.

### Phase 1 — Project skeleton, build & CI

- **P1.1 Project & modules.** Compose project, all `core:*` modules from 3.1 (empty), `build-logic` convention plugins, version catalog.
- **P1.2 Dependencies.** Compose BOM + Material 3, Navigation Compose (type-safe routes), Hilt, Coroutines/Flow, Room, DataStore, Coil, WorkManager, PdfBox-Android, ML Kit (document scanner, text recognition), oss-licenses plugin, Timber and LeakCanary (debug).
- **P1.3 Build variants.** `debug` (applicationIdSuffix `.debug`, so it installs next to the store app), `release` (R8 on, PdfBox keep rules). Signing config read from local properties, never committed.
- **P1.4 Code quality.** ktlint/Spotless + Detekt + Android Lint with a baseline; fail CI on new issues.
- **P1.5 CI (GitHub Actions).** On every push: lint, unit tests, assemble debug **and release**. Cache Gradle.
- **P1.6 Debug safety nets.** StrictMode (disk/network on main thread → log in debug), LeakCanary, a debug menu entry for the component gallery.
- **P1.7 Logging.** `Logger` facade over Timber with a redaction rule: file names, URIs and passwords are never logged in release.

**Done when:** empty app with four placeholder tabs runs; release build installs and launches; CI is green on a PR.

### Phase 2 — Architecture contracts & error handling

- **P2.1 Core types.** `AppResult`, `DispatcherProvider` (+ test version), `UiText` (string resource or raw), base patterns for `UiState` / events / one-off effects. Document the pattern in `CLAUDE.md` with one tiny example.
- **P2.2 Error framework.** `AppError`, `ErrorCode`, `pdfCatching {}` exception mapper, `AppError → UiMessage` mapper, all catalogue strings in `strings.xml`. Unit-test every exception → code mapping.
- **P2.3 Navigation contracts.** Typed routes per feature, back-stack rules (system back closes sheets/dialogs first), deep-link entry for "open PDF".
- **P2.4 Test infrastructure.** `core:testing` with fakes for every repository interface, coroutine test rule, Robolectric setup, screenshot testing (Roborazzi or Paparazzi).
- **P2.5 Golden PDF corpus.** `core:testing/src/main/assets/corpus/`: simple text PDF, 300-page PDF, scanned (image-only), encrypted (AES-256 and RC4), rotated pages, cropped pages, AcroForm, XFA form, WhatsApp-forwarded PDF, government form, Hindi-text PDF, corrupt/truncated file, 0-byte file. Only use files you are allowed to redistribute; generate the rest.

**Done when:** a sample "error demo" screen shows each error type with the right message and action; mapper tests pass in CI.

### Phase 3 — Design system & component gallery

- **P3.1 Tokens.** Colours from the canvas (indigo #4F46E5, violet #7C3AED, coral #F43F5E, ink #0E0E16, muted #5B5B6E, background #F7F7FB), gradients (brand, indigo, per tool category, mesh hero), Inter + Space Grotesk bundled in `res/font`, type scale, spacing 4/8/12/16/24/32, radii 8/12/16/28. Light **and** dark schemes.
- **P3.1b Motion & interaction system** (see ADR-009). Built before any component, so every component uses it:
  - Motion tokens: durations (short 120 / medium 240 / long 400 ms), easings, spring specs; respects the system "Remove animations" setting.
  - `debouncedClickable` / `rememberDebouncedOnClick` (default 500 ms) — **every** clickable component uses it, so double taps never open two screens or start two jobs.
  - `Modifier.pressScale()` — press-down scale (≈0.96) with spring release; used by buttons, tiles, cards.
  - `AnimatedMeshGradient` — animated multi-point mesh gradient background (hero headers, paywall, success screen); pauses when off-screen or when animations are disabled; static fallback for low-end devices.
  - `Modifier.shimmer()` for skeletons, `Modifier.shake()` for errors (wrong password, invalid field).
  - Shared enter/exit transitions: screen transitions for NavHost, sheet/dialog transitions, list item appear, `AnimatedCounter` for numbers (sizes, page counts).
  *As built (3E, 2026-12-09, not build-verified):* Directional stack depth, tab rise, reading card crossfade and animated Home sheet blur.
  *As built (3F, 2026-12-09, not build-verified):* Motion-aware scroll edge fades on Home, Files, Tools and Settings.
- **P3.2 Basic components.** `AppTopBar`, `PrimaryButton` (gradient, debounced, press-scale, loading state), `SecondaryButton`, `TextButton`, `IconButton` (debounced), `AppSwitch`, `ChipRow`, `SegmentedControl`, `SliderWithValue`, `PasswordField`, `PageRangeField` (with validation and error text).
- **P3.3 Containers & feedback.** `AppBottomSheet`, `AppDialog`, `AppSnackbar` host, `StickyBottomCta` (with disabled-reason line), `ProgressRing`, `SkeletonLoader`.
- **P3.4 Content components.** `ToolTile`, `FileRow`, `FileCard`, `OptionCard`, `EmptyView`, `ErrorView` (renders a `UiMessage` from P2.2).
- **P3.5 Gallery & tests.** Debug component gallery; screenshot tests for every component in light/dark and font scale 2.0; content descriptions and 48dp targets checked.

**Done when:** gallery matches the canvas on a real phone in both themes; screenshot tests in CI.

### Phase 4 — Data, file & PDF core

- **P4.1 PDF engine.** `PDFBoxResourceLoader.init()` in `Application` (before any PdfBox call); `PdfRepository` interface in `core:domain` with real implementations added per tool; `MemoryUsageSetting.setupTempFileOnly()` as the default for heavy operations.
- **P4.2 Page renderer.** `PageRenderer` returning bitmaps at a requested size; bitmap LRU cache sized from available memory; thumbnail disk cache; encrypted files decrypted to a temp file first.
- **P4.3 Temp files.** `TempFileManager`: per-job folders in cache, cleanup on job end, on app start (stale files), and on low storage.
- **P4.4 File layer.** Implements the P0.2 decision: MediaStore / All files access listing, SAF open & save, persisted URI permissions (and recovery when they're revoked → `PermissionLost`), FileProvider for sharing, copying incoming content URIs to cache when needed.
- **P4.5 Persistence.** Room (recent files, favourites, last page & zoom, saved signatures index, tool history) with migrations tested from version 1; DataStore for settings.
- **P4.6 Page operations engine.** One `PageOps` model (rotate, delete, move, duplicate, insert, extract) applied in a single pass on save. Phases 8, 11 and 16 all reuse it.

**Done when:** unit tests open every corpus file and return the expected page count or the expected `AppError` code; recent files survive app restart.

---

## 6. Feature phases to v1.0 (5–14)

### Phase 4K — Canvas UI kit (shared screen pieces)

Built once in `core:ui`, before any feature screen, from the pieces the canvas repeats. **Extend existing components
first** (e.g. give `ChipRow` the canvas "selected = solid ink" style, restyle `FileRow`); add new ones only where nothing
fits. Each piece: stateless, `Modifier` param, tokens only, debounced clicks + `pressScale`, light/dark `@Preview`,
gallery entry, 48 dp targets, content descriptions.

- **P4K.1 Token check & tool groups.** Compare `PaperloomTheme` with the canvas (`Main`, `Files`, `Tools`, `Paywall`):
  card radius 22, sheet radius 28, tile radii 16–20, borders `#EEEEF4`/`#E8E8F0`, soft shadows, PRO gradient
  (amber `#F59E0B` → coral `#F43F5E`), quick-action gradients (Scan, Images, Merge, Compress), per-group tool tints
  (chip background, icon ink, section bar). Align `ToolCategory` with the canvas groups (Organize · Merge & Split ·
  Security & Optimize · Create & Convert, plus Edit for annotate/sign) and record the mapping for P7.1. Canvas: `Main`, `Files`, `Tools`.
- **P4K.2 App chrome.** `PaperloomBottomBar` (Home · Files · Tools · Settings; active tab = gradient pill + white icon),
  `CreateFab` (gradient rounded square), `ScreenTitleBar` (large Space Grotesk title + up to two outlined icon buttons),
  `SectionHeader` (title + "See all" link, or coloured bar variant). Canvas: `Main`, `Files`, `Tools`, `Settings`.
- **P4K.3 Library pieces.** `PdfThumbnail` (real first-page thumbnail when available, else mini page lines + red "PDF"
  tag), `FileRow`/`FileCard` restyled to the canvas, `FilterChipRow` (selected = ink fill), `QuickActionTile`
  (gradient square + label), `ContinueReadingCard` (mesh hero, title, "Page 14 of 40", progress, Continue button),
  `ProBadge` (small and pill sizes). Canvas: `Main`, `Files`, `FolderDetail`, `MultiSelect`.
- **P4K.4 Sheets, lists & forms.** `SheetQuickActions` (row of pastel tiles: Share, Favourite, Rename, Delete),
  `ActionListRow` (icon + label + optional PRO + chevron), `SettingsRow`/`SettingsGroup` (icon, title, value or switch),
  `SearchField` (rounded, leading icon), `ToolGridCard` (category section with 4-column tool tiles), `StepHeader`
  for tool screens if the tool screens share one. Canvas: `Files`, `Tools`, `Settings`, `Merge`, `Compress`, `Protect`.
- **P4K.5 Gallery & app shell.** All pieces in the debug component gallery; the app's NavHost uses `PaperloomBottomBar`
  for the four top-level tabs (placeholder content stays until each phase fills it).

**Done when:** the gallery shows every piece in light and dark next to the canvas screenshots and they match; the app shell
shows the canvas bottom bar. ✅ **Done 3 Dec 2026.**

**As built (use these names in later steps; all in `core:ui/component`, previews + gallery entries):**
- Chrome: `PaperloomBottomBar` + `BottomBarItem`, `CreateFab`, `ScreenTitleBar` (tab-screen large title + actions),
  `SectionHeader` (plain "See all" or coloured-bar look), `AppIconButton(style = IconButtonStyle.Outlined)`.
- Library: `PdfThumbnail` (public; replaces the old internal thumbnail), `FileRow` (canvas restyle + `selectionMode`),
  `FileCard`, `FolderRow`, `ChipRow` (restyled: selected = ink; no separate FilterChipRow), `QuickActionTile`,
  `ContinueReadingCard`, `ProBadge` + `ProBadgeStyle`, `ProUpgradeButton`.
- Sheets, lists, tools: `SheetQuickActions` + `SheetQuickAction`, `ActionListRow`, `SettingsGroup` (has `contentPadding`)
  + `SettingsRow`, `SearchField`, `ToolGridCard` + `ToolGridItem`, `ToolScreenHeader` (the planned "StepHeader"),
  `SelectedFileCard`.
- Added later: `FileNameDialog` (P5.3; file-name field dialog on the `AppDialog` card, reused by viewer rename and
  "Save as"); sizes `sheetThumbnailWidth/Height` (P5.2); `core:ui/text/FileDetailsText` ("2.4 MB · Today" line for
  file rows outside Files) and sizes `headerLogo`, `chipDot`, `homeGlow` (P5.4); `PdfPageImage` + `PrefetchImages` (P6.1;
  full page with shimmer and zoom detail overlay) and the viewer sizes `viewerTopBar`, `viewerDock`, `viewerDockPill*`,
  `pageIndicatorHeight`, `fastScrollThumb*` (P6.1); sizes `passwordBadge`, `passwordBadgeIcon` (P6.3); `PdfPageImage`
  "couldn't show this page · tap to try again" state and `core:ui/error/shareErrorReport` (code-only report for the
  Report action, any screen) (P6.6); `ViewerThumbnails` (P6.4; 3-column page grid overlay with current page outlined and
  organize pill) and sizes `thumbnailsOrganizePillHeight`, `thumbnailsOrganizePillHorizontalPadding`,
  `thumbnailsCurrentBorder`, `thumbnailsCurrentOffset` (P6.4); colours `searchHighlight`, `searchHighlightCurrent`,
  `searchHighlightOutline` and sizes `searchResultsMaxHeight`, `searchCurrentOutline` (P6.5; the search bar, sheet and
  highlights themselves are viewer-only, in `feature:viewer`); `PickerFileRow` (P7.3; picker row with order badge and
  disabled reason) and sizes `pickerOrderBadge`, `pickerRowHeight`; `ToolScaffold` + `ToolCta` + `SelectedFileInfo`
  (P7.4); `gradient` parameter on `PrimaryButton` / `StickyBottomCta` (P7.4); `tool/ToolUi.kt` names, icons and
  colours for the tool registry (P7.1).
- Tokens added: colours (`outlineSubtle`, `divider`, `contentSubtle`, `primaryStrong`, `heroBase`, `pdfBadge`, PRO and
  page colours), gradients (`pro`, `brandVivid`, `quickActions`, `categoryTints`, `folder`, `neutral`), `PaperloomTheme.tones`,
  `PaperloomTheme.textStyles`, named radii (`tile`, `card`, `hero`, `button`, `iconButton`, `pill`) and canvas sizes.
  `ToolCategory` = canvas groups (Organize, MergeSplit, SecurityOptimize, CreateConvert, Edit); tool→group mapping in its KDoc.
- Deliberately left for their feature steps: Protect's dark hero header and warning card (P9.2), per-tool gradient CTA on
  `PrimaryButton`/`StickyBottomCta` (P7.4), Compress-style option cards (`OptionCard` restyle, P9.1), Home's greeting
  header (P5.4, single screen).

### Phase 5 — Library

Screens (5): Home, Files + file actions sheet, Rename dialog, Delete dialog, Empty state.

- **P5.1 Files screen.** Library list from P4.4, cached first-page thumbnails, filter chips (All, Favourites, Scans, Downloads, WhatsApp), list/grid toggle, pull to refresh, skeleton loading, empty and permission states. *Canvas:* `Files` (list part), `EmptyState` *Kit:* `ScreenTitleBar` + outlined `AppIconButton`s, `ChipRow`, `FileRow`/`FileCard`, `FolderRow`, `SkeletonLoader`, `EmptyView`
- **P5.2 File actions sheet.** Header, quick row (Share, Favourite, Rename, Delete), tool rows (Annotate, Protect, Compress show "coming soon" until built), Share and Print working. *Canvas:* `Files` (actions sheet) *Kit:* `AppBottomSheet`, `PdfThumbnail`, `SheetQuickActions`, `ActionListRow` (+ soft `ProBadge`)
- **P5.3 Rename & Delete.** Name validation (illegal characters, duplicates, length). Delete with Undo snackbar (5 s). **See section 9.2** for how this works on files the app doesn't own. *Canvas:* `RenameDialog`, `DeleteDialog` *Kit:* `AppDialog`, `AppSnackbarHost`, `FileNameValidator` (core:common)
- **P5.4 Home.** Continue-reading card (last page from Room), quick actions, recent files, popular tools grid (reads the tool registry once Phase 7 exists; static list until then), FAB opening a Create-sheet placeholder. *Canvas:* `Main` (dark: `HomeDark`) *Kit:* `ContinueReadingCard`, `QuickActionTile`, `SectionHeader`, `SettingsGroup(contentPadding = 0.dp)` + `FileRow`, `CreateFab`, `ProUpgradeButton`
  *As built:* module `feature:home`. Recent = last opened files (Room); until the viewer records any, the newest PDFs on
  the phone. Popular tools = the canvas chip row (Sign, Protect, Split, OCR, Rotate), static until P7.1.
  *As built (5D, 2026-12-09, not build-verified):* First-use reading hero, more Home shortcuts, and 5 dp Create PDF backdrop blur.

**Done when:** a WhatsApp PDF and a Downloads PDF both appear in Files (or, under strategy B, appear after being opened once); rename, delete and undo work; list scrolls smoothly with 500 files.

### Phase 6 — Viewer

Screens (5): PDF Viewer, Password dialog, Thumbnails, Search in document, Error state.

- **P6.1 Viewer core.** Pages in a `LazyColumn`, pinch zoom and double-tap, page indicator, fast-scroll handle, remember last page and zoom, immersive bars that hide on tap, renders only visible pages ± 2. *Canvas:* `Viewer`
  *As built:* module `feature:viewer` (`ViewerRoute(documentUri)`, `viewerScreen` / `navigateToViewer`). Rendering
  bridge: `ViewerRepository` (core:domain) → `SessionViewerRepository` over a ref-counted `RenderSessionCache` (core:pdf,
  one open `PdfRenderer` session per document); page bitmaps via `PdfPageRequest` (core:model) → Coil `PdfPageFetcher`
  (`:app`) on that session. Zoom = `graphicsLayer` scale of the whole list + sideways offset; vertical stays list
  scrolling. The viewer records recents (with page count) and saves page + zoom. Bottom bar hidden on the viewer; tab
  screens now apply the Scaffold padding themselves.
- **P6.2 Open from other apps.** Intent filters for `application/pdf` (`ACTION_VIEW`, `ACTION_SEND`); Back returns to the calling app. *Canvas:* — (no screen; lands in `Viewer`)
  *As built:* `AndroidManifest.xml` intent filters on `MainActivity` for `ACTION_VIEW` (`content://`, `file://`, mimeType `application/pdf`) and `ACTION_SEND` (`application/pdf`). `ExternalOpenParser` parses intents via `IntentCompat.getParcelableExtra`. `ExternalOpenViewModel` handles document requests and requests persistable read access via `FileRepository.keepAccess` off the main thread. `MainActivity` parses intents in `onCreate` (`savedInstanceState == null`) and `onNewIntent`. `PaperloomApp` and `PaperloomNavHost` navigate to the viewer and override Back (top-bar arrow and system `BackHandler`) when opened externally to finish the activity (`finish()`) instead of returning to Home.
- **P6.3 Password dialog.** Detect encryption, decrypt to temp file, render; wrong-password shake + message; temp file deleted on close. "Remember for this file" stores the password encrypted with a Keystore key (Tink), opt-in. *Canvas:* `Password`
  *As built:* `ViewerRepository.open(document, password)` → `RenderSessionCache.hold(…, password)` (PdfBox decrypts to a
  temp copy; password sessions are closed as soon as they're idle, so the copy is deleted when the viewer closes).
  `feature:viewer` `DocumentUnlocker` tries the known, then the remembered password; `ViewerPasswordDialog` (kit
  `PasswordField`, E22 + shake, opt-in remember). `RememberedPasswordRepository` (core:domain) →
  `TinkRememberedPasswordRepository` (core:data: Keystore-held Tink AES-256-GCM key, own DataStore, SHA-256 URI keys).
- **P6.4 Thumbnails.** Page grid, current page outlined, tap to jump. *Canvas:* `Thumbnails`
  *As built:* `ViewerThumbnails.kt` (3-column page grid with current page outlined, tap to jump), `showThumbnails`,
  `jumpToPage`, `OpenThumbnails`, `ThumbnailsClosed`, `PageJumpRequested`, `JumpHandled`. Opened from dock Pages or the
  page pill; system Back closes the grid first.
- **P6.5 Search in document.** Text positions → page coordinates (rotation and crop box aware), highlights with current match emphasised, "2 of 6" counter, results sheet; image-only PDFs show the "Run OCR" prompt (wired in Phase 15). *Canvas:* `ViewerSearch`
  *As built:* `DocumentSearchRepository` (core:domain) → `PdfBoxDocumentSearchRepository` (core:pdf, PdfBox
  `PDFTextStripper` subclass recording glyph boxes normalised to the rotated crop box; keeps the last document's page
  text; progress `Flow`; 1000-match cap). Viewer: `DocumentSearcher` owns `SearchUiState` (300 ms typing pause),
  `ViewerSearch.kt` search bar + non-modal results sheet, `SearchHighlights.kt` overlay in the zoom layer. Scanned PDFs
  show the E26 message with "Run OCR" (snackbar "comes in a later update" until Phase 15). Build-verified 2026-12-03.
- **P6.6 Error states.** Corrupt, moved/deleted, permission lost, out of memory, unsupported — all through `ErrorView` with actions. *Canvas:* `ErrorState`
  *As built:* open failures → kit `ErrorView` with catalogue actions (Retry reloads, Enter password, Report →
  `shareErrorReport` share sheet with code, app version, device and Android only; others leave the viewer). A page that
  fails to render shows a tap-to-retry state inside `PdfPageImage`. Canvas extras (illustration, "Things to try") not
  built; see PROGRESS.md.

**Done when:** a 300-page PDF shows page 1 in under 1 s and scrolls smoothly on a mid-range phone; WhatsApp → open lands in the viewer; every corrupt-corpus file shows a friendly error, never a crash. → **Start an internal test track now** so real phones test the reader early.

### Phase 7 — Four-step tool framework

Screens (5): Tools hub, File picker, Processing, Result, Save as sheet.

**Sessions and owners (decided 2026-12-03).** Agent steps follow `docs/AGENT_MODE_RULES.md`; Claude reviews every agent
diff before the owner commits.
- **7A — Claude Code:** P7.1 + P7.3 + P7.4 (registry, file picker, ToolScaffold: the front of every tool).
- **7B — Claude Code:** P7.5 + P7.8 + a dummy "Copy PDF" tool (worker, failure path, one real tool end to end).
- **7C-1 — Android Studio agent:** P7.2 Tools hub (canvas spec `docs/canvas/Tools.md`).
- **7C-2 — Claude Code** (owner's decision 2026-12-03; was planned for the Android Studio agent): P7.6 Result + P7.7
  Save as sheet (canvas screens `Result`, `SaveAs`; no separate spec files were written).
- **7D — Claude Code (short):** review the agent diffs, then the Phase 7 "Done when" check ("Continue with" end to end).

- **P7.1 Tool registry.** *Owner: Claude Code (7A).* `Tool` (id, name, icon, category gradient, min/max files, accepted file states, isPro, status) and a registry of all 60+ tools; unbuilt tools show "coming soon". *Canvas:* — (data; tool names/icons/groups from `Tools`)
  *As built:* `core:model/tool/`: `Tool` (id, group, min/max files, `AcceptedFiles` Any / EncryptedOnly / NotEncrypted,
  isPro, `ToolStatus` Built / ComingSoon, English keywords; `rejectionFor(FileState)`), `ToolId` enum with stable keys
  (= `ToolUsage.toolId`), `ToolGroup` (Organize, MergeSplit, SecurityOptimize, CreateConvert, Edit) and `ToolRegistry`
  (38 tools from Phases 8–18 + canvas, all ComingSoon until built; `all`, `inGroup`, `search`, `recentlyUsed`, `find`,
  `popular`). Looks in `core:ui/tool/ToolUi.kt`: `ToolGroup.category` → `ToolCategory`, `ToolId.labelRes/iconRes`
  (`ic_tool_*`), `ToolGroup.labelRes/gradient`, `FileRejection.labelRes`; strings `strings_tools.xml`. Home's
  `HomeTool` got a `toolId`.
- **P7.2 Tools hub.** *Owner: Android Studio agent (7C-1).* Search, category chips, sections, "recently used", PRO badges from the registry. *Canvas:* `Tools` *Kit:* `ScreenTitleBar`, `SearchField`, `ChipRow`, `ToolGridCard`
  *As built:* `feature:tools/hub/`: `ToolsHubRoute`, `ToolsHubScreen`, `ToolsHubViewModel` (+ `computeToolsHubUiState` pure helper); `SearchField` (keywords + localized names), `ChipRow` (All + 5 groups), `ToolGridCard` (4 columns per group; Recently used tiles keep group colours via `ToolGridItem.category`); unavailable tools show `tool_coming_soon_message` snackbar; available tools open via `navigateToToolPicker` callback.
- **P7.3 File picker.** *Owner: Claude Code (7A).* Driven by the tool's rules: single-select opens the tool; multi-select shows order badges and "Next · 3 selected"; tabs Recent / All PDFs / Browse; disabled rows explain why (e.g. "Not password-protected"). *Canvas:* `FilePicker` *Kit:* `FileRow` (`selectionMode`), `FolderRow`, `ChipRow`/`SegmentedControl` for tabs
  *As built:* new module `feature:tools`: `ToolPickerRoute(toolKey, preselectedUris)`, `FilePickerViewModel` (+
  `PickerListing` pure helpers, `FileEligibility` = cached `PdfRepository.inspect` checks for tools with file rules),
  `FilePickerScreen` (✕ + title, `SegmentedControl` tabs, crossfaded list). Rows use new kit `PickerFileRow` (gradient
  order badge / empty ring, disabled reason) instead of `FileRow`. Browse = folders from the library listing + "Phone
  storage & other apps" (system picker, `keepAccess`). Debug Settings tab: "Try file picker: Merge / Compress / Unlock" (removed in 7D; the Tools hub opens tools).
- **P7.4 ToolScaffold.** *Owner: Claude Code (7A).* Shared configure layout: top bar, selected-file header with Change, options area, `StickyBottomCta` with disabled reason; validation errors inline. *Canvas:* configure layout shared by `Merge`, `Compress`, `Protect` *Kit:* `ToolScreenHeader` (glow = tool group gradient), `SelectedFileCard`, `SettingsGroup` + `AppSwitch`, `StickyBottomCta`
  *As built:* `core:ui/component/ToolScaffold` (+ `ToolCta`, `SelectedFileInfo`): edge to edge, header glow + CTA in
  the group gradient (`PrimaryButton`/`StickyBottomCta` gained `gradient`), Change, options slot (`scrollable = false`
  for tools with their own lazy list), inline validation line that shakes. `feature:tools` generic configure screen
  (`ToolConfigureRoute(toolKey, documentUris)`) for option-less tools; `:app` chains picker → configure, "Change" →
  `returnToToolPicker`, `onStart` = P7.5 hook. Bottom bar now shows on the four tab roots only.
- **P7.5 Processing.** *Owner: Claude Code (7B).* `ToolWorker` (WorkManager, expedited/foreground with the correct foreground-service type, see 9.3), progress text ("Compressing page 7 of 24"), cancel with confirmation, notification in background, partial output deleted on cancel/failure, survives process death. *Canvas:* `Processing`
  *As built:* `core:domain/tool/`: `ToolJobRepository` (start/observe/cancel, `ToolJobState`), `ToolProcessor` (one per
  tool, Hilt `@IntoSet`); `core:model/tool/ToolProgress` (`ToolStep` Reading/Processing/Saving). `core:work`:
  `ToolWorker` (@HiltWorker, expedited, `dataSync` foreground service, temp job ended in `finally`, E44 after 3
  interrupted attempts), `ToolJobReporter` + `ToolNotifications` (progress + Cancel; "finished" only when the app isn't
  visible; tool history), `ToolOutputStore` (`filesDir/outputs/tool-results/<job>/`, 7-day expiry),
  `WorkManagerToolJobRepository`, dev `CopyPdfProcessor`. `PaperloomApplication` is a `Configuration.Provider` with
  `HiltWorkerFactory`. `feature:tools` `ToolProcessingRoute` + `ProcessingViewModel` (job id in saved state) +
  `ProcessingScreen`. Dev tools `ToolId.CopyPdf` / `CopyPdfFails` live in `ToolRegistry.devTools` (not in the hub),
  opened from the debug menu. Step texts shared in `ToolUi.kt` (`stepText`).
- **P7.6 Result.** *Owner: Claude Code (7C-2; was Android Studio agent until 2026-12-03).* Success animation, output card with inline rename, Open/Share, Save to/Print/Delete, "Continue with" chips, multi-file results. *Canvas:* `Result`
  *As built:* `feature:tools/result/`: `ToolResultRoute(toolKey, inputUris, outputUris)`, `ResultViewModel`,
  `ResultScreen` / `ResultContent` + `ResultCards.kt` + previews. Processing `onFinished(tool, inputs, outputs)` →
  `:app` `popToolFlow()` + `navigateToToolResult` (replaces the viewer stand-in). Animated success glow
  (`AnimatedMeshGradient` with `gradients.successGlow`), tick badge with a spring pop (none with reduced motion),
  "Done!", size line + "% smaller" pill for one-in one-out runs, "N files ready" + one card per output for multi-file
  runs. Card: name, "pages · location", Rename (kit `FileNameDialog`), Open (viewer) / Share, Save to / Print / Delete
  (confirmation; deletes the working copy and a copy saved to a new place, never the original). "Continue with":
  Protect, Fill & sign, Page numbers, Merge, Compress minus the current tool, max 4; multi-select tools only after a
  multi-output run; Copy PDF first after a dev tool; `:app` opens the picker (multi-select, files preselected) or
  configure. Unbuilt tools → "comes in a later update" snackbar. Shared `core:ui/system/` `sharePdf` / `printPdf` /
  `PdfPrintAdapter` (moved from `feature:files`). Canvas "Compare" not built (not in this plan).
- **P7.7 Save as sheet.** *Owner: Claude Code (7C-2; was Android Studio agent until 2026-12-03).* `{name}_{tool}` default, folder row, new copy vs replace original, conflict fixes (Keep both / Replace). *Canvas:* `SaveAs`
  *As built:* `feature:tools/saveas/`: `SaveAsSheet` (kit `AppBottomSheet`) + `SaveAsSheetContent` +
  `SaveAsViewModel` (own ViewModel, reset per opening). New copy / Replace original (`SegmentedControl`, only for
  one-in one-out runs on a `content://` input); name field = new kit `FileNameField` (default = the output's own name,
  which tools build as `{name}_{tool}`); conflict = new `FileRepository.findInDownloads` (`DownloadsWriter.find`) →
  "A file with this name already exists" + Keep both (Downloads picks "name (1).pdf") / Replace (overwrite); folder
  row "Save to · Download/Paperloom" opens the system "Save to…" picker (`CreateDocument`). Writes through
  `FileRepository.saveCopy`; errors under the field with shake; Android 9 asks for `WRITE_EXTERNAL_STORAGE` first.
  Saves go to `Download/Paperloom` (existing `DownloadsWriter`), not the canvas's "Documents/[App Name]".
- **P7.8 Failure path.** *Owner: Claude Code (7B).* Tool failures render the catalogue message + Retry / Report. *Canvas:* `ErrorState` (tool variant)
  *As built:* the Processing screen's failed phase: kit `ErrorView` (title, body, code, catalogue actions) on the
  background with ✕, shakes on arrival; Retry queues a new job, Report shares the code-only report
  (`shareErrorReport`), Choose another file / Open again go back to the picker. Errors cross WorkManager as codes only
  (`ToolWorkData`).

**Done when:** a dummy "Copy PDF" tool passes all four steps; leaving the app mid-job still finishes with a notification; cancel leaves no partial file; "Continue with" passes the output to the next tool.
*Checked 2026-12-03 (7D):* all four passed on the owner's phone (7B test plan steps 1–3, 7C-2 test plan step 8); the
debug "Try file picker" shortcuts are gone. Phase 7 is done once the 7D build passes.
*As built:* the 7D build passed; Phase 7 is done (owner, build-verified and phone-tested by 2026-12-04).

### Phase 8 — Tools A: page structure

Screens (4): Merge, Page organizer, Split, Extract pages. All use `PageOps` (P4.6).

**Sessions and owners (decided 2026-12-03; revised the same day: the owner wants Claude Code to build all of Phase 8,
no Android Studio agent steps).** Run in order; screens read the canvas directly, so no `docs/canvas/*.md` specs.
- **8A — Claude Code:** P8.1 Merge + Phase 8 groundwork: new module `feature:tools-pages` (settings, build file, `:app`
  dependency, `:app` routes a tool's own configure screen by `ToolId`); tool options carried through `ToolJobRequest` →
  `ToolWorker` → `ToolProcessor`; processors for Merge (temp-file memory mode), Split (separate files / ZIP) and Extract
  on `PageOps`; the Merge screen (the pattern for the rest).
- **8B — Claude Code:** P8.4 Extract pages + P8.3 Split (screens on the 8A processors; Extract's page grid is reused by
  Split's preview and later by the organizer).
- **8C — Claude Code:** P8.2 Page organizer, then the Phase 8 "Done when" check.

- **P8.1 Merge.** *Owner: Claude Code (8A).* Reorderable list, per-file page ranges, bookmark per file, blank page between, make A4, size summary; temp-file memory mode. *Canvas:* `Merge`
  *As built (8A, with the Phase 8 groundwork):* new module `feature:tools-pages` (`MergeRoute`, `navigateToPagesTool`,
  `popPagesToolFlow`, `mergeScreen`; `:app` `openConfigure` picks a tool's own screen by `ToolId`, else the generic
  one). `core:model` `tool/ToolOptions` (None / Merge / Split / Extract, encoded to one string with
  kotlinx-serialization) → `ToolProcessingRoute.options` → `ToolJobRequest.options` → `ToolWorkData` →
  `ToolRunInput.options`. `core:pdf` `tools/`: `MergeProcessor` (per-file page selection, `PDFMergerUtility` into a
  temp-file-backed document, blank page between, `A4Fitter`, one bookmark per file), `SplitProcessor` (ranges / every
  N / single pages / by size; PDFs or one ZIP), `ExtractProcessor` (one PDF or one per page), shared `ToolDocuments`
  (owner-password-only files decrypted into the job folder; E25 if assembly is forbidden; E21 if a password is
  needed) and `PageSubsetWriter`; bound in `di/PageToolsModule`. Merge screen on `ToolScaffold`: drag-handle reorder
  (+ TalkBack Move up/down), number badges in the group gradient, range chip, ✕, page picker sheet
  (`PageRangeField`), three switches, "3 files · 36 pages · about 7.1 MB", "Merge 3 files". Merge is Built in the
  registry; Split / Extract processors are bound but their tools stay "coming soon" until 8B.
- **P8.2 Page organizer.** *Owner: Claude Code (8C).* Grid select, drag to reorder, rotate, delete, duplicate, extract, reverse, odd/even, Undo/Redo; operations kept in memory and applied once on Save. *Canvas:* `Organize`
  *As built (8C, build-verified and run on a phone 2026-12-04):* `OrganizeRoute` → `OrganizeScreen` (own compact layout
  from the canvas: title row with Undo / Redo / gradient Save, white selection card with count circle and All / Odd /
  Even / Clear, 3-column grid of kit `SelectablePageTile` (new `rotation` parameter), dark floating dock Rotate ·
  Duplicate · Extract · Delete · More (Rotate left, Turn upside down, Reverse page order)). Ops are `PageOp`s kept in
  memory (`OrganizeEngine` replays them through `PagePlanner` with stable keys; Undo / Redo; one drag = one `Move`;
  long press lifts, edge auto-scroll; TalkBack Move earlier / later); "Discard changes?" on back. Save sends
  `ToolOptions.Organize` (page order as `OrganizePages` text) → `core:pdf` `OrganizeProcessor` → `PageOpsRepository`
  writes `<name>_organized.pdf` once. Organize is Built in the registry. Redo next to Undo and no drop-marker bar are
  the differences from the canvas. Phase 8 "Done when" steps are in the 8C `PROGRESS.md` entry (passed on the owner's
  phone 2026-12-04; corpus tests not written, owner rule).
- **P8.3 Split.** *Owner: Claude Code (8B).* Ranges, every N pages, single pages, by size; cut-mark preview strip; output naming; separate files or ZIP. *Canvas:* `Split`
  *As built (8B, build-verified and run on a phone 2026-12-04):* `SplitRoute` → `SplitScreen` on `ToolScaffold` with
  `ToolOptions.Split` to the 8A `SplitProcessor`. 2 × 2 mode tiles (group gradient when selected); preview strip of
  every page framed in its part's colour with gradient cut marks; "By ranges" is kept as cuts (parts always cover the
  file): tap between pages to cut, "+ Add range" halves the longest part, ✕ joins parts; "Pages per file" slider;
  size chips 1 / 2 / 5 / 10 MB (estimate like the processor); helper card; Separate PDFs / One ZIP; naming line
  "Named X_part1.pdf, part2…" / "Saved as X_split.zip"; CTA "Split into 3 files". Result handles the ZIP output
  (Share / Delete only, no "Continue with"); saving a ZIP to Downloads is not built yet.
- **P8.4 Extract pages.** *Owner: Claude Code (8B).* Grid selection synced with range field ("1–3, 7"); one PDF or one per page. *Canvas:* `Extract`
  *As built (8B, build-verified and run on a phone 2026-12-04):* `ExtractRoute` → `ExtractScreen` on `ToolScaffold`
  (`scrollable = false`) with `ToolOptions.Extract` to the 8A `ExtractProcessor`. Quick chips All / Odd / Even /
  Clear; 4-column lazy grid of the new kit `SelectablePageTile` (real page images via `PdfPageRequest`; reused by the
  organizer in 8C); "4 selected"; kit `PageRangeField` synced both ways through `PageRangeParser` /
  the new `PageRangeFormatter` (E43 on Done / Start only); One PDF / One PDF per page; CTA "Extract 4 pages". Shared
  `PagesToolFile` loader; unreadable files show the kit `ErrorView`.

**Done when:** merge of 10 files / 300+ pages doesn't crash; every output opens in Chrome and another PDF app; corpus tests for each tool pass.

### Phase 9 — Tools B: size & security

Screens (3): Compress, Protect, Unlock.

**Session (decided 2026-12-04):** all of Phase 9 in one Claude Code session (9A), in a new module
`feature:tools-security` (named in §3.1), on the Phase 7 framework and the Phase 8 pattern.

- **P9.1 Compress.** Light / Balanced / Extreme with size estimates from sampled images, target-size chips (<1, <2, <5 MB), before → after on Result; **keep the original if output isn't smaller**. *Canvas:* `Compress`
  *As built (9A, build-verified and run on a phone 2026-12-04):* `CompressRoute` → `CompressScreen` on `ToolScaffold`: file card ("24 pages",
  big size), three kit `OptionCard`s (new `value` / `valueLoading`: "~8.4 MB", shimmer while estimating, "Little
  saving"), Balanced "Recommended" by default; "Fit an upload limit" chips Under 1 / 2 / 5 MB (only those below the
  file's size; tap again to clear); "Sizes are estimates" note; CTA "Compress to ~ 8.4 MB" / "Compress to under
  2 MB". Estimates: `core:domain` `CompressRepository` → `core:pdf` `PdfBoxCompressRepository` (4 biggest eligible
  images decoded once, encoded per level). Work: `core:pdf` `CompressProcessor` with `ToolOptions.Compress(level,
  targetBytes)`: images above the level's dpi cap (200 / 150 / 110 dpi of the page's long side) scaled down and
  re-encoded as JPEG (q 85 / 70 / 50; Light only touches images it scales) by `ImageRecompressor`, each shared image
  once; masked, 1-bit, JBIG2 / CCITT / JPX and CMYK images kept; raw content streams deflated; `/Thumb` dropped; a
  target tries stronger profiles (two beyond Extreme) until it fits, keeping the smallest. Output not smaller → E42
  "we kept the original". Result's existing before → after line and "% smaller" pill show the saving.
- **P9.2 Protect.** Password + confirm, strength meter, AES-256 default, warning card, new copy vs replace. *Canvas:* `Protect`
  *As built (9A, build-verified and run on a phone 2026-12-04):* `ProtectRoute` → `ProtectScreen` on `ToolScaffold` (not the canvas's dark hero:
  the shared configure layout P7.4 made for Protect): file card, kit `PasswordField` ×2, 4-segment strength meter
  (`PasswordStrength`: length + variety; minimum 6 characters), "Passwords match" tick / "Passwords don't match",
  amber kit `NoticeCard` (new), Advanced row "AES-256 · no print or copy limits" opening AES-256 / AES-128. Password
  → in-memory `ToolSecretStore` (ADR-010, new), only its handle in `ToolOptions.Protect` → `core:pdf`
  `ProtectProcessor` (standard security, password = open + owner password, no limits). New copy vs replace: the
  Result's Save as sheet (P7.7) already offers Replace original; no switch on this screen.
- **P9.3 Unlock.** Only encrypted files enabled in the picker; removes the password when the user knows it. *Canvas:* `Unlock`
  *As built (9A, build-verified and run on a phone 2026-12-04):* picker rule `EncryptedOnly` (P7.3) unchanged. `UnlockRoute` → `UnlockScreen` on
  `ToolScaffold`: file card "Locked · 1.9 MB" with Change (no thumbnail), "Current password" field, green
  `NoticeCard` "The new copy will open without a password.", CTA "Remove password". The screen learns the lock first
  (open password / limits only → "Owner password" / no password); the typed password is checked with
  `PdfRepository.inspect` before the job (wrong → E22 under the field, shake). `ToolOptions.Unlock` (handle only) →
  `core:pdf` `UnlockProcessor`: owner password removes all security; the open password alone removes it but keeps
  print / copy / edit limits. New copy vs replace as in P9.2.

**Done when:** a 25 MB scanned PDF gets meaningfully smaller and never larger; a protected file asks for its password in Chrome and Adobe Reader.
*Written 2026-12-04 (9A):* phone steps in the 9A `PROGRESS.md` entry; not checked yet (needs the build first).
*As built:* build-verified, and Phase 9 "Done when" passed on the owner's phone 2026-12-04.

### Phase 10 — Tools C: create & scan

Screens (3): Images to PDF, Create sheet, Scan review.

- **P10.1 Images to PDF.** Android Photo Picker (no permission), arrange grid with order badges, crop/rotate per image, page size, margin, quality; downscale huge photos before embedding. *Canvas:* `ImagesToPdf`
  *As built (10A, 2026-12-04, not build-verified):* `feature:tools-create` (new module) `images/ImagesToPdf*`: Photo
  Picker (images only, up to 50, opens on entry), 3-column grid of kit `NumberedImageTile`s with long-press drag (kit
  `ReorderableGrid`), tap → crop / rotate editor (`common/PictureEditDialog`, kit `PhotoView` + `CropFrame`), Page size
  Fit image / A4 / Letter, Margin, Quality, "about N MB" estimate; `ToolOptions.ImagesToPdf` → `core:pdf`
  `ImagePdfProcessor` (region decode + sampling, EXIF, one bitmap at a time, JPEG pages). No "Date taken" sort chip.
  *As built (update):* P10.1–P10.3 build-verified and run on a phone 2026-12-04 (owner).
- **P10.2 Create sheet.** Home FAB sheet: Scan, Images to PDF, Text to PDF (Phase 18, "coming soon"), Blank PDF, Import. *Canvas:* `CreateSheet`
  *As built (10A):* `feature:home` Create sheet rows as on the canvas (gradient square, subtitle, chevron); Text to PDF
  says "later update"; Import = system `OpenDocument` → keep access → viewer. New Blank PDF screen
  (`feature:tools-create` `blank/`: A4 / Letter, Portrait / Landscape, 1–50 pages; `BlankPdfProcessor`). Home quick
  actions, tool chips and the Tools hub open built tools; `:app` `openTool` skips the picker for `minFiles = 0` tools.
- **P10.3 Scan.** ML Kit Document Scanner (full mode, gallery import, page limit), then Scan review: rename, reorder, filters, page size, quality, save to Scans; OCR switch hidden until Phase 15; "Scanner unavailable" fallback without Play services (E6x). *Canvas:* `Scan`
  *As built (10A):* `feature:tools-create` `scan/`: scanner opens on entry (full mode, gallery import, up to 50 pages,
  JPEG), dark Scan review: rename (E06), current page big, thumbnails + "Scan more", filters Original / Auto / B/W /
  Gray / Magic (colour matrices, applied again in the processor), Page size (default Fit image) / Quality, Rotate ·
  Crop · Retake · Reorder · Delete, discard confirmation; Done → `ToolOptions.Scan` → `ImagePdfProcessor`, output
  named after the scan ("Scan_…", what the Files Scans filter looks for), saved through Result / Save as like every
  tool. OCR switch hidden. No Play services → E60 with "Make a PDF from photos" (opens Images to PDF).

**Done when:** scanning 5 pages gives one clean PDF in under 30 s; a 40-photo Images to PDF doesn't run out of memory.
*Written 2026-12-04 (10A):* phone steps in the 10A `PROGRESS.md` entry; not checked yet (needs the build first).
*As built:* build-verified, and Phase 10 "Done when" passed on the owner's phone 2026-12-04.

### Phase 11 — Annotation engine & Annotate

Screens (3): Annotate, Save options, Discard changes.

- **P11.1 CoordinateMapper.** Screen ↔ PDF points handling zoom, scroll, rotation (0/90/180/270) and crop box. **Exhaustive unit tests before anything else.** *Canvas:* —
  *As built (11A, 2026-12-04, build-verified 2026-12-04):* pure Kotlin in `core:model` `geometry/` (not `core:pdf`, so features
  may use it, ADR-005): `PageGeometry` (crop box + `/Rotate`), `PageViewport` (zoom + scroll), `CoordinateMapper`; unit
  tests skipped under the owner's no-tests rule, formulas checked numerically instead.
- **P11.2 Annotation model & undo/redo.** In-memory annotation document, command-based undo/redo, selection model. *Canvas:* —
  *As built (11B, 2026-12-04, build-verified 2026-12-04):* types in `core:model` `annotation/` (sealed `Annotation`, page-space
  shapes, `@Serializable` for the P11.6 draft); editor in `core:domain` `annotation/` (`AnnotationEditor` immutable value:
  commands with apply/revert, 100-step history with saved marker, selection set, hit test, one undo step per gesture).
- **P11.3 Drawing layer.** Canvas over each page: Pen, Highlighter, Eraser, Shapes; colour row, thickness slider; two fingers always pan/zoom. *Canvas:* `Annotate`
  *As built (11C, 2026-12-04, not build-verified):* new module `feature:annotate` (`AnnotateRoute(documentUri,
  passwordId)`), opened from the viewer's dock, the Files actions sheet and the Tools hub (after the picker; Annotate
  is `Built`). Page geometry from the new `core:domain` `PageGeometryRepository` (PdfBox in `core:pdf`, on IO);
  rendering through `ViewerRepository`; a protected file's password from the viewer via `ToolSecretStore` (ADR-010)
  or the remembered one. Pages zoom with the new kit `PageListZoomState`; a `Canvas` per page gets touches in page
  layout pixels (the `graphicsLayer` transform applies to input) and maps them with `CoordinateMapper`; strokes are
  page space, one undo step per gesture (P11.2). Tools in canvas order: Hand, Highlight, Pen, Text*, Shapes
  (rectangle / ellipse / line / arrow chips), Note*, Eraser (wipes ink and shapes); *Text and Note say "later update"
  until P11.4. In memory only: ✕ / back with drawings asks "Discard your annotations?"; the canvas Save pill comes with
  P11.6. Kit: `ChipRow`, `AppIconButton`, `PdfPageImage`, `ErrorView`, `SkeletonLoader`, `AppDialog`; tokens
  `PaperloomTheme.inks`, sizes `annotate*`.
- **P11.4 Text markup & objects.** Highlight / underline / strikethrough snapping to text lines; text box; sticky note; stamp; image; select, move, resize, delete. *Canvas:* `Annotate`
  *As built (11D, 2026-12-05, not build-verified):* Highlight tool chips Marker (P11.3 ink, default) / Highlight /
  Underline / Strikethrough; markup snaps to the page's character boxes (new `core:domain`
  `AnnotationContentRepository`, PdfBox in `core:pdf` reusing the search extractor; `snapToTextLines`). Text tool: tap →
  kit `TextEntryDialog` → text box (slider = font size). Note tool chips: Note, four stamps, Picture (system photo
  picker; picture keeps its shape). Hand = select: tap / long press (multi), drag to move, corner handles to resize, one
  undo step per drag; selection bar Edit / Copy / Delete / Done; colour row recolours the selection. Still in memory.
- **P11.5 Annotation writer.** PdfBox annotations **with appearance streams** so they show in Chrome and Adobe; embedded TTF for non-basic Latin. *Canvas:* —
  *As built (11E, 2026-12-05, not build-verified):* `core:domain` `annotation/AnnotationWriterRepository`
  (`write(AnnotationWriteRequest, output)`: document, password, annotations, stamp labels, `flatten`) implemented in
  `core:pdf` `annotation/write/`. Every kind gets its PDF subtype (Ink, Square, Circle, Line + open arrow, Highlight /
  Underline / StrikeOut with `/QuadPoints`, FreeText, Text, Stamp; pictures = Stamp) and an appearance stream drawn in
  page space with the page → PDF `/Matrix`, copying Annotate's look (`AnnotationLook`); opacity only inside the
  appearance (no `/CA`). Pictures are embedded as JPEG at save (unreadable ones skipped and counted). Fonts: Helvetica
  for WinAnsi text, else embedded subsets of Liberation Sans (in PdfBox-Android) plus `/system/fonts` TrueType
  fallbacks; no shaping (Arabic / Indic conjuncts letter by letter), CJK only if the phone has a TrueType CJK font.
  Encrypted files re-protected like page ops. No UI: the P11.6 save flow calls it, so no phone test until then.
- **P11.6 Save flow.** Save options sheet (overwrite vs copy, flatten), Discard dialog, auto-save draft every 10 s, restore after crash. *Canvas:* `SaveOptions`, `DiscardDialog`
  *As built (11F, 2026-12-05, not build-verified):* Annotate's top bar has the canvas Save pill (coral dot while
  unsaved) → kit sheet "Save changes": overwrite the original or save a copy to `Download/Paperloom` (default
  `<name>_annotated`; Android 9 asks storage permission), flatten switch; `feature:annotate` `AnnotateSaver` chains the
  P11.5 writer → `FileRepository.saveCopy` → `ViewerRepository.refresh` (new; `RenderSessionCache.refresh` reopens a
  held session after an overwrite). Writer `sessionTag` names annotations `paperloom-<tag>-<id>` so saving again
  replaces instead of doubling. ✕ / back with unsaved changes: "Save your changes?" (Save / Discard / Keep editing).
  Draft: `core:model` `AnnotationDraft` + codec, `core:domain` `AnnotationDraftRepository`, `core:data` file store
  (pictures copied); saved every 10 s while unsaved, offered back after a crash, deleted on a normal exit. After a
  save Annotate shows a snackbar (not `Result`). Saved annotations show in Chrome / Adobe; Paperloom's own renderer
  doesn't draw annotations (follow-up).

**Done when:** ink and highlights saved in the app appear in the right place in Chrome on rotated and cropped pages at any zoom; killing the app mid-edit offers restore.

### Phase 12 — Sign, forms & stamping

Screens (5): Fill & Sign (signature pad), Signature placement, Form fill, Watermark, Page numbers.

- **P12.1 Signature pad.** Velocity-based stroke width, ink colours, stored as transparent PNG + vector strokes (app-private storage), saved signatures with a default. *Canvas:* `Sign`
  *As built (12A, 2026-12-05, not build-verified):* new module `feature:sign` (`SignRoute`, no document yet), opened
  from the Tools hub, Home's Sign chip and Result's "Continue with" (Fill & Sign is `Built`; no picker until P12.2).
  The canvas "Your signatures" sheet: saved tiles (default badge, selection border), Manage (tap = make default, ✕ =
  delete with a dialog), Add tile, a paper-white pad with the dotted line and black / blue / red ink dots, Clear and
  "Save signature"; Draw / Type / Image tabs left out (drawing only). Velocity pen in `VelocityPen` (width per point
  between `signaturePenMin` and `signaturePenMax`, smoothed). Storage: `core:domain` `SignatureRepository` →
  `core:data` `FileSignatureRepository`: `filesDir/signatures/sig-<UUID>.png` (transparent, cropped to the ink, by
  `SignaturePng`) + `.json` strokes (`core:model` `SignatureDrawingCodec`), registered in the P4.5 Room index (first
  saved = default). Kit: `AppBottomSheet`, `PrimaryButton`, `SecondaryButton`, `AppIconButton`, `AppDialog`,
  `EmptyView`, `AppTopBar`; tokens `PaperloomTheme.inks.signature*`, sizes `signature*`.
- **P12.2 Signature placement.** Drop, drag, pinch-resize with locked ratio, "apply to all pages" for initials, flatten by default. *Canvas:* `SignPlacement`
  *As built (12B, 2026-12-05, not build-verified):* `SignRoute(documentUri, passwordId)`; Fill & Sign now goes
  through the picker (Tools hub, Home), Result's "Continue with", the Files sheet's "Fill & sign" row and the viewer's
  Sign button (password handle). The screen shows the pages (kit `PdfPageImage`, no page zoom: pinch resizes) with the
  "Your signatures" sheet on top; its button is "Save & place signature" / "Place signature" and drops the PNG on the
  page in view (40 % of the width, low on the page, PNG ratio via `AnnotationContentRepository.pictureSize`). Drag
  moves, pinch or a corner handle resizes (ratio locked, kept on the page), the red ✕ removes; dark dock: Signatures,
  Apply to all pages (selected signature, expanded per page at save), Done → save sheet (overwrite / copy, "Flatten
  signatures" on by default). Written by the P11.5 writer as `Annotation.Image(transparent = true)`, which `core:pdf`
  embeds losslessly with alpha (`TransparentPicture.kt`). Back with placed signatures asks "Discard signatures?".
- **P12.3 Form fill.** AcroForm fields tinted, previous/next bar above keyboard, text/checkbox/radio/dropdown/date, required-field check, flatten option; XFA detected → Unsupported error. *Canvas:* `FormFill`
  *As built (12C, 2026-12-05, not build-verified):* in `feature:sign` (package `form/`, own `FormFillRoute`), opened
  from the Tools hub's Form fill after the picker. `core:domain` `FormRepository` → `core:pdf` `PdfBoxFormRepository`
  (`FormFieldReader` / `FormFieldWriter`): text, date (`AFDate_FormatEx` script or a "date" / "dob" name), tick box,
  radio and single-choice drop-down / list fields that aren't read-only; a dynamic XFA form → E23, a static XFA form
  is filled as an AcroForm and its XFA copy dropped on save. Pages with opaque tinted field boxes (focused: indigo ring
  + glow), banner "This PDF has N fillable fields", the bar above the keyboard (focused field's editor, ↑ / ↓, "Field
  3 of 6 · 2 required left", Done). Done checks required fields once (focus + snackbar, Done again saves anyway), then
  the save sheet (overwrite / copy "_filled", "Flatten form" off by default). Values written with appearance streams
  (Latin text; refused values skipped and counted). Kit: `AppTopBar`, `AppIconButton`, `NoticeCard`, `PdfPageImage`,
  `AppSwitch`, `ActionListRow`, `PrimaryButton`, `AppBottomSheet`, `OptionCard`, `FileNameField`, `AppDialog`,
  `EmptyView`, `ErrorView`, `SkeletonLoader`; inks `formText` / `formField` / `formFieldBorder`.
- **P12.4 Watermark.** Text or image, opacity, angle, position, tile, over/behind content, live preview (ToolScaffold). *Canvas:* `Watermark`
  *As built (12D, 2026-12-05, not build-verified):* in `feature:tools-security` (`watermark/`, `WatermarkRoute`; same
  shape as the Phase 9 tools, no new module), opened from the Tools hub (now `Built`) → picker → configure →
  Processing → Result. Canvas layout on kit `ToolScaffold`: "Page 1 of N", a pager of the file's real pages with the
  mark drawn live, Text / Image switch, chips Confidential / Draft / Copy / Sample / Custom… (own words in a dialog,
  Latin only), or a Photo Picker picture, Opacity 10–100 % (32 %), Angle 0° / −35° / 45° / 90°, plus a 3 × 3 Position
  grid, "Repeat across page" (brick tiling) and "Behind page content"; button "Add to all N pages".
  `ToolOptions.Watermark` → `core:pdf` `WatermarkProcessor` + `WatermarkStamp` (content stream appended / prepended,
  `ExtGState` opacity, upright on rotated pages, Helvetica-Bold, transparent pictures kept), output
  `{name}_watermarked.pdf`. Placement shared by preview and writer: `core:model` `WatermarkLayout`.
- **P12.5 Page numbers.** Formats, six positions, start number, skip cover page, live preview (ToolScaffold). *Canvas:* `PageNumbers`
  *As built (12E, 2026-12-06, not build-verified):* real-page spreads on `ToolScaffold`, six formats and positions,
  start 1–9999 and optional cover exclusion. Shared label logic and crop-aware stamps export `{name}_numbered.pdf`
  via `ToolOptions.PageNumbers` and `PageNumbersProcessor`.

**Done when:** a signed + flattened offer letter can't be edited in another app; a government form fills, saves and reopens with values intact. Text-writing features stay Latin-only for v1 (section 9.6).

### Phase 13 — First run, settings & monetisation

Screens (8): Splash, Onboarding page 1, Files access, Settings, About & licenses, Paywall, Feature locked, Welcome to Pro.

- **P13.1 Splash & first run.** SplashScreen API, onboarding page 1, Files-access rationale **before** any system prompt, fallback path when refused (P0.2). *Canvas:* `Splash`, `Onboarding`, `FilesAccess`
  *As built (13A, 2026-12-06, not build-verified):* native Android 12+ and Compose splash, one welcome page, DataStore first-run completion and an opt-in Files rationale with scoped picking fallback.
  *Splash follow-up (2026-12-08, not build-verified):* Added the SVG-derived mark and one-shot Lottie intro with
  a completion gate and static reduced-motion fallback.
  *Icon refresh (2026-12-08, not build-verified):* Replaced the launcher and splash artwork with the supplied
  SVG and converted its five-second intro to Lottie.
- **P13.2 Settings (main).** Appearance, language placeholder, save location, clear cache, App lock row (Phase 17), Help, About. *Canvas:* `Settings` *Kit:* `ScreenTitleBar`, `SettingsGroup` + `SettingsRow`
  *As built (13B, 2026-12-06, not build-verified):* canvas Settings groups, persisted appearance and new-copy destination, preview cache clearing, Help tips and About entry.
- **P13.3 About & licenses.** Version, privacy policy, terms, open-source licences (oss-licenses; required for PdfBox's Apache licence). *Canvas:* `Licenses`
  *As built (13C, 2026-12-06, not build-verified):* About shows the installed build, offline policy, terms and PdfBox notices, upstream license links and the generated OSS license viewer.
- **P13.4 Billing core.** `core:billing`: monthly, yearly with 7-day trial, lifetime; **acknowledge every purchase**; pending (UPI) state; entitlement cached and re-checked on launch; Restore purchases; refunds/revocations remove Pro. *Canvas:* —
  *As built (13D, 2026-12-06, not build-verified):* configurable Play catalog, signed receipt verification, pending state, acknowledgement retry, no-backup Pro cache, foreground reconciliation and restore contract.
- **P13.5 Paywall, Feature locked, Welcome to Pro.** Gating through the registry's `isPro`; Feature locked sheet → Paywall. *Canvas:* `Paywall`, `FeatureLocked`, `ProWelcome`
  *As built (13E, 2026-12-06, not build-verified):* Home and Settings paywall entries, registry gate, Play pricing and restore, offline legal links and verified Pro welcome.
- Advertising work is tracked in Phase 20.

**Done when:** a licence-tester purchase unlocks Pro, survives reinstall via Restore, and a refund removes it.

### Phase 14 — Release hardening, beta & launch (v1.0)

- **P14.1 Performance.** Baseline Profile + Macrobenchmark for cold start, open PDF and viewer scroll. Budgets: cold start < 1.5 s, first page < 1 s, viewer jank < 5 % frames on a mid-range phone.
  *As built (14A, 2026-12-08, not build-verified):* AndroidX profile generation and release-like device benchmarks are configured. Profile generation and measurements are pending.
- **P14.2 Memory & low-end.** Test on a 2–3 GB RAM phone: 300-page file, 10-file merge, 40-image PDF. No OOM; OOM paths show E-codes, not crashes.
  *As built (14B, 2026-12-08, not build-verified):* Fallback photo decoding samples against full source dimensions. Phone checks are pending.
- **P14.3 Accessibility audit.** TalkBack through Home → open → tool → result; font scale 200 %; contrast check on gradients.
  *As built (14C, 2026-12-08, not build-verified):* Added heading semantics, flexible action labels, and a higher-contrast Result foreground. Phone audit pending.
- **P14.4 Privacy & security review.** No file data in logs/crash reports; FileProvider paths minimal; exported components reviewed; Data safety form matches reality.
  *As built (14D, 2026-12-08, not build-verified):* Hardened backup, incoming PDF intents, and diagnostic logging. Updated privacy copy and prepared a Play Data safety worksheet.
- **P14.5 Release configuration.** Verify R8 on every tool, maintain the version-code scheme and verify release signing. Check that signing credentials and other secrets stay out of source control and logs. Firebase and advertising integration are tracked in Phases 19 and 20.
  *As built (14E, 2026-12-08, not build-verified):* Added release version inputs and signed store build checks. R8 verification pending.
- **P14.6 Store Assets, Legal & Gallery Testing.** **Store Assets:** App Icon, 6-8 store screenshots, Feature Graphic, and tailored store promotional video (inspired by top PDF app trailers). **Legal:** Hosted Privacy Policy URL and Terms & Conditions. **System Validation:** Thorough testing verifying that edited/exported PDFs appear correctly in the system gallery and external file managers (not just inside the app), and validating runtime permissions across legacy Android versions (API 28+).
  *As prepared (14F, 2026-12-08):* Drafted English listing, feature graphic, policy HTML and Console handoff. Publication and release verification pending.
- **P14.7 Closed testing.** Required for new personal developer accounts before production; check current tester count and duration in Play Console. Fix everything from the pre-launch report.
  *As prepared (14G, 2026-12-08):* Added the closed-test runbook. Candidate upload, tester opt-ins, and release evidence are pending.

**Done when:** a full day of closed testing has no crash; pre-launch report is clean; crash-free sessions ≥ 99.5 % in beta; **v1.0 live on production**.

---

## 7. Post-launch updates (15–20)

These keep rev 1's content, now built on the Phase 2–4 foundations. Each step still follows the Step DoD.

### Phase 15 (v1.1) — Reading & library upgrades · 14 screens

OCR, Global search, Reader settings, Home dark mode, Outline, Text selection, Read aloud player, More menu, Link confirm, Multi-select, Sort & filter, Folder detail, Move to, File info.

- P15.1 OCR (ML Kit Latin + Devanagari, invisible text layer, per-page progress; turns on Scan review switch and "Run OCR" prompts) — *Canvas:* `OCR`
  *As built (15A, 2026-12-06, not build-verified):* Bundled English and Hindi OCR writes invisible text to a searchable PDF copy, with per-page progress, a Viewer search entry and a Pro Scan review switch.
- P15.2 Text selection (handles, magnifier, Copy / Highlight / Share) — *Canvas:* `TextSelection`
  *As built (15B, 2026-12-06, not build-verified):* Viewer selects words with draggable handles and a magnifier, copies or shares text, and opens the existing annotation editor with an undoable highlight.
- P15.3 Reader settings (scroll direction, single page, night/sepia/dark grey, brightness, keep screen on) — *Canvas:* `ReaderSettings`
  *As built (15C, 2026-12-06, not build-verified):* Reader sheet persists PDF colour themes, vertical, horizontal and single-page scrolling, window brightness and keep-screen-on.
- P15.4 Dark mode across the whole app (scheme already exists from P3.1; audit every screen) — *Canvas:* `HomeDark` (+ dark check of every screen)
  *As built (15D, 2026-12-06, not build-verified):* Audited app surfaces, gated startup on the saved appearance, matched shared Material colours and dialog system bars, and corrected low-contrast Tools text.
- P15.5 Outline + My bookmarks — *Canvas:* `Outline`
  *As built (15E, 2026-12-06, not build-verified):* Viewer Contents reads the embedded outline with expandable branches and local page jumps, and My bookmarks persists personal page marks.
- P15.6 Read aloud (TextToSpeech, sentence highlight, speed, media-session notification) — *Canvas:* `ReadAloud`
  *As built (15F, 2026-12-06, not build-verified):* Viewer reads PDFs with offline Android TTS, sentence highlights, speed and voice controls, and a foreground media-session notification.
- P15.7 More menu + Link confirm (full URL shown before opening) — *Canvas:* `MoreMenu`, `LinkConfirm`
  *As built (15G, 2026-12-06, not build-verified):* Viewer More exposes reuse of tool and file actions, view rotation, local PDF link jumps and confirmation before opening validated full web addresses.
- P15.8 Library: multi-select actions, Sort & filter, Folder detail, Move to, File info — *Canvas:* `MultiSelect`, `SortFilter`, `FolderDetail`, `MoveTo`, `FileInfo` *Kit:* `FileRow` (`selectionMode`), `FolderRow`, `SettingsGroup`
  *As built (15H, 2026-12-06, not build-verified):* Files adds batch selection/actions, sorting and filtering, nested folder views, Android-selected move destinations and a file information sheet.
- P15.9 Global search (names first; optional background text index) — *Canvas:* `Search`
  *As built (15I, 2026-12-06, not build-verified):* Home and Files open shared search for filenames and tools, with an optional uncached text scan and exact-page PDF result navigation.

Done when: a scanned receipt becomes searchable and selectable in Chrome; dark mode has no white flashes; multi-select merge of 3 files opens Merge.

### Phase 16 (v1.2) — Page, annotation & convert tools · 13 screens

- P16.1 Annotation list, Stamp picker, Colour picker, Note editor — *Canvas:* `AnnotationList`, `StampPicker`, `ColorPicker`, `NoteEditor`
  *As built (16A, biidisyezy2026-12-06, not build-verified):* Annotate adds a page-grouped list, reusable stamps, HSV and hex ink choices, and a page-aware note sheet.
- P16.2 Type signature (same signature library) — *Canvas:* `TypeSignature`
  *As built (16B, 2026-12-07, not build-verified):* Live name previews, four styles and three inks save to the existing signature library.
- P16.3 Insert pages (blank, from PDF, from images, scan) — uses `PageOps` — *Canvas:* `InsertPages`
  *As built (16C, 2026-12-07, not build-verified):* Organizer More opens Insert pages and assembles a copy via PageOps.
- P16.4 Crop (CropBox, auto-detect margins) and Resize (A4/Letter/Legal/custom) — *Canvas:* `Crop`, `Resize`
  *As built (16D, 2026-12-07, not build-verified):* CropBox scopes and margin preview; vector Resize with presets.
- P16.5 Header & footer, Metadata ("remove all details"), Bookmarks editor — *Canvas:* `HeaderFooter`, `Metadata`, `Bookmarks`
  *As built (16E, 2026-12-07, not build-verified):* Six stamp slots, Info/XMP clearing, and editable embedded outline.
- P16.6 PDF to images (format, DPI, size estimate, Gallery/folder/ZIP) and PDF to text — *Canvas:* `PdfToImages`, `PdfToTxt`
  *As built (16F, 2026-12-07, not build-verified):* Streaming raster ZIP and text conversion with export actions.

Done when: cropped/resized pages print correctly; bookmarks show in Adobe's outline; 300 DPI export of 50 pages doesn't OOM.

### Phase 17 (v1.3) — Security & vault · 5 screens

- P17.1 Encrypted storage (app-private, Keystore-held key via Tink) — *Canvas:* `VaultIntro`
  *As built (17A, 2026-12-07, not build-verified):* Device-wrapped Tink streaming storage and Settings setup intro.
- P17.2 Set PIN + biometrics, growing cooldown, recovery code shown once — *Canvas:* `SetPin`
  *As built (17B, 2026-12-07, not build-verified):* Vault credentials, strong biometrics and persistent retry waits.
- P17.3 Vault screen (add/move/copy, open, move out, share with warning, `FLAG_SECURE`, auto-lock) — *Canvas:* `Vault`
  *As built (17C, 2026-12-07, pending owner verification)* Authenticated vault workspace, session-bound PDF previews,
  Android-mediated transfers, confirmed sharing, screenshot protection and one-minute inactivity locking.
- P17.4 App lock (timeouts, hide content in Recents, lock screen from Splash) — *Canvas:* `Lock`, `AppLockSettings`
  *As built (17D, 2026-12-07, not build-verified):* Android-authenticated startup and return gate with Recents privacy.

Done when: vault files unreadable via file manager/USB; recovery code restores access; screenshots show a blank vault; works after reboot and after a new fingerprint is added. **UI must state clearly that losing both PIN and recovery code means the files can't be recovered.**

### Phase 18 (v1.4+) — Extra tools, settings pages & polish · 22 screens, in batches

- Batch A: Translate (ML Kit on-device; ask before ~30 MB downloads on mobile data), Text to PDF, Clean up — *Canvas:* `Translate`, `TextToPdf`, `CleanUp`
  *As built (18A, 2026-12-07, not build-verified):* Offline ML Kit translation with mobile-data consent and TXT
  export, styled and paginated Text to PDF, and selected cleanup of a separate PDF copy.
- Batch B: Extract images, Grayscale, Word count, Document info — *Canvas:* `ExtractImages`, `Grayscale`, `WordCount`, `DocInfo`
  *As built (18B, 2026-12-07, not build-verified):* Embedded-image selection and PNG export, grayscale copies with
  optional Pro OCR, scoped text counts, and read-only file, content and security facts.
- Batch C (Pro): Digital signature (BouncyCastle + PdfBox, .p12 import; verify in Adobe's signature panel), Permissions, Bates numbering, N-up, Add link — *Canvas:* `DigitalSign`, `Permissions`, `Bates`, `Nup`, `AddLink`
  *As built (18C, 2026-12-07, not build-verified):* Local PKCS#12 and detached CMS PDF signing, AES owner permissions,
  ordered Bates stamping, A4 vector N-up, and web, page and email link annotations.
- Batch D: Language (per-app language API, Hindi strings + Hindi listing), Trash screen, Help & FAQ, Send feedback — *Canvas:* `Language`, `Trash`, `FAQ`, `Feedback`
  *As built (18D, 2026-12-07, not build-verified):* Per-app English/Hindi, Hindi listing copy, private 30-day Trash,
  expandable FAQ and an opt-in feedback email draft.
- Batch E: Onboarding 2 & 3, What's new, Notification pre-prompt, Rate prompt (In-App Review after 3rd success), Tool info — *Canvas:* `Onboarding2`, `Onboarding3`, `WhatsNew`, `NotifPrompt`, `RatePrompt`, `ToolInfo`
  *As built (18E, 2026-12-07, awaiting build verification):* Three-page onboarding, versioned release notes, Android 13+ notification education, native Google Play review after three successful tool runs in place of the Canvas RatePrompt, and tool details with persistent Home pins.

Done when: every canvas screen is built or deliberately dropped; Hindi ships; crash-free sessions stay above 99 %.

---

### Phase 19 — Firebase

- **P19.1 Analytics.** Use a typed event catalog and a Settings opt-in. Track opens by launcher, external VIEW and SEND, viewer requests, feature taps and tool execution results, including OCR and PDF transformations. Extend coverage to editor save outcomes, purchases, paywall and screen errors at their actual completion boundaries. Use fixed feature IDs, bounded buckets and catalogue error codes. Collect no document attributes, filenames, paths, URIs, text, credentials or free-form user values.
  *As built (19A, 2026-12-08, not build-verified):* Added opt-in collection and wired launch, VIEW/SEND, viewer requests, feature selection and background tool outcomes. Direct editor save and commerce event coverage remains open.
  *As built (19C, 2026-12-08, not build-verified):* Reports completed writes from Annotate, Fill & Sign and Form Fill with a fixed tool ID and catalogue error code on failure. Paywall, purchase and screen-error coverage remain open.
  *As built (19D, 2026-12-08, not build-verified):* Adds paywall entry, verified same-process checkout and displayed Viewer/Paywall error events. Configured DebugView and Play verification remain open.
- **P19.2 Remote Config.** Define independent Home banner, Result banner and Result interstitial flags. Ship local defaults, validate fetched settings and retain last-known valid values offline. Add optional update prompts with distinct minimum/recommended version codes and a store route. Keep the force-update gate off unless explicitly enabled with valid minimum version and allow ordinary access when no enforceable configuration is available.
  *As built (19B, 2026-12-08, not build-verified):* Validated release flags, an animated required/optional dialog and active-placement switches.
  *Update parameter follow-up:* Matched the six owner-provided update keys and added persisted optional-prompt cadence.
- **P19.3 Cloud Messaging.** Implement a FirebaseMessagingService, a dedicated channel, notification permission and topic subscription. Use topic messages with a notification payload so Android can display them in the background, and post the corresponding notification from the service when foregrounded. Verify foreground, background and a normally closed app with notification permission enabled. Explain the OS restrictions on force-stopped apps and permission denial. Use fixed public topics and no private document data.
  *Notification permission follow-up (2026-12-09):* Persistent Home explanation while blocked and a Settings recovery card.
  *As built (19B, 2026-12-08, not build-verified):* Added opt-in topic subscription, the updates channel and foreground notification delivery.
- **P19.4 Crashlytics.** Add or verify the dependency only. Existing opt-in release wiring and R8 mapping upload were added in 14E. Keep crash reporting separate from usage analytics. Add no custom crash reporting or user data.
  *19B review:* Existing opt-in dependency and mapping configuration satisfy the requested code scope. No new hooks.
- **P19.5 App Check.** Set up Play Integrity in the Firebase console, install the release provider and use debug providers only for dedicated development builds if needed. Verify a Play-installed build before enabling enforcement on supported services. Keep debug tokens out of the repo and logs.
  *As built (19B, 2026-12-08, not build-verified):* Installs Play Integrity on configured release builds.
- **P19.6 Performance Monitoring.** Add the SDK and Gradle instrumentation. Verify startup and bounded custom traces only where useful, without document data. Review the shipped SDK behavior in Play Data safety.
  *As built (19B, 2026-12-08, not build-verified):* Added the Performance SDK and plugin for configured releases.

### Phase 20 — AdMob

- **P20.1 Configuration.** Register and verify Home and Result banner ad units and the Result interstitial, with Google sample units in test builds and production IDs supplied through build configuration. Use Phase 19 Remote Config toggles, UMP consent and entitlement as gates; no ad request or placeholder when Pro or consent disallows ads.
  *As built (20A, 2026-12-08, not build-verified):* Added independent production banner IDs and Google sample banner IDs.
- **P20.2 Dismissible banners.** Use a standard banner wrapped by an accessible Compose close control placed outside the ad creative and away from tappable ad contents. Place the Home banner above bottom navigation or in the feed, and the Result banner above the Open / Share / Done action area on successful results. Closing a placement hides it for the rest of that app process session, including when navigating away and back. Dispose the banner view when hidden.
  *As built (20A, 2026-12-08, not build-verified):* Added the Home placement. Result placement remains open.
  *As built (20B, 2026-12-08, not build-verified):* Added the shared Result banner above standard and conversion output actions.
- **P20.3 Interstitial and placement verification.** Keep any enabled interstitial tied to explicit Result exit and verify its frequency cap. Verify that Viewer and Editor have no ads, Pro immediately hides all placements, close does not register an ad click, denial or no fill leaves a usable layout, and disabling each Remote Config flag prevents that placement.
  *As built (20C, 2026-12-08, not build-verified):* Standard Result interstitials use current ad gates, a process cap and explicit exit actions. Automatic empty-result exits bypass ads. Configured placement verification remains open.
  *Existing implementation (13F):* UMP-gated Home native placement and one Result exit interstitial per process, with Pro suppression, debug test units and configurable production IDs. Phase 20 changes the Home and Result placement behavior.

## 8. Quality bars (checked at every phase gate)

| Area | Bar |
|------|-----|yhi
| Crashes | 0 known crashes on the golden corpus; ≥ 99.5 % crash-free in beta |
| Errors | Every failure shows a catalogue message with a next action; no raw exception text |
| Performance | Cold start < 1.5 s; first page < 1 s; smooth scroll on a mid-range phone |
| Memory | 300-page file, 10-file merge and 40-image PDF all pass on a 2–3 GB RAM phone |
| Compatibility | Every output opens correctly in Chrome and Adobe Reader |
| Accessibility | TalkBack usable on core flows; font scale 200 % doesn't break layouts |
| Privacy | No file names, contents or passwords in logs, analytics or crash reports |
| Tests | Unit tests for every ViewModel/use case/repository function; screenshot tests for every screen; CI green |

---

## 9. Technical corrections & watch-outs (new in rev 2)

1. **Android 11+ file visibility.** MediaStore only returns other apps' PDFs with All files access. Decide in P0.2; design the fallback either way.
2. **Deleting or renaming files the app doesn't own** (scoped storage) needs `MediaStore.createDeleteRequest` / `createWriteRequest`, which shows a **system confirmation dialog**, unless you hold All files access. A silent "move to app trash + Undo" only works for files you own or with All files access. Plan the Delete/Undo UX around this.
3. **Foreground work.** Android 14+ requires a declared foreground-service type for WorkManager foreground jobs (`dataSync` fits); Android 15 limits `dataSync` run time per day. Long tools must handle the timeout callback and save progress or fail gracefully.
4. **`EncryptedSharedPreferences` / Jetpack Security Crypto is deprecated.** Use a Keystore-backed key with Tink and store encrypted values in DataStore (password memory, vault).
5. **Play Billing.** Purchases must be **acknowledged within 3 days** or Google refunds them. Handle `PENDING` (UPI). With no backend, entitlement is device-verified; consider server verification later if piracy shows up.
6. **Hindi text writing.** PdfBox doesn't shape Devanagari conjuncts. Keep text boxes, watermark, page numbers and header/footer Latin-only in v1 and show the spec's note. (Reading, search and OCR of Hindi are fine.)
7. **AdMob** needs the UMP consent form (EEA/UK) before loading ads.
8. **PdfRenderer** can't open encrypted files and renders forms/annotations differently across Android versions; always decrypt to a temp file and delete it on close.
9. **PdfBox memory:** `PDFBoxResourceLoader.init()` before first use; `MemoryUsageSetting.setupTempFileOnly()` for big jobs; never hold more than the visible pages' bitmaps.
10. **XFA forms** aren't supported: detect and show the Unsupported error.
11. **Real-world files:** test every tool with a WhatsApp-forwarded PDF and a government-form PDF from the corpus.

---

## 10. CLAUDE.md rules (paste on day one, keep short)

- Never delete or break existing code or functionality; only add or modify minimally.
- Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Hilt, Coroutines/Flow.
- Follow the module rules in `docs/BUILD_PLAN.md` §3.2. Features never depend on other features.
- All PDF/file work runs on the IO dispatcher inside repositories; never in a ViewModel or composable.
- Repositories return `AppResult`; never throw across layers; always rethrow `CancellationException`.
- Every user-facing error goes through `AppError → UiMessage`; no raw exception text in the UI.
- UI uses only `core:ui` components and theme tokens; every string in `strings.xml`.
- Anything used on 2+ screens becomes a reusable `core:ui` component. Every clickable is debounced; buttons/tiles/cards use `pressScale`; animations use motion tokens (ADR-009).
- New tools follow `ToolScaffold`: pick → configure → process → result.
- Pass URIs between screens and workers, never bytes or bitmaps.
- Never log file names, URIs, contents or passwords.
- A step is done only when the Step DoD (`docs/BUILD_PLAN.md` §2) passes; then update `PROGRESS.md` and commit.

*As built (2026-12-04):* the live rules are in `CLAUDE.md`; since 2026-12-03 the owner builds and commits (see the
§2 note), and `AGENTS.md` (Codex) and `docs/AGENT_MODE_RULES.md` (Android Studio agent) carry the same owner rules.
