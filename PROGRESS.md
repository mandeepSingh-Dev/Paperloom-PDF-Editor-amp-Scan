# Progress log

> Handoff file between sessions and laptops. Update at the end of every step, then commit and push.
> Start a new session with: *"Read CLAUDE.md and PROGRESS.md and continue."*

## Current status
- **Latest (2026-12-09, session 3F, Codex):** Scroll edge animations written, not build-verified.
- **Latest (2026-12-09, session 3E, Codex):** Shared navigation and Home motion written, not build-verified.
- **Latest (2026-12-09, session 5D, Codex):** P5.4 Home refresh written, not build-verified. Owner build and phone test owed.
- **Latest (2026-12-09, development Pro, Codex):** Added a debug-only Pro and ads master switch under Settings.
  The switch is process-only and does not write Play ownership. Build and debug/release phone checks pending.

- **Latest (2026-12-09, notification permission follow-up):** Home Not now is persisted. Settings keeps the Allow notifications label and checks Android rationale on tap. Phone verification pending.

- **Latest (2026-12-09, notification permission follow-up):** Settings requests Android notification permission
  when a prompt can be shown and falls back to system notification settings when blocked. Phone verification pending.

- **Latest (2026-12-09, notification permission follow-up, Codex):** Added an ongoing Home disclaimer when
  Android notifications are unavailable and a Settings recovery card. Build and phone verification pending.

- **Latest (2026-12-08, session 19D, Codex):** P19.1 paywall, purchase and displayed errors written, not
  build-verified, not committed. No Gradle sync needed. Next: configured Firebase DebugView and Play tester checks.
- **Latest (2026-12-08, session 19C, Codex):** P19.1 direct editor save analytics written, not build-verified,
  not committed. No Gradle sync needed. Next P19.1 follow-up: paywall, purchase and screen-error event coverage.
  → ✅ Build passed and works on the phone 2026-12-08 (owner). DebugView evidence remains open.
- **Latest (2026-12-08, session 20C, Codex):** P20.3 Result exit and ad placement safeguards written, not
  build-verified, not committed. No Gradle sync needed. Run configured AdMob checks before closing Phase 20.
  → ✅ Build passed and works on the phone 2026-12-08 (owner). Configured AdMob acceptance remains open.
- **Latest (2026-12-08, session 20B, Codex):** P20.2 Result banner added to standard and conversion results.
  Build and live ad checks pending. Next: P20.3 placement verification.
  → ✅ Build passed and works on the phone 2026-12-08 (owner); committed as 3e105a7. Next: P20.3.

- **Latest (2026-12-08, session 20A, Codex):** Added Phase 20 banner-unit configuration and the dismissible
  Home banner. Build and AdMob checks are pending. Next: Result banner using the shared component.
  → ✅ Build passed and works on the phone 2026-12-08 (owner).
  Production AdMob unit checks remain open.

- **Latest (2026-12-08, P19.2 follow-up, Codex):** Matched the owner-provided Remote Config update keys.
  The required threshold, optional launch cadence, message, latest version label and Play URL are wired.
  Resource and configured-release verification are pending.
  → ✅ Build passed and works on the phone 2026-12-08 (owner). Firebase delivery and telemetry evidence remains open.

- **Latest (2026-12-08, session 19B, Codex):** P19.2–P19.6 implementation written. Gradle sync and
  configured Firebase/Play device checks are pending. Existing Crashlytics dependency wiring reviewed.

- **Latest (2026-12-08, session 19A, Codex):** Phase 19 started with P19.1 Analytics. Gradle sync and
  a configured release DebugView check are pending. Phases 19 and 20 are now in the build plan.

- **Latest (2026-12-08, session 14G, Codex):** P14.7 closed-test preparation recorded in
  `docs/play-store/closed-testing.md`. Awaiting the signed candidate, public policy URL and Play track evidence.
  Review the expanded P14.5/P14.6 scope before finalizing the candidate.

- **Latest (2026-12-08, session 14F, Codex):** Resumed Phase 14 at P14.6. Prepared Play listing copy,
  graphics, six phone screenshots and the policy HTML. Console setup and policy publication remain open.
  P14.5 release-specific R8 and mapping verification remain pending.
  → ✅ P14.6 build passed and works on the phone 2026-12-08 (owner); committed as `b868aa6`.
  Play Console, hosted legal content, and expanded P14.6 requirements still need verification.

- **Latest (2026-12-08, icon refresh, Codex):** Replaced the splash and adaptive launcher mark with the new SVG.
  The splash plays the SVG's five-second intro once. Build and phone checks are pending. Phase 14 remains paused.
  → ✅ Build passed and works on the phone 2026-12-08 (owner); committed as `2cfbb85`. Phase 14 resumed.

- **Latest (2026-12-08, splash follow-up, Codex):** Added the owner-supplied SVG mark and one-shot Lottie intro.
  Gradle sync and cold-start phone verification are pending. Phase 14 is paused at the owner's request.
  P14.5 remains pending verification. Resume release work when the owner requests it.

- **Latest (2026-12-08, session 14E, Codex):** **P14.5 Release config written, awaiting Gradle sync and release verification.**
  Verify the R8 release variant and the opt-in Crashlytics mapping upload. Next: **P14.6 Store & Play Console**.

- **Latest (2026-12-08, session 14D, Codex):** **P14.4 Privacy & security written, awaiting build and phone checks.**
  No Gradle sync needed. Verify PDF import and sharing, privacy copy, and the merged release manifest.
  Next: **P14.5 Release config** after verification. Final Play Data safety answers depend on the shipping build.
  → ✅ Build passed and works on the phone 2026-12-08 (owner). Release manifest and Data safety checks remain open.

- **Latest (2026-12-08, session 14C, Codex):** **P14.3 Accessibility written, awaiting build and phone audit.**
  No Gradle sync needed. Run the Home → viewer → tool → result audit with TalkBack and 200% font size.
  Next: **P14.4 Privacy & security review** after verification.
  → ✅ Build passed and works on the phone 2026-12-08 (owner).
  The dedicated TalkBack, font-size and visual audit was not separately reported.

- **Latest (2026-12-08, session 14B, Codex):** **P14.2 Memory & low-end written, not build-verified, not committed.**
  No Gradle sync needed. Run the viewer, merge and image conversion checks on a 2–3 GB phone.
  Next: **P14.3 Accessibility audit** after verification.
  → ✅ Build passed and works on the phone 2026-12-08 (owner); committed as `e5d1fed`.
  The specific 2–3 GB test cases were not separately reported.

- **Latest (2026-12-08, session 14A, Codex):** **P14.1 Performance written, not build-verified, not committed.**
  Gradle sync needed. Generate a Baseline Profile and measure app startup, PDF open and scrolling on the test
  phone. Next: **P14.2 Memory & low-end** after verification. Phase 18 acceptance remains open.
  → ✅ Build passed and works on the phone 2026-12-08 (owner); committed as `d28f0e4`.
  Profile generation and benchmark results still need confirmation. P14.2 started at the owner's direction.

- **Latest (2026-12-07, session 18E, Codex):** Phase 18 Batch E written, awaiting owner build and phone verification.
  Sync Gradle for Google Play In-App Review. Phase 18 acceptance follows Batch E sign-off.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `863d284`. Batch E done.

### Next session
- Resume at Phase 18 acceptance. Review Canvas coverage and Hindi on-device, confirm the Adobe signature panel,
  verify native review with a Play test install, and check the crash-free sessions target above 99% in telemetry.

- **Latest (2026-12-07, session 18D, Codex):** Phase 18 Batch D written, not build-verified, not committed.
  No Gradle sync needed. Run language, Trash, FAQ and feedback phone checks. Next is Phase 18 Batch E.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `306ead8`. Batch D done.

- **Latest (2026-12-07, session 18C, Codex):** Phase 18 Batch C written, not build-verified, not committed.
  No Gradle sync needed. Run the build, phone checks, and Adobe signature-panel check. Next is Phase 18 Batch D.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `feac1f0`. Batch C done.

- **Latest (2026-12-07, session 18B, Codex):** Phase 18 Batch B written, not build-verified, not committed.
  No Gradle sync needed. Run the Batch B build and phone checks. Next is Phase 18 Batch C after owner sign-off.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `f0497be`. Batch B done.

- **Latest (2026-12-07, session 18A, Codex):** Phase 18 Batch A written, not build-verified, not committed.
  Sync Gradle for ML Kit Translate. Next is Phase 18 Batch B after owner sign-off.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `a9a9282`. Batch A done.

- **Latest (2026-12-07, session 17D, Codex):** **P17.4 App lock written, not build-verified, not committed**
  (no Gradle sync needed). Run the App lock and Phase 17 acceptance checks. Next is Phase 18 Batch A after sign-off.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `6f03b7f`. P17.4 done.
- **Latest (2026-12-07, session 17C, Codex):** P17.3 Vault screen and document access written, not
  build-verified, not committed. Run the 17C phone checks. Next is P17.4 App lock after owner verification.
  → ✅ Build passed and works on the phone 2026-12-07 (owner). Committed as `81ec104`. P17.3 done.
- **Latest (2026-12-07, session 17B, Codex):** **P17.2 PIN, biometrics, cooldowns and recovery code written,
  not build-verified, not committed** (no Gradle sync needed). Run the 17B phone checks. Next: **P17.3 Vault screen
  and document access** in a fresh session after owner verification. Phase 16 and Phase 15 acceptance remain open.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `9b0378d`. P17.2 done.
- **Latest (2026-12-07, session 17A, Codex):** **P17.1 Encrypted storage written, not build-verified, not committed**
  (no Gradle sync needed). Run the 17A storage setup phone checks. Next: **P17.2 PIN, biometrics and recovery code**
  in a fresh session after sign-off. Phase 16 acceptance and the open Phase 15 checks remain pending.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `3cf132f`. P17.1 done.
- **Latest (2026-12-07, session 16F, Codex):** **P16.6 PDF to images and PDF to text written, not build-verified,
  not committed** (no Gradle sync needed). Run the 16F phone checks and Phase 16 acceptance. Next: **P17.1 Encrypted
  storage** in a fresh session after sign-off. Phase 15 acceptance and P15.1 OCR verification remain open.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `9b49749`. P16.6 done.
  Phase 16 printing, Adobe outline and 50-page export acceptance remain open.
- **Latest (2026-12-07, session 16E, Codex):** **P16.5 Header & footer, Metadata and Bookmarks editor written,
  not build-verified, not committed** (no Gradle sync needed). Build and run the 16E phone checks.
  Next: **P16.6 PDF to images and PDF to text** in a fresh session after owner verification.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `f7e4909`. P16.5 done; next is P16.6.
- **Latest (2026-12-07, session 16D, Codex):** **P16.4 Crop and Resize written, not build-verified,
  not committed** (no Gradle sync needed). Build and run the 16D phone checks. Next: **P16.5 Header & footer,
  Metadata and Bookmarks editor** in a fresh session after owner verification.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `f9342c6`. P16.4 done; next is P16.5.
- **Latest (2026-12-07, session 16C, Codex):** **P16.3 Insert pages written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 16C phone checks. Next: **P16.4 Crop and Resize** in a fresh session
  after owner verification. P15.1 OCR and Phase 15 acceptance remain open.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `8e3d01c`. P16.3 done; next is P16.4.
- **Latest (2026-12-07, session 16B, Codex):** **P16.2 Type signature written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 16B phone checks. Next: **P16.3 Insert pages** in a fresh session
  after owner verification. P15.1 and Phase 15 acceptance remain open.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `46b85d2`. P16.2 done; next is P16.3.
- **Latest (2026-12-06, session 16A, Codex):** **P16.1 Annotation list, Stamp picker, Colour picker, Note editor
  written, not build-verified, not committed** (no Gradle sync needed). Build and run the 16A phone checks.
  Next: **P16.2 Type signature** in a fresh session. P15.1 and Phase 15 acceptance remain open.
  → ✅ Build passed and works on the phone 2026-12-07 (owner); committed as `4ce16ec`. P16.1 done; next is P16.2.
- **Latest (2026-12-06, session 15I, Codex):** **P15.9 Global search written, not build-verified,
  not committed** (no Gradle sync needed). Phase 15 implementation is written. Run the 15I phone tests and
  Phase 15 acceptance, including the outstanding P15.1 OCR check. Next planned step: **P16.1 Annotation list,
  Stamp picker, Colour picker, Note editor**. Phase 14 remains deferred at P14.1.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `4b825e2`. P15.9 done;
  next is P16.1 in a fresh session. Phase 15 acceptance remains open.
- **Latest (2026-12-06, session 15H, Codex):** **P15.8 Library upgrades written, not build-verified,
  not committed** (no Gradle sync needed). Build and run the 15H phone checks. Next: **P15.9 Global search**.
  Phase 14 remains deferred at P14.1. P15.1 OCR phone verification remains open.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `c137535`. Next is **P15.9**.
- **Latest (2026-12-06, session 15G, Codex):** **P15.7 More menu + Link confirm written, not build-verified,
  not committed** (no Gradle sync needed). Build and run the 15G phone checks. Next: **P15.8 Library upgrades**.
  Phase 14 remains deferred at P14.1. P15.1 OCR phone verification remains open.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `5b4175a`. Next is **P15.8**.
- **Latest (2026-12-06, session 15F, Codex):** **P15.6 Read aloud written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 15F phone checks. Next: **P15.7 More menu + Link confirm**.
  Phase 14 remains deferred at P14.1. P15.1 OCR phone verification remains open.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `ee20336`. Next is **P15.7**.
- **Latest (2026-12-06, session 15E, Codex):** **P15.5 Outline + My bookmarks written, not build-verified,
  not committed** (no Gradle sync needed). Build and run the 15E phone checks. Next: **P15.6 Read aloud**.
  Phase 14 remains deferred at P14.1. P15.1 OCR phone verification remains open.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `164ff59`. Next is **P15.6**.
- **Latest (2026-12-06, session 15D, Codex):** **P15.4 Dark mode written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 15D dark-mode phone audit. Next: **P15.5 Outline + My bookmarks**.
  P15.3 passed build and phone verification and was still uncommitted at the start of this session.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `56de9f6`. Next is **P15.5**.
- **Latest (2026-12-06, session 15C, Codex):** **P15.3 Reader settings written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 15C phone checks. Next: **P15.4 Dark mode** in a fresh session.
  Phase 14 remains deferred at P14.1. P15.1 OCR phone verification is still open.
  → ✅ Build passed and works on the phone 2026-12-06 (owner). P15.3 done; next is **P15.4 Dark mode**.
- **Latest (2026-12-06, session 15B, Codex):** **P15.2 Text selection written, not build-verified, not committed**
  (no new Gradle sync needed). Build and run the 15B phone checks. Next: **P15.3 Reader settings** in a fresh session.
  P15.1 is committed as `d36e561`; its build and phone verification are still open. Phase 14 remains deferred.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `924ba09`.
  P15.2 done; next is **P15.3 Reader settings**.
- **Latest (2026-12-06, session 15A, Codex):** **P15.1 OCR written, not build-verified, not committed**
  (**Gradle sync needed** for the two bundled ML Kit OCR dependencies). Build and run the 15A phone checks.
  Next: **P15.2 Text selection** in a fresh session after verification. Phase 14 remains deferred.
- **Latest (2026-12-06, owner direction):** **Phase 14 — Release hardening, beta & launch deferred.**
  Resume later at **P14.1 Performance** and work through P14.7. No Phase 14 work is marked complete.
  Start **Phase 15 — P15.1 OCR** now. Phase 13 Play acceptance remains open.
- **Latest (2026-12-06, session 13F, Codex):** **P13.6 Ads written, not build-verified, not committed**
  (Google Mobile Ads and UMP added; **Gradle sync needed**). Build and run the 13F phone and Phase 13 checks.
  Next: **P14.1 Performance** in a fresh session after verification.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `f37b56e`. P13.6 done; next is
  **P14.1 Performance**. Phase 13 Play acceptance is still pending.
- **Latest (2026-12-06, session 13E, Codex):** **P13.5 Paywall, Feature locked, Welcome to Pro written, not
  build-verified, not committed** (no Gradle sync needed). Build and run the 13E phone checks. Next in the plan:
  **P13.6 Ads (optional)**. Phase 13 acceptance still needs a configured Play test build.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `6358ba1`. P13.5 done.
  Phase 13 Play acceptance is still pending.
- **Latest (2026-12-06, session 13D, Codex):** **P13.4 Billing core written, not build-verified, not committed**
  (Play Billing dependency added; **Gradle sync needed**). Build and run the 13D startup smoke checks. Next:
  **P13.5 Paywall, Feature locked, Welcome to Pro** in a fresh session.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `d971aac`. P13.4 done; next is
  **P13.5 Paywall, Feature locked, Welcome to Pro**.
- **Latest (2026-12-06, session 13C, Codex):** **P13.3 About & licenses written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 13C phone checks. Next: **P13.4 Billing core** in a fresh session.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `62bbc8e`. P13.3 done; next is
  **P13.4 Billing core**.
- **Latest (2026-12-06, session 13B, Codex):** **P13.2 Settings (main) written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 13B phone checks. Next: **P13.3 About & licenses** in a fresh session.
  → ✅ Build passed and works on the phone 2026-12-06 (owner). P13.2 done; next is **P13.3 About & licenses**.
- **Latest (2026-12-06, session 13A, Codex):** **P13.1 Splash & first run written, not build-verified, not committed**
  (no Gradle sync needed). Build and run the 13A first-run phone checks. Next: **P13.2 Settings (main)** in a fresh session.
  → ✅ Build passed and works on the phone 2026-12-06 (owner); committed as `bd72240`. P13.1 done; next is
  **P13.2 Settings (main)**.
- **Latest (2026-12-06, session 12E, Codex):** **P12.5 Page numbers written, not build-verified, not committed**
  (no new module or dependency, no Gradle sync needed). Build and run the 12E phone checks and the Phase 12
  “Done when” checks below. Once verified, next is **P13.1 Splash & first run** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-06 (owner).** P12.5 done. Next implementation step is
  **P13.1 Splash & first run** in a fresh session. The Phase 12 “Done when” checks still await confirmation.
- **Latest (2026-12-05, session 12D, Claude Code):** **P12.4 Watermark written, not build-verified, not committed**
  (no new module or library: no Gradle sync). Build in Android Studio, then run the 12D phone test (steps in the 12D
  log entry). Next: **P12.5 Page numbers** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner).** P12.4 done; next is **P12.5 Page numbers** in a
  fresh session.
- **Latest (2026-12-05, session 12C, Claude Code):** **P12.3 Form fill written, not build-verified, not committed**
  (no new module or library: no Gradle sync). Build in Android Studio, then run the 12C phone test (steps in the 12C
  log entry; includes a real fillable PDF form, saving and reopening). Next: **P12.4 Watermark** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner).** P12.3 done; next is **P12.4 Watermark** in a fresh
  session.
- **Latest (2026-12-05, session 12B, Claude Code):** **P12.2 Signature placement written, not build-verified, not
  committed** (no new module or library: no Gradle sync). Build in Android Studio, then run the 12B phone test (steps
  in the 12B log entry). Next: **P12.3 Form fill** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner); code committed inside `55e3f55` (titled "P12.1:
  verified").** P12.2 done; next is **P12.3 Form fill** in a fresh session.
- **Latest (2026-12-05, session 12A, Claude Code):** **P12.1 Signature pad written, not build-verified, not
  committed.** New module `feature:sign`: **Gradle sync needed** first. Build in Android Studio, then run the 12A phone
  test (steps in the 12A log entry). Next: **P12.2 Signature placement** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner); committed as `4b4a7d5`.** P12.1 done; next is
  **P12.2 Signature placement** in a fresh session.
- **Latest (2026-12-05, session 11F, Claude Code):** **P11.6 Save flow written, not build-verified, not committed**
  (no new module or library: no Gradle sync). Build in Android Studio, then run the 11F phone test and the Phase 11
  "Done when" (steps in the 11F log entry). Next: **Phase 12 — P12.1 Signature pad** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner); committed as `c3ca06c` + build fix `2f0555a`.**
  P11.6 done and Phase 11 done; next is **P12.1 Signature pad** in a fresh session.
- **Latest (2026-12-05, session 11E, Claude Code):** **P11.5 Annotation writer written, not build-verified, not
  committed** (no new module or library: no Gradle sync). Build in Android Studio; no screen uses the writer yet (the
  P11.6 save flow will), so the phone check is a smoke test only (steps in the 11E log entry). Next: **P11.6 Save
  flow** in a fresh session.
  → ✅ **Build passed and works on the phone 2026-12-05 (owner); committed as `e064c4b`.** P11.5 done; next is
  **P11.6 Save flow** in a fresh session (Claude Code, Codex or the Android Studio agent: all follow
  `docs/WORKFLOW.md` since 2026-12-05).
- **Latest (2026-12-05, session 11D, Claude Code):** **P11.4 Text markup & objects written, not build-verified, not
  committed** (no new module or library: no Gradle sync). Build in Android Studio, then run the 11D phone test (steps
  in the 11D log entry). → ✅ **Build passed and works on the phone 2026-12-05 (owner); committed as `2c7735b`.**
  P11.4 done; next is **P11.5 Annotation writer** in a fresh session.
- **Phase:** 11 — Annotation engine — **P11.3 Drawing layer written 2026-12-05, build passed 2026-12-05 (owner),
  committed as `2c4d3ce`; works on the phone 2026-12-05 (owner)** (session 11C,
  Claude Code; first Annotate screen, new module `feature:annotate`). Before it: **P11.2 Annotation model & undo/redo
  build-verified 2026-12-04** (session 11B,
  Claude Code; owner: "Build passed"). Before it: **P11.1 CoordinateMapper build-verified 2026-12-04** (session 11A, Claude
  Code; owner: "Build passed"). Phase 10 before it:
  10 — Tools C: create & scan — **build-verified and run on a phone** (session 10A, 2026-12-04; owner:
  "Build success and Working fine in phone")
- **Codex hand-over (2026-12-04):** if Claude Code's usage limit runs out mid-phase, the owner continues in Codex with
  `AGENTS.md` (owner rules, code rules, PROGRESS.md rules, starter prompts in its §0).
- **Last done:** session 10A (Claude Code): all of Phase 10 — P10.1 Images to PDF, P10.2 Create sheet (+ Blank PDF
  screen, Import), P10.3 Scan (ML Kit scanner + Scan review) in the new module `feature:tools-create` (+
  `ImagePdfProcessor` / `BlankPdfProcessor` in `core:pdf`, kit `PhotoView`, `CropFrame`, `NumberedImageTile`,
  `ReorderableGrid`). Written as not build-verified; then **build-verified and run on a phone 2026-12-04** (owner),
  after two compile fixes (`spacing.minTouchTarget` in ScanScreen, a stray import in PictureEditDialog). Not committed
  yet. Phone test plan and Phase 10 "Done when" steps in the 10A log entry.
  Before that: session 9A — committed as `93c6e1a` (2026-12-04).
  Session 9A (Claude Code): all of Phase 9 — P9.1 Compress, P9.2 Protect, P9.3 Unlock in the new
  module `feature:tools-security` (+ processors in `core:pdf`, in-memory `ToolSecretStore` for passwords, ADR-010,
  kit `NoticeCard`). **Build-verified and run on a phone 2026-12-04** (owner: "build passed and working fine in
  phone"); not committed yet. Phase 9 "Done when" steps are in the 9A log entry.
  Before that: Phase 8 — Tools A: page structure — **done** (Phase 8 "Done when" passed on the owner's phone
  2026-12-04). Session 8C (Claude): P8.2 Page organizer (in-memory ops with Undo / Redo, applied once on Save by
  the new `OrganizeProcessor`) + Phase 8 "Done when" written up — **build-verified and run on a phone 2026-12-04**
  (owner), committed (`48f6de8`); Phase 8 "Done when" passed on the owner's phone 2026-12-04.
  Before that: session 8B (Claude): P8.4 Extract pages + P8.3 Split screens on the 8A processors (plus Result
  handling a ZIP output) — **build-verified and run on a phone 2026-12-04** (owner), committed (`a5610d4`).
  Before that: session 8A (Claude): P8.1 Merge + Phase 8 groundwork (module `feature:tools-pages`, `ToolOptions`
  through route → job → processor, Merge / Split / Extract processors in `core:pdf`) — **build-verified 2026-12-04**
  (owner, Android Studio); phone test not run yet. Session 7D (debug picker shortcuts removed, Phase 7 "Done when" passed on the owner's phone) —
  committed (`3b2ff1e`); its small debug-only change is checked by the same build.
  Session 7C-2: P7.6 Result + P7.7 Save as sheet — build-verified and phone-tested 2026-12-03 (commit `9a20e10`).
  Sessions 7A, 7B, 7C-1 build-verified and run on a phone 2026-12-03.
- **All phases phone-tested (2026-12-04):** owner: "I have tested all phases" — every phase so far (0–10), including
  the Phase 6 viewer, the Phase 5 file actions, Phase 8A Merge and the Phase 9 and Phase 10 "Done when" lists, passed
  on the owner's phone. No phone test is owed.
- **Next step (2026-12-05, after 11D):** owner builds 11D in Android Studio (no Gradle sync needed), pastes any error
  lines, runs the 11D phone test and commits (message in the 11D entry). Then **P11.5 Annotation writer** in a fresh
  session.
- **Next step (2026-12-05, 11C verified):** P11.3 built, committed (`2c4d3ce`) and works on the phone. Owner commits the
  PROGRESS.md update, then **P11.4 Text markup & objects** in a fresh session.
  Earlier note (2026-12-05, after 11C): owner runs **Gradle sync** (new module `:feature:annotate`), builds in
  Android Studio, pastes any error lines, runs the 11C phone test (steps in the 11C entry) and commits (message in the
  11C entry; 11B is committed as `636dc78`). Then **P11.4 Text markup & objects** in a fresh session.
  Earlier note (2026-12-04, 11B build passed): owner commits 11B (message in the 11B entry), then **P11.3 Drawing
  layer** (first Annotate screen, canvas `Annotate`) in a fresh session.
  Earlier note (after 11B): owner builds 11B (no Gradle sync needed), pastes any error lines, commits (message
  in the 11B entry; 11A is committed as `41ea689`). No phone test: no screen yet. Then **P11.3
  Drawing layer** (first Annotate screen, canvas `Annotate`) in a fresh session.
  Earlier note (2026-12-04, 11A build passed): owner commits 11A (message in the 11A entry), then **P11.2 Annotation
  model & undo/redo** in a fresh session.
  Earlier note: owner builds 11A (no Gradle sync needed: no new module), pastes any error
  lines, and commits (message in the 11A entry; the PROGRESS.md-only phone-test update can go in the same commit).
  P11.1 has no screen, so there is no phone test. Then **P11.2 Annotation model & undo/redo** in a fresh session.
  Earlier next-step note: owner commits 10A (+ `AGENTS.md`) with the message in the 10A entry. Then **Phase 11 — Annotation
  engine**, P11.1 CoordinateMapper (one step per session; Claude Code, or Codex via `AGENTS.md`).
  Earlier next-step note: owner builds 10A in Android Studio (Gradle sync first: new module `:feature:tools-create`), pastes
  any error lines, then runs the 10A phone test plan and the Phase 10 "Done when"; commits with the message in the
  10A entry. Phase 9 "Done when" (25 MB scan; protected output in Chrome and Adobe Reader) still to confirm if not
  already covered. Then **Phase 11 — Annotation engine** (one step per session). Owner still owes the Phase 6 phone test (phase gate: each phase's "Done when" on a real phone).
- **Owner rule (2026-12-03):** Claude edits files only and runs no Gradle builds; it tells the owner when to build in
  Android Studio, fixes pasted errors, and doesn't commit. Use a fresh session per step.
- **Owner rule (2026-12-02):** don't write new tests (unit, screenshot, instrumented) in any phase; still run the full
  build check. This overrides the test parts of CLAUDE.md and the Step DoD.
- **Branch:** `main`

## Open decisions
None.

## Dropped screens
None. (Every canvas screen is assigned to a step in BUILD_PLAN; record here any screen dropped on purpose, with the reason.)

## Session plan (steps grouped to save usage; one full check per session)
- 2A: P2.1 + P2.2 + P2.3 ✅ · 2B: P2.4 + P2.5 ✅
- 3A: P3.1 + P3.1b ✅ · 3B: P3.2 + P3.3 ✅ · 3C: P3.4 + P3.5 ✅
- 3D (before Phase 5): record screenshot baselines on CI (open item from 3C)
- 4A: P4.1 + P4.2 + P4.3 ✅ · 4B: P4.4 ✅ · 4C: P4.5 + P4.6 ✅ (4B and 4C done in one session at the owner's request)
- 4K (canvas UI kit): P4K.1 ✅ · P4K.2 ✅ · P4K.3 ✅ · P4K.4 ✅ · P4K.5 ✅ (one step per session, 2–3 Dec)
- 5A: P5.1 ✅ · 5B: P5.2 + P5.3 ✅ · 5C: P5.4 ✅
- 6A: P6.1 ✅ · P6.2 ✅ (Android Studio agent) — build-verified 2026-12-03
- 6B: P6.3 + P6.6 ✅ (build-verified 2026-12-03) · 6C: P6.4 ✅ (Android Studio agent) + P6.5 ✅ (build-verified 2026-12-03)
- 7A (Claude): P7.1 + P7.3 + P7.4 ✅ (build-verified 2026-12-03) · 7B (Claude): P7.5 + P7.8 + dummy Copy PDF ✅ (build-verified
  2026-12-03) · 7C-1 (agent): P7.2 ✅ (build-verified 2026-12-03) · 7C-2 (Claude Code since 2026-12-03, owner's
  decision; was agent): P7.6 + P7.7 ✅ (build-verified and phone-tested 2026-12-03) · 7D (Claude): review + Phase 7
  "Done when" ✅ (written 2026-12-03, not build-verified). Agent
  steps follow `docs/AGENT_MODE_RULES.md`.
- 8A (Claude): P8.1 Merge + groundwork (module `feature:tools-pages`, tool options through the worker, Merge / Split /
  Extract processors) ✅ (build-verified 2026-12-04) · 8B (Claude): P8.4 Extract + P8.3 Split ✅ (build-verified and run on a
  phone 2026-12-04) · 8C (Claude): P8.2 Page organizer + Phase 8 "Done
  when" ✅ (build-verified and run on a phone 2026-12-04). Decided 2026-12-03, revised the same day: the owner wants Claude Code for all of Phase 8 (no agent steps).
- 9A (Claude Code): P9.1 Compress + P9.2 Protect + P9.3 Unlock + Phase 9 "Done when" write-up, all in one session
  (new module `feature:tools-security`) ✅ (build-verified and run on a phone 2026-12-04).
- 10A (Claude Code): P10.1 Images to PDF + P10.2 Create sheet + P10.3 Scan + Phase 10 "Done when" write-up, all in one
  session (new module `feature:tools-create`) ✅ (build-verified and run on a phone 2026-12-04).
- Later: Phase 11 stays one step per session.
- 11A (Claude Code): P11.1 CoordinateMapper (pure Kotlin in `core:model/geometry`) — written 2026-12-04, not
  build-verified → ✅ build-verified 2026-12-04. Docs sync of every rules `.md` file ran beside it in a separate session (2026-12-04).
- 11B (Claude Code): P11.2 Annotation model & undo/redo (`core:model` `annotation/` + `core:domain` `annotation/`) —
  written 2026-12-04, not build-verified → ✅ build-verified 2026-12-04.
- 11C (Claude Code): P11.3 Drawing layer (new module `feature:annotate`, `PageGeometryRepository`, kit
  `PageListZoomState` + `PaperloomTheme.inks`) — written 2026-12-05, not build-verified → ✅ build passed 2026-12-05
  (owner, `2c4d3ce`); ✅ works on the phone 2026-12-05 (owner).
- 11D (Claude Code): P11.4 Text markup & objects (`feature:annotate` objects + selection, `core:domain`
  `AnnotationContentRepository` / `snapToTextLines`, `core:pdf` reader, kit `TextEntryDialog`) — written 2026-12-05,
  not build-verified → ✅ build passed 2026-12-05 (owner, `2c7735b`); ✅ works on the phone 2026-12-05 (owner).
- 11E (Claude Code): P11.5 Annotation writer (`core:domain` `AnnotationWriterRepository`, `core:pdf`
  `annotation/write/`) — written 2026-12-05, not build-verified → ✅ build passed and works on the phone 2026-12-05
  (owner, `e064c4b`).
- 11F (Claude Code): P11.6 Save flow (`feature:annotate` save sheet / dialogs / draft, `core:data` draft repository,
  writer session tag, `RenderSessionCache.refresh`) — written 2026-12-05, not build-verified → ✅ build passed and works
  on the phone 2026-12-05 (owner, `c3ca06c`, `2f0555a`).
- 12A (Claude Code): P12.1 Signature pad (new module `feature:sign`, `core:domain` `SignatureRepository`, `core:data`
  `FileSignatureRepository` + `SignaturePng`, `core:model` `signature/`, signature inks and sizes in `core:ui`) —
  written 2026-12-05, not build-verified. → ✅ build passed and works on the phone 2026-12-05 (owner, `4b4a7d5`).
- 12B (Claude Code): P12.2 Signature placement (`feature:sign` placement screen, dock, save sheet; `core:model`
  `Annotation.Image.transparent`; `core:pdf` `TransparentPicture`; Files / viewer / `:app` entry points) — written
  2026-12-05, not build-verified. → ✅ build passed and works on the phone 2026-12-05 (owner).
- 12C (Claude Code): P12.3 Form fill (`feature:sign` `form/` screen and `FormFillRoute`; `core:domain`
  `FormRepository`; `core:pdf` `PdfBoxFormRepository` + `FormFieldReader` / `FormFieldWriter` + `di/FormModule`;
  `core:model` `form/`; form inks and sizes in `core:ui`; `:app` picker entry) — written 2026-12-05, not
  build-verified. → ✅ build passed and works on the phone 2026-12-05 (owner).
- 12D (Claude Code): P12.4 Watermark (`feature:tools-security` `watermark/` screen and `WatermarkRoute`; `core:model`
  `Watermark.kt` + `ToolOptions.Watermark`; `core:pdf` `WatermarkProcessor` + `watermark/WatermarkStamp` +
  `di/StampToolsModule`; watermark ink and sizes in `core:ui`; `:app` destination) — written 2026-12-05, not
  build-verified. → ✅ build passed and works on the phone 2026-12-05 (owner).
- 12E (Codex): P12.5 Page numbers (six formats and positions, start number, cover toggle, real-page preview and
  numbered PDF output through the tool framework) — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 13A (Codex): P13.1 Splash & first run (native and Compose splash, welcome, Files access and scoped fallback)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).
- 13B (Codex): P13.2 Settings (main) (appearance, save defaults, preview cache and Settings rows)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).
- 13C (Codex): P13.3 About & licenses (installed version, offline documents and OSS notices)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).
- 13D (Codex): P13.4 Billing core (Play catalog, verification, acknowledgement, pending state, cache and restore)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).
- 13E (Codex): P13.5 Paywall, Feature locked, Welcome to Pro (Play pricing and restore, registry-based gating)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).
- 13F (Codex): P13.6 Ads (Home native card, Result exit interstitial and consent options)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15A (Codex): P15.1 OCR (searchable PDF tool, Scan review option and Viewer entry)
  — written 2026-12-06, not build-verified.

- 15B (Codex): P15.2 Text selection (word handles, magnifier, Copy, Highlight and Share)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15C (Codex): P15.3 Reader settings (PDF colour treatments, scrolling, brightness and keep awake)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15D (Codex): P15.4 Dark mode (startup, shared surfaces, window icons and contrast audit)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15E (Codex): P15.5 Outline + My bookmarks (Contents tabs, local PDF destinations and personal page bookmarks)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15F (Codex): P15.6 Read aloud (offline TTS, sentence highlights and Android media controls)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15G (Codex): P15.7 More menu + Link confirm (Viewer actions, local jumps and confirmed web URLs)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15H (Codex): P15.8 Library upgrades (multi-select, sort/filter, folders, move and info)
  — written 2026-12-06, not build-verified.
  → ✅ Build passed and works on the phone 2026-12-06 (owner).

- 15I (Codex): P15.9 Global search (filename and tool matches, optional PDF text, exact-page results)
  — written 2026-12-06, not build-verified.
  → ✅ build passed and works on the phone 2026-12-06 (owner).

- 16A (Codex): P16.1 Annotation list, Stamp picker, Colour picker, Note editor
  — written 2026-12-06, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 16B (Codex): P16.2 Type signature — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 16C (Codex): P16.3 Insert pages — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 16D (Codex): P16.4 Crop and Resize — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 16E (Codex): P16.5 Header & footer, Metadata and Bookmarks editor — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 16F (Codex): P16.6 PDF to images and PDF to text — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 17A (Codex): P17.1 Encrypted storage — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 17B (Codex): P17.2 PIN, biometrics, cooldowns and recovery code — written 2026-12-07, not build-verified.
- 17C (Codex): P17.3 Vault screen and document access written 2026-12-07, pending owner verification.
  → ✅ build passed and works on the phone 2026-12-07 (owner).
- 17D (Codex): P17.4 App lock — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 18A (Codex): Phase 18 Batch A, Translate, Text to PDF and Clean up — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).
- 18B (Codex): Phase 18 Batch B, Extract images, Grayscale, Word count and Document info — written
  2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).
- 18C (Codex): Phase 18 Batch C, five Pro tools — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).
- 18D (Codex): Phase 18 Batch D, Language, Trash, Help and Feedback — written 2026-12-07, not build-verified.
  → ✅ build passed and works on the phone 2026-12-07 (owner).

- 18E (Codex): Phase 18 Batch E, onboarding, release notes, notifications, Play review and Tool info — written
  2026-12-07, awaiting owner verification.
  → ✅ Build passed and works on the phone 2026-12-07 (owner).

- 14A (Codex): P14.1 Performance — written 2026-12-08, not build-verified. → ✅ build passed and works on the phone
  2026-12-08 (owner).
- 14B (Codex): P14.2 Memory & low-end — written 2026-12-08, not build-verified. → ✅ build passed and works on
  the phone 2026-12-08 (owner).
- 14C (Codex): P14.3 Accessibility audit — written 2026-12-08, not build-verified. → ✅ build passed and works
  on the phone 2026-12-08 (owner).
- 14D (Codex): P14.4 Privacy & security — written 2026-12-08, not build-verified. → ✅ build passed and works
  on the phone 2026-12-08 (owner).
- 14E (Codex): P14.5 Release config — written 2026-12-08, not build-verified.

- 19A (Codex): P19.1 Analytics foundation — written 2026-12-08, not build-verified.

- 20C (Codex): P20.3 Interstitial and placement verification — written 2026-12-08, not build-verified.
  → ✅ build passed and works on the phone 2026-12-08 (owner).

- 19C (Codex): P19.1 direct editor save analytics — written 2026-12-08, not build-verified.
  → ✅ build passed and works on the phone 2026-12-08 (owner).
- 19D (Codex): P19.1 paywall, purchase and displayed errors — written 2026-12-08, not build-verified.
- 5D (Codex): P5.4 Home refresh — written 2026-12-09, not build-verified.
- 3E (Codex): P3.1b navigation and Home motion follow-up — written 2026-12-09, not build-verified.
- 3F (Codex): P3.1b scroll edge animations — written 2026-12-09, not build-verified.

## Phase 19 checklist
- [ ] P19.1 Analytics foundation and event coverage
  (Codex, 19A) — app and tool instrumentation written. DebugView and direct editor save coverage remain open.
  (Codex, 19C) — direct Annotate, Fill & Sign and Form Fill save events written. DebugView, commerce and
  screen-error coverage remain open.
  ✅ Direct editor saves passed the owner build and phone check on 2026-12-08. DebugView remains open.
  (Codex, 19D) — paywall entry, verified checkout and displayed Viewer/Paywall errors written. Play/DebugView owed.
- [ ] P19.2 Remote Config
  (Codex, 19B) — animated dialog and remote flags written. Configured device checks pending.
- [ ] P19.3 Cloud Messaging
  (Codex, 19B) — topic, permission, subscription and service written. Device delivery pending.
- [ ] P19.4 Crashlytics dependency
  (Codex, 19B) — existing dependency and opt-in configuration reviewed.
- [ ] P19.5 App Check
  (Codex, 19B) — Play Integrity provider written. Console registration and Play install verification pending.
- [ ] P19.6 Performance Monitoring
  (Codex, 19B) — SDK and plugin wired. Release build and telemetry verification pending.

## Phase 20 checklist
- [x] P20.1 AdMob configuration
  (Codex, 20A) — independent placement IDs and sample banner IDs written. AdMob device verification pending.
  ✅ Owner confirmed build and phone operation on 2026-12-08. Production unit verification remains open.
- [x] P20.2 Dismissible Home and Result banners
  (Codex, 20A) — Home banner written. Result banner and device checks remain open.
  (Codex, 20B) — Result banner written. Build and ad device checks pending.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Full placement verification remains open under P20.3.
- [x] P20.3 Interstitial and placement verification
  (Codex, 20C) — written 2026-12-08, not build-verified. UMP, Pro, Remote Config, no-fill and cap checks owed.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Full configured AdMob acceptance is still open.

## Phase 18 checklist
- [x] Batch A Translate, Text to PDF and Clean up
  (Codex, 18A) — written 2026-12-07, not build-verified. Gradle sync and phone checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] Batch B Extract images, Grayscale, Word count and Document info
  (Codex, 18B) — written 2026-12-07, not build-verified. Phone checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] Batch C Digital signature, Permissions, Bates numbering, N-up and Add link
  (Codex, 18C) — written 2026-12-07, not build-verified. Phone and Adobe signature-panel checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner). Adobe verification was not separately reported.
- [x] Batch D Language, Trash, Help and Feedback
  (Codex, 18D) — written 2026-12-07, not build-verified. Phone checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] Batch E Onboarding 2 and 3, What's new, Notification education, Play review and Tool info
  (Codex, 18E) — Gradle sync, build, phone and Play review checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).

## Phase 17 checklist
- [x] P17.1 Encrypted storage
  (Codex, 17A) — written 2026-12-07, not build-verified; setup and reopening after reboot owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P17.2 PIN, biometrics, growing cooldown and recovery code
  (Codex, 17B) — written 2026-12-07, not build-verified; PIN, biometric, retry and recovery checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P17.3 Vault screen and document access
  (Codex, 17C) — written 2026-12-07, not build-verified.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P17.4 App lock
  (Codex, 17D) — written 2026-12-07, not build-verified. App lock and Phase 17 acceptance checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [ ] Phase 17 "Done when" (file isolation, recovery, screenshot protection, restart and fingerprint changes)

## Phase 16 checklist
- [x] P16.1 Annotation list, Stamp picker, Colour picker, Note editor
  (Codex, 16A) — written 2026-12-06, not build-verified; list navigation, stamp and ink persistence, and note edits owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P16.2 Type signature
  (Codex, 16B) — written 2026-12-07, not build-verified; library reload, placement and PDF export phone checks owed.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P16.3 Insert pages
  (Codex, 16C) — written 2026-12-07, not build-verified; verify all four sources and ordering in the saved copy.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P16.4 Crop and Resize
  (Codex, 16D) — written 2026-12-07, not build-verified; verify page scopes, visible bounds and PDF output sizes.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P16.5 Header & footer, Metadata, Bookmarks editor
  (Codex, 16E) — written 2026-12-07, not build-verified; verify stamped pages, metadata removal and saved outline.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [x] P16.6 PDF to images and PDF to text
  (Codex, 16F) — written 2026-12-07, not build-verified; verify all save destinations and both text variants.
  ✅ Build passed and works on the phone 2026-12-07 (owner).
- [ ] Phase 16 "Done when" (printing, Adobe outline, 50-page 300 DPI export)

## Phase 15 checklist
- [ ] P15.1 OCR
  (Codex, 15A) — written 2026-12-06, not build-verified; English, Hindi and Scan review phone tests owed.
- [x] P15.2 Text selection
  (Codex, 15B) — written 2026-12-06, not build-verified; Viewer and Annotate phone tests owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `924ba09`.
- [x] P15.3 Reader settings
  (Codex, 15C) — written 2026-12-06, not build-verified; layouts, theme and window behaviour phone tests owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner).
- [x] P15.4 Dark mode
  (Codex, 15D) — written 2026-12-06, not build-verified; dark-mode phone audit and launch checks owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `56de9f6`.
- [x] P15.5 Outline + My bookmarks
  (Codex, 15E) — written 2026-12-06, not build-verified; outline navigation and bookmark persistence checks owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `164ff59`.
- [x] P15.6 Read aloud
  (Codex, 15F) — written 2026-12-06, not build-verified; playback, voice and media-notification phone tests owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `ee20336`.
- [x] P15.7 More menu + Link confirm
  (Codex, 15G) — written 2026-12-06, not build-verified; menu actions, web confirmation and rotated hits owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `5b4175a`.
- [x] P15.8 Library upgrades
  (Codex, 15H) — written 2026-12-06, not build-verified; bulk actions, scoped moves and metadata phone tests owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `c137535`.
- [x] P15.9 Global search
  (Codex, 15I) — written 2026-12-06, not build-verified; search and navigation phone checks owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `4b825e2`.
- [ ] Phase 15 "Done when" (OCR in Chrome, no dark flashes, three-file Merge)

## Phase 14 checklist — deferred by owner on 2026-12-06
Resume at P14.1 when the owner returns to release hardening.
- [x] P14.1 Performance
  (Codex, 14A) — written 2026-12-08, not build-verified. Profile generation and phone measurements owed.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Profile generation and measurements still owed.
- [x] P14.2 Memory & low-end
  (Codex, 14B) — written 2026-12-08, not build-verified. The 2–3 GB device checks are pending.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Dedicated low-memory results were not reported.
- [x] P14.3 Accessibility audit
  (Codex, 14C) — written 2026-12-08, not build-verified. TalkBack and 200% font checks are pending.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Dedicated accessibility results still owed.
- [x] P14.4 Privacy & security review
  (Codex, 14D) — written 2026-12-08, not build-verified. Release manifest and phone checks are pending.
  ✅ Build passed and works on the phone 2026-12-08 (owner). Release manifest and Data safety remain open.
- [ ] P14.5 Release config
  (Codex, 14E) — written 2026-12-08, not build-verified. R8 smoke tests and mapping upload proof are pending.
- [ ] P14.6 Store & Play Console
  (Codex, 14F) — listing, graphic, screenshot preview set, policy and Console handoff prepared.
  Shipping-build and Play Console verification remain open.
- [ ] P14.7 Closed testing
  (Codex, 14G) — setup, tester matrix, and acceptance criteria documented. Closed track status remains unverified.
- [ ] Phase 14 release acceptance

## Phase 13 checklist
- [x] P13.1 Splash & first run
  (Codex, 13A) — written 2026-12-06, not build-verified; phone tests owed (steps in the 13A log).
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `bd72240`.
- [x] P13.2 Settings (main)
  (Codex, 13B) — written 2026-12-06, not build-verified; phone tests owed (steps in the 13B log).
  ✅ Build passed and works on the phone 2026-12-06 (owner).
- [x] P13.3 About & licenses
  (Codex, 13C) — written 2026-12-06, not build-verified; phone tests owed (steps in the 13C log).
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `62bbc8e`.
- [x] P13.4 Billing core
  (Codex, 13D) — written 2026-12-06, not build-verified; startup smoke check owed (no purchase screen yet).
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `d971aac`.
- [x] P13.5 Paywall, Feature locked, Welcome to Pro
  (Codex, 13E) — written 2026-12-06, not build-verified; phone and Play testing owed (steps in the 13E log).
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `6358ba1`.
- [x] P13.6 Ads (optional)
  (Codex, 13F) — written 2026-12-06, not build-verified; phone and configured AdMob tests owed.
  ✅ Build passed and works on the phone 2026-12-06 (owner), committed `f37b56e`.
- [ ] Phase 13 "Done when" (numbered licence-tester purchase, reinstall/Restore and refund checks at phase close)

## Phase 12 checklist
- [x] P12.1 Signature pad
  (Claude Code, 12A) — written 2026-12-05, not build-verified; phone test owed (steps in the 12A entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner), committed `4b4a7d5`.
- [x] P12.2 Signature placement
  (Claude Code, 12B) — written 2026-12-05, not build-verified; phone test owed (steps in the 12B entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner), committed in `55e3f55`.
- [x] P12.3 Form fill
  (Claude Code, 12C) — written 2026-12-05, not build-verified; phone test owed (steps in the 12C entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner).
- [x] P12.4 Watermark
  (Claude Code, 12D) — written 2026-12-05, not build-verified; phone test owed (steps in the 12D entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner).
- [x] P12.5 Page numbers
  (Codex, 12E) — written 2026-12-06, not build-verified; phone test owed (steps in the 12E entry).
  ✅ Build passed and works on the phone 2026-12-06 (owner).
- [ ] Phase 12 "Done when" (a signed + flattened offer letter can't be edited in another app; a government form
  fills, saves and reopens with values intact)

## Phase 11 checklist
- [x] P11.1 CoordinateMapper (Claude Code, 11A) — written 2026-12-04, build-verified 2026-12-04 (no screen: no phone test)
- [x] P11.2 Annotation model & undo/redo (Claude Code, 11B) — written 2026-12-04, build-verified 2026-12-04 (no screen:
  no phone test)
- [x] P11.3 Drawing layer (Claude Code, 11C) — written 2026-12-05, not build-verified; phone test owed (steps in the
  11C entry). Build passed 2026-12-05 (owner), committed `2c4d3ce`; tick once the phone test is confirmed.
  ✅ Works on the phone 2026-12-05 (owner).
- [x] P11.4 Text markup & objects
  (Claude Code, 11D) — written 2026-12-05, not build-verified; phone test owed (steps in the 11D entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner), committed `2c7735b`.
- [x] P11.5 Annotation writer
  (Claude Code, 11E) — written 2026-12-05, not build-verified; no screen yet (P11.6 calls it): smoke test only.
  ✅ Build passed and works on the phone 2026-12-05 (owner), committed `e064c4b`.
- [x] P11.6 Save flow
  (Claude Code, 11F) — written 2026-12-05, not build-verified; phone test owed (steps in the 11F entry).
  ✅ Build passed and works on the phone 2026-12-05 (owner), committed `c3ca06c` + build fix `2f0555a`.
- [x] Phase 11 "Done when" (ink and highlights in the right place in Chrome on rotated and cropped pages at any
  zoom; killing the app mid-edit offers restore)
  ✅ Owner confirms the build passed and P11.6 works on the phone 2026-12-05 (Phase 11 complete).

## Phase 10 checklist
- [x] P10.1 Images to PDF (Claude Code, 10A) — written 2026-12-04, build-verified and run on a phone 2026-12-04
- [x] P10.2 Create sheet + Blank PDF + Import (Claude Code, 10A) — written 2026-12-04, build-verified and run on a phone 2026-12-04
- [x] P10.3 Scan + Scan review (Claude Code, 10A) — written 2026-12-04, build-verified and run on a phone 2026-12-04
- [x] Phase 10 "Done when" — steps written in the 10A entry; not checked yet (5-page scan → one clean PDF in under
  30 s; 40-photo Images to PDF without running out of memory) — **passed on the owner's phone 2026-12-04**

## Phase 9 checklist
- [x] P9.1 Compress (Claude Code, 9A) — build-verified and run on a phone 2026-12-04
- [x] P9.2 Protect (Claude Code, 9A) — build-verified and run on a phone 2026-12-04
- [x] P9.3 Unlock (Claude Code, 9A) — build-verified and run on a phone 2026-12-04
- [x] Phase 9 "Done when" — steps written in the 9A entry; not checked yet (25 MB scan smaller and never larger;
  protected output asks for its password in Chrome and Adobe Reader) — **passed on the owner's phone 2026-12-04**

## Phase 8 checklist
- [x] P8.1 Merge (Claude, 8A, with Phase 8 groundwork) — build-verified 2026-12-04; run on a phone 2026-12-04 (Phase 8
  "Done when")
- [x] P8.2 Page organizer (Claude, 8C) — build-verified and run on a phone 2026-12-04
- [x] P8.3 Split (Claude, 8B) — build-verified and run on a phone 2026-12-04
- [x] P8.4 Extract pages (Claude, 8B) — build-verified and run on a phone 2026-12-04
- [x] Phase 8 "Done when" (8C) — passed on the owner's phone 2026-12-04 (big merge, outputs open in Chrome and
  another PDF app); per-tool corpus tests not written (owner rule)

## Phase 7 checklist
- [x] P7.1 Tool registry (Claude, 7A) — build-verified and phone-tested 2026-12-03
- [x] P7.2 Tools hub (Android Studio agent, 7C-1) — build-verified and run on a phone 2026-12-03; reviewed by Claude
- [x] P7.3 File picker (Claude, 7A) — build-verified and phone-tested 2026-12-03
- [x] P7.4 ToolScaffold (Claude, 7A) — build-verified and phone-tested 2026-12-03
- [x] P7.5 Processing (Claude, 7B) — build-verified and run on a phone 2026-12-03
- [x] P7.6 Result (Claude Code, 7C-2; was Android Studio agent until 2026-12-03) — build-verified and phone-tested 2026-12-03
- [x] P7.7 Save as sheet (Claude Code, 7C-2; was Android Studio agent until 2026-12-03) — build-verified and
  phone-tested 2026-12-03
- [x] 7D: debug picker shortcuts removed; Phase 7 "Done when" passed on a phone (2026-12-03); 7D build not yet verified
- [x] P7.8 Failure path (Claude, 7B) — build-verified and run on a phone 2026-12-03

## Phase 6 checklist
- [x] P6.1 Viewer core (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P6.2 Open from other apps (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P6.3 Password dialog (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P6.4 Thumbnails (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P6.5 Search in document (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P6.6 Error states (build-verified 2026-12-03; not tried on a phone) · **phone-tested by the owner 2026-12-04**

## Phase 5 checklist
- [x] P5.1 Files screen (not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P5.2 File actions sheet (built; share/print not yet checked on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P5.3 Rename & Delete (built; rename/delete/undo not yet checked on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P5.4 Home
  (Codex, 5D) — Home refresh written 2026-12-09, not build-verified. Phone test owed.

## Phase 4K checklist (canvas UI kit)
- [x] P4K.1 Token check & tool groups
- [x] P4K.2 App chrome (bottom bar, FAB, title bar, section header)
- [x] P4K.3 Library pieces (PDF thumbnail, file row/card, filter chips, quick-action tile, continue-reading card, PRO badge)
- [x] P4K.4 Sheets, lists & forms
- [x] P4K.5 Gallery & app shell

## Phase 4 checklist
- [x] P4.1 PDF engine
- [x] P4.2 Page renderer (real rendering not run on a device yet)
- [x] P4.3 Temp files
- [x] P4.4 File layer (not tried on a phone) · **phone-tested by the owner 2026-12-04**
- [x] P4.5 Persistence (migration tests not written — owner rule)
- [x] P4.6 Page operations engine (output not yet checked in Chrome/other apps) · **phone-tested by the owner 2026-12-04**

## Phase 3 checklist
- [x] P3.1 Tokens (fonts still system fallback — see log)
- [x] P3.1b Motion & interaction system
  (Codex, 3E) — navigation and Home motion follow-up written 2026-12-09, not build-verified. Phone test owed.
  (Codex, 3F) — scroll edge animations written 2026-12-09, not build-verified. Phone test owed.
- [x] P3.2 Basic components
- [x] P3.3 Containers & feedback
- [x] P3.4 Content components
- [x] P3.5 Gallery & screenshot tests, error demo (**open:** record baselines on CI)

## Phase 2 checklist
- [x] P2.1 Core types
- [x] P2.2 Error framework (error demo screen → shown in the component gallery, P3.5)
- [x] P2.3 Navigation contracts
- [x] P2.4 Test infrastructure
- [x] P2.5 Test PDF collection (real-world samples still owed, see log)

## Phase 0 checklist
- [x] P0.1 Name & package — ADR-001 (`com.paperloom.pdf`)
- [x] P0.2 File-access strategy — ADR-002 (All files access + no-permission fallback)
- [x] P0.3 Min SDK — ADR-003 (28; target 37)
- [x] P0.4 Rendering engine — ADR-004 (PdfRenderer + PdfBox behind interfaces)
- [x] P0.5 Error catalogue — ADR-006
- [x] P0.6 Privacy stance — ADR-007
- [x] P0.7 Analytics events — ADR-008
- [x] P0.8 Repo setup — CLAUDE.md, PROGRESS.md, docs/
- [x] Extra: Design system & motion — ADR-009 (debounced clicks, press scale, mesh gradient, transitions)

## Phase 1 checklist
- [x] P1.1 Project & modules
- [x] P1.2 Dependencies
- [x] P1.3 Build variants
- [x] P1.4 Code quality
- [x] P1.5 CI (GitHub Actions)
- [x] P1.6 Debug safety nets (gallery menu entry moved to P3.5)
- [x] P1.7 Logging

## Log

### 2026-12-09 — P3.1b Scroll edge animations (session 3F, Codex)
- **Status:** written, not build-verified.
- **Canvas:** uses the existing Home, Files, Tools and Settings layouts.
- **Decisions:** one shared edge fade grows stronger during scrolling and settles after it stops. The active edge
  indicates more content in that direction. Remove animations disables the effect.
- **What was built:** `core:ui` adds `ScrollEdgeFade.kt`. `HomeScreen.kt`, `FilesScreen.kt`,
  `ToolsHubScreen.kt` and `SettingsScreen.kt` apply it to their existing vertical viewports.
  Module READMEs and BUILD_PLAN record the change.
- **Follow-ups:** owner build and phone verification.
- **Phone test:**
  1. Scroll Home, Tools and Settings to the middle, then to both ends. Check that the fades subtly strengthen
     during motion and clear on an edge when there is nothing more to scroll toward.
  2. Repeat in Files list and grid with enough PDFs to scroll. Confirm taps, selection and pull-to-refresh work.
  3. Try a short list, dark mode and Remove animations. A short list and reduced motion should show no fade.
- **Commit message:** `P3.1b: Animate scroll edges on main screens (session 3F, Codex)`

### 2026-12-09 — P3.1b Navigation and Home motion (session 3E, Codex)
- **Status:** written, not build-verified.
- **Canvas:** existing screen layouts and navigation routes are reused.
- **Decisions:** use shared motion timings and a small depth cue for stack navigation. Sibling tabs use a short rise
  on entry. System reduced motion makes those transitions instant.
- **What was built:** `core:ui` `PaperloomTransitions.kt` updates directional pushes, pops and tab switches.
  `feature:home` `HomeScreen.kt` crossfades the reading card and animates the existing Create PDF backdrop blur.
  Both module READMEs and BUILD_PLAN record the changes.
- **Follow-ups:** owner build and phone verification.
- **Phone test:**
  1. Switch from Home to other bottom tabs and back. Check the subtle rise and fade.
  2. Open Search or a tool from Home. Check the forward transition and return with Back or a back gesture.
  3. Open a PDF and return Home to check the reading card crossfade. Tap + and dismiss to check the blur transition.
  4. Turn on Remove animations and repeat. Navigation and Home state changes should settle immediately.
- **Commit message:** `P3.1b: Refine navigation and Home motion (session 3E, Codex)`

### 2026-12-09 — P5.4 Home refresh (session 5D, Codex)
- **Status:** written, not build-verified.
- **Canvas:** owner-approved revised Home mockup. The existing Recent empty card and reading hero styling are reused.
- **Decisions:** use the existing PDF import picker and tool navigation. Apply 5 dp blur to the Home layer when the
  Create PDF sheet opens on Android 12 and later. Earlier versions retain the modal dim.
- **What was built:**
  - `core:ui`: `ContinueReadingCard.kt` shares the reading hero frame across saved and first-use states.
    `PaperloomDimens.kt` defines the Home Create PDF blur radius. README records the update.
  - `feature:home`: `HomeScreen.kt` renders the first-use hero and applies the sheet backdrop blur.
    `HomeEvent.kt` and `HomeViewModel.kt` route Open PDF through the existing picker effect.
    `HomeItems.kt` selects the tiles and chips. `HomeSections.kt` renders them. `strings.xml` adds Home labels.
    README records the update.
- **Follow-ups:** owner build and phone verification.
- **Phone test:**
  1. With no reading history, open Home. Check the left-aligned prompt and Open PDF button, then scroll to the
     existing No PDFs yet card on a device with no listed PDFs.
  2. Tap Open PDF and cancel to return to Home. Repeat, open a multipage PDF, turn a page, and return Home.
     The hero should show the saved page and Continue should reopen it.
  3. Tap Sign, Split and Organize and check their file pickers. Check Protect, OCR, Extract pages and Annotate
     below Recent and verify Scan, Images, Merge and Compress still open as before.
  4. On Android 12 or newer, tap +. Confirm the Home background blurs slightly and the sheet stays sharp.
     Dismiss the sheet and check that Home is sharp again. Check light and dark themes.
- **Commit message:** `P5.4: Refresh Home reading card and shortcuts (session 5D, Codex)`

### 2026-12-09 — Debug-only Pro and ads master switch
- **Status** Written. Verify the development switch and a Free release build on the phone.
- **What changed** Debug Settings can simulate Pro for access and ads. Billing purchases, acknowledgement, and
  cache still use verified Play state. The release variant has no toggle and returns the verified access flow.
  Production readiness checks are in the checklist at the repo root.
- **Commit message** Add debug-only Pro and ads master switch


### 2026-12-09 — Home and Settings notification permission (Codex)
- **Status** Written. No Gradle sync needed. Build and phone checks pending.
- **What changed** Home shows a notification explanation until Android allows notifications. The system prompt
  opens only on tap. Settings links to the app's Android notification controls while notifications are disabled.
  Processing notifications and the separate opt-in for Firebase updates retain their existing behavior.
- **Phone test** Deny from Home, return to Home, open the Settings card and grant access in Android Settings.
  Return and verify both cards disappear. Revoke permission and verify they return.
- **Commit message** Add Home notification disclaimer and Settings recovery card


### 2026-12-08 — P19.1 paywall, purchase and displayed errors (session 19D, Codex)
- **Status:** Written, not build-verified or committed. No Gradle sync needed. Recorded 19C owner verification.
- **Design:** No new screen. The existing Share usage data setting also controls these events.
- **Decisions:** Purchase completion requires a verified Play PURCHASED callback that matches the product of a
  checkout tracked in the current app process. The local attempt is consumed once. Monthly and yearly use the
  same Play product, so analytics uses the selected plan. Restore, pending and cancellation do not count.
  A callback received without the original in-memory checkout is not attributed.
- **Files:** `CheckoutAnalytics.kt` and `PlayEntitlementRepository.kt` correlate verified Play callbacks.
  `PurchaseReporter.kt`, `UsageAnalytics.kt`, and `FirebaseUsageAnalytics.kt` carry the safe payload.
  `ProNavigation.kt`, `PaywallScreen.kt`, `PaperloomNavHost.kt`, `ViewerNavigation.kt` and `ViewerScreen.kt`
  record paywall presentation and displayed errors. Module READMEs, ADR-008 and the build plan record the scope.
- **Phone test:**
  1. Opt in on a configured release with DebugView. Open Pro directly and from a locked tool. Verify
     paywall_shown uses direct and the fixed tool ID respectively.
  2. With a Play licence tester, purchase an eligible plan. Verify one purchase_completed with only its plan label.
     Cancel another checkout, attempt Restore and use a pending test payment. Verify none counts as completed.
     If a pending payment completes while its checkout process remains active, verify it counts once.
  3. Open a disposable unreadable PDF and trigger a visible Paywall pricing or Restore error. Verify error_shown
     contains only the matching screen and catalogue code. Repeat with usage sharing off and check no event arrives.
- **Follow-ups:** Configured Firebase DebugView and Play tester evidence are pending. Error instrumentation covers
  the Viewer and Paywall surfaces in this session. Phase 20 configured acceptance remains open.
- **Commit message:** `P19.1: Track paywall, verified purchases and displayed errors (session 19D, Codex)`

### 2026-12-08 — P19.1 direct editor save analytics (session 19C, Codex)
- **Status:** Written, not build-verified, not committed. No Gradle sync needed. Reviewed the P20.3 diff and
  recorded its owner verification while keeping configured AdMob acceptance open.
- **Update 2026-12-08:** Owner confirms build passed and works on the phone. DebugView evidence remains open.
- **Design:** No new screen. Uses the existing Share usage data preference.
- **What was built:**
  - Core Domain: `EditorSaveReporter.kt` and `README.md` define a write-completion reporting contract.
  - Core Analytics: `UsageAnalytics.kt` and `README.md` add the typed editor outcome.
  - App: `FirebaseUsageAnalytics.kt` maps the event to Firebase using the existing opt-in. `README.md` records it.
  - Annotate: `AnnotateSaver.kt`, `AnnotateViewModel.kt`, `AnnotateSaveFlow.kt` and `README.md` wire save outcomes.
  - Sign: `SignViewModel.kt`, `SignSaveFlow.kt`, `FormFillViewModel.kt`, `FormSaveFlow.kt` and `README.md`
    wire Fill & Sign and Form Fill save outcomes.
  - Docs: `docs/BUILD_PLAN.md` and ADR-008 record the event names, parameters and boundaries.
- **Phone test:**
  1. On an Analytics-configured release with DebugView enabled, turn Share usage data off. Save a disposable
     Annotate PDF. Verify the file is saved and DebugView receives no editor save event.
  2. Enable Share usage data. Save a disposable PDF from Annotate, Fill & Sign and Form Fill. Verify one
     editor_save_succeeded per write with the matching tool ID.
  3. Cancel a save and verify there is no completion event. If a disposable provider can reject a write after
     the save starts, verify editor_save_failed carries only the tool ID and catalogue error code.
- **Follow-ups:** Paywall, purchase and screen-error events remain open in P19.1. Configured Firebase evidence and
  Phase 20 acceptance remain open.
- **Commit message:** `P19.1: Track direct editor save outcomes (session 19C, Codex)`

### 2026-12-08 — P20.3 Interstitial and placement verification (session 20C, Codex)
- **Status:** Written, not build-verified, not committed. Reviewed `91ab8ad` and the preceding placement work.
  No Gradle sync needed. Configured device checks remain open.
- **Update 2026-12-08:** Owner confirms build passed and it works on the phone. Configured AdMob acceptance
  remains open. Continue the outstanding P19.1 instrumentation.
- **Design:** Reuses the existing Result actions, shared banner view and app-owned close control. Conversion
  results keep their existing banner-only placement. The legacy Home native fallback retains its own flag.
- **What was built:**
  - App: `PaperloomNavHost.kt` gates preload and exit with the current placement and entitlement. Interstitial-only
    setups can begin the UMP flow on standard Result. `ResultInterstitial.kt` enforces the process cap at show time
    and completes navigation once after dismissal or SDK show failure. `app/README.md` documents the behavior.
  - Tools: `ResultUiState.kt`, `ResultViewModel.kt`, `ResultScreen.kt` and `ToolsNavigation.kt` route automatic
    empty-result exits directly to navigation. `feature/tools/README.md` records the new exit distinction.
- **Phone and Phase 20 acceptance checks:**
  1. With a Free test install and ads allowed by UMP, check Home and both standard and conversion Results.
     Close each banner using its app close button. Verify it creates no ad click, stays hidden through
     navigation in that process, and does not dismiss the other placement.
  2. Start a fresh process and finish Merge with the test interstitial enabled. Confirm Open, Share, system
     Back and deleting the last disposable output do not show it. On a fresh successful standard Result,
     wait for the ad to load, then tap Close or Back to home. Dismiss the ad and verify navigation runs once.
     Close a second result and verify there is no second interstitial in that process.
  3. Toggle the three Remote Config placement flags individually on a configured build. Verify each switch
     controls its own placement. Also test with only Result interstitial enabled. Disable the separate
     Home native fallback flag when testing a fully ad-free Home.
  4. Verify Pro hides all placements. Check Viewer and Editor for ads. Verify denied or unavailable consent
     and offline/no-fill conditions leave the screens and exit actions usable.
- **Follow-ups:** Live AdMob fill and production IDs require a configured build. Phase 19 Firebase evidence and
  Phase 14 release acceptance remain open. No further Phase 20 implementation step is defined.
- **Commit message:** `P20.3: Harden ad gating and Result exits (session 20C, Codex)`

### 2026-12-08 — P20.2 Result banners (session 20B, Codex)
- **Update 2026-12-08** Owner confirmed the build passed and Results work on the phone (3e105a7). P20.3 is next.
- **Status** Written. Owner build and Ads device checks pending.
- **What changed** Added one app-owned slot before standard and conversion output actions. It shares the
  Home banner's rendering and is gated on active Result, consent, verified Free status, flag and unit ID.
  Result dismissal applies to both result screens for the process and leaves the Home placement independent.
- **Phone test** Run Merge, dismiss its banner, then run PDF to text and confirm it stays hidden.
  Cold-start and verify PDF to text can show its test banner. Repeat with Pro.
- **Commit message** P20.2: Add dismissible banners to successful PDF results (session 20B, Codex)


### 2026-12-08 — P20.1 and Home banner (session 20A, Codex)
- **Status** Written. Owner build and AdMob test-device checks pending.
- **What changed** Added separate Home and Result banner IDs and per-unit release eligibility. Home's fixed
  adaptive banner sits above navigation with a separate close control. UMP and verified Free ownership
  gate requests. It hides without a placeholder on no fill, and dismissal lasts for the app process.
  Existing Home native support remains available when its banner is off.
- **Next** Use the shared banner component on a successful Result. Then verify every placement.
- **Commit message** P20.1: Configure banner IDs and add dismissible Home ads (session 20A, Codex)


### 2026-12-08 — P19.2 Remote Config parameter follow-up (Codex)
- **Status** Written. Configured release and phone checks pending. No Gradle sync needed.
- **What changed** Switched the update dialog to the six supplied keys while preserving its animation,
  required and optional flows, and advertising flags. Optional prompts count fresh launches without
  counting rotation or warm resumes. The Play link validates the Paperloom package.
- **Phone test** Test an optional update every five fresh launches, then test a required update on an eligible
  Play track. Verify the custom message, latest version label, and Paperloom store link.
- **Commit message** P19.2: Match Paperloom update Remote Config parameters


### 2026-12-08 — P19.2–P19.6 Firebase services (session 19B, Codex)
- **Status** Written. Gradle sync, configured release build and Firebase console checks are pending.
- **What changed** Remote Config validates update and ads switches and drives an animated update dialog.
  Added an optional Paperloom updates subscription and foreground notification service. Firebase handles
  notification payloads in the background. Play Integrity App Check and Performance are wired for
  configured releases. Existing Crashlytics dependency and mapping integration are unchanged.
- **Phone test** Check optional and required update cases, Home native/Result interstitial flags, FCM
  notification payloads to paperloom_updates with the app open and backgrounded, opt-out, App Check
  metrics on a Play install, and Performance traces. See docs/firebase-setup.md.
- **Follow-ups** Firebase Console provisioning and runtime verification. Phase 20 still implements banner placements.
- **Commit message** Phase 19: Add release updates and Firebase services (session 19B, Codex)


### 2026-12-08 — P19.1 Analytics foundation (session 19A, Codex)
- **Status** Written, awaiting Gradle sync, build and configured-device verification.
- **What changed** Moved Firebase and AdMob roadmap work to Phases 19 and 20. Added a typed Analytics contract,
  Firebase adapter and opt-in Settings preference. Wired launcher, incoming VIEW/SEND, local PDF opening, tool
  selection and worker outcomes including OCR. Events carry only fixed IDs and error codes.
- **Follow-ups** Verify DebugView with an Analytics-configured release. Direct editor-save events, paywall,
  purchase, and broader event coverage remain open. Then continue P19.2 Remote Config.
- **Commit message** P19.1: Start Firebase Analytics with opt-in usage events (session 19A, Codex)


### 2026-12-08 — P14.7 Closed testing preparation (session 14G, Codex)
- **Status** Test handoff prepared. No app code changes. No closed-test result or release AAB verified.
- **What changed** Added the closed-test runbook with the Play requirements, tester scenarios, release evidence
  and the project's 99.5% crash-free beta target. The working copy contains owner edits expanding P14.5 and P14.6;
  the runbook calls for confirming this scope against the signed candidate.
- **Follow-ups** Verify final release configuration and public policy URL, upload the signed candidate,
  enroll authorized testers, and review the pre-launch report.
- **Commit message** P14.7: Prepare Paperloom closed testing (session 14G, Codex)


### 2026-12-08 — P14.6 Store & Play Console (session 14F, Codex)
- **Status** Play listing drafts, feature graphic and privacy policy HTML prepared. No Kotlin changes.
- **Update 2026-12-08** Owner confirmed the build passed and the app works on the phone (b868aa6).
  Console setup, the public policy URL and the expanded P14.6 scope remain open.
- **What was built** English listing, 1024 × 500 feature graphic, public policy HTML and Console handoff.
  Reused the existing 512 × 512 Play icon and Hindi listing.
- **Screenshot verification** Six synthetic-document screens captured on an isolated emulator from the owner's
  installed debug APK. Checked the Merge flow completed with 10 pages. Verify against the shipping build
  before publication.
- **Follow-ups** The owner will supply the hosted policy URL later. Review support retention disclosures, complete App
  content, license-test configuration and Data safety against the final release configuration.
- **Commit message** P14.6: Prepare Paperloom Play Store listing and review materials (session 14F, Codex)


### 2026-12-08 — Paperloom icon refresh (Codex)
- **Status** Assets updated. Build and device verification pending. No Gradle sync needed.
- **Design** Converted the owner-supplied SVG to the static vector and Lottie animation. Preserved the timed
  sheet entrances, viewfinder fade, P draw-on, scan sweep, signature draw-on, and closing reflection.
  The intro ends at five seconds. Decorative loops after that point are omitted from the splash.
- **What changed** The splash vector and Lottie JSON were refreshed. The adaptive and round launcher entries
  use the new mark with a dark background and a monochrome P and signature layer. Kotlin startup logic is unchanged.
- **Phone test** Check the launcher icon, cold-launch through the closing reflection, then cold-launch with
  Remove animations enabled and confirm the static mark.
- **Commit message** Refresh the Paperloom launcher and animated splash icon


### 2026-12-08 — Animated Paperloom splash (Codex)
- **Status** Written. Gradle sync, build, and phone checks pending.
- **Design** The owner supplied the SVG. The scanner sweeps down the page and the pen follows the signature
  stroke. The original SVG colors and shapes are preserved in the static VectorDrawable and Lottie keyframes.
- **Implementation** Reuses the Android 12+ launch theme, shared Compose splash, and existing app lock.
  The Compose intro plays roughly 1.4 seconds and waits for Lottie completion before allowing startup to proceed.
  Reduced motion and asset parse failures use the static mark. The intro is not replayed on a warm resume.
- **Phone test** Cold-launch with normal and reduced motion. Verify the icon and handoff to Home or onboarding.
  Repeat with app lock and an external PDF launch. Verify protected content remains behind the lock.
- **Release work** Phase 14 is paused at the owner's request. P14.5 verification remains pending.
- **Commit message** Animate the Paperloom splash icon with Lottie


### 2026-12-08 — P14.5 Release config (session 14E, Codex)
- **Status** Written. Gradle sync, release phone checks and mapping upload proof are pending.
- **Canvas** No new screens. The plan's optional update prompt is deferred.
- **What was built** App and root Gradle scripts plus the version catalog add release version inputs and opt-in
  Firebase Crashlytics mapping upload. Store build mode requires signing and an explicit version code. The app
  manifest and privacy disclosures describe conditional crash reporting. The release runbook lists the R8 tool checks.
- **Phone test**
  1. Install a release APK on a test phone and verify its displayed version.
  2. Run the R8 smoke matrix in docs/play-store/release-build.md and reopen the outputs.
  3. Build the Crashlytics release separately and verify the R8 mapping upload and a deobfuscated test crash.
- **Follow-ups** P14.6 after verification. Final Data safety answers must use the shipping build configuration.
- **Commit message** P14.5: Configure release versioning and Crashlytics mapping (session 14E, Codex)


### 2026-12-08 — P14.4 Privacy & security (session 14D, Codex)
- **Status** Written. Build, phone checks, and release configuration review pending. No Gradle sync needed.
- **Update 2026-12-08** Owner confirmed build and phone operation. Dedicated release manifest and Data safety
  checks remain open.
- **Canvas** No new screens.
- **What was built** App manifest and backup rules exclude private files from Android backup and device transfer.
  ExternalOpenParser accepts Android content URIs at the public activity. TimberLogger records exception types
  without raw messages; ReleaseTree still redacts output. The About privacy text covers backup, translation,
  feedback, and AdMob data. The Play Store Data safety worksheet documents the static component and URI review.
- **Phone test**
  1. Open a PDF from the Android Files app and share a PDF to Paperloom. Open a local PDF inside Paperloom.
  2. Share a tool result to an installed reader. Share a disposable Vault PDF after the confirmation prompt and
     check that the reader opens it while the share is active.
  3. Open Settings → About → Privacy policy. Verify the current text. Inspect an error report preview and a
     feedback draft with diagnostics disabled, then enabled.
- **Follow-ups** Inspect the merged release manifest with the final SDK configuration. Verify backup and transfer
  on a test install where those facilities are available. Complete the Play form against the shipping build.
- **Commit message** P14.4: Harden Android privacy boundaries (session 14D, Codex)


### 2026-12-08 — P14.3 Accessibility audit (session 14C, Codex)
- **Status** Written. Build and phone audit pending. No Gradle sync needed.
- **Update 2026-12-08** Owner confirmed the build passed and the app works on the phone. Dedicated accessibility
  results were not provided.
- **Canvas** Preserved the Result success gradient, changed its foreground, and allowed labels to wrap.
- **What was built** AppTopBar titles expose heading semantics. Home quick-action labels wrap. Result Open and
  Share buttons grow with their labels. The Result success mark and savings label use a dark foreground.
  The opaque foreground has at least 5.1:1 contrast at the emerald gradient stops in both themes.
- **Phone test**
  1. Turn on TalkBack. On Home, swipe through quick actions and Recents. Open a test PDF. Check that viewer
     actions and page controls have understandable names and a usable focus order.
  2. Use Home's Compress quick action with a test PDF. Walk through file selection, settings, processing,
     and Result with TalkBack. Check that the Result heading and actions are reachable and announced.
  3. Set font size to 200%. Repeat in light and dark modes. Check Home action labels, Result Open and Share,
     and the savings pill when it appears. Confirm text stays legible and buttons remain tappable.
- **Follow-ups** P14.4 after owner verification. P14.1 measurements and P14.2 low-memory cases remain open.
- **Commit message** P14.3: Improve Home and PDF result accessibility (session 14C, Codex)


### 2026-12-08 — P14.2 Memory & low-end (session 14B, Codex)
- **Status** Written. Build and low-memory device checks are pending. No Gradle sync needed.
- **Update 2026-12-08** Owner confirmed the build passed and the app works on the phone (e5d1fed).
  Dedicated low-memory test outcomes were not reported.
- **Canvas** No new screens.
- **What was built** PictureLoader in core:pdf bounds fallback bitmap sampling using full photo dimensions
  and releases the fallback bitmap after cropping, including on allocation failure.
  Merge uses disk-backed scratch storage. Images to PDF embeds and recycles one image at a time.
  Tool out-of-memory exceptions map to E40. Fallback formats can retain less detail for tight crops.
- **Phone test**
  1. On a 2–3 GB phone, open the 300-page corpus PDF. Scroll, jump near the end, pinch zoom, and return to page 1.
  2. Merge 10 PDFs in a known order, aiming for at least 300 pages total. Verify count and order in the output.
  3. Convert 40 images to PDF. Include a tightly cropped large image that needs the full decoder if available.
     Reopen the output and verify page count, order, and crop.
  4. If a job runs out of memory, confirm E40 and verify that no incomplete result is offered for saving.
- **Follow-ups** P14.3 after owner verification. P14.1 profile generation and benchmark results remain open.
- **Commit message** P14.2: Bound fallback photo decoding for low-memory devices (session 14B, Codex)


### 2026-12-08 — P14.1 Performance (session 14A, Codex)
- **Status** Written. Gradle sync, build, profile generation and physical phone measurements are pending.
- **Update 2026-12-08** Owner confirmed the build passed and the app works on the phone. Commit d28f0e4.
  Profile generation and performance results remain pending.
- **Canvas** No new screens.
- **Decisions** The owner approved AndroidX performance dependencies and benchmark instrumentation for this step.
- **What was built** The version catalog, root plug-in declarations, project settings and app Gradle setup wire
  the benchmark module and ProfileInstaller. The benchmark module defines the profile capture, measurements,
  shared viewer interactions and device runbook. The core UI page image exposes a loaded-page semantics marker.
- **Phone test**
  1. Install the release-like test variant and seed the synthetic 300-page corpus file as described in the runbook.
  2. Open the PDF from Home, scroll both ways, and go back. Generate a profile and confirm the APK includes it.
  3. Run the benchmarks on the physical device and compare with the P14.1 budgets.
- **Follow-ups** P14.2 after verification. Phase 18 acceptance remains open.
- **Commit message** P14.1: Add Baseline Profile generation and performance benchmarks (session 14A, Codex)


### 2026-12-07 — Phase 18 Batch E (session 18E, Codex)
- Added Scan and Tools pages to first run and versioned What's new notes on Home and in Settings.
- Added notification education on Android 13+ during processing. Only Allow opens the system permission prompt.
- Added the approved Google Play In-App Review integration after three successful jobs. Play supplies the rating
  interface in place of the Canvas RatePrompt.
- Long-press a tile in Tools or in Home's pinned section for details and pinning controls.
- Added English and Hindi strings for Batch E. Release notes use the installed app version.
- **Verification owed** Gradle sync, owner build and phone check, and native review via a Play test install.
- **Owner sign-off** Build and phone passed on 2026-12-07. Native Play review was not separately confirmed.
- **Phase acceptance owed** Phase-wide Canvas and Hindi coverage, the Adobe signature-panel check and
  crash-free reporting above 99%.

### 2026-12-07 — Phase 18 Batch D (session 18D, Codex)

- **Status** Written. Android Studio build and physical phone verification pending. No new dependencies.
- **Update 2026-12-07** Owner confirmed build and phone checks. Batch D done.
- **Canvas** Language, Trash, FAQ and Feedback. Language offers System, English and Hindi. Hindi covers the main
  navigation, Files, Home, viewer, tool labels and shared errors. Other existing tool copy uses the English fallback.
- **What was built** Android 13+ uses system per-app locales and Android 9–12 uses a localized activity context.
  Settings and Files open Trash. Single and bulk library deletion create a private recovery copy first, preserve the
  existing short Undo window for single files, and respect Android consent. Restore saves to Downloads/Paperloom.
  WorkManager prunes expired entries. Help has six expandable answers and connects to a feedback email draft.
- **Privacy and decisions** Trash lives in app-private no-backup storage for 30 days. Empty Trash requires confirmation.
  The owner chose a blank feedback recipient. Device info is off until selected and a screenshot is only attached
  when the user picks it. Feedback is opened as a draft. The Hindi Play listing lives in docs/play-store/hi-IN.md.
- **Phone test**
  1. Switch to Hindi from Settings and check the main tabs, file actions and viewer. Restart, then switch back to
     System. On Android 13+, verify Android Settings reflects the app language.
  2. Delete a disposable test PDF in Files. Undo once. Repeat and allow the countdown to finish, then restore it
     from Trash and open the restored copy. Test the Android consent decline path if shown.
  3. Move several test PDFs to Trash using bulk selection. Check the count, cancel the Empty Trash dialog once,
     then confirm it with disposable copies only.
  4. Expand the FAQ answers. Open a feedback draft with diagnostics off, then with diagnostics and an explicit
     screenshot. Verify the recipient is blank and that the attachment and device details reflect the selections.
- **Follow-ups** Phase 18 Batch E; secondary tool Hindi coverage and Adobe signature-panel confirmation remain open.
- **Commit message** `Phase 18 Batch D: Hindi, Trash, Help and Feedback (session 18D, Codex)`

### 2026-12-07 — Phase 18 Batch C (session 18C, Codex)

- **Status** Written. Android Studio build, physical phone checks and Adobe signature-panel verification pending.
- **Update 2026-12-07** Owner confirmed build and phone checks. Adobe signature-panel verification remains open.
- **Canvas** DigitalSign, Permissions, Bates, Nup and AddLink. Certificate, appearance and details controls are on one
  scrollable screen. Certificate identities are picked from local .p12/.pfx files with an optional first-page stamp.
  The app creates standard detached CMS signatures without a timestamping service. Existing Pro access checks apply.
- **What was built** App screens and typed navigation for all five tools. Core model includes worker settings and
  stable Pro registrations. Core domain provides certificate inspection. Core PDF uses the Bouncy Castle version already
  bundled with PDFBox for RSA/EC signing, applies AES owner permissions, stamps Bates numbers across ordered files,
  imposes vector pages onto A4 landscape sheets and places clipped, rotation-aware link annotations.
  Viewer confirms single-recipient email links before opening an Android email app.
- **Decisions** PDF copies use separate output files. Owner passwords, certificate credentials, Bates affixes and link
  destinations pass to workers as process-memory handles. N-up uses page content and leaves interactive annotations
  and forms off the imposed sheets. The certificate authority's trust status is independent of the PDF byte check.
- **Phone test**
  1. With Pro, import a valid test .p12 or .pfx. Try a wrong password, then the right one. Sign a PDF and open the
     output in Adobe Acrobat. Inspect the signature panel for integrity and the expected certificate.
  2. Apply permissions with an owner password. Open the copy without an open password and check Document Properties >
     Security in a reader that enforces PDF permissions. Compare printing and copying with the selected settings.
  3. Select two PDFs for Bates and verify the second copy continues the sequence. Turn continuation off and verify
     that each copy restarts at the same number. Check the stamps on rotated pages.
  4. Create N-up sheets, compare across-first and down-first order, and test 2, 4, 6 and 9 pages per sheet.
  5. Draw link rectangles on an ordinary and rotated page. Test web, internal page and email links and their
     appearances. Verify the source files remain unchanged.
- **Follow-ups** Phase 18 Batch D. Owner still needs to confirm the signature in Adobe's signature panel.
- **Commit message** `Phase 18 Batch C: Pro signing and PDF editing tools (session 18C, Codex)`

### 2026-12-07 — Phase 18 Batch B (session 18B, Codex)

- **Status** Written. Android Studio build and phone verification pending. No new dependencies.
- **Update 2026-12-07** Owner confirmed the build passed and works on the phone. Batch B done.
- **Canvas** ExtractImages, Grayscale, WordCount and DocInfo. Extract images opens the existing export result to save
  to Pictures, a folder or ZIP. Thumbnails are bounded. Word count offers all pages and custom ranges. Document info
  labels dimensions as first-page dimensions, and counts image placements rather than unique image objects.
- **What was built** App screens and navigation register four tools. Core model adds typed worker options. Core domain
  defines image inventory, text statistics and content information. Core PDF visits drawn images and nested forms,
  exports selected PNGs, counts PDF text and resources, and produces grayscale copies with optional existing Pro OCR.
- **Phone test**
  1. Open Extract images on a PDF with photos and small logos. Toggle Hide tiny images, select a subset, save to
     Pictures, and verify only those original-size images were exported. Try a PDF containing only text.
  2. Compare grayscale previews and convert a color PDF with rotated pages. Verify page size and orientation and
     grayscale output. With Pro, repeat with OCR and search for a recognized word.
  3. Count all pages and a custom range in a PDF with searchable text plus a scanned page. Check the empty-page note
     and try an out-of-range page number.
  4. Check Document info against a PDF with known fonts, images, annotations and forms. Check printing restrictions
     on a protected sample and the password message for a document that requires a password.
- **Follow-ups** Phase 18 Batch C after verification. Earlier phase acceptance remains open pending separate sign-off.
- **Commit message** `Phase 18 Batch B: Image and document tools (session 18B, Codex)`

### 2026-12-07 — Phase 18 Batch A (session 18A, Codex)

- **Status** Written. Gradle sync, Android Studio build and phone verification pending.
- **Update 2026-12-07** Owner confirmed the build passed and works on the phone. Batch A done.
- **Canvas** Translate, TextToPdf and CleanUp. Language selection is manual. The text draft stays in memory and is
  never written into navigation or work data. Clean up does not predict savings before writing the file.
- **Decisions** Owner approved ML Kit Translate. Extract and translate text on the device. Use cached models offline
  and ask before a model download can use mobile data. The translation is exported as plain UTF-8 text.
- **What was built** The app adds Batch A screens, typed navigation, local draft and translation state, output picker
  and sharing. The viewer adds Translate to the text selection toolbar using an in-memory draft handle. Core model
  registers the tools and settings. Core domain supplies the translation contract. Core PDF adds the language model
  integration, bounded extraction, paginated Text to PDF worker and cleanup worker. App resources provide labels and
  download consent. The version catalogue pins ML Kit Translate and the app declares network-state access for consent.
- **Phone test**
  1. Create a Text to PDF draft long enough for multiple pages. Change paper, font size, margins or orientation and
     verify the created PDF retains the complete draft in order.
  2. Clean a disposable PDF with metadata, bookmarks and comments. Verify selected data is removed from the new copy,
     the original remains readable and unchanged, and form fields and links still work.
  3. Translate one page, a page range and a small whole PDF. Translate a selection from the viewer as well. Save UTF-8
     TXT and test Android sharing. Confirm a scanned image without a text layer gets a readable message.
  4. For an uncached language, decline the mobile data prompt, then download over Wi-Fi. Enable airplane mode and
     use the same language pair. The saved packs should be sufficient.
- **Follow-ups** Phase 18 Batch B. Prior phase acceptance remains open pending separate confirmation.
- **Commit message** `Phase 18 Batch A: Translate, Text to PDF and Clean up (session 18A, Codex)`

### 2026-12-07 — P17.4 App lock (session 17D, Codex)

- **Status** Written, pending Android Studio build and physical phone verification.
- **Update 2026-12-07** Owner confirmed the build passed and works on the phone. P17.4 done.
- **Canvas** Lock and AppLockSettings. Reused the enable and biometric choices, Recents privacy, and four timeout
  choices. Android supplies the credential screen and device security settings in place of a Paperloom keypad and
  app-specific recovery code. The vault continues to use its separate PIN and recovery code.
- **Decisions** Start locked when enabled on every cold process launch. Use monotonic time while the activity is in the
  background. Use the task screenshot API on API 33+ and the secure window flag on API 28–32, which also blocks screenshots.
- **What was built** In :app, `AppLockStore.kt` persists device-local policy and `AppLockViewModel.kt` owns the gate.
  `AppLockAuthentication.kt` brokers Android credentials and biometrics. `AppLockHost.kt` gates startup and navigation.
  `AppLockSettingsScreen.kt` exposes policy. `MainActivity.kt` tracks foreground timing and protects task previews.
  `SettingsScreen.kt` and `PaperloomNavHost.kt` expose the route. App string resources provide UI and error labels.
- **Phone test**
  1. Enable in Settings and confirm the device credential. Force stop and launch normally and via a PDF open intent.
     Both should show the gate first. Cancel a prompt, confirm you are still locked, then authenticate.
  2. With Immediately selected, open a PDF, press Home, and reopen it. With 1 minute selected, return once within
     the delay and once after it. Verify the settings offer 5 and 15 minutes as well.
  3. Enable biometrics, open the gate with it, then use the device credential fallback. Toggle Recents privacy and
     compare the task card. Disable App lock with device authentication and verify the next launch opens normally.
- **Phase 17 acceptance** With a disposable PDF, check that vault files are inaccessible via file manager or USB,
  that screenshots do not show the vault, that a recovery code works, and that losing both secrets is explained.
  After a reboot or fingerprint change, verify PIN fallback and biometric reenrollment.
- **Follow-ups** Phase 18 Batch A and any outstanding Phase 15 or 16 acceptance checks.
- **Commit message** `P17.4: App lock and Recents privacy (session 17D, Codex)`

### 2026-12-07 — P17.3 Vault screen and document access (session 17C, Codex)

- **Status** Written, pending Android Studio build and physical phone verification.
- **Update 2026-12-07** Owner confirmed the build passed and works on the phone. P17.3 done.
- **Design** Vault Canvas. The workspace uses the app top bar, vault summary and file actions with a separate
  security page for the existing credential controls.
- **What was built** Settings opens the authenticated workspace. Pro can add copies via the Android picker or
  copy and move a PDF from Files. In-vault preview uses a seekable encrypted source and in-memory page rendering.
  Move out saves to an Android-selected destination before removing the encrypted source. Share requires a warning and
  uses a short-lived FileProvider copy. Existing entries remain accessible if Pro expires.
- **Deviations from the Canvas** Android provides the document picker and any original-deletion consent. The reader
  uses previous and next page controls. Backgrounding locks immediately except while a vault-owned picker or consent
  dialog is pending, when the one-minute inactivity limit still applies. Password-protected PDFs require external
  opening after export or share.
- **Phone test steps**
  1. Unlock in Settings. Copy PDFs with Add files and verify originals remain. From Files try Copy and Move to vault.
  2. With a source that requires system consent, decline deletion and verify both copies remain.
  3. Open a multi-page copy, change pages, try a screenshot, and verify the normal viewer history is unchanged.
  4. Cancel the Move out picker and verify the encrypted copy remains. Retry, save, and open the output.
  5. Cancel the share warning, then confirm it and open the shared PDF with a local target.
  6. Verify Lock now, regular backgrounding and one minute of inactivity require authentication again.
- **Commit message** `P17.3: Vault screen and document access (session 17C, Codex)`

### 2026-12-07 — P17.2 PIN, biometrics, cooldowns and recovery code (session 17B, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P17.1 sign-off at `3cf132f`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P17.2 done at `9b0378d`.
- **Canvas:** Used `SetPin.dc.html` for the masked keypad, confirmation, digit-length choice and optional biometric
  step. The route in Settings also displays the one-time code, explicit lock, PIN recovery and remaining wait.
- **Decisions:** The PIN uses an independent random salt and PBKDF2-HMAC-SHA256 at 600,000 iterations.
  The 128-bit recovery code is shown only on generation; successful recovery invalidates the previous code and
  biometric enrollment. The verifier, code digest and independent retry counts are encrypted and committed together.
  Five failures start a 30-second cooldown; later failures increase it up to 15 minutes. A monotonic timer handles
  normal clock changes and re-arms an outstanding wait after a detected reboot. Biometric proof uses Android's
  auth-per-use Keystore key, so invalidation leaves PIN/recovery available. The screen uses `FLAG_SECURE`, clears
  entered values on exit and locks on backgrounding. File storage now requires an authenticated in-process session.
- **What was built:**
  - **Common/UI:** `AppError.kt`, `ErrorCode.kt`, `ErrorMessageMapper.kt`, `ErrorSamples.kt`, `strings_errors.xml`,
    both module READMEs and the existing error coverage sample list in `ErrorMessageMapperTest.kt` cover E83/E84.
  - **Domain:** `VaultAuthRepository.kt`, `VaultRepository.kt` and `README.md` define authentication and storage gating.
  - **Data:** `VaultAccessSession.kt`, `VaultThrottle.kt`, `VaultCredentialSecrets.kt`, `VaultCredentialFile.kt`,
    `VaultBiometricKey.kt`, `DeviceVaultAuthRepository.kt`, `VaultEnvelope.kt`, `TinkVaultRepository.kt`,
    `VaultKeysets.kt`, `DataModule.kt` and `README.md` implement and bind the authenticated storage boundary.
  - **App:** `AndroidManifest.xml`, `PaperloomNavHost.kt`, `SettingsScreen.kt`, `SettingsDialogs.kt`, `VaultIntro.kt`,
    `VaultAccessEvents.kt`, `VaultAccessState.kt`, `VaultAccessViewModel.kt`, `VaultPinDraft.kt`,
    `VaultPinScreen.kt`, `VaultBiometricPrompt.kt`, `VaultAccessScreen.kt`, `strings.xml` and `README.md`
    expose setup, secure unlock and recovery. No new module or dependency.
- **Follow-ups:** P17.3 connects the authenticated session to the vault file list, import and viewer. Phase 16
  printing, Adobe outline and 50-page export acceptance remain open.
- **Phone test:**
  1. Open Settings → Private vault → Continue. Try a mismatched confirmation, then set a 4- or 6-digit PIN.
     Privately note the code. Continue and use PIN only or enroll Android biometrics.
  2. Lock and make five wrong attempts. Check the countdown, force-stop and reopen to confirm it persists,
     then wait and fail once more to check that the next cooldown is longer. Verify the correct PIN unlocks after it.
  3. On a compatible device, enroll biometrics after PIN unlock. Lock, unlock via the prompt, then cancel a fresh
     prompt and check it remains locked. Verify backgrounding requires unlock again. Check screenshots are blocked.
  4. From Unlock, use the saved recovery code to set a new PIN. Confirm a replacement code appears once,
     then check the old code no longer works, the new PIN works, and biometrics can be set up again.
- **Commit message:** `P17.2: Vault PIN, biometrics and recovery (session 17B, Codex)`


### 2026-12-07 — P17.1 Encrypted storage (session 17A, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P16.6 at `9b49749`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P17.1 done at `3cf132f`.
- **Canvas:** Used `VaultIntro.dc.html` in Settings → Private vault. The button prepares and verifies storage.
  Intro copy explains device-bound storage and that unlock setup is still required. Existing file actions
  remain gated until PIN and the vault screen are implemented.
- **Decisions:** Store encrypted state, keyset and records under `noBackupFilesDir/vault`, away from FileProvider
  roots. Wrap the Tink AES256-GCM-HKDF streaming keyset with a dedicated Android Keystore key and use only the
  encrypted keyset reader/writer. Bind each ciphertext to its UUID with associated data. Write metadata and PDF
  bytes in one authenticated envelope, sync before atomic rename, and clear abandoned encrypted staging on
  preparation or import. DataStore holds an authenticated readiness marker. A missing or unusable existing key
  produces a catalogue error instead of recreating keys or discarding data. The storage repo never creates
  plaintext files; any future reader must stage privately and publish only after full authentication.
- **What was built:**
  - **Model:** `VaultStorage.kt` and `README.md` describe readiness and decrypted metadata.
  - **Domain:** `VaultRepository.kt` and `README.md` define the storage contract and unlocked-session caller boundary.
  - **Data:** `VaultKeysets.kt` wraps the keyset and atomically writes ciphertext; `VaultStateStore.kt` authenticates
    the DataStore marker; `VaultEnvelope.kt` streams encrypted records; `TinkVaultRepository.kt` coordinates
    setup and record operations; `DataModule.kt` and `README.md` bind and document the repository.
  - **App:** `VaultIntro.kt`, `SettingsDialogs.kt`, `SettingsViewModel.kt`, `strings.xml` and `README.md` wire
    Settings to storage preparation and readiness. No new module or dependency.
- **Follow-ups:** P17.2 supplies PIN, biometric and recovery setup. P17.3 wires import and viewer sessions so
  end-to-end document encryption can be checked through the app. Phase 16 printing, Adobe outline and
  50-page 300 DPI acceptance and Phase 15 acceptance remain open.
- **Phone test:** This step exposes a setup screen only.
  1. Open Settings → Private vault. On an unprepared install, tap Not now, reopen, and verify it still offers setup.
  2. Tap Prepare encrypted storage. Confirm Encrypted storage is ready. Dismiss and reopen Settings → Private vault.
  3. Force-stop or reboot, relaunch Paperloom and reopen Private vault. Confirm the same readiness persists.
     Check that ordinary Files and Viewer still open existing PDFs.
- **Commit message:** `P17.1: Encrypted storage (session 17A, Codex)`


### 2026-12-07 — P16.6 PDF to images and PDF to text (session 16F, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P16.5 at `f7e4909`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P16.6 done at `9b49749`.
- **Canvas:** `PdfToImages.dc.html` supplies format, lossy quality, resolution, preferred destination and estimate.
  `PdfToTxt.dc.html` supplies a bounded monospace preview, page-break choice and Copy, Share and Save actions.
  The configured destination becomes the primary Save action on Result after conversion completes.
- **Decisions:** The image worker renders one page at a time, recycles each bitmap and writes directly to a ZIP
  so result navigation stays small. DPI controls pixel dimensions. Gallery and Folder unpack through storage IO
  after the user presses Save on Result. The Android 9 Gallery path uses the existing storage permission.
  Text extracts selectable content to UTF-8 with or without visible numbered separators; image-only documents
  need OCR. Large previews are shortened, and saving/sharing use the complete file.
- **What was built:**
  - **App:** `PaperloomNavHost.kt`, `README.md` wire image settings and specialized conversion Result destinations.
  - **Model:** `PdfConversion.kt`, `ToolOptions.kt`, `ToolRegistry.kt` and `README.md` add formats, DPI and tool options.
  - **Domain:** `PdfConversionFiles.kt` and `README.md` define the bounded text reader and image publishing contract.
  - **Data:** `ContentPdfConversionFiles.kt`, `ImageArchivePublisher.kt`, `DataModule.kt` and `README.md` implement
    Result reads and MediaStore or folder publishing with cleanup on failure.
  - **PDF:** `PdfConversionProcessor.kt`, `ImageArchiveWriter.kt`, `PdfTextWriter.kt`, `PageToolsModule.kt` and
    `README.md` implement PDF permission checks, raster ZIP conversion and streaming text extraction.
  - **Work:** `ToolOutputStore.kt` and `README.md` retain TXT suffixes alongside ZIP and PDF outputs.
  - **Tools:** `ToolsNavigation.kt` and `README.md` pass configure options to the app on successful Processing.
  - **Create:** `PdfConversionNavigation.kt`, `PdfImagesScreen.kt`, `PdfImagesState.kt`, `PdfImagesViewModel.kt`,
    `ConversionResultScreen.kt`, `ConversionResultViewModel.kt`, `strings.xml` and `README.md` implement both tools.
- **Follow-ups:** P17.1 Encrypted storage is next after the Phase 16 gate. P15.1 OCR and Phase 15 acceptance are open.
- **Phone test:**
  1. Convert portrait and rotated pages to JPG at 150 DPI. Save to Gallery and check the image count, readable
     orientation and order. Try PNG to a chosen folder, then WebP as a ZIP. Check suffixes and extract the ZIP.
  2. Extract a multi-page PDF with selectable text. Toggle page breaks, then Copy, Share and Save. Verify the
     selected variant is used. Try an image-only PDF and confirm the screen points to OCR.
- **Phase 16 "Done when":**
  1. Print or use print preview on one cropped and one resized PDF. Verify visible content, orientation and sheet size.
  2. Open an edited PDF in Adobe Acrobat Reader and check the outline hierarchy and destinations.
  3. Export a 50-page A4 or Letter PDF at Print · 300 DPI. Confirm the run completes without running out of memory,
     the ZIP contains 50 images, and the page dimensions match the DPI and orientation.
- **Commit message:** `P16.6: PDF to images and PDF to text (session 16F, Codex)`


### 2026-12-07 — P16.5 Header & footer, Metadata and Bookmarks editor (session 16E, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P16.4 at `f9342c6`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P16.5 done at `f7e4909`; next is P16.6.
- **Canvas:** Used `HeaderFooter.dc.html`, `Metadata.dc.html` and `Bookmarks.dc.html`. The common tool scaffold
  puts Save in its bottom action area. Metadata uses comma-separated keyword entry. Bookmark moves use explicit
  Move up/down controls and the Canvas Indent/Outdent actions. Add/Edit accepts any local page number.
- **Decisions:** Header and footer have six fields with page number, total, date and file name tokens. Standard-font
  text is selectable. Other glyphs use Android bitmap text fallback. Metadata writes edited Info fields and
  synchronizes recognized properties in readable XMP. The privacy action removes the document Info and catalog
  XMP, without removing embedded personal data from page content, attachments or annotations. Bookmarks edit
  the embedded outline. Existing destinations and actions are reused until the target changes. Deleting one row
  promotes its descendants. Private text stays in the existing expiring in-memory store; Processing receives
  only the handle. A draft must be reopened after process death or expiry.
- **What was built:**
  - **App:** `PaperloomNavHost.kt` and `README.md` wire the editing route.
  - **Domain:** `DocumentEditRepository.kt`, `ToolSecretStore.kt` and `README.md` define private snapshot and handoff.
  - **Model:** `DocumentEdits.kt`, `HeaderTokens.kt`, `ToolOptions.kt`, `ToolRegistry.kt` and `README.md` model drafts,
    expand stamp tokens and enable the tools.
  - **PDF:** `PdfBoxOutlineRepository.kt` exposes strict traversal for the writer. `OutlineWriter.kt` rebuilds shape
    with preserved destinations. `DocumentDetails.kt` and `EditableXmp.kt` handle Info/XMP. `HeaderFooterStamp.kt`
    stamps bands. `PdfBoxDocumentEditRepository.kt`, `DocumentEditProcessor.kt`, `PageToolsModule.kt` and
    `README.md` connect the loaders, worker and bindings.
  - **Pages:** `DocumentEditNavigation.kt`, `ToolsPagesNavigation.kt` and `PagesToolFile.kt` supply routing and preview
    dimensions. `DocumentEditState.kt`, `DocumentEditViewModel.kt`, `OutlineDraftEdits.kt` and
    `BookmarkFormEdits.kt` hold edits. `DocumentEditScreen.kt`, `BandsEditor.kt`, `DetailsEditor.kt`,
    `BookmarksEditor.kt`, `strings.xml` and `README.md` implement the Canvas controls.
- **Follow-ups:** P16.6 is next after owner verification. P15.1 OCR and Phase 15 acceptance remain open.
- **Phone test:**
  1. Open a PDF with upright and rotated pages in Header & footer. Add text in left and right slots and insert
     page number, total, date and file-name tokens. Apply, Save as, reopen and verify alignment and values on both pages.
  2. Edit Title, Author and Keywords in Metadata. Save a copy, reopen Metadata on the copy and check the new fields.
     Use Remove all details for privacy, cancel once, then confirm and export. Verify fields disappear from the
     resulting copy, the PDF version shows and the original and its pages are intact.
  3. Open Bookmarks on a PDF with nested entries. Add a bookmark, rename another, change a page target, try moving
     a branch, indent and outdent, and delete a parent. Verify descendants remain present. Save and open the copy's
     Viewer outline. Check that the new targets work and existing untouched links still jump correctly.
  4. Add a first bookmark to a PDF with an empty outline. Verify that an out-of-range page disables Add and a valid
     page is saved to the resulting PDF outline.
- **Commit message:** `P16.5: Header & footer, Metadata and Bookmarks editor (session 16E, Codex)`


### 2026-12-07 — P16.4 Crop and Resize (session 16D, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P16.3 sign-off at `8e3d01c`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P16.4 done at `f9342c6`; next is P16.5.
- **Canvas:** `Crop.dc.html` supplies the preview and scope chips; `Resize.dc.html` supplies the file card, preset grid,
  layout mode and margin field. Uses the existing theme, tool scaffold, crop frame and page preview. The Crop preview
  adds Previous and Next; Resize exposes numeric millimetre fields for Custom and margins.
- **Decisions:** Crop updates only the target CropBoxes. Auto-detect finds non-white foreground in a low-resolution
  preview and repeats per target page during Processing. A blank page keeps its current box. Crop is still Pro.
  Resize centres existing vector content, clips to the old visible area and the new margins, and keeps page rotation.
  Keep size clips overflow when the output interior is smaller. Annotation rectangles and common point arrays follow
  the resize transform; internal destination coordinates are retained as stored.
- **What was built:**
  - **App:** `PaperloomNavHost.kt` registers the configure destination; `README.md` records routing.
  - **Model:** `PageSizing.kt` defines PDF sizing choices and validation; `ToolOptions.kt` serializes jobs;
    `ToolRegistry.kt` enables Crop/Resize; `README.md` documents the models.
  - **Domain:** `CropBoundsRepository.kt` and `README.md` define the main-safe margin preview contract.
  - **PDF:** `PageMarginDetector.kt` implements the shared preview and worker detector; `PageSizingProcessor.kt`
    routes the jobs; `PageBoxTransforms.kt` crops or resizes page boxes and wraps content; `ResizeAnnotations.kt`
    moves annotation geometry; `PageToolsModule.kt` binds the worker and repository; `README.md` documents the flow.
  - **UI:** `PaperloomDimens.kt` adds the Crop preview height token; `README.md` records reuse of the existing kit.
  - **Pages:** `PageSizingNavigation.kt` and `ToolsPagesNavigation.kt` register picker routing. `PageSizingState.kt`
    and `PageSizingViewModel.kt` hold drafts and detection. `PageSizingScreen.kt`, `CropControls.kt` and
    `ResizeControls.kt` render both screens. `strings.xml` and `README.md` document the controls.
- **Follow-ups:** P16.5 is next after verification. P15.1 OCR and Phase 15 acceptance remain open; Phase 14 is deferred.
- **Phone test:**
  1. Open Tools → Crop with a multi-page PDF containing a rotated page. Preview that page, drag a corner and
     choose This page. Save a copy and verify only that page's visible area changed and the crop matches the preview.
  2. Open a PDF with different white margins and a blank page. Tap Auto-detect margins and choose Odd. Verify
     the preview frame moves, the export fits the content on odd pages, even pages stay the same, and a targeted
     blank page keeps its bounds. Try Reset before exporting to return to the whole page.
  3. Open Tools → Resize and choose A4 with Fit to page and 10 mm margins. Verify the output page size, centered
     content and selectable text on portrait and rotated pages.
  4. Try a Custom width/height with Stretch, then Keep size on a smaller sheet. Verify the image fills the
     inner area in Stretch, Keep size clips overflow, and an oversized margin disables Resize. Check an existing
     link or note still aligns with the content after Resize.
- **Commit message:** `P16.4: Crop and Resize (session 16D, Codex)`


### 2026-12-07 — P16.3 Insert pages (session 16C, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded P16.2 verification at
  `46b85d2`.
- **Update 2026-12-07:** Owner confirms build passed and works on the phone. P16.3 done at `8e3d01c`; next is P16.4.
- **Canvas:** `InsertPages.dc.html` supplies the Where choices, page stepper, four source tiles, and primary action.
  The sheet opens over the loaded Organizer grid from More. PDF and image choices open Android pickers.
- **Decisions:** Page numbers refer to the current Organizer order, including pending rotations and moves.
  Confirming the sheet hands that order and one insertion to the existing Processing/Result flow. Blank uses the
  original's first page dimensions, with A4 as fallback. PDF imports all its pages, while each image and the one-page
  scan become fitted pages through the existing image converter before PageOps assembles the output.
- **What was built:**
  - **App:** `PaperloomNavHost.kt` supplies the scanner launcher to the organizer route and `README.md` records it.
  - **Create:** `DocumentScanner.kt` exposes the existing launcher to app routing; `README.md` records the reuse.
  - **Pages:** `InsertPagesSheet.kt` and `InsertPagesFlow.kt` implement choice, picker and submit handling.
    `OrganizeComponents.kt`, `OrganizeScreen.kt`, `ToolsPagesNavigation.kt`, `OrganizeUiState.kt`,
    `OrganizeViewModel.kt`, `strings.xml` and `README.md` connect the Organizer, picker and Processing.
  - **Model:** `ToolOptions.kt` and `InsertPageSource.kt` add serialized page order, insertion slot and source kind;
    `README.md` documents the payload.
  - **PDF:** `OrganizeProcessor.kt` forwards insertion jobs to `InsertPagesProcessor.kt`, which resolves the source
    and applies PageOps. `README.md` documents the processing and result.
- **Follow-ups:** Next is P16.4 Crop and Resize. P15.1 OCR and Phase 15 acceptance remain open; Phase 14 is deferred.
- **Phone test:**
  1. Open Tools → Page organizer and pick a multi-page PDF. Reorder or rotate a page. Tap More → Insert pages,
     choose Before page 1 and insert a blank. Save a copy. Verify the blank comes first and the existing edit is kept.
  2. In a new run, choose After page 2 and insert a PDF with two distinct pages. Open the result and verify both
     source pages appear in order immediately after page 2. Try a protected source and check the friendly error.
  3. Choose At end and From images. Cancel the picker once, then select two pictures. Verify the original pages
     are followed by the pictures as separate pages in the picker-returned order.
  4. Choose Scan a page and scan one sheet. Save and reopen the result to verify placement and scan orientation.
     On a device where the scanner cannot run, check the in-sheet error and try another source.
- **Commit message:** `P16.3: Insert pages (session 16C, Codex)`


### 2026-12-07 — P16.2 Type signature (session 16B, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Recorded the owner's P16.1 sign-off
  for `4ce16ec`.
- **Update 2026-12-07:** Owner confirms build passed and it works on the phone. P16.2 done at `46b85d2`; next is P16.3.
- **Canvas:** `TypeSignature.dc.html` supplies the leading close action, name field, four style rows, three ink
  swatches and Save signature. The app uses Android system fonts to approximate the Canvas browser fonts and reuses
  its existing ink swatches. The editor scrolls on small screens and when the keyboard is visible.
- **Decisions:** Typed and drawn signatures share the private index and PNG placement flow. The optional typed
  payload preserves existing stroke-only records. Saving returns to the library with the new signature selected.
- **What was built:**
  - **Model:** `TypedSignature.kt`, `SignatureDrawing.kt`, and `README.md` describe the private typed payload.
  - **Domain:** `SignatureRepository.kt` and `README.md` document the shared signature save contract.
  - **Data:** `SignaturePng.kt` and `README.md` document and render saved text into transparent cropped PNGs.
  - **Sign:** `TypedSignatureDraft.kt` and `TypedSignatureScreen.kt` add editor state, events and live previews.
    `SignScreen.kt`, `SignUiState.kt`, `SignViewModel.kt` and `SignatureLibrarySave.kt` wire editor and library actions.
    `SignatureSheet.kt`, `SignaturePad.kt`, `SignatureTiles.kt`, `strings.xml` and `README.md` add the
    library entry point, reuse the ink swatches and display typed signatures in the saved row.
- **Follow-ups:** P16.3 Insert pages is next after owner verification. P15.1 OCR and Phase 15 acceptance are still
  open. Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. From Tools → Sign, tap Type signature. Confirm whitespace cannot be saved. Type a long name and try all four
     styles and three inks. Check that previews fit and Save is reachable with the keyboard open.
  2. Close the editor without saving. Reopen it, type a name and save a blue signature. Confirm its tile is selected
     and the existing hand-drawn tiles still display. Close and reopen Fill & Sign to confirm it persists.
  3. In Manage, make the typed signature the default. Open a PDF in Fill & Sign, place the typed signature, then move
     and resize it. Save a copy and reopen it to check ink colour, legibility and the transparent background.
  4. Delete the typed signature from Manage. Confirm it disappears from the library and the signed PDF still shows it.
- **Commit message:** `P16.2: Type signature (session 16B, Codex)`


### 2026-12-06 — P16.1 Annotation list, Stamp picker, Colour picker, Note editor (session 16A, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed `4b825e2` and
  recorded the owner's P15.9 build and phone verification.
- **Update 2026-12-07:** Owner confirms build passed and it works on the phone. P16.1 done at `4ce16ec`; next is P16.2.
- **Canvas:** Used `AnnotationList.dc.html`, `StampPicker.dc.html`, `ColorPicker.dc.html` and
  `NoteEditor.dc.html`. The list uses the shared rows and filters with actual embedded metadata when available.
  The note sheet shows its page number. New session notes have no author or date metadata. The stamp picker
  includes the existing Rejected stamp and date/date-time choices. Colour selection uses the HSV plane, a theme
  slider for hue, hex entry and recent swatches.
- **Decisions:** Embedded annotations are read-only page jumps. Session annotations remain editable and undoable.
  Date-based wording is frozen at placement. Existing annotation save and draft formats accept prior stamps;
  custom stamp labels and recent inks are local Settings preferences.
- **What was built:**
  - **Model:** `Annotation.kt`, `AnnotationStyle.kt`, `EmbeddedAnnotation.kt`, `AppSettings.kt`,
    `AnnotationPresets.kt` and `README.md` cover persisted stamp wording, list entries and local presets.
  - **Domain:** `AnnotationListRepository.kt` and `README.md` describe the read-only list source.
  - **Data:** `DataStoreSettingsRepository.kt` and `README.md` cover durable presets.
  - **PDF:** `PdfBoxAnnotationList.kt`, `PdfModule.kt`, `AnnotationAppearances.kt`,
    `AnnotationDictionaries.kt`, `PdfBoxAnnotationWriterRepository.kt` and `README.md` cover reading,
    binding and exporting annotations.
  - **Annotate:** `AnnotatePanels.kt`, `AnnotationPanelController.kt`, `AnnotationListScreen.kt`,
    `StampPicker.kt`, `StampLabels.kt`, `AnnotationColourPicker.kt` and `NoteEditor.kt` implement the screens.
    `AnnotateScreen.kt`, `AnnotateToolbar.kt`, `AnnotateViewModel.kt`, `AnnotateUiState.kt`,
    `AnnotatePlacement.kt`, `AnnotateSelection.kt`, `AnnotateSaveUi.kt`,
    `AnnotationLayer.kt`, `ObjectDrawing.kt`, `ViewerHighlight.kt`, `strings.xml`, `ic_annotate_list.xml`
    and `README.md` wire and document the entry points, page jumps and rendering.
- **Follow-ups:** P16.2 Type signature is next. P15.1 verification and Phase 15 acceptance remain open.
  Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. Open a multi-page PDF in Annotate. Tap Annotations and verify the empty state, then close the list.
  2. Tap Note, choose the Note chip, and tap page 2. Confirm the heading shows page 2. Enter a two-line note,
     tap Done, select it with Hand, tap Edit, and confirm the edited text. Undo and redo once.
  3. Under Note → Stamps, place a standard stamp, a Dynamic date/time stamp and a Custom stamp on different pages.
     Reopen Custom and verify the created label is available.
  4. Choose Pen → Colour. Change hue and drag on the colour plane. Enter #2673C5 and select it, then draw.
     Reopen Colour, confirm the colour is in Recent, change the draft and tap Cancel. Draw to confirm the active
     colour is unchanged. Pick a built-in swatch and confirm it takes over.
  5. Add a highlight. Open Annotations and switch through All, Highlights, Notes, Ink and Stamps.
     Tap a row and verify it jumps to the correct page and selects a session annotation.
  6. Save an editable copy, reopen it in Annotate and verify the embedded rows still jump to their pages.
     Confirm stamp wording and note text survived and that the custom stamp and recent colour are still available.
- **Commit message:** `P16.1: Annotation list, stamp picker, colour picker and note editor (session 16A, Codex)`

### 2026-12-06 — P15.9 Global search (session 15I, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed `c137535`
  and recorded the owner's P15.8 build and phone verification.
- **Update 2026-12-06:** Owner confirms build passed and it works on the phone. P15.9 done at `4b825e2`;
  next is P16.1. Phase 15 acceptance and P15.1 verification remain open.
- **Canvas:** used local `Search.dc.html` for the focused search field, counted tabs, filename and snippet
  highlights, page labels, and tool rows. Added a Search inside PDFs action so the optional scan starts only
  on request. Tool results use their normal catalog names and include Scan for the invoice keyword.
- **Decisions:** filename and tool matches appear as the user types. An optional, cancellable foreground scan
  looks for text in accessible PDFs and keeps only bounded snippet results in the search screen. It skips password-
  protected, extraction-restricted and unreadable PDFs as applicable. It creates no persistent index, does not
  replace the Viewer search cache, and does not pass the typed query or excerpts in routes.
- **What was built:**
  - App: `PaperloomNavHost.kt` connects Home and Files to Global search and routes PDF/tool results;
    `README.md` records the navigation.
  - Home: `HomeEvent.kt` defines the Search effect; `HomeViewModel.kt` emits it; `HomeScreen.kt` forwards it to the
    app; `README.md` records the entry point.
  - Domain/PDF: `DocumentSearchRepository.kt` exposes uncached snippet reads;
    `PdfBoxDocumentSearchRepository.kt` reuses the glyph matcher without filling the Viewer cache;
    `core/domain/README.md` and `core/pdf/README.md` document the additions.
  - Shared UI: `FileRow.kt` accepts an optional highlighted filename; `README.md` records the option.
  - Files: `FilesScreen.kt` adds the Search button; `GlobalSearchNavigation.kt` defines the typed route;
    `GlobalSearchState.kt` holds redacted search state and events; `GlobalSearchViewModel.kt` ranks and scans;
    `GlobalSearchScreen.kt` renders search and filters; `GlobalSearchResults.kt` displays the grouped hits;
    `strings.xml` adds labels; `README.md` records the flow.
  - Viewer: `ViewerNavigation.kt` accepts an optional page target; `ViewerViewModel.kt` applies it on the initial
    open; `README.md` records exact-page navigation.
- **Follow-ups:** Phase 15 implementation is written. P15.9 and the closure checks below are pending. P15.1 OCR
  is still awaiting owner verification. P16.1 is next in the build plan. Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. Open Search from Home and from Files. Type a partial filename with mixed case, try Clear, and open a Files
     result. Back should return to Search with the query and then to the original tab.
  2. Search for Merge or invoice. Try All, Files and Tools, check the counts, and open a matched tool. Confirm it
     follows the normal tool flow.
  3. Search for a word unique to a later PDF page, then tap Search inside PDFs. Confirm the snippet and page
     number are shown and the result opens on that page. Test with locked/restricted and image-only PDFs present.
  4. Change the query during a scan and turn off text search. Check old snippets disappear and name search still
     works. Background the app during a scan and return to the same Search screen.
- **"Done when" steps for Phase 15:**
  1. Scan a printed receipt, export a searchable PDF via OCR, and open it in Chrome's PDF viewer.
     Find a distinct printed word and select and copy it. Check English and Hindi OCR separately if signing off P15.1.
  2. Set Paperloom to Dark, force-stop and relaunch. Open Viewer, Tools, a sheet, and a Result, and return Home.
     Check for white flashes during launch and navigation.
  3. From Files Select, choose three PDFs and tap Merge. Confirm Merge configure opens with all three inputs.
- **Commit message:** `P15.9: Global search (session 15I, Codex)`

### 2026-12-06 — P15.8 Library upgrades (session 15H, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed `5b4175a`
  and recorded the owner's P15.7 build and phone verification.
- **Update 2026-12-06:** owner confirms P15.8 passed the build and works on the phone; committed as `c137535`.
  P15.8 done; next is P15.9.
- **Canvas:** used local `MultiSelect.dc.html`, `SortFilter.dc.html`, `FolderDetail.dc.html`, `MoveTo.dc.html`,
  and `FileInfo.dc.html` to lay out the flows. Select is explicit in Files and uses checkbox rows even when
  Grid is configured. The Move sheet delegates choosing and creating destination folders to Android's folder
  picker. Info's Edit details opens Rename. Files shows folders the chosen storage access mode exposes.
- **Decisions:** preserve current display or selection order in batch Merge, reuse the regular Merge configure route,
  and honor per-file storage consent in batches. Move closes a successful destination copy before requesting a
  source delete, and reports copies retained if deletion fails or is declined. Sort uses available metadata, with
  unknown values last. Page-count/protection inspection runs only when those controls need it.
- **What was built:**
  - App: `PaperloomNavHost.kt` sends selected PDFs to Merge configure via the existing access route; `README.md` records it.
  - Domain: `FileRepository.kt` adds a copy-into-selected-tree contract; `README.md` records it.
  - Data: `ContentFileRepository.kt` exposes IO for the tree copy; `FolderPdfCopy.kt` creates and writes the target;
    `README.md` records the behavior.
  - Model/PDF: `PdfDocumentInfo.kt` includes version, first-page size and form presence; `PdfBoxRepository.kt`
    supplies those values; `core/model/README.md` and `core/pdf/README.md` record the changes.
  - Files: `LibraryState.kt` holds library state; `LibraryEvent.kt` defines events and effects;
    `LibraryPresentation.kt` filters, sorts and groups folders; `LibraryPanels.kt` renders sheets and selection
    actions; `FilesUiState.kt` embeds the library state; `FilesViewModel.kt` coordinates metadata and batch operations;
    `FilesScreen.kt` hosts browsing and the picker; `FilesSystemActions.kt` shares multiple documents;
    `strings.xml` adds labels and results; `README.md` records the upgrade.
- **Follow-ups:** P15.9 Global search is next. Phase 14 remains deferred.
- **Phone test:**
  1. In Files Select, pick three PDFs in a deliberate order and tap Merge. Confirm Merge opens with those inputs.
     Try Select all, Share, and More → Add to Favourites, and verify the original list/grid choice returns afterward.
  2. Apply each sort key, reverse order, toggle protected and hidden filters, then Reset and Apply.
     Use a password-protected PDF when checking the filter.
  3. Open a folder that contains PDFs and another folder, enter that folder, then go up using Back.
     Open a file's More → File info and check available metadata and Edit details.
  4. Select PDFs, tap Move, and choose or create a destination in Android Files. Confirm Move here and verify the
     destination PDFs open. Where Android asks to delete an original, decline once and verify both copies remain.
  5. On disposable copies, select Delete and cancel once. Confirm Delete on a second try and check the batch
     message and remaining list against the Android consent choices.
- **Commit message:** `P15.8: Library upgrades (session 15H, Codex)`

### 2026-12-06 — P15.7 More menu + Link confirm (session 15G, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed `ee20336` and
  recorded the owner's P15.6 build and phone verification.
- **Update 2026-12-06:** owner confirms P15.7 passed the build and works on the phone; committed as `5b4175a`.
  P15.7 done; next is P15.8.
- **Canvas:** used the More anchor, three action tiles, and full-address confirmation sheet from local
  `MoreMenu.dc.html` and `LinkConfirm.dc.html`. The Document info sheet shows the Viewer summary.
  Canvas Translate and full document metadata remain scheduled for Phase 18.
- **Decisions:** reuse the app's Pages and Protect routes and share/print helpers. Save a copy uses the system
  document picker and copies the PDF bytes. Print requires printing permission and an unencrypted input readable
  by Android's print spooler. Rotate view turns the page and its overlays together in memory. Local links jump
  in Viewer. Only valid HTTP(S) URLs with a host and no embedded credentials reach the full-address sheet.
- **What was built:**
  - App: `PaperloomNavHost.kt` wires More actions into normal tool access; `README.md` records the routing.
  - Model: `PdfLink.kt` models bounds, local targets and redacted web targets; `README.md` records the model.
  - Domain: `PdfLinkRepository.kt` defines page link reads; `FileRepository.kt` defines a direct document copy;
    `README.md` records both contracts.
  - Data: `ContentFileRepository.kt` streams the original PDF to the chosen document; `README.md` records it.
  - PDF: `PdfBoxLinkRepository.kt` reads PDF link rectangles and resolves their targets; `PdfModule.kt` binds it;
    `README.md` records link extraction.
  - Viewer: `ViewerMoreActions.kt` defines actions, permission checks, link hits and URL validation;
    `ViewerMoreMenu.kt` renders the menu and link sheet; `ViewerMorePlatform.kt` dispatches explicit link actions;
    `ViewerPageRotation.kt` turns page layouts; `ViewerPages.kt` maps taps and applies rotation;
    `ViewerHorizontalPages.kt` fits rotated pages. `ViewerChrome.kt` anchors the menu; `ViewerScreen.kt` handles
    copy, sharing, printing and sheets; `ViewerViewModel.kt` drives actions; `ViewerUiState.kt` carries state;
    `ViewerNavigation.kt` exposes tool routes; `ViewerThumbnails.kt` routes Organize directly. `strings.xml` adds
    labels; `ic_viewer_protect.xml` supplies the Protect icon; `README.md` records the flows.
- **Follow-ups:** P15.8 Library upgrades is next. Phase 14 remains deferred.
- **Phone test:**
  1. From Viewer More, open Annotate, Pages and Protect for the current PDF. Also open Organize from the thumbnail grid.
  2. Try Bookmark, Read aloud and Document info. Share to the chooser, print a plain PDF to the Android preview,
     and save a separate copy to a location you choose. Reopen the copy. Verify protected printing gives an error.
  3. Rotate view four times in vertical and horizontal layouts. Check the original file is unchanged and a link or
     selection stays aligned after rotation and zoom.
  4. Tap an external HTTPS link containing a path, query and fragment. Verify the full address, copy the link, cancel
     once, then explicitly open it. Try a local page link, and verify a file or custom-scheme action never launches.
- **Commit message:** `P15.7: More menu + Link confirm (session 15G, Codex)`

### 2026-12-06 — P15.6 Read aloud (session 15F, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed `164ff59` and
  recorded the owner's P15.5 build and phone verification.
- **Update 2026-12-06:** owner confirms P15.6 passed the build and works on the phone; committed as `ee20336`.
  P15.6 done; next is P15.7.
- **Canvas:** used local `ReadAloud.dc.html` for the mesh player, sentence overlay, controls, speed and Voice picker.
  The player starts from the existing Reader sheet. Its subtitle uses the page number; notification metadata stays generic.
- **Decisions:** reuse the one-page PDF text read and its extraction permissions. Start at the current page and
  speak one sentence at a time; advance across readable pages and skip image-only pages. Pausing or changing rate
  restarts the current sentence on resume. Voice and speed apply to the current session. Only installed voices
  reported as offline are offered. Document text and the optional PDF password stay out of intents and notifications.
- **What was built (feature:viewer):**
  - `ViewerSpeechEvent.kt` models start/controls; `ViewerUiState.kt` holds the player; `ViewerViewModel.kt` starts
    playback and follows page changes; `ViewerReaderSheet.kt` adds the entry point; `ViewerScreen.kt` places the card
    and handles Back; `ViewerPages.kt` attaches highlights to PDF pages.
  - `ReadAloudState.kt` defines safe player state; `ReadAloudBridge.kt` transfers the request in memory;
    `ReadAloudService.kt` hosts foreground playback; `ReadAloudPlayback.kt` advances speech and cancellation;
    `OfflineSpeechEngine.kt` selects installed offline voices and manages TTS/audio focus;
    `SpeechSentences.kt` caps utterance sizes and builds sentence rectangles; `SpeechMedia.kt` exposes Android controls.
  - `ReadAloudPlayer.kt` renders controls and previews; `SpeechHighlight.kt` renders sentence bounds;
    `strings.xml` supplies playback and accessibility labels; `AndroidManifest.xml` declares TTS discovery and the
    service. `ic_speech_volume.xml`, `ic_speech_previous.xml`, `ic_speech_next.xml`, `ic_speech_play.xml`,
    `ic_speech_pause.xml` and `ic_speech_stop.xml` supply player and media icons. `README.md` documents the feature.
- **Follow-ups:** P15.7 More menu + Link confirm is next. Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. Open a multipage text PDF on a later page and tap Reader → Read aloud. Listen for the current sentence and
     confirm each highlight advances; let playback cross onto a new page.
  2. Use Previous, Next, Pause, Play and the speed button. Open Voice and select an installed offline voice.
     Verify pause/resume and speed changes restart the selected sentence. Repeat in airplane mode.
  3. While playing, leave Paperloom in the background and lock the phone. Use Android media play/pause and skips,
     return to the app, and close the player. Confirm audio and notification stop, with no PDF details in metadata.
  4. Try an image-only PDF and an OCR result. Confirm the first shows the no-text error and the OCR result speaks.
     Check the offline-voice error on a device without an installed voice if available.
  5. Check the highlight aligns in horizontal or Single page mode, and press Back with the player open to stop it.
- **Commit message:** `P15.6: Read aloud (session 15F, Codex)`

### 2026-12-06 — P15.5 Outline + My bookmarks (session 15E, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed the P15.4 commit
  `56de9f6` and recorded the owner's build and phone verification.
- **Update 2026-12-06:** owner confirms P15.5 passed the build and works on the phone; committed as `164ff59`.
  P15.5 done; next is P15.6.
- **Canvas:** used local `Outline.dc.html` for the full-screen Contents title, document subtitle, tabs, indented
  outline rows and current-page selection. My bookmarks lists saved pages in page order with a remove action.
- **Decisions:** read the embedded outline lazily with the open PDF's password. Follow local PDF destinations;
  headings without a local target can still have browsable children. Bound work on malformed or unusually
  large outline trees. Personal bookmarks are persistent per document URI in existing DataStore preferences
  under a hashed key, separate from the PDF's embedded outline.
- **What was built:**
  - Model: `PdfOutlineEntry.kt` supplies the redacted outline entry; `README.md` records it.
  - Domain: `ViewerContentsRepositories.kt` defines outline and personal bookmark contracts; `README.md` records them.
  - PDF: `PdfBoxOutlineRepository.kt` reads the tree and destinations safely; `PdfModule.kt` binds it;
    `README.md` records the reader.
  - Data: `DataStorePageBookmarkRepository.kt` observes and atomically changes personal page marks;
    `DataModule.kt` binds it; `README.md` records persistence.
  - Viewer: `ViewerContentsState.kt` defines panel state and events; `ViewerContentsController.kt` coordinates
    reads and writes; `ViewerContents.kt` presents the tabs; `ViewerContentsRows.kt` draws navigable and
    expandable rows; `ViewerContentsPreviews.kt` covers loading, ready, empty and error. `ViewerUiState.kt`
    holds the panel state; `ViewerViewModel.kt` wires the toolbar and page jumps; `ViewerScreen.kt` hosts the
    panel and Back handling; `ViewerChrome.kt` renders the filled mark; `ViewerEvent.kt` documents toolbar
    actions; `strings.xml` adds labels; `ic_viewer_bookmark_saved.xml` supplies the filled icon;
    `README.md` documents the flows.
- **Follow-ups:** P15.6 Read aloud is next. Embedded outline editing remains P16.5. Phase 14 remains deferred.
- **Phone test:**
  1. Open a PDF with nested outline entries. Tap Outline, collapse and expand branches, then tap a local heading.
     Confirm Viewer jumps to the displayed page. Reopen Contents and check the current page indicator.
  2. Bookmark two pages from the top bar. Tap Outline → My bookmarks and check its count and page order. Tap
     a saved page, then remove one bookmark from the tab and the other from the Viewer top bar. Check both update.
  3. Save a bookmark, force-stop and reopen the same file, then open a different PDF. Check persistence and isolation.
  4. Open a PDF with no embedded outline and no saved marks. Check both empty states, and save a page anyway.
  5. Open an outline-bearing password-protected PDF, unlock it, and jump from Contents. Repeat in Single page and
     dark mode. Use Back in Contents to return to the same open document.
- **Commit message:** `P15.5: Outline + My bookmarks (session 15E, Codex)`

### 2026-12-06 — P15.4 Dark mode (session 15D, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed the uncommitted P15.3
  diff and recorded the owner's build and phone verification. Preserved the P15.3 changes.
- **Update 2026-12-06:** owner confirms P15.4 passed the build and works on the phone; committed as `56de9f6`.
  P15.4 done; next is P15.5.
- **Canvas:** audited against local `HomeDark.dc.html`. The shared Home background, surfaces, text and pill
  colours already follow the canvas. The dark startup brand and white PDF artwork follow their original designs.
- **Decisions:** keep the branded starting surface until saved appearance and first-run state are available. Resolve
  stock Material surfaces through Paperloom's palette. Full-screen app dialogs theme their own window icons.
  PDF page treatment remains the Reader preference. Android-owned pickers and external flows use Android styling.
- **Source audit:** reviewed surface/background and text colour sources in app startup, Home, Files, Tools, Settings,
  About, premium screens, Viewer, Annotate, Sign, creation/scan, page/security tools, processing and Result. Checked
  shared sheets, dialogs, scaffolds and native Home ad bindings. Phone traversal and launch flash checks are pending.
- **What was built:**
  - App: `MainActivity.kt` waits for stored appearance; `FirstRunHost.kt` coordinates the startup surface and
    system bars; `values/themes.xml` supplies a stable native window background and disables Android Force Dark;
    `README.md` records the changes.
  - Shared UI: `PaperloomColors.kt` maps Material container roles to Paperloom tokens and pairs coral with legible
    ink; `PaperloomDialogBars.kt` sets icon contrast on a full-screen dialog window; `README.md` records both changes.
  - Create tools: `PictureEditDialog.kt` and `ScanScreen.kt` use the dialog window helper for editing and reorder;
    `README.md` records the changes.
  - Tools: `ToolsHubScreen.kt` and `ResultScreen.kt` use higher-contrast text for empty search and size comparison;
    `README.md` records the changes.
- **Follow-ups:** P15.5 Outline + My bookmarks is next. Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. With Android Light, choose Paperloom Dark. Force-stop and relaunch normally, then launch by opening a PDF
     from another app. Confirm the branded splash leads into dark surfaces without an intervening white frame.
  2. Switch among Home, Files, Tools and Settings, and open About and a paywall or locked feature. Check cards,
     sheets, dialogs and system icons for contrast. Check the Home ad card if present.
  3. In Tools, search for an unmatched query, then run Compress through pick, configure, processing and Result.
     Read the empty message and both sizes in dark mode. Open a save or rename prompt and inspect its controls.
  4. In Scan or Images to PDF, use the full-screen image editor, and in Scan open Reorder on a multi-page scan.
     Check that status and navigation icons are visible. Repeat on gesture and three-button navigation if available.
  5. In Viewer, open Reader settings and test Default and a reader tint. Open Annotate and Sign, and check their
     dialogs and tool controls. Confirm the app's theme and the PDF's reading treatment remain independent.
  6. With Android Dark, select Paperloom Light and repeat a launch and modal check. Select System and change the
     Android appearance both ways to confirm Paperloom follows it.
- **Commit message:** `P15.4: Dark mode (session 15D, Codex)`

### 2026-12-06 — P15.3 Reader settings (session 15C, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed P15.2 at `924ba09`
  and recorded the owner's build and phone verification.
- **Update 2026-12-06:** owner confirms P15.3 passed the build and works on the phone. Next is P15.4.
- **Canvas:** used local `ReaderSettings.dc.html` for the Reading sheet, four swatches, scroll segment and wake
  switch. The existing slider shows a percentage or System and adds a reset action for window brightness.
- **Decisions:** Reader preferences are shared across PDFs in DataStore. Apply page colour treatments to rendered
  pixels only. Horizontal scrolling is continuous; Single page snaps to a viewport-sized page. Changing layouts
  retains the current page and the settled zoom. Brightness and keep-awake are scoped to resumed Viewer windows.
- **What was built:**
  - Model: `AppSettings.kt` includes Reader preferences; `ReaderPreferences.kt` defines the theme, layout and
    brightness values; `README.md` records the model changes.
  - Data: `DataStoreSettingsRepository.kt` reads/writes the new keys with defaults for existing installs;
    `README.md` records persistence.
  - UI: `PdfPageImage.kt` can tint both rendered images; `PaperloomReaderColors.kt` defines palettes and colour
    filters; `PaperloomTheme.kt` exposes the tokens; `README.md` records the Reader support.
  - Viewer: `ViewerReaderSheet.kt` renders the controls; `ViewerReaderSettings.kt` defines events and maps
    preferences; `ViewerReaderWindow.kt` scopes Android window overrides; `ViewerSystemBars.kt` restores status icon
    contrast and shares activity lookup; `ViewerChrome.kt` tints the top bar; `ViewerPages.kt` adapts selection and
    zoom across axes; `ViewerHorizontalPages.kt` implements the two horizontal layouts; `ViewerScreen.kt` connects
    the sheet and keeps the current page on layout change; `ViewerUiState.kt` and `ViewerViewModel.kt` hold and
    save preferences; `strings.xml` adds labels; `README.md` documents the changes.
- **Follow-ups:** P15.4 app-wide dark mode is next. Phase 14 remains deferred at P14.1.
- **Phone test:**
  1. Open a multi-page PDF, tap Reader and change Default, Night, Sepia and Dark grey. Check the stage, page and
     top bar update immediately. Zoom into a tinted page and confirm its sharper bitmap has the same treatment.
  2. Starting on a later page, switch between Vertical, Horizontal and Single page. Verify the page stays selected,
     scrolling follows the chosen axis, and Single page settles on a full page. Test a thumbnail jump and search next.
  3. Set Reader brightness, close and reopen the sheet, and verify the level is retained. Leave Viewer and check
     normal brightness returns. Reopen Viewer and use Use system brightness.
  4. Enable Keep screen on and wait past the phone's usual timeout. Leave Viewer and check normal timeout resumes.
     Reopen a PDF and verify the preference persists. Turn the switch off and test the timeout inside Viewer.
  5. Reopen after relaunching the app and verify the theme and layout persist. Verify a long-press selection still
     aligns in both vertical and horizontal layouts.
- **Commit message:** `P15.3: Reader settings (session 15C, Codex)`

### 2026-12-06 — P15.2 Text selection (session 15B, Codex)
- **Status:** written, not build-verified, not committed. No new Gradle sync needed. Reviewed P15.1 at `d36e561`;
  build and phone verification for OCR are still open.
- **Update 2026-12-06:** owner confirms build and phone verification; committed as `924ba09`.
  P15.2 done; next is P15.3.
- **Canvas:** used the local `TextSelection.dc.html` for the selection overlay, handles and floating toolbar.
  The canvas's Translate button is outside P15.2. Selection is scoped to one page and snaps to words.
- **Decisions:** read only the selected page through existing PDFBox extraction, honor extraction and annotation
  permissions, and keep selected text in memory until Copy or Share. Highlight seeds a normal undoable annotation
  in the existing editor. Annotation Save options control how it is written.
- **What was built:**
  - App: `PaperloomNavHost.kt` connects the selection's Highlight action to Annotate; `README.md` records the step.
  - Domain: `DocumentSearchRepository.kt` exposes the one-page selection read; `README.md` records it.
  - Model: `SelectablePageText.kt` carries transient text and bounds; `README.md` records the model.
  - PDF: `PdfBoxDocumentSearchRepository.kt` reads text and checks PDF permissions; `README.md` records the step.
  - Viewer: `DocumentSearcher.kt` shares the PDF text source with selection; `ViewerEvent.kt` defines selection
    effects; `ViewerNavigation.kt` passes the highlight callback; `ViewerPages.kt` maps gestures to a rendered
    page; `ViewerScreen.kt` handles Back and system actions; `ViewerUiState.kt` carries selection geometry;
    `ViewerViewModel.kt` connects selection to the open document. `ViewerSelectionController.kt` manages one
    selection; `ViewerSelectionOverlay.kt` draws and drags the handles with a system magnifier;
    `ViewerSelectionToolbar.kt` anchors the actions; `ViewerTextActions.kt` provides Copy and Share;
    `ViewerTextSelection.kt` resolves word ranges and line bounds; `strings.xml` supplies UI and accessibility
    labels; `README.md` records the Viewer behavior.
  - Annotate: `AnnotateNavigation.kt` takes the selected page and bounds; `AnnotateUiState.kt` stores the initial
    page; `AnnotateScreen.kt` starts there; `AnnotateViewModel.kt` applies the Viewer highlight after draft
    resolution; `AnnotateDrafts.kt` resolves any previous draft before applying the new edit; `ViewerHighlight.kt`
    converts the selection into an undoable annotation; `README.md` records the handoff.
- **Follow-ups:** P15.3 Reader settings is next. Phase 14 and the Phase 13 Play acceptance checks remain open.
- **Phone test:**
  1. Open a text PDF and long-press a word. Drag both handles over several lines and check the magnifier and overlay.
     Tap outside or press Back to clear it. Repeat on a zoomed or rotated page.
  2. Tap Copy and paste into a notes app. Repeat with Share and check it sends the selected words as text.
  3. On a later page tap Highlight. Check Annotate opens on that page with the selected lines highlighted.
     Undo, redo, save a copy, and reopen it to verify the PDF itself contains the highlight.
  4. Try a PDF with copying or annotation editing restricted, an image-only scan, and a searchable OCR result.
     Check restrictions are honored, the image-only page reports no text, and the OCR result supports selection.
  5. With TalkBack, use Select text on a page and the selection endpoint actions, then Copy.
- **Commit message:** `P15.2: Text selection (session 15B, Codex)`

### 2026-12-06 — P15.1 OCR (session 15A, Codex)
- **Status:** written, not build-verified, not committed. Gradle sync is needed for the approved ML Kit dependencies.
  Reviewed P13.6 at `f37b56e` and recorded the owner's build, phone and commit confirmation.
- **Canvas:** used local `OCR.dc.html` for the file summary and language choices within the shared tool scaffold.
  The canvas also shows Chinese and plain-text output. This step offers English and Hindi and exports searchable PDFs.
- **Decisions:** use bundled, on-device recognizers. The OCR tool processes image-only pages and exports a new
  PDF. Invisible text is added to the original page content. Scan uses Hindi and Latin recognition together.
- **What was built:**
  - App: `PaperloomNavHost.kt` connects Tools, Viewer, Scan and Pro routing; `strings.xml` updates paywall copy;
    `paperloom_privacy.txt` describes on-device OCR; `README.md` records the step.
  - Domain: `OcrInspectionRepository.kt` defines the PDF inspection contract; `README.md` records it.
  - Model: `OcrScript.kt` identifies the recognizers; `ToolOptions.kt` carries OCR options to the worker;
    `ToolRegistry.kt` activates the existing Pro tool; `README.md` records the step.
  - PDF: `build.gradle.kts` enables bundled ML Kit; `OcrModule.kt` registers the inspector and processor;
    `OcrInspection.kt` finds image-only pages; `OcrPageGeometry.kt` maps rendered coordinates;
    `OcrTextLayer.kt` writes invisible text; `OcrProcessor.kt` creates the searchable copy;
    `AnnotationFonts.kt` supports the embedded font; `ToolDocuments.kt` checks OCR permissions;
    `ImagePdfProcessor.kt` adds searchable Scan output; the bundled `noto_sans_devanagari.ttf` and
    `noto_sans_devanagari_ofl.txt` supply Hindi glyphs and their license; `README.md` records the step.
  - Create tools: `OcrNavigation.kt` and `ToolsCreateNavigation.kt` wire the tool and Scan callback;
    `OcrScreen.kt` and `OcrViewModel.kt` handle OCR setup; `ScanScreen.kt`, `ScanUiState.kt` and
    `ScanViewModel.kt` expose the gated switch; `strings.xml` provides labels; `README.md` records the step.
  - Viewer: `ViewerEvent.kt`, `ViewerViewModel.kt`, `ViewerScreen.kt` and `ViewerNavigation.kt` send
    the open document to OCR when the user taps the search prompt; `README.md` records the step.
- **Follow-ups:** P15.2 Text selection is next. Phase 14 remains deferred at P14.1, and Phase 13 Play acceptance is open.
- **Phone test:**
  1. In a Pro test account, open Tools → OCR, pick a multi-page English image-only PDF and start with English.
     Check page progress, open the result and search for a distinctive word. Compare the pages with the original.
  2. Repeat with Hindi and search for Hindi and Latin words in a mixed-script image. Reopen the output and search again.
  3. Open a PDF with text and image-only pages. Check the reported count, run OCR and search for words from both pages.
     Pick a fully searchable PDF and confirm the OCR screen says it is already searchable.
  4. Open the original image-only PDF in Viewer, search and tap Run OCR. Confirm the same file is in the OCR setup.
  5. In Scan review, save with OCR off, then repeat with it on. Search the two saved PDFs and check the second finds text.
  6. With Free access, try Tools → OCR, Viewer → Run OCR and the Scan review switch. Check the Pro prompt appears.
     Back out of the Scan prompt and confirm the scan is still in review with OCR off.
  7. Try a PDF with no legible text and cancel a separate multi-page OCR run. Check neither creates a successful output.
- **Commit message:** `P15.1: OCR (session 15A, Codex)`

### 2026-12-06 — P13.6 Ads (session 13F, Codex)
- **Status:** written, not build-verified, not committed. Gradle sync is needed for Google Mobile Ads and UMP.
  Reviewed P13.5 at `6358ba1` and recorded the owner's build and phone verification. Interpreted "start now"
  as authorization to implement optional Ads with the two required libraries.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone; committed as `f37b56e`.
  P13.6 done; next is P14.1. The Phase 13 Play acceptance checks remain open.
- **Canvas:** none for P13.6. Home places a labeled native ad below Recent; Result may show an interstitial
  on its close or Home action. No ad placements in the viewer or editor.
- **Decisions:** UMP must complete and permit requests before SDK initialization. Settings exposes Ad privacy
  options when UMP requires an entry. Paid accounts are excluded from ad loading and display. Release also
  requires a successful Play Free check and configured production app and unit IDs. Debug uses Google's
  test units and can serve them without a billing key. The interstitial is limited to one display per process
  and never delays an exit if an eligible ad is unavailable.
- **What was built:**
  - Build and manifest: `gradle/libs.versions.toml` pins the two SDKs; `app/build.gradle.kts` configures
    test versus production AdMob IDs; `AndroidManifest.xml` supplies the application ID used by UMP.
  - `app`: `AdConsent.kt` gates ad requests and privacy choices; `HomeNativeAd.kt` and
    `paperloom_home_native_ad.xml` bind native creative and attribution with lifecycle cleanup;
    `ResultInterstitial.kt` loads and shows an eligible interstitial on Result exit.
  - `app`: `MainActivity.kt`, `PaperloomApp.kt` and `PaperloomNavHost.kt` wire ads into the two
    destinations. `SettingsScreen.kt` adds privacy options when required; `strings.xml` adds labels;
    `paperloom_privacy.txt` describes advertising and consent.
  - `feature:home`: `HomeScreen.kt` exposes an optional app-owned native ad slot.
  - **Handoff:** this log and checklist, the P13.6 plan item, and the app and Home READMEs.
- **Follow-ups (not this step):** configure production AdMob IDs and publish the UMP message in AdMob
  before release. Phase 13 Play acceptance stays open. P14.1 Performance is next after verification.
- **Phone test:**
  1. Run a debug build. In a consent-required test region, confirm the UMP form precedes ads. When UMP permits
     requests, check for a labeled test native ad below Home's Recent section. When UMP does not permit requests,
     check that Home remains usable without ads.
  2. In Settings, use Ad privacy options when UMP requires it. Change the choice, return to Home, and confirm
     ad availability follows the updated UMP result.
  3. Finish Compress or Merge with the app online. On Result, wait briefly, then use the close or Home button.
     When the test ad has loaded, confirm it dismisses to the intended destination. Repeat the flow and confirm
     the same process displays no second interstitial. Repeat offline and confirm exit works without delay.
  4. Open the viewer and editor and confirm no ad appears. Repeat Home and Result with verified Pro active and
     confirm neither placement serves an ad.
- **Phase 13 "Done when" checks (pending):**
  1. Buy a test plan as a Play license tester and confirm verified Pro unlocks, with ads suppressed.
  2. Reinstall with the same Play account, use Restore purchases, and confirm Pro is active.
  3. Refund and revoke the purchase in Play Console. Reopen after Play updates and confirm Pro is no longer
     active and the Pro gate returns.
- **Commit message:**
  ```
  P13.6: Ads (session 13F, Codex)

  Add consent-gated Home native ads and a Result exit interstitial for Free users.
  Use test ad units in debug and configurable AdMob IDs for production.
  ```

### 2026-12-06 — P13.5 Paywall, Feature locked, Welcome to Pro (session 13E, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed P13.4 at `d971aac`
  and recorded the owner's build and phone verification.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone; committed as `6358ba1`.
  P13.5 done. P13.6 Ads is optional; Play purchase, Restore and refund acceptance checks remain open.
- **Canvas:** used `Paywall.dc.html`, `FeatureLocked.dc.html`, `ProWelcome.dc.html` and the Tools PRO badges.
  Used the mesh hero, close action, selectable plans, renewal disclosure, Restore and legal links, lock sheet
  and welcome card. Displayed prices and trial eligibility are from Play. The sheet opens the actual requested
  tool rather than the canvas's extreme compression example. Omitted the ad-for-access action and benefits
  that have not shipped. All current registry Pro tools are still in development and the UI says so.
- **Decisions:** Home PRO and Settings Go Pro open the same paywall. Registry `isPro` gates entry, configure
  and Processing dispatch; existing Free tools remain usable. Tool availability is separate from ownership.
  Checkout and Restore show Welcome after verified acquisition. Pending payment preserves current access.
  Terms and Privacy use the bundled About documents. Launching checkout requires a current Play price and
  eligible offer. The route retains the requested tool and any already-selected input references for Continue.
- **What was built:**
  - `app`: `PaywallViewModel.kt`, `PaywallScreen.kt` and `PaywallPlans.kt` handle Play offers, pending
    payments, checkout, restore, errors and legal links. `PremiumSurfaces.kt` provides the hero, locked
    sheet and Welcome. `strings.xml` carries Pro copy and price disclosures.
  - `app`: `MainActivity.kt`, `PaperloomApp.kt`, `PaperloomNavHost.kt` and `ProNavigation.kt` wire the
    checkout launcher, registry gate and success routing. `SettingsScreen.kt` and `SettingsProBanner.kt`
    open the paywall and show active membership when verified.
  - `feature:home`: `HomeEvent.kt`, `HomeViewModel.kt` and `HomeScreen.kt` connect the Home PRO action
    and route Pro tiles to the app gate. `feature:tools`: `ToolsHubViewModel.kt` routes Pro tiles consistently.
  - **Handoff:** this log and checklist, P13.5 plan entry, and the app, Home and Tools READMEs.
- **Follow-ups (not this step):** P13.6 Ads is optional. A configured Play test build and license tester are
  still needed to finish Phase 13 acceptance. Phase 12 acceptance remains open.
- **Phone test:**
  1. Open the paywall from Home's PRO badge and from Settings → Go Pro. In a build without billing setup,
     check that unavailable and retry states appear, Terms and Privacy open offline, and Close returns.
  2. From Tools, tap a PRO entry such as OCR. Check that the sheet names the tool and says it is in
     development. Tap Not now to return to Tools, then reopen it and tap See Pro plans. Check that a free
     entry such as Compress still opens and can process a PDF.
  3. With a configured Play test build, check that available plan prices match checkout. On an eligible
     account confirm the yearly trial and renewal amount; on an ineligible account confirm no trial is offered.
     Cancel checkout and confirm the paywall remains usable.
  4. Complete a pending-payment test and confirm pending does not grant Pro. After Play confirms payment,
     confirm Welcome to Pro appears and the Settings card shows active membership. Check Continue returns
     to the originating context. Check dark mode and larger text for the paywall and locked sheet.
- **Phase 13 acceptance checks (pending):**
  1. Buy a test plan as a Play license tester and verify that the app shows active Pro after confirmation.
  2. Reinstall the Play test build with the same account. Tap Restore purchases and verify Pro is active.
  3. Refund and revoke the test order in Play Console. Reopen the app after Play updates and verify Pro
     is removed and the PRO tool entry shows the locked sheet again.
- **Commit message:**
  ```
  P13.5: Paywall, Feature locked, Welcome to Pro (session 13E, Codex)

  Connect Play pricing, checkout and restore to the paywall and Pro welcome.
  Gate registry Pro tools across entry points while preserving free tools and tool availability.
  ```

### 2026-12-06 — P13.4 Billing core (session 13D, Codex)
- **Status:** written, not build-verified, not committed. Play Billing added with owner approval, so Gradle sync
  is needed. Reviewed P13.3 at `62bbc8e` and recorded the owner's build and phone verification.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone; committed as `d971aac`.
  P13.4 done; next is P13.5.
- **Build fix 2026-12-06:** skip a lifetime offer when Play returns a null token; checkout requires a non-null token.
- **Canvas:** no new screen for P13.4. Settings and paywall entry points retain the existing presentation.
- **Decisions:** Play supplies localized monthly, yearly and lifetime prices. The seven-day trial appears only
  if Play returns an eligible offer with that pricing phase. Product, base plan and offer IDs are build
  properties as requested by the owner. A Play Console public licensing key enables client-side verification.
  The cache stores only the last confirmed Pro bit in no-backup storage. Full successful Play queries replace
  stale ownership, including refunds that revoke access. Failed queries retain cached ownership.
- **What was built:**
  - Build setup: `gradle/libs.versions.toml` pins Google Play Billing; `core/billing/build.gradle.kts` adds it;
    `app/build.gradle.kts` maps Play Console properties to application BuildConfig fields.
  - `core:domain`: `EntitlementRepository.kt` defines offers, pending and ownership state, refresh and restore.
  - `core:billing`: `PlayBillingConfig.kt` holds the Play identifiers and public key; `PlayBillingModule.kt`
    binds the repository; `PlayBillingClient.kt` wraps one SDK connection and purchase callbacks;
    `PlayOfferCatalog.kt` maps eligible purchase options; `PlayPurchaseLauncher.kt` starts checkout from an activity.
  - `core:billing`: `PlaySignatureVerifier.kt` validates signed receipts; `PlayPurchaseProcessor.kt` filters
    known products and retries acknowledgement; `PlayEntitlementRepository.kt` reconciles callback and query
    results; `EntitlementCache.kt` persists the Pro bit.
  - `app`: `PlayCatalogModule.kt` provides the build configuration; `MainActivity.kt` refreshes on foreground;
    `paperloom_privacy.txt` describes Google Play billing and the device-local cache.
  - **Handoff:** this log and checklist, P13.4 plan entry, and app, Billing and Domain READMEs.
- **Follow-ups (not this step):** connect Paywall, Feature locked, Welcome to Pro, gating and the Restore button
  in P13.5. Validate actual purchases on a configured Play test build. Refund a test order with entitlement
  revocation and check that Pro disappears after Play refreshes. Phase 12 acceptance remains open.
- **Phone test:**
  1. After Gradle sync and a build, cold-launch the app and wait on Home. Open a PDF through Files.
  2. Background and reopen the app. Confirm Settings, Go Pro's current information entry and About still open.
  3. Repeat a cold launch in airplane mode, then reconnect and foreground the app. Confirm normal navigation
     and PDF viewing remain available. Purchase and Restore controls arrive in P13.5.
- **Commit message:**
  ```
  P13.4: Billing core (session 13D, Codex)

  Add the configurable Play catalog, receipt verification and purchase acknowledgement.
  Cache and reconcile Pro entitlement and expose restore for the paywall.
  ```

### 2026-12-06 — P13.3 About & licenses (session 13C, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed the existing working-tree
  diff for P13.2, recorded the owner's build and phone verification, and preserved its uncommitted implementation.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone; committed as `62bbc8e`.
  P13.3 done; next is P13.4 Billing core.
- **Canvas:** used `Licenses.dc.html` and the Settings entry point from `Settings.dc.html`. About has a version
  card, the seven library rows, and Privacy policy and Terms. The card uses real build metadata. The group also
  links to the full build-generated list. The footer wraps as needed at large text sizes.
- **Decisions:** the owner asked Codex to write Paperloom’s Privacy Policy and Terms. Both are bundled as offline
  text. The policy describes current on-device processing, Android storage and backup behavior, and Google ML Kit
  metrics, using ADR-007 and the connected features of this build. Final publication remains P14.6.
  PdfBox-Android's LICENSE and NOTICE come from the upstream `v2.0.27.0` tag and are bundled verbatim. The other
  canvas rows open upstream pages, with the existing OSS Licenses SDK displaying build-generated notices.
- **What was built:**
  - `app`: `AboutScreen.kt` shows version and opens upstream or generated notices; `AboutLicenseRows.kt`
    displays license shortcuts; `AboutReader.kt` shows offline text and error states; `AboutDocuments.kt`
    reads bundled text on IO; `AboutViewModel.kt` drives document loading and activity launches.
  - `app`: `PaperloomNavHost.kt` replaces the About placeholder content; `TopLevelDestination.kt` documents
    the working route; `strings.xml` supplies About copy and canonical upstream URLs; `CanvasKitDemos.kt`
    shows the license subtitle in the debug component gallery.
  - `app`: `paperloom_privacy.txt` and `paperloom_terms.txt` are the app documents;
    `pdfbox_android_license.txt` and `pdfbox_android_notice.txt` are the exact upstream license and notice.
  - `core:ui`: `SettingsRow.kt` supports an optional subtitle within the accessible row hit target.
  - **Handoff:** this log and checklist, the P13.3 plan entry, and the app and UI READMEs.
- **Follow-ups (not this step):** P13.4 Billing core, public policy publication in P14.6, and numbered Phase 13
  acceptance checks when the phase closes. Phase 12 acceptance remains open.
- **Phone test:**
  1. Go to Settings → About. Confirm the displayed version and build number match the install. Check scrolling,
     dark mode and large font size, then confirm Back returns to Settings.
  2. Enable airplane mode. Open PdfBox-Android and scroll through the Apache license and the accompanying notice.
     Open Privacy policy and Terms and confirm both can be read and dismissed offline.
  3. Reconnect and tap the other six library rows. Confirm each opens the matching upstream notice or terms in
     the browser. Return to About from the browser.
  4. Tap All third-party licenses, open an entry in the generated list, and go back to About. Check the debug
     gallery's subtitle row and a regular Settings row with no subtitle.
- **Commit message:**
  ```
  P13.3: About & licenses (session 13C, Codex)

  Show the installed build and open dependency licenses from Settings.
  Bundle Paperloom's privacy policy and terms and the PdfBox-Android license and notice.
  ```

### 2026-12-06 — P13.2 Settings (main) (session 13B, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed the P13.1 verification
  commit `821502c` and startup wiring in `bd72240`. Phase 12 acceptance remains open.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone. P13.2 done; next is P13.3.
- **Canvas:** used `Settings.dc.html` for the title, mesh Go Pro card, General, Privacy and Help groups, gradient
  icons and row values. The Go Pro card displays Coming soon while billing is pending. Save location shows the
  actual Downloads or Ask every time setting instead of the example Documents value. Cache uses measured disk
  thumbnail size. The About row replaces the canvas license shortcut until the About & licenses step.
- **Decisions:** appearance applies app-wide and persists through DataStore. Ask every time opens Android's
  document picker on a new copy; replacement and the explicit folder row keep their existing destinations.
  Clear cache confirms first and clears rebuildable thumbnails and in-memory previews. The cache button leaves
  saved outputs, drafts and running jobs available. Help gives brief local guidance while the FAQ and feedback
  screens are pending. Language, App lock, Private vault and Pro present their pending status.
- **What was built:**
  - `app`: `SettingsScreen.kt` assembles the Settings tab and existing debug entries; `SettingsDialogs.kt`
    presents sheets and confirmations; `SettingsProBanner.kt` draws the membership entry; `SettingsViewModel.kt`
    holds state and persists preferences; `SettingsCache.kt` manages the preview caches on IO.
  - `app`: `MainActivity.kt` applies appearance globally; `PaperloomNavHost.kt` and `TopLevelDestination.kt`
    wire Settings and its About placeholder; `strings.xml` holds Settings copy.
  - `core:pdf`: `ThumbnailDiskCache.kt` measures disk use and checks deletion results while serializing
    explicit maintenance with thumbnail writes.
  - `feature:tools`: `SaveAsViewModel.kt`, `SaveAsUiState.kt`, `SaveAsSheet.kt` and `strings.xml`
    apply the new-copy default and restore the sheet when its system picker is canceled.
  - **Handoff:** this log and Phase 13 checklist, the P13.2 plan entry, and app, PDF and Tools READMEs.
- **Follow-ups (not this step):** P13.3 completes About and licenses. Billing and paywall follow in P13.4–P13.5,
  security rows in Phase 17, and the language, FAQ and feedback screens in their later planned work.
- **Phone test:**
  1. Open Settings. Check all three groups, scrolling and the debug gallery entry on a debug build.
  2. Under Appearance, choose Dark, Light and System. Confirm other tabs follow the choice immediately and the
     selected appearance persists across a relaunch. For System, change the device theme and check it follows.
  3. Select Ask every time, finish a PDF tool, choose Save to, then Save as a new copy. Cancel the system picker
     and check the sheet is usable. Tap Save again and choose a folder. Reopen the saved PDF.
  4. Select Downloads and repeat. Confirm Save writes to Download/Paperloom and existing-name choices still
     appear. Check the explicit folder row still opens Android's picker, and Replace original still follows its
     confirmation path for a file you can replace.
  5. Browse PDFs to build thumbnails. Return to Settings, cancel Clear cache once, then confirm it. Check the
     success message and size update. Confirm thumbnails regenerate and previously saved PDFs still open.
  6. Open Language, App lock, Private vault and Go Pro, and confirm each shows its current availability. Check
     FAQ & feedback shows tips and About opens its placeholder with Back returning to Settings.
- **Commit message:**
  ```
  P13.2: Settings (main) (session 13B, Codex)

  Add the Settings tab with app-wide appearance, save defaults and preview cache controls.
  Apply the default destination to new tool copies and add entries for upcoming settings features.
  ```

### 2026-12-06 — P13.1 Splash & first run (session 13A, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed P12.5 at `391feae`.
  P12.5 was already committed and owner-verified. The Phase 12 "Done when" checks remain open.
- **Update 2026-12-06:** owner confirms the build passed and it works on the phone, and the code was committed
  as `bd72240`. P13.1 done; next is P13.2 Settings (main).
- **Canvas:** read `Splash.dc.html`, `Onboarding.dc.html` and `FilesAccess.dc.html`. Used the gradient splash,
  welcome page art, brand header, Skip, indicators, white Next action, folder art, privacy card and access actions.
  Android's system splash uses a solid base and a centered document tile, with a Compose mesh, title, tagline
  and shimmer during settings load. The pages scroll on smaller screens and use theme styling for dark mode.
  The fallback action uses the kit's outlined button so its label can wrap.
- **Decisions:** Skip finishes first run without an access request. Next bypasses the rationale if broad access
  already exists. Otherwise Allow access is the only path that opens Android Settings or the Android 9–10
  runtime prompt. Returning from the request finishes first run either way. Files determines the actual grant
  and offers the existing system picker path. The existing DataStore flags record completion and whether the
  rationale was shown. External PDF opens wait for the main navigation shell and then continue to the viewer.
- **What was built:**
  - `app`: `MainActivity.kt` hosts first run and removes the native splash at handoff. `AndroidManifest.xml`
    and `values/themes.xml` select the launch theme. `values-v31/themes.xml`, `colors.xml` and
    `ic_startup_document.xml` style the Android launch window.
  - `app`: `FirstRunHost.kt` binds platform results and hosts the startup transitions, `FirstRunViewModel.kt`
    drives the sequence, `StartupSplash.kt` shows the branded loading screen, `WelcomeScreen.kt` lays out
    page one and `FilesAccessScreen.kt` presents the permission choices. `ic_welcome_artwork.xml` and
    `ic_files_access_artwork.xml` render the local illustrations. `strings.xml` adds the copy and settings
    error message. `ComponentGalleryScreen.kt` previews the shared mark.
  - `core:ui`: `StartupMark.kt` is the shared glass document tile. `PaperloomDimens.kt` and
    `PaperloomGradients.kt` add the startup theme tokens.
  - `feature:files`: `FilesSystemActions.kt` exposes the existing settings intents and legacy permission list
    for first run. The Files tab continues to use the same calls.
  - **Handoff:** this log and the Phase 13 checklist, the P13.1 plan entry, and the app, UI and Files READMEs.
- **Follow-ups (not this step):** P13.2 Settings after phone verification. Add the numbered Phase 13 acceptance
  checks when the phase closes.
- **Phone test:**
  1. Cold-launch a fresh debug install with no broad file access. Check the document splash and the welcome page.
     Tap Next. The Files access explanation appears before any Android prompt. Press Back to return to Welcome.
  2. Tap Next again, then “Not now, I'll pick files myself.” Home opens. In Files, use the system picker to open
     a PDF and confirm the viewer works. Force-stop and relaunch. Home opens without onboarding.
  3. On another fresh debug install, tap Skip on Welcome. Home opens without an Android permission prompt.
  4. Repeat first run and tap Allow access. On Android 11+, enable All files access and return. On Android 9–10,
     grant storage permission. Check that Files can list existing PDFs. Repeat with access denied or the system
     screen dismissed. Home and manual picking remain available.
  5. With first run complete, open a PDF from another app using Open with or Share. The viewer should open the PDF.
     On a fresh debug install, try an external open, tap Skip, and confirm the viewer opens the queued PDF.
  6. On a fresh debug install, try dark mode, large text and Remove animations. Check both pages scroll as
     needed, actions stay reachable and the startup transition and mesh motion respect the setting.
- **Commit message:**
  ```
  P13.1: Splash & first run (session 13A, Codex)

  Add the native splash and first-run welcome and files-access screens.
  Persist first-run completion and keep PDF picking available without broad access.
  ```

### 2026-12-06 — P12.5 Page numbers (session 12E, Codex)
- **Status:** written, not build-verified, not committed. No Gradle sync needed. Reviewed the P12.4 implementation
  at `08043a1` and verification at `6c3a46f`. Static checks only. The owner's local IDE file edit was preserved.
- **Update 2026-12-06:** owner confirms the build passed and Page numbers works on the phone. P12.5 done.
  Next implementation step is P13.1 Splash & first run.
- **Build fix 2026-12-06:** use Compose `AbsoluteAlignment` for the four preview corners so left and right match
  the physical edges used by the PDF writer.
- **Canvas:** read `PageNumbers.dc.html`, `Watermark.dc.html` and `Result.dc.html` from the owner's local
  `PDF App — Premium UI Screens (v1)-project-2` folder. Took the paired page previews, six format examples,
  two rows of positions, start stepper, cover switch and emerald-to-sky action. The preview shows real swipeable
  PDF page pairs with labels drawn on the pages. The shared header, switch and bottom CTA use kit spacing and
  accessible touch targets. The preview shows the actual output ink with no sample badge behind the number.
- **Decisions:** start at 1, bottom centre, “Page 1 of 8” format and cover skipping on by default for PDFs with
  multiple pages, as shown in the canvas. A one-page PDF always gets a number. “Of” formats end at the last
  displayed number, so starting at 5 with three numbered pages gives 5 of 7, 6 of 7 and 7 of 7. The stepper
  accepts 1–9999. Roman uses lowercase through 3999 and decimal above it. Output uses the canvas's Latin text.
- **What was built:**
  - `app`: `PaperloomNavHost.kt` registers the configure destination and uses the existing Processing callback.
  - `core:model`: `PageNumbering.kt` contains formats, positions and shared proportions and ink. `ToolOptions.kt`
    serializes settings and resolves the label for each page. `ToolRegistry.kt` makes the tool available.
  - `core:pdf`: `PageNumbersProcessor.kt` opens the file on IO and exports a numbered copy. `PageNumberStamp.kt`
    writes the labels. `StampPageCoordinates.kt` holds the crop-box/rotation transform reused by
    `watermark/WatermarkStamp.kt`. `StampToolsModule.kt` binds the new processor.
  - `core:ui`: `PaperloomDimens.kt`, `PaperloomGradients.kt` and `PaperloomInks.kt` supply preview dimensions,
    action and selection gradient, and page ink.
  - `feature:tools-security`: `PageNumbersNavigation.kt` and `ToolsSecurityNavigation.kt` wire the picker and
    Result entry points and flow exit. `PageNumbersScreen.kt` hosts the shared scaffold, `PageNumbersControls.kt`
    lays out the settings, `PageNumbersPreview.kt` renders page pairs, `PageNumbersUiState.kt` defines state and
    events, `PageNumbersViewModel.kt` manages access and the render session, and `strings.xml` supplies labels.
  - **Handoff:** this log, the Phase 12 checklist and status, the P12.5 plan entry and the five module READMEs.
- **Follow-ups (not this step):** owner build and phone verification, then P13.1.
- **Phone test:**
  1. Open Tools → Page numbers and pick a four-page PDF. Pages 1 and 2 appear side by side with page 1 blank and
     page 2 labelled “Page 1 of 3” at bottom centre. Swipe to pages 3 and 4 to see the rest.
  2. Turn off Skip cover page. Try all six formats and positions and change Start at with both buttons. Check Roman
     gives i, ii, iii when starting at 1. With four pages and a start of 5, “Page … of …” ends at “Page 8 of 8”.
  3. Turn skipping back on. Tap Add page numbers, check Processing → Result, and open or save the numbered copy.
     Verify the original is intact, the cover is blank, and labels match the preview in another PDF app.
  4. Repeat with a mixed-size PDF containing rotated and cropped pages. Check the numbers remain upright and inside
     the chosen edges, then check a one-page PDF has a number and a disabled cover switch.
  5. Open Page numbers from Result's Continue with when offered, and use Back and Result close to verify flow exit.
     Smoke-test Watermark on a rotated page after the shared coordinate change.
- **Phase 12 “Done when”:**
  1. Sign an offer letter, save flattened and open it in another PDF app. Verify the signature cannot be selected
     or edited as an annotation.
  2. Fill a government PDF form, save it, close it and reopen it. Verify the values persist.
- **Commit message:**
  ```text
  P12.5: Page numbers (session 12E, Codex)

  Add six formats and positions, start number and cover skipping with a live PDF preview.
  Stamp the numbered copy through the shared Processing and Result flow.
  ```

### 2026-12-05 — P12.4 Watermark (session 12D, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.** Started after
  `50f542d` (P12.3, Claude Code's own), so no other tool's diff to review; the owner's uncommitted `PROGRESS.md` lines
  (P12.3 verified) were kept.
- **Update 2026-12-05:** owner confirms build passed and it works on the phone; P12.4 done; next is P12.5 Page
  numbers.
- **Canvas:** `Watermark` (helpful: `Protect`, `Result`), read from the local canvas project.
  - Taken: title "Watermark" with "Page 1 of 8" (as the `ToolScaffold` subtitle), the white page preview (266 dp
    tall) with the rose watermark text at 32 % and −35°, the Text / Image switch, the preset chips (Confidential /
    Draft / Copy / Sample; the page says CONFIDENTIAL etc.), "Opacity" with its percent, "Angle" with 0° / −35° /
    45° / 90° chips, "Repeat across page · Tile the watermark", and the bottom button "Add to all 8 pages".
  - Differences: the preview shows the file's **real pages** in a swipeable pager (the canvas's dots are left out; the
    subtitle says which page). Added from the plan (not on the canvas): a **Custom…** chip (own words in a dialog), a
    picture button for Image, a 3 × 3 **Position** grid (dimmed while tiling) and **Behind page content**. Kit
    `ToolScaffold` header and button (tool-group gradient instead of the canvas's rose one); kit slider instead of the
    canvas's gradient bar.
- **Decisions:**
  - **Where:** in `feature:tools-security` (`watermark/`, `WatermarkRoute`), not a new module: it has exactly the
    Phase 9 tools' shape (one picked PDF → own configure screen → Processing → Result) and reuses their file loader,
    `navigateToSecurityTool` / `popSecurityToolFlow` and `:app` wiring; no Gradle sync. (`feature:sign` was the other
    candidate, but its screens edit in place rather than running a `ToolScaffold` job.)
  - **One placement for preview and file:** `core:model` `WatermarkLayout` works in the page as shown (y down, degrees
    clockwise) and gives the text size (12 % of the shorter side, smaller for long text so it never passes 80 %), the
    picture size (long side 40 % of the shorter side), the centre for each of the nine positions (the turned mark kept
    6 % inside the page) and the tile centres (brick grid turned with the text). The preview uses it in pixels, the
    writer in points.
  - **PDF writing:** `WatermarkStamp` adds one content stream per page — appended (over) or prepended (behind), in
    `q … Q` — with an `ExtGState` for opacity and a matrix from the shown page to user space per `/Rotate`, so the mark
    is upright on rotated pages and placed on the crop box. Text in Helvetica-Bold (standard font, nothing embedded);
    Latin only (BUILD_PLAN §9.6): characters WinAnsi can't encode become "?" (the custom-text dialog says "Latin letters
    only"). Pictures are embedded once per file with their transparency (`embedTransparentPicture`, P12.2) and reused
    on every page. Input opened through `ToolDocuments` like the page tools (owner-password-only files work; files
    needing a password → E21). Output `{name}_watermarked.pdf`; a picture that can't be read any more → E04.
  - **Colour:** fixed rose from the canvas (`PaperloomInks.watermark`), sent to the job as ARGB so the file matches
    the preview; a colour picker is a follow-up.
  - **Options in the job:** `ToolOptions.Watermark` carries the words and the picture's URI (like Scan's name and
    Images to PDF's URIs), kept in WorkManager's private database and hidden from `toString` (ADR-007).
  - **Preview:** text in the system sans-serif bold (widths close to Helvetica-Bold); a picture is placed in a square
    of its long side (its real shape is known only once loaded), so a non-square picture in a corner may sit slightly
    differently than in the file. "Behind page content" can't be shown on a page image: the preview draws on top
    either way.
- **What was built:**
  - `core:model` — new `tool/Watermark.kt` (`WatermarkPosition`, `WatermarkSize`, `WatermarkPoint`,
    `WatermarkLayout`); `tool/ToolOptions.kt` (`Watermark`, `DEFAULT_WATERMARK_ARGB`); `tool/ToolRegistry.kt`
    (Watermark `Built`); `README.md`.
  - `core:pdf` — new `tools/WatermarkProcessor.kt`, `tools/watermark/WatermarkStamp.kt`, `di/StampToolsModule.kt`;
    `README.md`.
  - `core:ui` — `theme/PaperloomColors.kt` (`BrandPalette.WatermarkRose`), `theme/PaperloomInks.kt` (`watermark`),
    `theme/PaperloomDimens.kt` (`watermarkPreviewHeight`, `watermarkPositionDot`); `README.md`.
  - `feature:tools-security` — new `watermark/WatermarkUiState.kt`, `WatermarkViewModel.kt`, `WatermarkScreen.kt`,
    `WatermarkPreview.kt`, `WatermarkControls.kt`; `ToolsSecurityNavigation.kt` (`WatermarkRoute`,
    `navigateToSecurityTool` / `popSecurityToolFlow` cases, `watermarkScreen`); `res/values/strings.xml` (watermark
    strings + `watermark_cta` plural); `README.md`.
  - `:app` — `navigation/PaperloomNavHost.kt` (`watermarkScreen` in `securityToolDestinations`); `README.md`.
  - `docs/BUILD_PLAN.md` — P12.4 *As built* line.
- **Follow-ups (not this step):** watermark colour and size choices; a page range ("only page 1" / skip the cover);
  EXIF rotation of camera photos used as a picture watermark (the writer ignores it, the preview honours it); show
  "behind" in the preview; non-Latin text (embed a font, like the annotation writer); warn that watermarking a signed
  PDF breaks its signatures; Watermark from the Files actions sheet / viewer.
- **Phone test:**
  1. **Tools** tab → **Watermark** (no "coming soon" any more): the file picker opens; pick a PDF with several pages.
  2. "Watermark" opens with "Page 1 of N" under the title, the first page with a pale rose **CONFIDENTIAL** across it
     at an angle (rising to the right), and the button "Add to all N pages". Swipe the page left: page 2 shows the same
     mark and the subtitle says "Page 2 of N".
  3. Tap **Draft** / **Copy** / **Sample**: the preview text changes at once. Tap **Custom…** → type `INTERNAL` →
     **Use text**: the chip now reads INTERNAL and the preview shows it.
  4. Drag **Opacity** to 80 %: the mark gets darker; to 10 %: very faint. Tap the angle chips: 0° flat, −35° rising,
     45° falling, 90° reading downwards.
  5. Tap position cells (top left, bottom right, top centre…): the mark moves there, staying inside the page.
  6. Turn on **Repeat across page**: the mark repeats over the whole page in staggered rows; the position grid dims
     ("Not used while the watermark repeats").
  7. Tap **Image** with nothing picked: the Photo Picker opens; pick a logo (a PNG with a clear background is best):
     it shows on the preview with the same opacity, angle and position. **Change picture** picks another. Back out of
     the picker without choosing: nothing changes. On Image with no picture, the button shakes with "Choose a picture
     first".
  8. Text again, "CONFIDENTIAL", 32 %, −35°, centre → **Add to all N pages**: Processing, then Result with
     `<name>_watermarked.pdf`. Open it: every page has the mark where the preview showed it; open it in Chrome / another
     PDF app too.
  9. Run again with **Behind page content** on and opacity 100 %: in the result, black text on the pages is drawn over
     the watermark (it doesn't hide the words).
  10. Run with a picture + Repeat across page: every page is covered with the logo; transparent parts stay clear.
  11. A PDF with a rotated page (e.g. one landscape page turned in Organize): the mark is upright on it too.
  12. Custom text with a non-Latin word (e.g. Hindi): it saves, the unsupported letters show as "?" (Latin-only v1).
  13. A password-protected PDF: the picker / screen shows the password error (not a crash). Dark theme: the screen
      follows the theme; the pages stay white with the rose mark.
- **Commit message:**
  ```
  P12.4: Watermark (session 12D, Claude Code)

  Watermark tool on ToolScaffold in feature:tools-security: text presets or own
  words, or a picture; opacity, angle, nine positions, tile, over/behind, live
  preview on the real pages. ToolOptions.Watermark + core:model WatermarkLayout
  (shared placement) and core:pdf WatermarkProcessor / WatermarkStamp.

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P12.3 Form fill (session 12C, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.** Started after
  `55e3f55` (Claude Code's own), so no other tool's diff to review; the owner's uncommitted `PROGRESS.md` lines
  (P12.2 verified) were kept.
- **Update 2026-12-05:** owner confirms build passed and it works on the phone; P12.3 done; next is P12.4 Watermark.
- **Canvas:** `FormFill` (helpful: `Viewer`, `SaveOptions`), read from the local canvas project.
  - Taken: top bar "Fill form" with the clear-form (reset arrow) button; the indigo banner "This PDF has 6 fillable
    fields" (kit `NoticeCard`, info tone); the page on the grey backdrop with tinted field boxes (paper white + 8 %
    indigo, pale indigo `#C7D2FE` border; the focused field with a 2 dp indigo border and a 4 dp soft glow); required
    fields marked "*"; radio dots and typed text in ink black; the white bottom bar with outlined ↑ / ↓ buttons,
    "Field 3 of 6 · 2 required left" and the gradient **Done** (→ `SaveOptions`).
  - Differences: back arrow instead of the canvas ✕ (kit `AppTopBar`). The canvas draws its own HTML inputs; the app
    draws boxes over the real PDF page and edits the focused field **in the bar** (text box above the keyboard, a
    switch for tick boxes, a row that opens the options sheet for drop-downs, a hint for radio groups: tap the option
    on the page). The banner scrolls away with the pages (more room with the keyboard up). Field boxes are opaque so
    the value stored in the file never shows through the new one.
- **Decisions:**
  - **Where:** in `feature:sign` (package `form/`, own `FormFillRoute`), not a new module: Phase 12's sign-and-fill
    screens share the save sheet state (`SignSaveSheet`, `SignSaveMode`) and strings; no Gradle sync. Entry: Tools hub
    "Form fill" (now `Built`) → picker → `openConfigure` → `navigateToFormFill(file)` after `popToolFlow()` (like
    Annotate). Files / viewer entries are a follow-up.
  - **Repository:** `core:domain` `FormRepository` (`readFields`, `fill`) → `core:pdf` `PdfBoxFormRepository`, IO,
    temp job, `pdfCatching`, `AppResult`; nothing logged but counts and codes (ADR-007).
  - **XFA:** a **dynamic** XFA form (XFA packet, no AcroForm fields: `xfaIsDynamic`) → E23 `UnsupportedXfa` (catalogue
    "Form not supported", ErrorView with "Open in viewer" → leaves). A **static** XFA form (AcroForm fields plus an XFA
    copy, common on government forms) is filled as an AcroForm and its XFA copy is removed on save, otherwise Acrobat
    would show the old XFA values.
  - **Fields:** text, date, tick box, radio, single-choice drop-down / list; read-only, push button, signature, file
    picker and multi-select fields are left out. **Date** = a text field with an `AFDate_FormatEx` / `AFDate_KeystrokeEx`
    script (its format is kept) or a name like "date…", "…_date", "dob"; the bar adds a calendar (Material 3 date
    picker) and shows the format; the picked day is written in that format with Latin digits (`FormDateFormat`), or the
    region default ("mm/dd/yyyy" in the US, else "dd/mm/yyyy"). Typing stays possible.
  - **Values:** one string per field (`FormField` header): tick box = its "on" value or "", radio = the chosen widget's
    "on" value (from `/Opt` by index, else the widget's appearance state, exactly what PdfBox's `PDButton.setValue`
    accepts), drop-down = export value. Only changed fields are written. `/NeedAppearances` is switched off while
    writing so PdfBox builds appearance streams (every app shows the values); switched back on when the file relied on
    it or a value couldn't be drawn. A value PdfBox refuses (non-Latin text: v1 is Latin-only, BUILD_PLAN §9.6) is
    skipped and counted; the snackbar says how many.
  - **Required-field check:** Done with required fields still empty focuses and scrolls to the first one, snackbar
    "N required fields are still empty. Tap Done again to save anyway."; a second Done saves (forms often mark fields
    required that don't apply to everyone).
  - **Saving:** sheet "Save filled form": **Save** (overwrite) or **Save as copy** ("<name>_filled" in
    `Download/Paperloom`, Android 9 storage permission first), **"Flatten form" off by default** (so the saved form
    reopens fillable, the Phase 12 "Done when"); flatten draws every field into its page and removes the form. After an
    overwrite the viewer session is refreshed and the screen closes; after a copy it stays and the saved values count
    as saved. Back / ← with unsaved values asks "Discard your entries?"; the reset button asks "Clear all fields?".
  - **Focus / keyboard:** the bar rides above the keyboard (`imePadding`); ↑ / ↓ (and the keyboard's Next) move
    through the fields in form order, wrapping, and scroll the field near the top; the text box keeps the focus so the
    keyboard stays open.
- **What was built:**
  - `core:model` — new `form/FormField.kt` (`FormFieldKind`, `FormChoice`, `FormWidget`, `FormField`),
    `form/FormDateFormat.kt`. `tool/ToolRegistry.kt`: Form fill `Built`.
  - `core:domain` — new `form/FormRepository.kt` (`FormRepository`, `FormFillRequest`, `FormFillResult`).
  - `core:pdf` — new `form/PdfBoxFormRepository.kt`, `form/FormFieldReader.kt` (+ `appearanceOnValue`),
    `form/FormFieldWriter.kt` (+ `FormWriteCounts`), `di/FormModule.kt`.
  - `core:ui` — `theme/PaperloomInks.kt` (`formText`, `formField`, `formFieldBorder`, `FORM_FIELD_FILL_OPACITY`,
    `FORM_FOCUS_GLOW_OPACITY`), `theme/PaperloomDimens.kt` (`formFocusGlow`, `formFieldCorner`).
  - `feature:sign` — new `form/`: `FormFillNavigation.kt`, `FormFillState.kt`, `FormFillEvent.kt`, `FormFillEdits.kt`,
    `FormFillHost.kt` (host + `FormReadRepositories` / `FormWriteRepositories`), `FormFillLoader.kt`, `FormSaver.kt`,
    `FormSaveFlow.kt`, `FormFillViewModel.kt`, `FormFillScreen.kt`, `FormPageList.kt`, `FormFieldLayer.kt`,
    `FormFieldBar.kt`, `FormOverlays.kt`, `FormFillPreviews.kt`; `res/drawable/ic_form_clear.xml`,
    `ic_form_previous.xml`, `ic_form_next.xml`, `ic_form_calendar.xml`; `res/values/strings.xml` (form strings);
    `README.md`.
  - `:app` — `navigation/PaperloomNavHost.kt` (`formFillScreen`, Form fill in `openConfigure`), `README.md`.
- **Follow-ups (not this step):** Form fill from the Files actions sheet and the viewer (password handle is already
  in the route); non-Latin text in fields (embed a font in `/DR`); multi-select lists and comb fields; field
  calculation / validation JavaScript is not run; filling a signed PDF breaks its signatures (no warning yet); show
  radio options as chips in the bar; zoom on the form page.
- **Phone test:**
  1. Download a real fillable PDF form to the phone, e.g. the IRS Form W-9 (`irs.gov/pub/irs-pdf/fw9.pdf`) or any
     government / bank application form with fields. **Tools** tab → **Form fill** (no "coming soon" any more): the
     file picker opens; pick the form.
  2. "Fill form" opens with the banner "This PDF has N fillable fields" and the pages; every field has a light indigo
     box. The bar at the bottom shows ↑ / ↓, "N fields" (· "N required left" if the form has required fields) and Done.
  3. Tap a text field: it gets the indigo ring, the bar shows its name and a text box, the keyboard opens and the bar
     sits right above it. Type a name: it appears in the box on the page as you type.
  4. Press ↓ (or the keyboard's Next): the next field is focused, the list scrolls to it, the keyboard stays open.
     ↑ goes back; past the last field it wraps to the first. The bar says "Field 3 of N".
  5. Tap a tick box on the page: a tick appears (tap again: gone); the bar's switch follows and also toggles it.
  6. Tap one option of a radio group: a dot appears in it and leaves the other option.
  7. A drop-down (if the form has one): tap it → options sheet → pick one: its label shows in the box. "No selection"
     empties it.
  8. A date field (e.g. "Date"): the text box has a calendar button and "Format: …" under it; pick a day → OK: the date
     appears in that format.
  9. Leave a required field empty (a form with "*" fields) → **Done**: the first empty required field is focused and
     the snackbar says how many are empty; **Done** again opens "Save filled form".
  10. **Save as copy**, "Flatten form" off → **Save copy**: snackbar "Saved as …_filled.pdf in Download/Paperloom".
      Open the copy in Chrome / another PDF app: all values are there and still editable. Open it again with Tools →
      Form fill: **every value is back in its field** (text, ticks, radio, drop-down, date).
  11. Change a value → Done → **Save** (overwrite): the screen closes; Tools → Form fill on the same file again: the
      new value is there; the viewer shows it too.
  12. Save another copy with **Flatten form** on: in another app the values show but can't be edited, and Form fill on
      that copy says "No fillable fields".
  13. Clear button (top right) → "Clear all fields?" → Clear: all boxes empty. Back → "Discard your entries?" →
      Keep editing stays; Discard leaves.
  14. A PDF without fields → "No fillable fields" with Close. An Adobe XFA form ("Please wait… if this message is not
      replaced…" in other apps) → "Form not supported" error with Open in viewer.
  15. Type a non-Latin character (e.g. Hindi) into a field and save: the save works and the snackbar says 1 field
      couldn't be written (Latin-only v1).
  16. Dark theme: bars and sheets follow the theme; the page and the field boxes stay white with black text.
- **Commit message:**
  ```
  P12.3: Form fill (session 12C, Claude Code)

  - feature:sign form fill screen (canvas FormFill): tinted AcroForm field boxes on the
    pages, bar above the keyboard with the focused field's editor, previous / next,
    "Field 3 of 6 · 2 required left", Done; text, date (calendar, field format), tick box,
    radio, drop-down; required-field check; clear and discard dialogs; save sheet
    (overwrite / copy, Flatten form off by default)
  - core:domain FormRepository; core:pdf PdfBoxFormRepository + FormFieldReader /
    FormFieldWriter (appearance streams, dynamic XFA -> E23, static XFA copy dropped)
  - core:model form/ (FormField, FormDateFormat); ToolRegistry Form fill Built
  - core:ui form inks and sizes; :app picker entry and destination
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P12.2 Signature placement (session 12B, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.** Started after
  `4b4a7d5` (P12.1, Claude Code's own), so no other tool's diff to review; the owner's uncommitted `PROGRESS.md`
  lines (P12.1 verified) were kept.
- **Update 2026-12-05:** owner confirms build passed and it works on the phone; P12.2 done; next is P12.3.
- **Canvas:** `SignPlacement` (helpful: `Sign`, `Viewer`), read from the local canvas project.
  - Taken: top bar with back, **"Place signature"** and **"Pinch to resize · drag to move"**; the page on a grey
    backdrop; the placed signature with a dashed rounded box in the brand colour (theme `primary`), four round white
    corner handles and a red ✕ (28 dp) above its top-right corner; the floating dark rounded dock (theme
    `inverseSurface`, radius `hero`) with three 48 dp buttons: an ink-dot button, **Apply to all pages** (translucent
    white, brand gradient while on) and the gradient **Done**.
  - Differences: the canvas "Ink" button is **"Signatures"** and reopens the "Your signatures" sheet (a saved
    signature keeps the ink it was drawn in; recolouring a PNG is a follow-up); its dot shows the sheet's selected
    signature's ink. No page zoom on this screen: the canvas uses the pinch to resize the signature. The ✕ sits a
    little higher than in the canvas so it doesn't cover the top-right handle. Done opens the save options sheet
    (canvas `SaveOptions`, built like Annotate's).
- **Decisions:**
  - **Entry points:** Fill & Sign now goes through the file picker (Tools hub, Home's Sign chip; `openTool` no longer
    special-cases it), Result's "Continue with → Sign" opens it with the result file, the Files actions sheet's
    "Fill & sign" row opens it with that file, and the viewer's Sign button opens it with the open password as a
    `ToolSecretStore` handle (like Annotate). `SignRoute(documentUri: String? = null, passwordId: String? = null)`;
    without a document the P12.1 signatures-only screen still works (`navigateToSign()`).
  - **Flow:** the screen opens with the "Your signatures" sheet over the pages. Its main button is **"Save & place
    signature"** when the pad holds ink (saves it, then places it) or **"Place signature"** for the selected tile.
    A signature is dropped on the page most in view, 40 % of the page wide, centred, low on the page (75 % down the
    free space), selected. Its box always has the PNG's exact ratio (read with
    `AnnotationContentRepository.pictureSize`), so the picture is never stretched.
  - **Gestures** (one handler per page): a finger on a signature selects and drags it; a second finger pinches it
    about its centre; a finger on a corner handle of the selection resizes about the opposite corner (ratio locked);
    elsewhere one finger scrolls the list and a tap clears the selection. Every result is shrunk to fit and kept on
    its page; minimum width 24 pt. Each drag frame is one small event to the ViewModel (pure reducers in
    `SignPlacements.kt`).
  - **Apply to all pages:** a flag on the selected placement; it then shows on every page at the same spot and moves
    on all together; at save it becomes one picture per page, fitted into each page.
  - **Writing:** placed signatures are `Annotation.Image(transparent = true)` for the P11.5 writer (no new writer).
    The writer used to embed pictures as JPEG on white, which would put a white box over the line under a
    signature, so `core:model` `Annotation.Image` got `transparent` (default false: Annotate's photos and older
    drafts unchanged) and `core:pdf` embeds such pictures with `LosslessFactory` (colour + `/SMask` alpha,
    `TransparentPicture.kt`). The app-private `file://` PNG is readable by the writer (`DocumentSourceResolver`
    opens `file://` directly).
  - **Saving:** Done → "Save signed PDF": **Save** (overwrite) or **Save as copy** (name "<name>_signed", in
    `Download/Paperloom`; Android 9 asks for storage first), **"Flatten signatures" on by default** (drawn into the
    page content, so other apps can't move or remove them). `SignSaver` = temp job → writer → `saveCopy` →
    `ViewerRepository.refresh` after an overwrite. After an overwrite the screen closes; after a copy it stays,
    empty, with "Saved as … in Download/Paperloom". A failure closes the sheet and shows the catalogue message.
  - **Leaving:** back / ✕ with placed signatures asks "Discard signatures?" (kit `AppDialog`, destructive).
  - **ViewModel size:** loading, placement and saving are helpers (`SignDocumentLoader`, `SignPlacementFlow`,
    `SignSaveFlow`) working through one `SignHost`, like Annotate's `AnnotateHost`; repositories come in two groups
    (`SignDocumentRepositories`, `SignWriteRepositories`) to keep constructors short.
- **What was built:**
  - `core:model` — `annotation/Annotation.kt`: `Image.transparent`. `tool/ToolRegistry.kt`: comment only.
  - `core:pdf` — `annotation/write/TransparentPicture.kt` (new, `embedTransparentPicture`);
    `PdfBoxAnnotationWriterRepository.kt` (injects `DocumentSourceResolver`, transparent branch in `writePage`).
  - `core:ui` — sizes `signatureRemove`, `signatureDockDot`.
  - `feature:sign` — new: `SignDocumentState.kt` (`SignPage`, `PlacedSignature`, `SignSaveMode`, `SignSaveSheet`,
    `SignDocumentState`), `SignPlaceEvent.kt` (`PlaceCorner`, `SignPlaceEvent`, `SignSaveEvent`), `SignHost.kt`
    (`SignHost`, `updateDoc`, the two repository groups), `SignDocumentLoader.kt`, `SignPlacements.kt`,
    `SignPlacementFlow.kt`, `SignSaver.kt`, `SignSaveFlow.kt`, `PlacementLayer.kt`, `SignPageList.kt`, `SignDock.kt`,
    `SignPlacementContent.kt`, `SignSaveUi.kt`. Changed: `SignNavigation.kt` (route arguments, `navigateToSign(document,
    passwordId)`), `SignUiState.kt` (`doc`, `ErrorAction`, `ShareReport`, `RequestStoragePermission`),
    `SignViewModel.kt` (helpers, close asks first, "Save & place"), `SignScreen.kt` (placement layout, sheets,
    effects, back), `SignatureSheet.kt` (main button), `SignPreviews.kt` (dock and loading previews),
    `res/values/strings.xml` (placement, save and discard strings; empty-view text), `build.gradle.kts` (header),
    `README.md`.
  - `feature:files` — `FilesEvent.kt` (`FilesEffect.OpenFillSign`), `FilesViewModel.kt` (Fill & sign row),
    `FilesScreen.kt` (`onOpenFillSign`; the message branch folded to one line, same behaviour, to stay under detekt's
    60 lines), `README.md`.
  - `feature:viewer` — `ViewerEvent.kt` (`ViewerEffect.OpenSign`), `ViewerViewModel.kt` (Sign like Annotate),
    `ViewerScreen.kt` / `ViewerNavigation.kt` (`onSign`), `README.md`.
  - `:app` — `PaperloomNavHost.kt` (picker for Fill & Sign, `openConfigure` with the file, Files and viewer
    callbacks), `README.md`.
- **Follow-ups (not this step):** recolouring a placed signature (canvas "Ink"); Type / Image signature tabs (from
  P12.1); page zoom while placing; Paperloom's own renderer doesn't draw non-flattened stamp annotations (same as
  Annotate), so after an overwrite without flatten the signatures show in other apps only; undo / redo of placement;
  the ✕ is clipped when a signature touches the page's top edge.
- **Phone test:**
  1. Have at least one saved signature (P12.1). **Tools** tab → **Fill & Sign**: the file picker opens (it used to
     skip it). Pick a multi-page PDF.
  2. The screen shows "Place signature" / "Pinch to resize · drag to move" with the pages behind the "Your
     signatures" sheet. The main button says **Place signature** (the default tile is selected). Tap it: the sheet
     closes and the signature appears on the page in view, low and centred, with a dashed box, four round handles
     and a red ✕; the dock shows **Signatures**, **Apply to all pages**, **Done**.
  3. Drag the signature with one finger: it follows and can't leave the page. Put a second finger on it and pinch:
     it grows / shrinks about its centre without stretching. Drag a corner handle: it resizes from the opposite
     corner, ratio kept.
  4. Tap empty page: the box and handles go; one finger on empty page scrolls the pages. Tap the signature again:
     selected.
  5. **Signatures** → draw a new one on the pad → **Save & place signature**: snackbar "Signature saved" and the new
     signature is dropped on the page in view.
  6. Select one → **Apply to all pages** (button turns gradient): scroll — it shows on every page; moving it moves
     all. Tap again: only its own page.
  7. Red ✕ removes the selected signature.
  8. Press back with signatures placed: "Discard signatures?" → **Keep editing** stays; again → **Discard** leaves.
  9. Place a signature over a printed line → **Done** → "Save signed PDF": **Save as copy**, keep "Flatten
     signatures" on → **Save copy**: snackbar "Saved as …_signed.pdf in Download/Paperloom"; the pages are empty
     again. Open that copy in Chrome / another PDF app: the signature is there, the line shows through around the
     ink (no white box), and it can't be selected or moved.
  10. Place one again → Done → **Save** (overwrite): the screen closes. Open the file: the signature is in it.
  11. Files tab → ⋮ on a PDF → **Fill & sign**: opens placement for that file (no "coming soon").
  12. Open a PDF in the viewer → dock **Sign**: opens placement for it (also for a password-protected file opened
      with its password: no second prompt).
  13. On a Result screen (e.g. after Compress), **Continue with → Sign** opens placement with the result file.
  14. Dark theme: dock, top bar and sheets follow the theme; the signature keeps its ink.
- **Commit message:**
  ```
  P12.2: Signature placement (session 12B, Claude Code)

  - feature:sign placement screen (canvas SignPlacement): pages with placed signatures, drag,
    pinch / corner resize with locked ratio, remove, Apply to all pages, dark dock, Done ->
    save sheet (overwrite / copy, flatten on by default), discard dialog
  - Signatures written by the P11.5 writer as transparent pictures: core:model
    Annotation.Image.transparent, core:pdf TransparentPicture (lossless with alpha)
  - Entry points: Fill & Sign through the picker, Result's Continue with, Files "Fill & sign"
    row, viewer Sign button (password handle)
  - core:ui sizes signatureRemove, signatureDockDot
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P12.1 Signature pad (session 12A, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). New module `:feature:sign` (in `settings.gradle.kts` and `app/build.gradle.kts`):
  **Gradle sync needed** before building. No new library dependency. Started after `3387f76` (P11.6 verified); the
  last commits were Claude Code's own, so no other tool's diff to review.
- **Update 2026-12-05:** owner confirms build passed and it works on the phone (`4b4a7d5`); P12.1 done; next is
  P12.2 Signature placement.
- **Canvas:** `Sign` (read from the canvas project; `SignPlacement` only as background for P12.2).
  - Taken: the "Your signatures" bottom sheet — title with the grey **Manage** pill, saved-signature tiles (70 dp,
    radius 16, the selected one with a 2 dp primary border, the default with an 18 dp check badge), the dashed **+**
    tile, the 170 dp pad with the dotted "sign above" line, "Sign above the line" and three ink dots top right (black
    = deep indigo `#1E1B4B`, blue `#2563EB`, red `#DC2626`; the selected dot ringed), then **Clear** (kit
    `SecondaryButton`) and the gradient main button (kit `PrimaryButton`).
  - Differences: the **Draw / Type / Image** tabs are left out (the plan builds drawing only; follow-up). The main
    button says **"Save signature"**, not "Save & place signature", because placement is P12.2. Behind the sheet there
    is no form yet (P12.2/P12.3): the screen shows the top bar "Fill & Sign" (kit back arrow, not ✕) and an empty
    state "Your signatures" with an **Open signatures** button that reopens the sheet. The saved-initials tile ("AM")
    isn't separate: initials are just another saved signature. The pad and tiles are paper white in both themes (ink
    goes on white paper).
- **Decisions:**
  - **Storage:** each signature = `filesDir/signatures/sig-<UUID>.png` (transparent, cropped to the ink + 8 px
    margin, pad pixel scale, longest side ≤ 2048 px) + `sig-<UUID>.json` (vector strokes, `SignatureDrawingCodec`).
    Both written through a `.part` file + rename; the existing P4.5 Room index (`SignatureIndexRepository`) stores the
    PNG name, so its "first saved becomes default" rule is reused. A failed save deletes both files; delete removes the
    index row first, then the files. Names are random (ADR-007); nothing logs signatures or names.
  - **Velocity pen:** each point stores its own width. Speed since the last point (px/ms) sets a target between
    `signaturePenMax` (4.4 dp, slow) and `signaturePenMin` (1.6 dp, at ≥ 3 dp/ms); the width moves 30 % of the way
    there per point, so lines swell and thin smoothly. Moves under 1 dp are skipped. Segments are drawn as lines with
    the mean width of their ends and round caps — the same in Compose (pad, tiles) and in the PNG (`SignaturePng`).
  - **One ink per signature:** the ink dots recolour the whole pad (a signature is stored with one ARGB colour).
  - **Default:** the first saved signature becomes default (index rule). **Manage** → tap a tile = make it default
    ("Default signature changed"), ✕ on a tile = "Delete this signature?" (destructive kit `AppDialog`). Outside
    Manage a tap selects the tile (P12.2 will place the selected one); the selection starts on the default.
  - **Entry:** `ToolRegistry` marks Fill & Sign `Built`. `:app` `openTool` opens `SignRoute` straight away (no
    picker) from the Tools hub and Home's "Sign" chip; Result's "Continue with → Sign" (`openConfigure`) opens it too
    instead of the generic configure screen. The Files actions sheet's "Fill & sign" row still says "later" (P12.2
    adds the document).
  - **Pad in a sheet:** the pad consumes every touch, so drawing downwards never drags the modal sheet.
- **What was built:**
  - `core:model` — `signature/SignatureDrawing.kt` (`SignaturePoint` with width, `SignatureStroke`,
    `SignatureDrawing` with `bounds()`, `SignatureBounds`, `SignatureDrawingCodec`), `signature/StoredSignature.kt`
    (index record + drawing + PNG `file://` URI). `tool/ToolRegistry.kt`: Fill & Sign `Built`.
  - `core:domain` — `signature/SignatureRepository.kt` (`observeSignatures`, `save`, `setDefault`, `delete`).
  - `core:data` — `signature/FileSignatureRepository.kt`, `signature/SignaturePng.kt`, `di/SignatureDataModule.kt`.
  - `core:ui` — `PaperloomInks.signatureSwatches` / `signatureGuide` / `signatureHint`; `BrandPalette.SignatureRed` /
    `SignatureGuide`; sizes `signaturePadHeight`, `signatureTile`, `signatureTileWidth`, `signatureInkDot`,
    `signatureBadge`, `signaturePenMin`, `signaturePenMax`, `signatureBaseline`.
  - `feature:sign` (new) — `build.gradle.kts`, `README.md`, `lint-baseline.xml` (empty), `res/values/strings.xml`,
    `SignNavigation.kt` (`SignRoute`, `navigateToSign`, `signScreen`), `SignUiState.kt` (state, events, effects),
    `SignViewModel.kt`, `VelocityPen.kt` (`PenSpec`, `LiveStroke`, `movedTo`), `SignatureInk.kt` (DrawScope
    helpers), `SignaturePad.kt`, `SignatureTiles.kt`, `SignatureSheet.kt`, `SignScreen.kt` (`SignScreen`,
    `SignContent`), `SignPreviews.kt`.
  - `:app` — `settings.gradle.kts` / `app/build.gradle.kts` (module), `PaperloomNavHost.kt` (`signScreen`,
    Fill & Sign in `openTool` and `openConfigure`).
- **Follow-ups (not this step):** Type and Image tabs of the canvas sheet; the Files actions sheet's "Fill & sign" row
  and the viewer's sign button (with P12.2); keeping strokes in scale if the pad is resized mid-drawing (rotation).
- **Phone test:**
  1. **Tools** tab → **Fill & Sign** (or Home → **Sign** chip): the "Fill & Sign" screen opens with the "Your
     signatures" sheet already up: only the dashed **+** tile, the pad, Clear and Save disabled, no Manage pill.
  2. Draw a signature with one finger: the line follows the finger; quick strokes are thinner, slow ones fuller.
     Drawing downwards does **not** drag the sheet down.
  3. Tap the blue dot, then the red one: the whole signature changes colour and the ring moves. Back to black.
  4. **Clear**: the pad empties. Draw again → **Save signature**: snackbar "Signature saved", the pad empties, a tile
     with your signature appears with the check badge (first = default) and a coloured border (selected).
  5. Draw a second signature in blue → Save: a second tile; the first keeps the badge. Tap each tile: the border
     moves.
  6. **Manage** → hint "Tap a signature to make it your default."; tap the blue one: snackbar "Default signature
     changed", the badge moves to it once you tap **Done** (the list re-sorts, default first).
  7. **Manage** → ✕ on a tile → "Delete this signature?" → **Cancel** keeps it; again → **Delete**: snackbar
     "Signature deleted", the tile goes.
  8. Swipe the sheet down: the screen shows "Your signatures" with **Open signatures**; tap it: the sheet comes back.
     Back arrow leaves the screen.
  9. Kill the app, reopen Fill & Sign: the saved signatures are still there (same colours and shapes).
  10. Dark theme: pad and tiles stay white with dark ink; text around them follows the theme.
  11. On a Result screen (e.g. after Compress), **Continue with → Sign** opens Fill & Sign.
- **Commit message:**
  ```
  P12.1: Signature pad (session 12A, Claude Code)

  - New module feature:sign: Fill & Sign screen with the "Your signatures" sheet (canvas Sign):
    saved tiles with default badge, Manage (make default / delete), pad with velocity-based pen,
    black / blue / red ink, Clear and Save signature
  - core:model signature/ (SignatureDrawing + codec, StoredSignature); core:domain
    SignatureRepository; core:data FileSignatureRepository (transparent PNG + vector JSON in
    filesDir/signatures, registered in the P4.5 Room index) and SignaturePng
  - core:ui signature inks and size tokens; ToolRegistry: Fill & Sign built
  - app: module wiring, Fill & Sign opens from Tools hub, Home and Result's Continue with
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P11.6 Save flow (session 11F, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.** Phase 11 ends with
  this step ("Done when" steps below).
- **Update 2026-12-05:** owner confirms build passed and it works on the phone (`c3ca06c`, build fix `2f0555a`);
  P11.6 done, Phase 11 done; next is P12.1 Signature pad.
- **Build fix 2026-12-05:** resource compile failed (aapt NullPointerException in `parsePlural`): the
  `annotate_saved_pictures_skipped` plural had an unescaped apostrophe (`couldn't`); now `couldn\'t` in both items.
- **Canvas:** `Annotate` (Save pill), `SaveOptions`, `DiscardDialog` (read from the canvas project).
  - Save pill: 38 dp brand-gradient pill "Save" at the right of the top bar, coral dot with a white ring while
    anything is unsaved (shown once the pages are open). New size tokens `annotateSavePill`, `annotateSaveDot`,
    `annotateSaveDotRing`, `saveChangesIcon`.
  - Save options sheet: kit `AppBottomSheet` "Save changes", kit `OptionCard`s "Save / Overwrite the original file"
    and "Save as copy / Keep the original unchanged" (copy selected by default, like the canvas), kit `FileNameField`
    "File name" with `.pdf` (only for a copy; default `<original>_annotated`), kit `AppSwitch` "Flatten annotations /
    Makes them permanent and uneditable", kit `PrimaryButton` "Save copy" / "Save" (progress while saving).
    Difference: the flatten switch is a kit switch row, not inside its own card.
  - Discard dialog: amber gradient pen tile (`gradients.folder`), "Save your changes?", body "You have N unsaved
    changes in this file." **plus** "If you discard them, they are lost." (the existing `annotate_discard_body`
    string, reworded, so it stays in use: lint treats unused strings as errors), gradient "Save", then "Discard"
    (coral text button) and "Keep editing" (kit `SecondaryButton`). The canvas then goes to `Result`; Annotate shows
    a snackbar instead and stays on the pages (Result is the tools' job screen; nothing to share or open here).
  - Restore dialog (no canvas screen): same frame, "Restore unsaved annotations?", Restore / Discard; back and taps
    outside don't close it (the choice decides whether the draft is deleted).
- **Decisions:**
  - **Save:** `AnnotateSaver` (feature, no file work of its own) chains repositories: temp job →
    `AnnotationWriterRepository.write` (P11.5) → `FileRepository.saveCopy` to the original (`SaveTarget.Document`,
    "wt") or `Download/Paperloom` (`SaveTarget.Downloads`, Downloads picks a free name; Android 9 asks
    WRITE_EXTERNAL_STORAGE first, like the Save as sheet) → temp job ends (also on failure / cancel). After a save the
    editor's saved marker moves (`markSaved`), the pill's dot goes, and a snackbar says "Saved" / "Saved as <name> in
    Download/Paperloom" / how many pictures couldn't be read. A failed save closes the sheet and shows the catalogue
    message in a snackbar (a snackbar under the modal sheet can't be seen).
  - **Closing after a save:** after "Save" in the discard dialog, and after flatten + overwrite (the drawings are page
    content then; keeping them editable on top would draw them twice). Flatten + copy stays (the original is
    unchanged).
  - **Saving twice (no duplicates):** `AnnotationWriteRequest.sessionTag` (new, default null = P11.5 behaviour). Each
    annotation is named `paperloom-<tag>-<id>`, and before writing, annotations of the file already named with that
    prefix are removed on every page. The tag is random per Annotate visit and stored in the draft, so a restored
    session replaces what it saved before the crash.
  - **Overwrite while the file is open:** new `ViewerRepository.refresh(document, password)` (default no-op, so fakes
    compile) → `RenderSessionCache.refresh`: an idle session is closed; a held one is reopened in place (holds kept,
    old session closed after the new one opened); a running render is waited for (up to 10 × 50 ms). Page bitmaps
    don't go stale: their cache key has the file's size and modified time, read at open.
  - **Draft (auto-save every 10 s, restore after crash):** `core:model` `AnnotationDraft` (session tag + document) and
    `AnnotationDraftCodec` (kotlinx JSON already in `core:model`, so `core:data` needs no new dependency); `core:domain`
    `AnnotationDraftRepository` (save / load / clear / delete); `core:data` `FileAnnotationDraftRepository` in
    `filesDir/annotation-drafts/<sha-256 of URI>/` (`draft.json` written via temp file + rename; placed pictures copied
    as `pic-<sha-256>` because the photo picker's permission dies with the process; drafts older than 7 days pruned
    on load). `AnnotateDrafts` (feature) saves every 10 s while unsaved and changed, clears it when undone back to the
    saved state, checks for an old draft once the pages open (nothing is auto-saved before that check or while the
    restore dialog is up), and deletes it when the screen is left normally (✕, Discard, close after save). Only a
    crash or a killed app leaves one. Restore keeps annotations on pages the file still has; they count as unsaved.
  - **ViewModel size:** the save flow (`AnnotateSaveFlow`) and the draft keeper (`AnnotateDrafts`) work through an
    `AnnotateHost` (state, update, effect, scope); the ViewModel takes the repositories as one injected
    `AnnotateRepositories` (constructor stays at 6 parameters). Undo / Redo share one `when` branch (complexity limit).
- **What was built:**
  - `core:model`: `annotation/AnnotationDraft.kt` (`AnnotationDraft`, `AnnotationDraftCodec`).
  - `core:domain`: `annotation/AnnotationDraftRepository.kt`; `AnnotationWriteRequest.sessionTag`;
    `ViewerRepository.refresh` (default no-op).
  - `core:data`: `annotation/FileAnnotationDraftRepository.kt`; `di/AnnotationDataModule.kt` (binding).
  - `core:pdf`: `RenderSessionCache.refresh` (+ `Entry.session` now `var`); `SessionViewerRepository.refresh`;
    writer: `annotationNamePrefix`, `newPdfAnnotation(namePrefix)`, `removeEarlierSave`.
  - `core:ui`: size tokens in `PaperloomDimens.kt` (`annotateSavePill`, `annotateSaveDot`, `annotateSaveDotRing`,
    `saveChangesIcon`).
  - `feature:annotate`: new `AnnotateSaver.kt` (+ `AnnotateRepositories`, `SaveJob`, `SaveOutcome`),
    `AnnotateSaveEvents.kt` (`SaveMode`, `SaveSheet`, `AnnotateSaveEvent`), `AnnotateSaveFlow.kt` (+ `AnnotateHost`),
    `AnnotateDrafts.kt`, `AnnotateSaveUi.kt` (`SavePill`, `SaveOptionsSheet`, `SaveChangesDialog`,
    `RestoreDraftDialog`); changed `AnnotateViewModel.kt`, `AnnotateUiState.kt` (`saveSheet`, `isSaving`,
    `showRestore`, `unsavedCount`), `AnnotateEvent.kt` (`RequestStoragePermission`), `AnnotateScreen.kt` (pill,
    sheet, dialogs, permission launcher), `strings.xml` (save / restore strings; discard title and body reworded).
  - READMEs of `core:model`, `core:domain`, `core:data`, `core:pdf`, `core:ui`, `feature:annotate`; BUILD_PLAN P11.6
    *As built*.
- **Follow-ups (not this step):**
  - Paperloom's own viewer and Annotate draw pages with the platform `PdfRenderer`, which doesn't draw annotations:
    saved (not flattened) annotations show in Chrome, Drive, Adobe, but not in Paperloom's viewer, and reopening the
    file in Annotate doesn't load them for editing. Showing / importing existing annotations is a later step.
  - Overwriting a file shared from another app may fail with E02 when that app granted read-only access: the
    snackbar says so and "Save as copy" still works.
  - Signed PDFs: a full save breaks signatures (incremental save later).
- **Phone test (after the build passes):**
  1. Open a PDF → **Annotate**. The top bar shows a gradient **Save** pill (no dot yet).
  2. Draw a pen stroke: a coral dot appears on the pill. Undo it: the dot goes; Redo: it's back.
  3. Tap **Save**: the "Save changes" sheet opens with **Save as copy** selected and the name
     `<file name>_annotated`. Tap **Save copy**: the sheet closes, the snackbar says "Saved as … in
     Download/Paperloom", the dot goes.
  4. Open that copy in Chrome / Drive / Files: the stroke is where you drew it. The original file is unchanged.
  5. Back in Annotate, draw again → **Save** → choose **Save** (overwrite) → **Save**: snackbar "Saved". Draw one
     more line → Save → overwrite again. Open the original in Chrome: every stroke appears **once** (no doubles).
  6. Type a name with `/` or `?` in the sheet → **Save copy**: the field shakes and shows the name error.
  7. Draw, then tap **✕** (or back): "Save your changes?" says "You have 1 unsaved change…". **Keep editing** stays;
     **Discard** leaves; on another try, **Save** opens the sheet and the screen closes after saving.
  8. Turn on **Flatten annotations**, choose overwrite, save: the screen closes; in Chrome the drawings can't be
     selected or deleted (they are page content).
  9. Crash restore: draw something, wait **at least 10 s**, then swipe Paperloom away from Recents (or force-stop it
     in Settings). Reopen the same PDF in Annotate: "Restore unsaved annotations?" → **Restore** brings the drawings
     back (dot shown). Repeat and tap **Discard**: nothing comes back, and reopening again doesn't ask.
  10. Leave normally with nothing unsaved, reopen: no restore dialog.
  11. Password-protected PDF: annotate, save as copy; the copy opens with the same password.
  12. Android 9 phone only: the first copy save asks for storage permission; denying shows an error snackbar.
- **Phase 11 "Done when":**
  1. On a rotated (90°) PDF and on a cropped PDF, draw ink and a highlight at different zoom levels, save a copy, and
     open it in Chrome: everything is in the same place as on screen.
  2. Kill the app mid-edit (after 10 s): reopening offers restore (step 9).
- **Commit message:**
  ```
  P11.6: Save flow (session 11F, Claude Code)

  - feature:annotate: Save pill with unsaved dot, Save options sheet (overwrite / save as copy, file
    name, flatten), "Save your changes?" dialog (Save / Discard / Keep editing), restore dialog
  - Save chain in AnnotateSaver: annotation writer -> saveCopy (original or Download/Paperloom) ->
    viewer refresh after overwrite; Android 9 storage permission for copies
  - Auto-saved draft every 10 s, restore after a crash: AnnotationDraft + codec (core:model),
    AnnotationDraftRepository (core:domain), FileAnnotationDraftRepository (core:data, pictures copied)
  - Writer session tag: saving the same session again replaces its annotations instead of doubling
  - RenderSessionCache.refresh / ViewerRepository.refresh: reopen a held session after overwrite
  - core:ui size tokens; strings; READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P11.5 Annotation writer (session 11E, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.**
- **Update 2026-12-05:** owner confirms **build passed and it works on the phone**; committed as `e064c4b`. P11.5
  done; next is P11.6 Save flow.
- **Canvas:** none (P11.5 has no screen). No UI or strings added: the save flow, Save options sheet, Discard dialog
  and crash-restore draft are P11.6.
- **Decisions:**
  - **Contract:** `core:domain` `annotation/AnnotationWriterRepository.write(AnnotationWriteRequest, output: File)`.
    The request carries the document, password, annotations (drawing order), stamp labels (from `strings.xml`, passed
    in by the UI so stamps are written in the user's language) and `flatten` (for P11.6's sheet). Result: output
    `file://` ref, written count, skipped-picture count. Like page ops, the original is never touched; P11.6 copies
    the output where the user chose (overwrite or copy).
  - **Placement:** each appearance stream is drawn in **page space** (the space Annotate stores and draws in) with
    `/BBox` = the annotation's page-space box and `/Matrix` = the page → PDF affine map built from
    `PageGeometry.toPdf` (P11.1). The BBox mapped by the matrix is exactly `/Rect`, so viewers don't rescale, and
    rotated / cropped pages need no special case. Text uses the text matrix `[1 0 0 −1 x y]` and pictures a
    negative-height image matrix so both stay upright (page space is y-down). The writer reads page geometry with
    the same `PDPage.toGeometry` Annotate used (made internal, no behaviour change).
  - **Dictionaries:** Ink (`/InkList`), Square / Circle, Line (arrow = `/LE` OpenArrow), Highlight / Underline /
    StrikeOut (`/QuadPoints`, corners in reading order on the displayed page), FreeText (`/Contents`, `/DA`), Text
    (sticky note, `/Contents`), Stamp (standard names: Approved, NotApproved, Draft, Confidential; label as
    `/Contents`), pictures as Stamp named Picture. All printable, `/NM paperloom-<id>`, `/BS` width for ink and shapes.
  - **Look:** copies Annotate exactly (numbers in `core:pdf` `AnnotationLook`, which names the screen constants it
    mirrors: change both together). Opacity (highlighter ink, highlights, stamp fill, note fold) is only inside the
    appearance (ExtGState), never `/CA`, because some viewers apply `/CA` on top and others don't.
  - **Fonts (embedded TTF for non-basic Latin):** text Helvetica can encode (WinAnsi) uses Helvetica / Helvetica-Bold
    (not embedded); anything else is split per character into embedded subsets of Liberation Sans (bundled inside
    PdfBox-Android; Latin, Greek, Cyrillic) and, for characters it lacks, the first `/system/fonts` `.ttf` that has
    them (Noto first, emoji skipped). Stamp labels in a TrueType font are filled + stroked to look bold. A character
    no font has is written as "?" (the real text stays in `/Contents`). Limits: no shaping (Arabic, Indic conjuncts
    letter by letter; RTL written left to right); Android's CJK fonts are CFF collections PdfBox can't embed, so CJK
    shows "?" unless the phone has a TrueType CJK font.
  - **Pictures (11D follow-up):** decoded from their URIs at save (`PictureLoader`, upright, ≤ 2048 px long side) and
    embedded as JPEG 0.85, so the saved PDF never needs the photo picker again. A picture that can't be read is left
    out and counted (P11.6 can warn) instead of failing the save. Transparent areas become white (JPEG).
  - **Flatten:** draws each appearance into the page content (appended with the old content wrapped in q/Q).
  - **Protected files:** need the "modify annotations" permission (else E25); saved with the typed password again,
    AES-256, same permissions (same rule as `PdfBoxPageOpsRepository`). Errors as in the contract's KDoc; logs show
    only code, exception type and counts (ADR-007).
- **What was built:**
  - `core:domain`: `annotation/AnnotationWriterRepository.kt` (interface, `AnnotationWriteRequest`,
    `AnnotationWriteResult`).
  - `core:pdf`: `annotation/write/PdfBoxAnnotationWriterRepository.kt`, `AnnotationDictionaries.kt`,
    `AnnotationAppearances.kt`, `AppearanceShapes.kt`, `AnnotationText.kt`, `AnnotationFonts.kt`, `AnnotationLook.kt`;
    binding in `di/PdfModule`; `PDPage.toGeometry` private → internal in `annotation/PdfBoxPageGeometryRepository.kt`.
  - READMEs of `core:domain` and `core:pdf`; BUILD_PLAN P11.5 *As built*.
- **Follow-ups (not this step):** P11.6 calls the writer (Save options sheet: overwrite vs copy, flatten), warns when
  pictures were skipped, and gives the crash-restore draft its own copy of each picture. Signed PDFs: a full save
  breaks signatures (incremental save is a later improvement). Existing annotations of a file are kept but not
  editable in Annotate. Text shaping for complex scripts is out of v1.
- **Phone test (after the build passes):** P11.5 has no screen, so this is a smoke test that nothing broke:
  1. Install and open the app; the home screen loads (the new Hilt binding is in the graph).
  2. Open a PDF → **Annotate**: pages show, drawing, text boxes, notes, stamps and pictures work as in 11D.
  3. Open a rotated or cropped PDF in Annotate: ink still lands under the finger (page geometry reader unchanged).
  The real check (saved annotations in the right place in Chrome / Adobe on rotated and cropped pages) is the
  Phase 11 "Done when", run after P11.6 adds Save.
- **Commit message:**
  ```
  P11.5: Annotation writer (session 11E, Claude Code)

  - core:domain AnnotationWriterRepository (+ AnnotationWriteRequest / AnnotationWriteResult): write
    Annotate's annotations into a copy of a PDF, optional flatten, skipped-picture count
  - core:pdf annotation/write: PdfBox annotations for every kind with appearance streams drawn in page
    space and mapped by the page -> PDF /Matrix (rotated and cropped pages), Annotate's look copied
    into AnnotationLook; pictures embedded as JPEG at save; encrypted files re-protected (AES-256)
  - Fonts: Helvetica for WinAnsi text, embedded Liberation Sans / system TrueType subsets otherwise
  - PDPage.toGeometry made internal (shared with the writer); Hilt binding in PdfModule
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P11.4 Text markup & objects (session 11D, Claude Code)
- **Status:** written 2026-12-05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or library dependency: **no Gradle sync needed.**
- **Update 2026-12-05:** owner confirms **build passed and it works on the phone**; committed as `2c7735b`. P11.4 done;
  next is P11.5 Annotation writer.
- **Canvas:** read `project/Annotate.dc.html` only. Taken from it: the selected text box with a dashed brand outline and
  four round corner handles, the dark selection pop-up with the destructive action in the accent colour, text markup
  looks (yellow highlight band, thin underline). **Differences:** the pop-up floats at the top of the page area (not
  beside the object) so it keeps its size at every zoom and never covers what is moved; its buttons are Edit (text box
  / note only), Copy, Delete, Done — the canvas' "Style" is the colour row (it recolours the selection) and "Comment" is
  left out (only notes carry a comment in the model; a comment on any annotation needs writer support, P11.5+). The
  canvas has no Select tool and no stamp / picture buttons: Hand selects, and stamps and pictures are chips of the Note
  tool (like the Shapes chips). The Save pill is still P11.6.
- **Decisions:**
  - **Text markup:** Highlight tool chips Marker / Highlight / Underline / Strikethrough. Marker (freehand, P11.3) stays
    the default so P11.3 behaviour doesn't change. The others snap: the first markup drag on a page loads that page's
    character boxes (new `core:domain` `annotation/AnnotationContentRepository.glyphBoxes`, implemented in `core:pdf`
    `annotation/PdfBoxAnnotationContentRepository` with the viewer search's `PageTextExtractor`, so search and markup
    agree; boxes only, never text), kept per page for the screen. `snapToTextLines` (`core:domain`): the drag must start
    within half a touch target of a character; the end snaps to the nearest character; characters between (reading
    order) are merged per line. The preview snaps while the finger moves (a faint guide until the boxes arrive); finger
    up adds one `TextMarkup` (one undo step). A page without text shows E26's message; a drag that misses text says
    "Start on a line of text to mark it up". Looks for the P11.5 writer: highlight = line rect at 40 % opacity;
    underline / strike = line 8 % of the line height (min 1 pt) at the bottom / middle.
  - **Text box:** Text tool, tap → kit `TextEntryDialog` → `FreeText` 180 pt wide (narrower on narrow pages), height
    estimated from the text, top-left at the tap, kept on the page. The slider is the font size (8–36 pt, 14 default).
    Drawn with 4 pt padding and 1.25 line height at density 1 (page points, independent of the phone's font scale).
    Editing grows the box if needed, never shrinks it.
  - **Note / stamps / picture:** Note tool chips Note, Approved, Rejected, Draft, Confidential, Picture. Note → dialog →
    24 pt icon centred on the tap. Stamps → 150 × 44 pt in the active colour, label (from strings.xml) bold, upper case,
    fitted. Picture → system photo picker (no permission) → `pictureSize` (header + EXIF only) → the picture's own
    shape, long side 200 pt (≤ 80 % of the page), centred on the tap; drawn with kit `PhotoView` under the canvas.
  - **Selection (Hand tool):** tap selects the top-most annotation (tap the selected text box / note again to edit),
    long press adds / removes; drag inside the selection moves it (kept on the page), a corner handle resizes the single
    selection (min 8 pt; pictures keep their shape; markup and notes have no handles). Preview while dragging, one undo
    step on finger up. One-finger sideways pan pauses during an object drag. Switching away from Hand drops the
    selection. Every new object is selected and switches to Hand so it can be moved at once (markup keeps the tool).
  - **Copy** duplicates the selection 12 pt right / down (one undo step, copies become the selection); **recolour**
    via the colour row with Hand + selection (one undo step). Both new in `core:domain` `AnnotationCopyEdits.kt`.
  - **Scrolling:** Text and Note now let one finger scroll (their taps wait for the finger to lift); drawing tools
    still keep the finger.
- **What was built:**
  - `feature:annotate`: new `AnnotateObjects.kt`, `AnnotateObjectEvents.kt`, `AnnotateSelection.kt`,
    `AnnotatePlacement.kt`, `AnnotateTextEdits.kt`, `AnnotateContentLoader.kt`, `ObjectGeometry.kt`,
    `ObjectDrawing.kt`, `LiveEdit.kt`, `SelectionInput.kt`, `SelectionBar.kt`; changed `AnnotateUiState.kt` (Text font
    sizes, `taps`, new fields, `colorEnabled` / `widthEnabled`), `AnnotateEvent.kt` (`PickImage`),
    `AnnotateViewModel.kt` (object events, loader, discard branch merged), `LiveGesture.kt` (`Markup`),
    `AnnotationDrawing.kt`, `AnnotationLayer.kt` (selection, objects, pictures, markup preview), `AnnotatePages.kt`,
    `AnnotateToolbar.kt` (chips, enablement), `AnnotateScreen.kt` (picker, text dialog, selection bar), `strings.xml`,
    README.
  - `core:domain`: `AnnotationContentRepository.kt`, `TextMarkupSnapper.kt`, `AnnotationCopyEdits.kt`.
  - `core:pdf`: `annotation/PdfBoxAnnotationContentRepository.kt`, binding in `di/PdfModule`.
  - `core:model`: `annotation/PictureSize.kt`; `withColor` / `withId` in `AnnotationTransforms.kt`.
  - `core:ui`: `component/TextEntryDialog.kt`, `PaperloomInks.paper`, sizes `annotateHandle`,
    `annotateSelectionStroke`, `annotateSelectionDash`, `textEntryMinHeight`. `:app` debug gallery: `TextEntryDemo`.
  - READMEs of every changed module; BUILD_PLAN P11.4 *As built*.
- **Follow-ups (not this step):** pictures are referenced by their photo-picker URI, which is readable only while the
  app runs — the P11.5 writer embeds them at save, but the P11.6 crash-restore draft will need its own copy of each
  picture. Multi-column pages are snapped in PdfBox's position order (columns can interleave).
- **Phone test (after the build passes):**
  1. Open a text PDF → **Annotate**. Pick **Highlight**: chips Marker / Highlight / Underline / Strikethrough appear,
     Marker selected; drawing still makes free see-through ink (as in 11C).
  2. Choose **Highlight** chip, drag along a line of text: the highlight snaps to the line while you drag; lift → a
     clean band over exactly those words. Drag across three lines: one band per line. **Underline** and
     **Strikethrough** chips: a thin line under / through the words. The slider is dimmed for these.
  3. Drag on a margin far from text → snackbar "Start on a line of text to mark it up". On a scanned page → the
     "No text found" message.
  4. Pick **Text**, tap a page: the "Text box" dialog opens with the keyboard; Done is grey until you type. Type two
     lines → Done: the text appears in the chosen colour; the tool switches to Hand and the box is selected (dashed
     outline, four handles, bar at the top: Edit / Copy / Delete / Done). Move the slider before tapping to change the
     font size ("14 pt" → "20 pt").
  5. Tap the selected text box again (or **Edit**): the dialog shows its text; change it → Done updates it.
  6. Drag the box: it follows the finger and stays on the page; drag a corner handle: it resizes, text rewraps. Each
     drag is one **Undo**.
  7. Pick **Note**: chips Note / Approved / Rejected / Draft / Confidential / Picture. Note chip → tap → write a comment
     → Done: a note icon. Approved chip → tap: a stamp appears at once, selected.
  8. Picture chip → tap → photo picker opens; pick a portrait photo: it appears upright in its own shape, selected.
     Resize it from a corner: it keeps its shape. Cancel the picker another time: nothing is added.
  9. With Hand: tap empty paper → selection cleared; tap a stroke → selected; long-press another annotation → both
     selected; drag one → both move; **Copy** → copies appear slightly offset; **Delete** → gone; **Undo** brings them
     back.
  10. Select something with Hand and tap a colour dot: it changes colour (one Undo step). Without a selection, the dots
      are dimmed in Hand.
  11. Hand still scrolls with one finger on empty paper; double-tap still zooms. With Text or Note, one finger also
      scrolls; a tap places.
  12. Zoom to 3× and place / move / resize objects: they land under the finger; handles and the dashed outline keep
      their size on screen. Rotated and cropped pages: markup snaps to the right words; objects land under the finger.
  13. Eraser wipes ink and shapes but not text boxes, notes, stamps, pictures or markup (as designed).
  14. ✕ with objects → "Discard your annotations?" as before. Dark mode: dialog and selection bar follow the theme;
      page objects keep their colours. "Remove animations": nothing animates differently.
- **Commit message:**
  ```
  P11.4: Text markup & objects (session 11D, Claude Code)

  - Highlight tool: Marker / Highlight / Underline / Strikethrough; markup snaps to text lines
    (core:domain AnnotationContentRepository + snapToTextLines, core:pdf PdfBox reader reusing the search
    extractor), live snapped preview, one undo step per drag
  - Text tool: text boxes via the new kit TextEntryDialog (slider = font size); Note tool: sticky notes,
    four stamps and pictures from the system photo picker (picture keeps its shape)
  - Hand tool selects: tap / long press, move, corner-handle resize, selection bar (Edit, Copy, Delete,
    Done), colour row recolours; core:domain recolorSelected / duplicateSelected
  - core:model PictureSize, withColor / withId; core:ui TextEntryDialog, annotate selection sizes
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-05 — P11.3 Drawing layer (session 11C, Claude Code)
- **Status:** written 2026-12-04/05 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). **New module `:feature:annotate`: Gradle sync first.** No new library dependency.
- **Update 2026-12-05:** owner reports **build passed**; committed as `2c4d3ce`. Phone test (steps below) not yet
  confirmed.
- **Update 2026-12-05:** owner confirms it **works on the phone**. P11.3 done; next is P11.4 Text markup & objects.
- **Canvas:** read `project/Annotate.dc.html`. Looks taken from it: top bar (✕ close, "Annotate", Undo, Redo), the white
  toolbar sheet with six colour dots + thickness slider + "3 pt", seven tool buttons in canvas order with the active one
  on the brand gradient. **Differences:** the canvas Save pill (with unsaved dot) is left out until P11.6 (saving
  isn't possible yet); the selection pop-up (Style / Copy / Comment / Delete) and the text box are P11.4; Text and Note
  buttons are shown (canvas) but say "Text and notes come in a later update". Shape kinds appear as a `ChipRow` above
  the colours while Shapes is active (the canvas has no shape picker).
- **Decisions:**
  - **Where it lives:** new feature module `feature:annotate` (package `com.paperloom.pdf.feature.annotate`, already in
    the BUILD_PLAN §3.1 graph). Depends only on `core:ui/domain/model/common` (ADR-005).
  - **How it's reached:** (1) the viewer's dock Annotate button (`ViewerEffect.OpenAnnotate` → `viewerScreen(onAnnotate)`);
    (2) the Files actions sheet's Annotate row (`FilesEffect.OpenViewer(ref, annotate = true)` →
    `FilesScreen(onOpenAnnotate)`); (3) the Tools hub's Annotate tile → file picker → Annotate (`ToolRegistry` marks
    Annotate `Built`; `openConfigure` in `:app` removes the picker and pushes Annotate, so ✕ returns to the hub). Route
    `AnnotateRoute(documentUri, passwordId)`.
  - **Page geometry:** new `core:domain` `annotation/PageGeometryRepository.pageGeometries(document, password)`,
    implemented in `core:pdf` `annotation/PdfBoxPageGeometryRepository` (PdfBox on IO, temp job, crop box with
    media-box / Letter fallback for zero-area boxes, `/Rotate` via `PageRotation.of`). `ViewerRepository` is unchanged
    (the platform renderer can't read crop boxes); it still provides rendering + page sizes. A page-count mismatch
    between the two readers is E20.
  - **Passwords:** the viewer puts its open password into `ToolSecretStore` (in-memory, expiring, ADR-010) and only the
    handle travels in the route; from Files / Tools the remembered password is tried. A protected file without either
    shows the E21 error view (OK leaves). Never logged.
  - **Gestures:** pages zoom with the new kit `PageListZoomState` (the viewer's model; the viewer keeps its own
    `ViewerZoomState` untouched). Two fingers always pan + zoom (Initial-pass handler consumes once a second finger is
    down, which cancels a stroke in progress). Drawing tools switch list scrolling off so one finger draws; Hand
    scrolls, pans sideways when zoomed and double-tap zooms. Because the list is scaled with `graphicsLayer`, each
    page's `Canvas` receives touches in its own unscaled layout pixels at any zoom, so `CoordinateMapper(geometry,
    PageViewport(0, 0, width / displayedWidth))` gives page points directly (`forZoomedList` isn't needed here).
    Strokes are stored in page space and drawn with the canvas scaled to points; zoom only divides the eraser radius
    and the minimum stored step so they feel the same on screen.
  - **Undo:** each gesture is one `AnnotationEditor` change on finger up (preview only while the finger is down).
  - **Eraser:** wipes whole ink drawings *and shapes* — `erase(...)` (P11.2) got an optional `erasable` filter whose
    default is still ink only.
  - **Unsaved work (P11.6 dependency):** annotations are in memory only; ✕ / system back with drawings shows "Discard
    your annotations?" (kit `AppDialog`, Discard / Keep editing). P11.6 replaces it with the Save options sheet and
    the canvas Discard dialog, plus the 10 s draft.
  - **Thickness:** points (1/72 in), half-point steps: Pen 0.5–12 (3), Highlighter 4–24 (12, 40 % opacity), Shapes
    1–12 (3). Colours: canvas violet, black, blue, coral, amber, green (`PaperloomTheme.inks`, same in dark mode:
    they're page content). Arrow heads: two 28° wings, 4× width (min 8 pt) — the P11.5 writer must match.
- **What was built:**
  - `feature:annotate`: `AnnotateNavigation.kt`, `AnnotateUiState.kt` (tools, colours, shapes, page, state),
    `AnnotateEvent.kt`, `AnnotateViewModel.kt`, `AnnotateEdits.kt` (state changes per gesture), `LiveGesture.kt`,
    `AnnotationDrawing.kt`, `AnnotationLayer.kt`, `AnnotatePages.kt`, `AnnotateToolbar.kt`, `AnnotateScreen.kt`,
    `AnnotatePreviews.kt`; 9 stroke icons, `strings.xml`, README, empty `lint-baseline.xml`.
  - `core:domain`: `annotation/PageGeometryRepository.kt`; `AnnotationEdits.erase` optional `erasable`.
  - `core:pdf`: `annotation/PdfBoxPageGeometryRepository.kt`, binding in `di/PdfModule`.
  - `core:ui`: `component/PageListZoomState.kt`, `theme/PaperloomInks.kt` + `PaperloomTheme.inks`, sizes `annotate*`.
  - `core:model`: `ToolRegistry` Annotate → `Built`.
  - `feature:viewer`: dock Annotate → `ViewerEffect.OpenAnnotate` (+ `ToolSecretStore`), `ViewerScreen` /
    `viewerScreen` `onAnnotate`. `feature:files`: Annotate row → `OpenViewer(annotate = true)`, `FilesScreen`
    `onOpenAnnotate`. `:app`: settings + dependency, `annotateScreen`, the three entry points.
  - READMEs of every changed module; BUILD_PLAN P11.3 *As built*.
- **Follow-ups (not this step):** the viewer could switch to the kit `PageListZoomState`; Files' Organize / Protect /
  Compress rows still say "coming soon" although those tools exist (older gap, outside this step).
- **Phone test (after the build passes):**
  1. Open a PDF in the viewer and tap **Annotate** in the dock: the Annotate screen slides in with the pages, Pen
     active, violet selected, "3 pt".
  2. Draw with one finger on page 1: the line follows the finger and stays after lifting. Tap once: a dot.
  3. Pick **Highlight** and amber, draw over a text line: a wide see-through stroke; the text stays readable.
  4. Move the slider: the value changes in half points ("2.5 pt"); the next stroke is thinner/thicker. Each tool keeps
     its own thickness.
  5. Pick **Shapes**: chips Rectangle / Ellipse / Line / Arrow appear. Drag each one; the arrow head is at the end
     where you lifted.
  6. Pick **Eraser** and drag across a pen line and a shape: both disappear when you lift (colour row is dimmed).
  7. **Undo** repeatedly: each tap undoes exactly one stroke / shape / erase; **Redo** brings them back; Redo greys out
     after a new stroke.
  8. With Pen active, put two fingers down and pinch: the pages zoom around your fingers with no stray line; drag with
     two fingers to pan up/down and sideways. Draw at 3–4× zoom: the line lands exactly under the finger and keeps its
     thickness relative to the page when you zoom back out.
  9. Pick **Hand**: one finger scrolls; double-tap zooms in and out.
  10. Open a **rotated** page (e.g. a PDF turned with Organize → Rotate 90° and saved) and a **cropped** PDF (crop box
      not at 0,0): drawings land under the finger at any zoom, and stay put while scrolling.
  11. Tap **Text** or **Note**: a snackbar says they come in a later update.
  12. With drawings, tap ✕ (or system back): "Discard your annotations?" — Keep editing stays, Discard leaves. With no
      drawings (or all undone), ✕ leaves at once.
  13. Files tab → ⋯ on a PDF → **Annotate**: the same screen opens. Tools tab → **Annotate** → pick a file: the screen
      opens; ✕ returns to the Tools tab.
  14. A password-protected PDF opened in the viewer (typed password) → Annotate opens without asking again.
  15. Dark mode and "Remove animations": the toolbar follows the theme, page ink colours stay the same, double-tap
      zoom is instant.
- **Commit message:**
  ```
  P11.3: Drawing layer — Annotate screen (session 11C, Claude Code)

  - New module feature:annotate: zoomable pages with a drawing canvas per page (Pen, Highlighter, Shapes,
    Eraser), canvas colour row, thickness slider in points, Undo/Redo (one step per gesture), two fingers
    always pan/zoom, Hand tool scrolls; in-memory only with a discard confirmation
  - core:domain PageGeometryRepository + core:pdf PdfBox implementation (crop box + /Rotate per page)
  - core:ui PageListZoomState, PaperloomTheme.inks, annotate size tokens; erase() optional filter (shapes)
  - Entry points: viewer dock (password via ToolSecretStore), Files actions sheet, Tools hub (Annotate built)
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — P11.2 Annotation model & undo/redo (session 11B, Claude Code)
- **Update 2026-12-04:** owner: "Build passed" — **build-verified** (no phone test: no screen yet).
- **Status:** written 2026-12-04 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules). No new module or dependency (core:model already has kotlinx-serialization): no Gradle
  sync. Delete + undo ordering checked numerically (2 000 random multi-selections: undo puts every annotation back at
  its old depth).
- **Design:**
  - Annotations are immutable values in **page space** (P11.1 `PagePoint` / `PageRect`), so they stay put through
    zoom and scroll; the writer (P11.5) converts to PDF space once at save via `CoordinateMapper`.
  - `AnnotationEditor` is one immutable value (document + history + selection) that the Annotate ViewModel keeps in
    its `UiState` and replaces per event (MVVM, no logic in composables). Every change is an `AnnotationCommand`
    (Add / Remove / Update / Group) holding full before/after copies; undo = revert, redo = apply.
  - History: 100 undo steps; a new edit clears redo; "unsaved changes" compares the top entry id with the id saved
    at the last save (stays right after undo + new edit). `restored(document)` starts dirty (draft not in the PDF yet).
  - Selection is state, not an undoable edit (Undo undoes the last edit, like Docs / Adobe). Tap = select top-most
    hit or clear; long press = toggle in a multi-selection.
  - Gestures are one undo step each: the drawing layer previews a drag with `translated` / `fittedTo` and calls
    `moveSelected` / `resizeSelected` / `erase` once on finger up. The eraser removes whole ink drawings only.
  - Hit test: ink and line/arrow shapes only near the line (point-to-segment distance + half the width + slop);
    other kinds anywhere inside their bounds; top-most wins.
- **What was built:**
  - `core:model` `annotation/`: `AnnotationStyle.kt` (`AnnotationId`, `InkKind`, `ShapeKind`, `MarkupKind`,
    `StampKind`), `Annotation.kt` (sealed: `Ink`, `Shape`, `TextMarkup`, `FreeText`, `StickyNote`, `Stamp`, `Image`;
    `bounds`; text / URI hidden in `toString`), `AnnotationDocument.kt`, `AnnotationTransforms.kt`. `geometry/`
    `PdfPoint`, `PdfRect`, `PagePoint`, `PageRect` got `@Serializable` (for the P11.6 draft).
  - `core:domain` `annotation/`: `AnnotationCommand.kt`, `AnnotationHistory.kt`, `AnnotationEditor.kt`,
    `AnnotationSelection.kt`, `AnnotationEdits.kt`, `AnnotationHitTest.kt`.
  - READMEs of `core:model` and `core:domain`; BUILD_PLAN P11.2 *As built*.
- **Deviation from the plan:** none in behaviour. All annotation kinds of P11.3–P11.4 (shapes, markup, text box,
  note, stamp, image) are modelled now so the writer (P11.5) and draft (P11.6) have one format; their UI comes later.
- **Phone test:** none — no screen yet (first used by P11.3). The build passing is the check.
- **Commit message:**
  ```
  P11.2: Annotation model & undo/redo (session 11B, Claude Code)

  - core:model annotation: sealed Annotation (ink, shape, markup, text box, note, stamp, image) in page space,
    AnnotationDocument, move/resize transforms; geometry types @Serializable for the draft
  - core:domain annotation: AnnotationCommand (add/remove/update/group), 100-step AnnotationHistory with saved
    marker, immutable AnnotationEditor (document + history + selection), hit test, move/resize/erase
  - READMEs, BUILD_PLAN as-built, PROGRESS.md

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — P11.1 CoordinateMapper (session 11A, Claude Code)
- **Update 2026-12-04:** owner: "Build passed" — **build-verified** (no phone test: no screen yet).
- **Status:** written 2026-12-04 by Claude Code; **not build-verified, not committed.** No Gradle run, no commit, no
  tests by Claude (owner rules; the plan's "exhaustive unit tests" for P11.1 are skipped under the 2026-12-02 no-tests
  rule — the rotation formulas were instead checked numerically: 4 000 random round trips PDF → page → PDF per
  rotation, and the stored top-left corner lands top-left / top-right / bottom-right / bottom-left at 0° / 90° /
  180° / 270°). No new module, no new dependency: no Gradle sync needed.
- **Design:** three coordinate spaces, one type each so the compiler catches mix-ups:
  PDF space (`PdfPoint` / `PdfRect`: user space, y up, `/Rotate` not applied — what annotations are written in),
  page space (`PagePoint` / `PageRect`: displayed crop box after `/Rotate`, top-left origin, y down, in points —
  what the editor stores shapes in, so they survive zoom and scroll; `NormalizedRect` is this divided by page size),
  screen space (`ScreenPoint`: pixels). `PageGeometry` (crop box + `PageRotation`, fixed per page) maps PDF ↔ page;
  `PageViewport` (origin + px per point, rebuilt every frame) maps page ↔ screen; `CoordinateMapper` chains them.
  `PageViewport.forZoomedList` folds the viewer's centre-anchored list zoom + sideways offset (`ViewerZoomState`)
  into a viewport. `PageRotation.of` folds any `/Rotate` (-90 → 270, 450 → 90, non-multiples round down like Chrome).
- **What was built** (`core:model`, package `geometry`): `PageRotation.kt`, `PdfGeometry.kt` (`PdfPoint`, `PdfRect`,
  `PagePoint`, `PageRect`, `ScreenPoint`), `PageGeometry.kt`, `PageViewport.kt`, `CoordinateMapper.kt`.
  `core/model/README.md` Status updated.
- **Deviation from the plan:** BUILD_PLAN §3 puts `CoordinateMapper` in `core:pdf`; it lives in `core:model` instead,
  because the annotation UI (a feature module) needs it and features may not depend on `core:pdf` (ADR-005). It is
  pure math with no PdfBox types; `core:pdf` builds `PageGeometry` from `PDPage.cropBox` / `PDPage.rotation` in P11.5.
- **Phone test:** none — P11.1 has no screen and nothing calls it yet (first used by P11.3). The build passing is the
  check.
- **Commit message:**
  ```
  P11.1: CoordinateMapper (session 11A, Claude Code)

  - core:model geometry: PdfPoint/PdfRect, PagePoint/PageRect, ScreenPoint, PageRotation
  - PageGeometry (crop box + /Rotate, PDF <-> displayed page), PageViewport (zoom + scroll, page <-> screen)
  - CoordinateMapper chains them for the annotation engine (P11.3 drawing, P11.5 writer)
  - PROGRESS.md: Phase 11 started; all phases 0-10 phone-tested

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — Docs sync (side session beside 11A, Claude Code)
- Owner rules made identical in `CLAUDE.md`, `AGENTS.md` and `docs/AGENT_MODE_RULES.md`: owner builds and commits; git
  read-only; no new tests; never delete .md history; keep the owner's uncommitted changes; ask "Did the build pass and
  does it work on the phone?" after each phase; numbered phone steps + ready-to-paste commit message in every final
  reply; Claude's commits end with the Co-Authored-By line, Codex's and the agent's don't. `AGENT_MODE_RULES.md` got a
  starter prompt and the same final-reply checklist as `AGENTS.md` §8.
- `docs/BUILD_PLAN.md` rev 2.3 notes: Phases 0–10 built and phone-tested 2026-12-04; Codex hand-over in §2; As-built
  lines for Phases 7, 9, 10. New `app/README.md`; Status lines added to every module README. `docs/decisions/README.md`
  already up to date. Markdown only; no lines deleted.

### 2026-12-04 — Phone tests: all phases passed (owner)
- Owner: "I have tested all phases". Recorded as phone-tested 2026-12-04: Phase 5 (Files, File actions share/print,
  Rename & Delete with undo), P4.4 File layer, P4.6 page-operation output, Phase 6 (viewer, open from other apps,
  password, thumbnails, search, error states), P8.1 Merge, Phase 9 "Done when" (25 MB scan; protected output in
  Chrome and Adobe Reader) and Phase 10 "Done when" (5-page scan under 30 s; 40-photo Images to PDF). Checklist lines
  got a "phone-tested" note (older text kept). Next: commit 10A, then Phase 11 (P11.1).

### 2026-12-04 — P10.1 Images to PDF + P10.2 Create sheet + P10.3 Scan (session 10A)
- **Update 2026-12-04:** owner: "Build success and Working fine in phone" — **build-verified and run on a phone**
  after two compile fixes (ScanScreen used `PaperloomTheme.sizes.minTouchTarget`; it is on `spacing`. A stray
  `matchParentSize` import in PictureEditDialog). `AGENTS.md` added for Codex hand-over.
- **Status:** written 2026-12-04 by Claude Code; **not build-verified, not committed, not run on a phone.** No Gradle
  run, no commit, no tests by Claude (owner rules). Starts from `93c6e1a`. **New module** `:feature:tools-create`:
  Android Studio needs a Gradle sync before the build (`settings.gradle.kts`, `app/build.gradle.kts` and
  `.idea/gradle.xml` already list it). ML Kit Document Scanner was already declared in `libs.versions.toml`
  (`mlkit-document-scanner`); only the new module uses it.
- **Design:** these tools take no files (`minFiles = 0`). `:app` `openTool` sends them from Home, the Create sheet and
  the Tools hub straight to their screen (no picker); they start Processing with **no inputs** and picture URIs
  inside `ToolOptions` (`ImagePage`: URI + rotation + crop + filter). The 50-picture cap keeps the options under
  ~8 KB of WorkManager `Data` (10 KB limit). Memory: `PictureLoader` decodes only the cropped region with
  `BitmapRegionDecoder` + power-of-two `inSampleSize` (target long side 4096 / 2480 / 1600 px by quality), one bitmap
  at a time, recycled after each page; PdfBox keeps the document in temp files (`PdfMemory.heavy`).
- **What was built:**
  - `core:model`: `tool/ImagePage`, `CropRect`, `PdfPageSize`, `PageMargin`, `ImageQuality`, `ScanFilter` (colour
    matrices); `ToolOptions.ImagesToPdf` (`"images_to_pdf"`), `ToolOptions.Scan` (`"scan"`), `ToolOptions.BlankPdf`
    (`"blank_pdf"`). `ToolRegistry`: **Scan, Images to PDF and Blank PDF are Built**.
  - `core:pdf`: `tools/ImagePdfProcessor` (Images to PDF + Scan), `tools/create/PictureLoader`,
    `tools/create/PicturePageLayout`, `tools/BlankPdfProcessor`; bound in `di/CreateToolsModule`.
  - `core:ui` kit: `PhotoView`, `CropFrame`, `NumberedImageTile`, `ReorderableGrid` (public version of the organizer's
    drag reorder); Phase 10 sizes in `PaperloomDimens`.
  - `feature:tools-create` (new): `ToolsCreateNavigation` (`ImagesToPdfRoute`, `ScanRoute`, `BlankPdfRoute`,
    `navigateToCreateTool`, `popCreateToolFlow`, destinations); `common/` (`PictureItem` / `PictureEdit`,
    `PictureEditDialog` crop / rotate editor, `DocumentScanner` launcher, `SettingRow`); `images/`, `scan/`, `blank/`
    (UiState / ViewModel / Screen each); strings; README.
  - `feature:home`: Create sheet as on canvas `CreateSheet` (5 rows: Scan document, Images to PDF, Text to PDF,
    Blank PDF, Import from device); `HomeEffect.OpenTool` / `PickPdf`, `HomeEvent.Imported`, `HomeScreen(onOpenTool)`;
    quick actions, tool chips and Create rows open built tools, others still "later update".
  - `:app`: `createToolDestinations`, `openTool` (Home + Tools hub), `popCreateToolFlow` after a run, Processing's
    "choose another file" just goes back for no-file tools.
- **Differences from the canvas:** Images to PDF has no "Date taken" sort chip (Photo Picker gives no reliable capture
  date); its summary sits at the end of the grid. Scan review shows Page size / Quality under the filters and hides
  the OCR switch (Phase 15). Text to PDF row says "later update" (Phase 18). "Save to Scans": the scan's PDF is named
  "Scan_…" (what the Files Scans filter looks for) and saved through Result / Save as like every tool — there is no
  separate Scans folder. No gallery entry was added for the new kit components (owner rule: no new screenshot tests).
- **Known limits:** Photo Picker read grants are temporary — if Android kills the app while a job is queued, the run
  can fail with E02 and the user picks again. Picture lists live in memory (start empty after process death).
  Retake keeps the page's filter but resets its rotation and crop. Result never offers "Replace original" here
  (there is no original PDF).
- **Phone test plan (after the build):**
  1. **Create sheet:** Home → FAB → sheet titled "Create PDF" with 5 rows (gradient square, title, grey subtitle,
     chevron). Text to PDF → snackbar "This comes in a later update." Swipe down closes it.
  2. **Import from device:** Create → Import from device → system picker shows PDFs → pick one → it opens in the
     viewer; reopen the app later → it still opens from Recent.
  3. **Images to PDF opens the picker:** Create → Images to PDF (or the Home quick action, or Tools hub → Images to
     PDF) → Photo Picker opens straight away, no permission prompt. Pick 5 photos → grid of 5 numbered tiles + "Add".
  4. **Arrange:** long-press a tile and drag it → numbers update; ✕ removes one; TalkBack offers "Move earlier /
     later". "Add" opens the picker again; picking the same photo twice doesn't add it twice.
  5. **Crop / rotate:** tap a tile → full-screen editor → rotate left / right, drag a corner and the middle of the
     frame, Reset crop, Done → the tile shows the change; ✕ / Back drops the changes.
  6. **Settings:** Page size Fit image dims Margin; A4 / Letter + Margin None / Small / Large; Quality changes the
     "about N MB" summary. "Create PDF" → Processing → Result → Open: pages in the grid's order, crop / rotation
     applied, landscape photos on landscape A4 pages, margins as chosen.
  7. **Scan:** Create → Scan document (or the Home quick action) → Google's scanner opens; scan 3 pages (also try
     its gallery import) → Done → dark Scan review: name "Scan_<date>_<time> · 3 pages · tap name to rename".
  8. **Review edits:** tap thumbnails to switch pages; filters Original / Auto / B/W / Gray / Magic change the big
     page and the thumbnail; Rotate turns it; Crop opens the editor; Retake opens the scanner for one page and
     replaces it; "+" scans more pages; Reorder opens a grid, drag to reorder, Done; Delete removes the page (off
     when one page is left).
  9. **Rename:** tap the name → dialog; a name with `/` or empty → error, field shakes; a valid name → shown on top.
  10. **Back:** Back on review → "Discard this scan?" → Keep editing stays, Discard leaves. Cancelling the scanner
      before any page leaves the flow.
  11. **Finish:** Done → Processing → Result → the PDF is named like the scan, pages in order with filters, rotation
      and crop; Page size Fit image keeps each page's own shape, A4 / Letter fits it on the page. Save as works.
  12. **Scanner unavailable (if you have a phone or emulator without Google Play):** Scan → E60 "Scanner
      unavailable" with "Make a PDF from photos" → opens Images to PDF.
  13. **Blank PDF:** Create → Blank PDF → A4 / Letter, Portrait / Landscape, slider 1–50 ("Create 3 blank pages") →
      Result → open: that many empty pages, right size and orientation.
  14. **Shortcuts:** Home quick actions Merge / Compress and the chips Protect / Split / Rotate now open their tools
      (picker); Sign / OCR still say "later update". Tools hub → Scan / Images to PDF / Blank PDF open without the
      picker.
  15. Dark mode, font scale 2.0, TalkBack (tiles read "Image 2 of 5", filters are selectable, actions labelled),
      "Remove animations" on (no lift / tilt while dragging).
  16. Regression: Merge / Split / Extract / Organize / Compress / Protect / Unlock still run; Result "Continue with"
      still works; viewer, Files and Home Recent unchanged.
- **Phase 10 "Done when" (BUILD_PLAN): written up, not checked yet.** On the owner's phone, after the build:
  1. **5-page scan in under 30 s:** start a timer when you tap Done on Scan review with 5 scanned pages (Quality
     Balanced) → Result appears in under 30 s; open the PDF → 5 clean, upright, readable pages, one PDF.
  2. **40 photos without running out of memory:** Images to PDF → pick 40 full-size camera photos (12 MP or more) →
     Quality Original, A4 → Create PDF → Processing finishes without a crash or E40 "Not enough memory"; the PDF has
     40 pages. Repeat with Balanced (faster, smaller).
  3. Corpus tests: none written (owner rule 2026-12-02); `./gradlew test` must still pass with the existing tests.
- **Commit message (ready to paste):**
  ```
  Phase 10: Images to PDF, Create sheet and Scan (session 10A, Claude Code)

  - feature:tools-create (new module): Images to PDF (Photo Picker, drag
    reorder grid, crop/rotate editor, page size/margin/quality, size
    estimate), Scan (ML Kit Document Scanner + dark Scan review: rename,
    thumbnails, filters, rotate/crop/retake/reorder/delete, E60 fallback),
    Blank PDF; routes, navigateToCreateTool, popCreateToolFlow
  - core:pdf: ImagePdfProcessor (region decode + sampling, EXIF, crop,
    filters, one bitmap at a time), PicturePageLayout, BlankPdfProcessor;
    CreateToolsModule
  - core:model: ImagePage, CropRect, PdfPageSize, PageMargin, ImageQuality,
    ScanFilter; ToolOptions ImagesToPdf/Scan/BlankPdf; tools marked Built
  - core:ui: PhotoView, CropFrame, NumberedImageTile, ReorderableGrid, sizes
  - feature:home: canvas Create sheet (Scan, Images, Text soon, Blank,
    Import); quick actions, chips and Create rows open built tools
  - app: create tool destinations, openTool skips the picker for no-file
    tools, module dependency
  - Docs: BUILD_PLAN As built, PROGRESS (10A log, phone tests, Phase 10
    Done when), READMEs

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — P9.1 Compress + P9.2 Protect + P9.3 Unlock (session 9A)
- **Update 2026-12-04 (10A):** committed as `93c6e1a`.
- **Update 2026-12-04:** owner built 9A in Android Studio (build passed) and ran it on the phone ("working fine");
  not committed yet.
- **Status:** written 2026-12-04 by Claude Code; **not build-verified, not committed, not run on a phone.** No Gradle
  run, no commit, no tests by Claude (owner rules). Starts from `09a1c35`. **New module** `:feature:tools-security`:
  Android Studio needs a Gradle sync before the build (`settings.gradle.kts`, `app/build.gradle.kts` and
  `.idea/gradle.xml` already list it).
- **Decision (ADR-010, new):** passwords never travel in `ToolOptions` (the Processing route is saved state and
  WorkManager keeps a job's input `Data` in its database). Protect / Unlock put the password into
  `core:domain` `ToolSecretStore` (implemented by `core:data` `InMemoryToolSecretStore`: process memory only, random
  UUID handles, 30-minute expiry) and send only the handle; the processor reads it and drops it after a successful
  run. Process death in between → E21 "Password needed" → back to the tool screen to type it again.
- **What was built:**
  - `core:model`: `ToolOptions.Compress(level, targetBytes)` (`@SerialName("compress")`), `CompressLevel` (Light /
    Balanced / Extreme; names stored in jobs, never rename), `ToolOptions.Protect(secretId, aes128)`
    (`"protect"`), `ToolOptions.Unlock(secretId)` (`"unlock"`); `tool/CompressEstimate` (size per level,
    `isLittleSaving`, `levelFor(target)`). `ToolRegistry`: **Compress, Protect and Unlock are Built**.
  - `core:domain`: `tool/ToolSecretStore`, `tool/CompressRepository`.
  - `core:data`: `security/InMemoryToolSecretStore`, bound in `di/DataModule`.
  - `core:pdf`: `tools/CompressProcessor`, `tools/ProtectProcessor`, `tools/UnlockProcessor`, `tools/PdfProtection`,
    `tools/compress/` (`CompressProfile`, `ImageRecompressor`, `PageImageWalker`, `PdfBoxCompressRepository`), bound
    in the new `di/SecurityToolsModule`; `runPageTool` gained `passwordSupplied` (default false, existing callers
    unchanged).
  - `core:ui`: kit `NoticeCard` (+ `NoticeTone`; light/dark preview; gallery "Size & security (canvas, Phase 9)"),
    `OptionCard(value, valueLoading)` (optional, existing callers unchanged), icon `ic_warning`, sizes
    `optionValueWidth`, `strengthBarHeight`, `noticeIcon`.
  - `feature:tools-security` (new): routes `CompressRoute` / `ProtectRoute` / `UnlockRoute`, `navigateToSecurityTool`,
    `popSecurityToolFlow`, `compressScreen` / `protectScreen` / `unlockScreen`; `common/SecurityToolFile`;
    `compress/`, `protect/` (+ `PasswordStrength`), `unlock/` (UiState, ViewModel, Screen with previews each);
    strings; README.
  - `:app`: `PaperloomNavHost` `securityToolDestinations`, `openConfigure` tries the security tools after the page
    tools, a finished run also pops a security tool screen; dependency on the new module; gallery demo.
  - Docs: ADR-010 (+ index), BUILD_PLAN Phase 9 *As built*, READMEs of `core:model`, `core:domain`, `core:data`,
    `core:pdf`, `core:ui`, `feature:tools-security`.
- **How it behaves:**
  - **Compress:** estimates appear a moment after the screen opens (sizes shimmer meanwhile; if estimating fails the
    sizes just stay hidden). Levels cap images at 200 / 150 / 110 dpi of the page's long side with JPEG quality 85 /
    70 / 50; Light only touches images it scales down. Text, vector art, links, bookmarks and forms are untouched;
    black-and-white (1-bit / JBIG2 / CCITT), JPEG 2000, masked and CMYK images are kept as they are. An upload limit
    starts at the gentlest level the estimate expects to fit and keeps going stronger (up to two steps past Extreme,
    each a full pass from the original) until it fits; the smallest result wins even if the limit can't be reached.
    A result that isn't smaller → E42 "Already as small as it gets … we kept the original" (OK → back to the screen).
    Owner-password-only files stay restricted; files that forbid changes → E25.
  - **Protect:** password ≥ 6 characters, typed twice; meter Weak / Fair / Strong / Very strong; the button says why
    it's off. Output `<name>_protected.pdf` opens only with that password in any reader; AES-256 (AES-128 under
    Advanced); no print / copy limits; the password is also the owner password.
  - **Unlock:** the picker already allows only protected files. Kinds: needs an open password ("Locked", "Current
    password"); opens freely but has limits ("Has limits", "Owner password" + explanation); encrypted without
    either (no field, "saved without encryption"). Wrong password → E22 under the field + shake, before any job.
    Owner password → all security removed; open password only → opens without a password but keeps its limits.
    Output `<name>_unlocked.pdf`.
- **Differences from the canvas / plan:**
  - Protect uses the shared `ToolScaffold` header (group glow + big title) instead of the canvas's dark hero with a
    lock badge (P7.4 made the scaffold the configure layout for Protect too).
  - "New copy vs replace original" (Protect plan line, Unlock canvas) is not a switch on these screens: the Result's
    Save as sheet (P7.7) already offers New copy / Replace original for one-in one-out runs.
  - Protect's "Advanced" opens an AES-256 / AES-128 choice (print / copy limits belong to the later Permissions
    tool). Compress hides upload-limit chips at or above the file's size and shows a hint line when one is chosen.
    Unlock shows no page thumbnail (a locked file can't be drawn).
- **Known limits / watch-outs:**
  - Compress can't shrink fonts or pack objects into object streams (PdfBox 2 can't write them), so text-only PDFs
    often end in E42; that's the intended "keep the original". Upload limits on big scans can take several passes.
  - Estimates sample the 4 biggest eligible images; files with very mixed images can differ more.
  - Protect / Unlock jobs can't finish after process death (by design, ADR-010): E21, type the password again.
  - The Processing failure for E21 shows "Password needed" (catalogue); its button leaves back to the tool screen.
  - Possible build findings to fix (don't baseline): detekt `LongMethod` / `CyclomaticComplexMethod` on
    `UnlockViewModel.start` or `CompressProcessor`, `ReturnCount`, compose-rules on the screens, import order
    (spotlessApply fixes it), `TooManyFunctions` in `ProtectScreen.kt`.
- **Phone test plan (9A, owner; debug build):** have a big scanned PDF (ideally ~25 MB, photographed / colour scan),
  a text-only PDF (e.g. exported from a word processor), a PDF that's not protected, a PDF with an open password you
  know, and (if you have one) a PDF that opens freely but blocks printing/copying, plus its owner password.
  1. **Tools hub:** Compress, Protect PDF and Unlock open their picker (no "comes in a later update"). In Unlock's
     picker unprotected files are greyed "Not password-protected"; in Protect's picker protected files are greyed
     "Already password-protected".
  2. **Compress screen:** pick the big scan → glow, "Compress PDF", file card with "N pages" and the size on the
     right; three cards Light / Balanced (badge "Recommended", selected) / Extreme; their sizes shimmer, then show
     "~X MB" decreasing Light → Extreme; chips "Under 1 MB / 2 MB / 5 MB" (only those smaller than the file); note
     "Sizes are estimates…"; button "Compress to ~ X MB" matching the selected card.
  3. Tap Light / Extreme → selection and button text follow. Tap "Under 2 MB" → chip filled, no card selected, hint
     line, button "Compress to under 2 MB"; tap the chip again → back to the last level.
  4. Balanced → Compress → Processing ("Working on page 7 of 24") → Result "<name>_compressed.pdf" with "24.6 MB →
     X MB" and a green "% smaller" pill; Open → pages look right (text sharp, photos a bit softer). Save as works.
  5. Extreme on the same file → smaller still; "Under 1 MB" → result ≤ 1 MB if possible, otherwise the smallest it
     could make (still smaller than the original).
  6. Compress the text-only PDF (any level) → either a small saving, or the failure view "Already as small as it gets
     — … we kept the original" with OK → back to the Compress screen. Never a bigger file.
  7. Leave the app during a big compress (Home) → notification progress; come back → Result.
  8. **Protect screen:** pick the unprotected PDF → "Protect with password", file card with size; type "abc" →
     meter red "Too short", button disabled "Use at least 6 characters"; "abcdefgh" → Weak; "Delhi@2026" → Strong
     (3 bars, green); keyboard Next jumps to Confirm; type a different confirm → "Passwords don't match" once it's as
     long (or on Done) and button "Type the same password twice"; matching → green "Passwords match", button enabled.
  9. Amber warning card visible; Advanced row "AES-256 · no print or copy limits" → tap → AES-256 / AES-128 switch
     appears; pick AES-128 → summary changes; tap row again → collapses.
  10. Protect PDF → Processing → Result "<name>_protected.pdf" → Open → the app's password dialog appears; the
      password opens it. Save as → open the saved file in **Chrome** and **Adobe Reader** → both ask for the password
      and open with it.
  11. **Unlock screen:** pick the PDF with an open password → "Remove password", card "Locked · size" with Change
      (back to the picker), "Current password" field, green "The new copy will open without a password.", button
      disabled "Enter the password". Type a wrong password → Remove password → "That password didn't work. Check it and
      try again." under the field + shake, no Processing. Right password → Processing → Result "<name>_unlocked.pdf" → opens without a password
      in the app, Chrome and another PDF app.
  12. The PDF with limits only (if you have one): card "Has limits", field "Owner password", the explanation note;
      a wrong password → error under the field; the owner password → output opens and prints without limits.
  13. Unlock the file you protected in step 10 with its password → output opens freely (round trip).
  14. Dark mode, font scale 2.0 (cards and fields grow, nothing clipped), TalkBack (level cards are radio buttons
      with their sizes; the meter reads "Password strength: Strong"; the Advanced row says Expanded / Collapsed;
      password fields offer show/hide), "Remove animations" on (no shimmer motion, sections appear without sliding).
  15. Regression: Merge / Split / Extract / Organize still open their screens and run; Result "Continue with →
      Compress / Protect" now opens these screens with the output; the generic configure screen still works for the
      dev Copy PDF tool (debug menu); gallery shows "Size & security (canvas, Phase 9)".
- **Phase 9 "Done when" (BUILD_PLAN): written up, not checked yet.** On the owner's phone, after the build:
  1. **25 MB scan smaller, never larger:** Compress the ~25 MB scanned PDF with Balanced → Result shows a clear saving
     (expect well over 30 % on photo / colour scans); Extreme → smaller again; open both, every page present and
     readable. Then compress a file that can't shrink (text-only, or the Extreme output again) → E42 "we kept the
     original" and no output file; nothing on Result is ever larger than the input.
  2. **Protected file asks for its password elsewhere:** Protect any PDF (AES-256) → Save as → open the saved file in
     **Chrome** and in **Adobe Acrobat Reader** → both ask for the password, a wrong one is refused, the right one
     opens it. Optional: repeat with AES-128.
  3. Corpus tests: none written (owner rule 2026-12-02); `./gradlew test` must still pass with the existing tests.
- **Commit message (ready to paste):**
  ```
  Phase 9: Compress, Protect and Unlock (session 9A, Claude Code)

  - feature:tools-security (new module): Compress screen (Light/Balanced/Extreme
    with estimated sizes, upload-limit chips), Protect screen (password + confirm,
    strength meter, warning, AES-256/AES-128), Unlock screen (lock kind check,
    password verified before the job); routes, navigateToSecurityTool,
    popSecurityToolFlow
  - core:pdf: CompressProcessor (image downscale + JPEG re-encode, content
    deflate, upload-limit ladder, E42 keeps the original), ProtectProcessor,
    UnlockProcessor, PdfProtection, compress/ helpers, PdfBoxCompressRepository
    estimates; SecurityToolsModule
  - core:domain/core:data: ToolSecretStore + in-memory implementation (ADR-010:
    passwords never in ToolOptions, routes or WorkManager data)
  - core:model: ToolOptions Compress/Protect/Unlock, CompressLevel,
    CompressEstimate; Compress, Protect, Unlock marked Built
  - core:ui: NoticeCard kit component, OptionCard value/valueLoading, sizes
  - app: security tool destinations and dependency, gallery demo
  - Docs: ADR-010, BUILD_PLAN As built, PROGRESS (9A log, phone tests,
    Phase 9 Done when), READMEs

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — P8.2 Page organizer + Phase 8 "Done when" (session 8C)
- **Status:** written 2026-12-04 by Claude Code; **build-verified and run on a phone 2026-12-04** by the owner
  (Android Studio). No Gradle run, no commit, no tests by Claude (owner rules). Starts from `a5610d4` (plus the uncommitted 8B status edits in
  `PROGRESS.md` / `BUILD_PLAN.md`, kept). No new module (no Gradle sync needed beyond the usual).
- **What was built:**
  - `core:model`: `ToolOptions.Organize(pageCount, pages)` (`@SerialName("organize")`, never rename) and
    `tool/OrganizePages` (page order ⇄ compact text: 1-based runs, ascending or descending, `r90/r180/r270`
    suffix, e.g. "1-3,5r90,5,12-8"; decode refuses malformed text, pages outside the file, odd rotations).
    `ToolRegistry`: **Organize is Built**.
  - `core:pdf`: `tools/OrganizeProcessor` (decodes the order into a `PagePlan`, writes it once with the P4.6
    `PageOpsRepository` → `PageTreeRebuilder`, so metadata / bookmarks / forms survive and owner-password-only files
    keep their restrictions; E41 if the file's page count changed since the screen read it; output
    `<name>_organized.pdf`), bound in `di/PageToolsModule`.
  - `core:ui`: `SelectablePageTile(rotation = 0)` (new optional parameter: the page image turns the shorter way,
    animated, instant with "Remove animations"; shrinks to fit when sideways; check circle and number stay upright);
    sizes `organizeSaveHeight`, `organizeSavePadding`, `organizeSelectionBarHeight`, `organizeChipHeight`,
    `organizeDockHeight`, `organizeDockIcon`.
  - `feature:tools-pages`: `OrganizeRoute(documentUri)`, `navigateToPagesTool(Organize)`, `popPagesToolFlow` also
    removes it, `organizeScreen(...)`; `organize/`: `OrganizeEngine` (replays the `PageOp` list through
    `PagePlanner` with a stable key per page; copies get new keys deterministically), `OrganizeUiState` /
    `OrganizeViewModel` / `OrganizeScreen` / `OrganizeComponents` / `GridReorder` / `OrganizePreviews`; 8 icons;
    strings `organize_*`; README section.
  - `:app` `PaperloomNavHost`: organizer destination in `pagesToolDestinations` (Save → Processing with the options).
- **How it behaves:** tap = select; chips All / Odd / Even (by current position) / Clear; dock Rotate (90° right) ·
  Duplicate (copy right after each page) · Extract (keep only the selected pages, in their current order) · Delete ·
  More (Rotate left, Turn upside down, Reverse page order); long press lifts a page (tilts −4°, scales 1.06; flat
  with "Remove animations") and drags it anywhere, the grid scrolls near its edges; one drag = one undo step;
  TalkBack "Move earlier / later" actions. Undo / Redo in the title row; Save is enabled only when the result
  differs from the file (undoing everything, or reversing twice, disables it again). Back with changes →
  "Discard changes?". Deleting every page → "A PDF needs at least one page"; Extract with every page selected →
  hint; an action with nothing selected → "Select pages first". Nothing touches the file until Save.
- **Differences from the canvas / plan:** the canvas has only Undo; Redo sits next to it (plan asks for Undo/Redo).
  No gradient drop-marker bar between tiles: the grid moves live under the lifted page instead. The organizer has its
  own compact layout (no `ToolScaffold` header / bottom CTA), as the canvas draws it. Selection is per page copy
  (key), not per original page.
- **Known limits:** ops live in memory (process death = start again from the file). The page order travels in the
  WorkManager job (10 KB limit): a fully shuffled *and* rotated file of ~1,000 pages could get near it; normal edits
  are tiny. Same rebuild limits as P4.6 (`/PageLabels` not renumbered; form widgets dropped from duplicated pages;
  outline entries to deleted pages keep those page objects in the file). The viewer's thumbnails "Organize" pill and
  Files' "Organize pages" action still show their placeholders (they don't open the organizer yet).
- **Phone test plan (8C, owner):** use a 12+ page PDF with distinct pages (numbers visible), a 1-page PDF, a
  password-protected PDF and an owner-password-only (restricted) PDF if you have one.
  1. Tools tab → Organize pages (no "comes in a later update") → pick the 12-page file → **Organize pages**: title
     row with back, "Organize pages", "<name> · 12 pages", Undo / Redo greyed, Save greyed; white selection card
     "0 selected  All Odd Even Clear"; 3-column grid with real page images numbered 1–12; dark dock at the bottom
     (Rotate, Duplicate, Extract dimmed; Delete red, dimmed; More bright). The last row scrolls clear of the dock.
  2. Tap pages 2, 4, 5 → purple outline + check, count circle "3". Chips: All (chip filled, all checked), Odd (1, 3,
     5 …), Even, Clear. Tap a dimmed dock action with nothing selected → nothing happens.
  3. Select page 3 → Rotate: the page image turns 90° right (animated), number stays upright; Rotate again → 180°.
     More → Rotate left → back to 90°. More → Turn upside down. Undo steps back through each rotation; Redo forward.
  4. Long-press page 6 → it lifts and tilts; drag it to the first slot → the other pages slide; release → it is page
     1. Undo → back in place (one step for the whole drag). Drag a page down a long file → the grid scrolls by itself
     near the bottom edge.
  5. Select page 2 → Duplicate → a copy appears right after it (13 pages, subtitle "13 pages"). Select both copies →
     Delete → 11 pages. Select all → Delete → snackbar "A PDF needs at least one page", nothing deleted.
  6. Select pages 1, 3, 5 → Extract → only those 3 remain (in that order), selection cleared. Undo → all back.
  7. More → Reverse page order → order flips (12 … 1); Reverse again → Save turns grey (no change), Undo still works.
  8. Make a few changes → back arrow → "Discard changes?" → Keep editing (stays) → back again → Discard → picker.
     With no changes, back leaves at once. System back behaves the same.
  9. Do: move page 6 first, rotate page 3, duplicate page 2, delete page 12 → Save → Processing → Result
     "<name>_organized.pdf" with the right page count → Open: the pages are in that order, page 3 turned, page 2
     twice, page 12 gone. Save it with Save as; open it in Chrome and one other PDF app — same result.
  10. Organize the restricted (owner-password-only) PDF → Save works; the output still opens without a password.
      Password-protected PDF → error view "Password required"; Choose another file → back to the picker. 1-page PDF
      → works; deleting its only page is refused.
  11. Dark mode; font scale 2.0 (title ellipsises, chips and dock labels still readable, nothing clipped); TalkBack:
      tiles read "Page 3 of 12, checked / not checked" and offer "Move earlier / Move later" actions, the count reads
      "3 pages selected", Save / Undo / Redo are named; "Remove animations" on (no tilt / scale / turn animation).
  12. Regression: Extract still shows its 4-column grid (tiles unrotated) and works; Merge and Split still work;
      Result "Continue with" still opens its tools.
- **Update 2026-12-04:** owner built 8C, ran it on the phone ("everything working fine") and committed it as
  `48f6de8`; the Phase 8 "Done when" steps below passed on the owner's phone the same day (part 3, corpus tests, stays
  open: no new tests by owner rule).
- **Phase 8 "Done when" (BUILD_PLAN): written up, not checked yet.** On the owner's phone:
  1. **Big merge:** Tools → Merge → pick 10 PDFs with 300+ pages in total (e.g. several 30–60 page files plus a big
     scan) → Merge → Processing finishes without a crash or "out of memory"; leave the app mid-job (Home) and come
     back → still running or done; Result shows one file with the summed page count; it opens and scrolls to the
     last page.
  2. **Every output opens elsewhere:** for each of Merge (`_merged.pdf`), Split (separate `_part1.pdf` … and the
     `_split.zip`'s parts after unzipping in Files), Extract (`_extracted.pdf`, `_page3.pdf`) and Organize
     (`_organized.pdf`): Save as → open the saved file in **Chrome** and in **one other PDF app** (e.g. Google Drive
     viewer or Adobe Acrobat) → it opens, page count and order match, no "damaged file" message.
  3. **Corpus tests:** no new tests (owner rule 2026-12-02); `./gradlew test` must still pass with the existing
     tests. Corpus tests per tool are not written, so this part of "Done when" stays open.
- **Commit message (ready to paste):**
  ```
  P8.2: Page organizer + Phase 8 "Done when" (session 8C, Claude Code)

  - feature:tools-pages: Page organizer screen (grid select, All/Odd/Even/Clear, long-press drag to
    reorder with edge auto-scroll, rotate, duplicate, extract, delete, reverse, Undo/Redo; ops kept
    in memory as PageOps and applied once on Save; discard prompt), OrganizeRoute + organizeScreen
  - core:pdf: OrganizeProcessor (writes the page order once via PageOpsRepository)
  - core:model: ToolOptions.Organize + OrganizePages codec; Organize marked Built
  - core:ui: SelectablePageTile rotation, organizer sizes
  - app: organizer destination
  - Docs: BUILD_PLAN As built, PROGRESS (8C log, phone test, Phase 8 Done when), README; 8B status

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-04 — P8.4 Extract pages + P8.3 Split (session 8B)
- **Status:** written 2026-12-04 by Claude Code; **build-verified and run on a phone 2026-12-04** by the owner,
  committed as `a5610d4`. No Gradle run, no commit, no tests by Claude (owner rules). Starts from `288a3ef`; 8A's phone test still pending. No new
  module (no Gradle sync needed beyond the usual).
- **What was built:**
  - `core:common`: `pagerange/PageRangeFormatter` (pages → "1-3,7", or "1–3, 7" for display).
  - `core:ui`: kit component `SelectablePageTile` (page image, check circle, number; selected = brand border, shadow,
    filled check; Role.Checkbox + "Page 3 of 12"; light/dark preview; gallery "Page tiles (canvas, 8B)");
    `PdfThumbnail(contentScale = …)` (default Crop, unchanged for existing callers; Fit for page grids);
    `sharePdf(…, mimeType)` + `ZIP_MIME_TYPE`; sizes `pageTileCheck`, `pageTileCheckGlyph`, `splitModeTileHeight`,
    `splitStripPageWidth/Height`, `splitCutMarkWidth/Height`, `splitRangeDot`, `splitRangeBoxWidth/Height`; string
    `page_tile_description`.
  - `core:model` `ToolRegistry`: Split and Extract pages are **Built**.
  - `feature:tools-pages`: `common/PagesToolFile` + `loadPagesToolFile` (name, size, page count, "Report.pdf · 12
    pages · 5.8 MB", page image requests); routes `ExtractRoute(documentUri)` / `SplitRoute(documentUri)`,
    `navigateToPagesTool` opens them, `popPagesToolFlow` also removes them, `extractScreen` / `splitScreen`.
    `extract/` (`ExtractUiState`, `ExtractViewModel`, `ExtractScreen` / `ExtractContent`, `ExtractPreviews`) and
    `split/` (`SplitUiState`, `SplitViewModel`, `SplitScreen` / `SplitContent`, `SplitComponents.kt`,
    `SplitRangeList.kt`, `SplitPreviews`), icons `ic_split_ranges/every/single/size`, strings `pages_tool_*`,
    `extract_*`, `split_*`.
  - `feature:tools` Result: a ZIP output (`ResultFile.isZip`, by `.zip` URI) shows only Share (sent as
    `application/zip`) and Delete — no Open, Rename, Save to, Print — and the run gets no "Continue with" chips.
  - `:app`: `PaperloomNavHost` adds `extractScreen` / `splitScreen` (Back = pop to the picker, Start = Processing with
    options); gallery entry.
  - Docs: BUILD_PLAN P8.3 / P8.4 *As built*; READMEs of `core:common`, `core:ui`, `feature:tools`,
    `feature:tools-pages`.
- **Extract (canvas `Extract`):** title + "name · 12 pages · size", chips All · Odd · Even · Clear (the chip matching
  the selection is highlighted), 4-column lazy grid of `SelectablePageTile`s with the real pages, "4 selected" pill,
  kit `PageRangeField` synced both ways (tapping pages rewrites it as "1–3, 7"; valid typing re-selects the grid;
  invalid text keeps the last selection and shows E43 + shake only on Done / Start), segmented One PDF / One PDF per
  page, CTA "Extract 4 pages" (disabled "Select pages to extract" with nothing selected).
- **Split (canvas `Split`):** title + file line, 2 × 2 mode tiles (selected = group gradient; "Every 4 pages" and "Max
  2 MB each" show the current values), "Preview" strip of every page (real page images, framed in their part's
  pastel) with gradient cut marks, then per mode: range rows "● File 1 · Pages 1 to 3 · ✕" + "+ Add range" / a
  "Pages per file" slider / size chips 1 · 2 · 5 · 10 MB; helper card ("12 pages → 3 files of 4 pages each.",
  "Creates 12 files, one for each page.", "About 3 files, each under 2 MB. Pages are never split."); segmented
  Separate PDFs / One ZIP; naming line "Named X_part1.pdf, part2…" or "Saved as X_split.zip"; CTA "Split into 3
  files" ("Split into about 3 files" by size).
- **Differences from the canvas / plan:**
  - "By ranges" is kept as cuts: parts always run from page 1 to the end with no gaps or overlaps. The range rows show
    their pages but aren't typed into; cuts are made by tapping between pages in the strip, "+ Add range" halves the
    longest part, ✕ joins a part to its neighbour. The screen opens with one cut in the middle (two halves).
  - The canvas doesn't draw controls for N, the size limit or ZIP: added a slider (hidden for 2-page files), size
    chips and a Separate PDFs / One ZIP switch. The naming line moved from above the button into the options (the
    scaffold's CTA has no slot for it).
  - Strip gaps in "By ranges" are 24 dp wide × 48 dp tall buttons (not 48 × 48) so about a dozen pages fit across;
    TalkBack reads "Cut after page 3" / "Remove cut after page 3". Strip pages are 34 × 46 dp (canvas 19 × 26) so the
    real page reads.
  - Extract's "4 selected" pill sits above the field (the kit field has no trailing slot); the page tile shape is
    portrait 3:4 with the page fitted inside.
  - Single-file tools show no selected-file card or "Change" (canvas draws none); Back returns to the picker. A file
    that can't be read (password, damaged, gone) shows the kit `ErrorView` with Retry / Choose another file.
  - Disabled reasons: "This file has only one page", "Tap between pages to add a cut" (ranges with no cut), "The whole
    file is already under 2 MB" (by size). By size with an unknown file size: "Split by size", helper "Each file
    under 2 MB where possible".
  - ZIP results can't be saved to Downloads or opened from the Result card (only shared or deleted): saving a ZIP
    needs a non-PDF path in `DownloadsWriter` / Save as — left for later.
- **Notes / watch-outs:**
  - Possible build findings (fix, don't baseline): compose-rules on composables with several emitters (wrapped in
    Columns already), detekt `TooManyFunctions` (Split pieces split over two files), `CyclomaticComplexMethod` on
    `SplitViewModel.onEvent` (9 branches) or the `SplitUiState` getters, `ReturnCount` in `PageRangeFormatter`.
  - Every page image uses the app's `PdfPageFetcher` (`PdfPageRequest`) through `RenderSessionCache`, so a long file
    renders lazily from one open session; Extract tiles use 240 px, strip pages 120 px.
  - Settings aren't kept across process death (same as Merge).
- **Phone test plan (debug build; a 12+ page PDF, a 1-page PDF, a password-protected PDF, a big scan ≥ 6 MB):**
  1. Tools tab → Extract pages (no "comes in a later update") → pick the 12-page file → **Extract pages** screen:
     glow, title, "name · 12 pages · size", chips, 4-column grid with real page images, "0 selected", empty field,
     One PDF selected, button disabled with "Select pages to extract".
  2. Tap pages 1, 2, 3, 7: purple border + check, numbers purple; field shows "1–3, 7", pill "4 selected", button
     "Extract 4 pages". Tap 7 again: deselected, field "1–3".
  3. Chips: All (chip highlighted, all pages checked), Odd, Even, Clear. Type "2-4, 9" in the field: grid follows at
     once. Type "0" or "99" → nothing changes while typing; keyboard Done → E43 text under the field + shake; Start
     → same.
  4. Select 1–3, 7 → Extract → Processing → Result "<name>_extracted.pdf", 4 pages; open it: pages 1, 2, 3, 7.
  5. Again with "One PDF per page" and 3 pages → Result lists 3 files `<name>_page1.pdf` … each one page.
  6. Tools → Split → the 12-page file → **Split PDF** screen: four tiles (By ranges selected, gradient), preview strip
     of all pages with one cut in the middle (two colours), rows "File 1 · Pages 1 to 6", "File 2 · Pages 7 to 12",
     "Named <name>_part1.pdf, part2…", button "Split into 2 files".
  7. Tap between pages 3 and 4 in the strip → new cut mark, three rows, "Split into 3 files"; tap it again → removed.
     "+ Add range" halves the longest part; ✕ on a row joins it to the next one (last row: to the one before); with
     one part left ✕ is disabled and the button says "Tap between pages to add a cut".
  8. Split by ranges into 3 → Result "3 files ready" with `<name>_part1.pdf` … `_part3.pdf`, page counts matching
     the rows; each opens.
  9. Every N: tile shows "Every 4 pages", slider "Pages per file 4 pages", helper "12 pages → 3 files of 4 pages
     each."; set 5 → "… (the last one shorter)", tile "Every 5 pages", strip cuts after 5 and 10. Run it.
  10. Single pages: helper "Creates 12 files, one for each page.", 12 cuts in the strip; run → 12 outputs.
  11. By file size on the big scan: chips 1 / 2 / 5 / 10 MB, helper "About N files, each under 2 MB…", button "Split
      into about N files"; run → every part ≤ 2 MB where a single page allows (check sizes on the Result cards). On a
      small file with 10 MB → button disabled "The whole file is already under 10 MB".
  12. One ZIP + any mode → naming line "Saved as <name>_split.zip" → Result shows one card `<name>_split.zip` with
      size, only Share and Delete (no Open / Rename / Save to / Print) and no "Continue with"; Share → share sheet
      offers ZIP targets (e.g. Files / Drive), the ZIP holds the parts.
  13. The 1-page PDF in Split → button disabled "This file has only one page". The password-protected PDF in Extract
      or Split → error view "Password required" with its actions; Choose another file → back to the picker.
  14. Outputs open in Chrome and one other PDF app. Dark mode; font scale 2.0 (tiles and rows grow, nothing clipped);
      TalkBack: page tiles read "Page 3 of 12, checked/not checked", mode tiles are radio buttons, strip gaps read
      "Cut after page 3"; "Remove animations" on.
  15. Regression: Merge still works (8A plan steps 1, 5); Result for a normal PDF still shows all buttons and
      "Continue with"; Result "Continue with → Merge" still opens the picker; Compress still says "comes in a later
      update".
- **Commit message (ready to paste):**
  ```
  P8.3 + P8.4: Split and Extract pages screens (session 8B, Claude Code)

  - feature:tools-pages: Extract pages screen (page grid synced with the range field, All/Odd/Even/
    Clear, one PDF or one per page) and Split screen (by ranges with cuts in a preview strip, every N
    pages, single pages, by size; separate PDFs or one ZIP; naming line); ExtractRoute/SplitRoute,
    shared PagesToolFile loader
  - core:ui: SelectablePageTile kit component (+ gallery), PdfThumbnail contentScale, sharePdf
    mimeType + ZIP_MIME_TYPE, Split/Extract sizes
  - core:common: PageRangeFormatter
  - core:model: Split and Extract pages marked Built
  - feature:tools: Result handles a ZIP output (Share/Delete only, no Continue with)
  - app: Extract/Split destinations
  - Docs: BUILD_PLAN As built, PROGRESS, READMEs

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-03 — P8.1 Merge + Phase 8 groundwork (session 8A)
- **Status:** written 2026-12-03; **build-verified 2026-12-04** by the owner in Android Studio (build passed);
  phone test plan not yet run. No Gradle run, no commit, no tests by Claude (owner rules). Starts
  from `8aa6de5` (Phase 8 plan committed). **Gradle sync needed** (new module `:feature:tools-pages`; `core:model` now applies the serialization plugin).
- **What was built:**
  - `core:model`: `tool/ToolOptions` (sealed: `None`, `Merge(files: List<MergeFile>, bookmarkEachFile,
    blankPageBetween, makeA4)`, `Split(mode: SplitMode, asZip)`, `Extract(pages, onePerPage)`; `SplitMode` Ranges /
    EveryN / SinglePages / BySize; pages stored as 1-based range text) with `encode` / `decode` (kotlinx-serialization
    JSON, `type` discriminator, unknown keys ignored; serial names must never change, queued jobs store them).
    `build.gradle.kts` adds `kotlin.serialization` + `kotlinx-serialization-json` (pure Kotlin; README updated).
    `ToolRegistry`: Merge is **Built**.
  - `core:domain`: `ToolJobRequest.options`, `ToolRunInput.options` (default `ToolOptions.None`).
  - `core:work`: `ToolWorkData` key `options` (`input` / `readOptions`); `ToolWorker` decodes it (unreadable → E41)
    and passes it to the processor; `ToolOutputStore` keeps a `.zip` extension (Split "one ZIP").
  - `core:pdf` `tools/`: `ToolDocuments` (header / load / page checks; E25 when page assembly is forbidden;
    owner-password-only files saved once without encryption into the job folder; files needing a password → E21;
    `baseName`, `outputName`, `pageIndices`), `PageSubsetWriter` (shallow page copies, `PageTreeRebuilder.materialize`
    / `copyOf` made internal), `A4Fitter` (content scaled + centred with `cm`, annotation rects moved, A4 in the
    page's orientation), `PageToolSupport` (`runPageTool` = IO + `pdfCatching` + code-only log, `describeAll`,
    `Output`, `closeAll`), `MergeProcessor` (open all inputs with temp-file memory, drop unpicked pages,
    `PDFMergerUtility.appendDocument`, optional blank page between / A4 / one bookmark per file opening with the
    outline shown; output `{first}_merged.pdf`), `SplitProcessor` (`{name}_part1.pdf` …; by size = even estimate then
    halves any part over the limit; ZIP `{name}_split.zip`), `ExtractProcessor` (`{name}_extracted.pdf` or
    `{name}_page3.pdf` …). `di/PageToolsModule` binds all three `@IntoSet`.
  - `feature:tools`: `ToolProcessingRoute(…, options = "")`, `navigateToToolProcessing(tool, files, options)`,
    `ProcessingUiState.options` (kept for Retry) → `ToolJobRequest.options`; `popToolFlow()` returns a Boolean.
  - New module `feature:tools-pages` (settings, build file, empty lint baseline, README, `:app` dependency):
    `ToolsPagesNavigation.kt` (`MergeRoute`, `navigateToPagesTool`, `popPagesToolFlow`, `mergeScreen`), `merge/`
    (`MergeUiState`, `MergeViewModel`, `MergeScreen` / `MergeContent`, `MergeComponents.kt`, `ListReorder.kt`,
    `MergePreviews.kt`), `ic_drag_handle`, strings `merge_*`.
  - `core:ui`: `PaperloomMotion.LIFTED_SCALE`, sizes `mergeRowHeight`, `mergeOrderBadge`.
  - `:app` `PaperloomNavHost`: `openConfigure(tool, files)` (own screen via `navigateToPagesTool`, else generic) for
    the picker and "Continue with"; `pagesToolDestinations` (Merge: Back = pop, Add files = remove the flow and open a
    fresh picker with the current files preselected, Start = Processing with options); after a run
    `popToolFlow()` or else `popPagesToolFlow()`.
  - Docs: BUILD_PLAN P8.1 *As built*; READMEs of `core:model`, `core:domain`, `core:work`, `core:pdf`, `core:ui`,
    `feature:tools`, `feature:tools-pages`.
- **Differences from the canvas / plan:** "Bookmark each file by name" is one switch (canvas) and means one bookmark
  per file; when on it replaces the files' own bookmarks. The page picker is a bottom sheet with the kit
  `PageRangeField` + "Use all pages" + Done (the canvas doesn't draw it); pages are taken in page order. Thumbnails
  are the rendered first page (no PDF tag). The size in the summary is the inputs' total ("about"), not a prediction
  of the output. Removing files below two disables the button with "Add 1 more file to merge". "Add files" restarts
  the screen from a fresh picker, so page selections and switches reset; order / selections are also not kept
  across process death.
- **Notes / watch-outs:**
  - Possible build findings (fix, don't baseline): PdfBox-Android API names (`PDFMergerUtility.appendDocument`,
    4-arg `PDPageContentStream`, `PDRectangle(x, y, w, h)`, `PDPageFitDestination`, `PageMode`); detekt
    `CyclomaticComplexMethod` on `MergeViewModel.onEvent` (12 branches), `ReturnCount` in the processors; Compose
    rule on `MergeContent` emitting the scaffold plus the sheet (same pattern as `ResultContent`).
  - Owner-password-only inputs: outputs of all three tools are unprotected (restrictions dropped; only allowed when the
    file permits page assembly). Files that need a password to open fail with E21 (no password prompt in the picker).
  - Split / Extract drop form widgets and bookmarks from the copied pages (same limit as the organizer rebuild);
    Merge keeps forms. With bookmarks off, the files' own bookmarks are merged; ones that pointed at unpicked pages
    lead nowhere.
  - E43 from a processor arrives as E41 after WorkManager (`ToolWorkData` has no E43 entry; screens validate first).
  - Split's ZIP output reaches Result as a `.zip` file: 8B must make Result handle it (no page count / viewer).
- **For 8B (Extract + Split):** processors are ready and bound; build the screens in `feature:tools-pages`, add their
  routes to `navigateToPagesTool` / `popPagesToolFlow`, set `status = Built` in `ToolRegistry`, start Processing with
  `ToolOptions.Extract(pages = "1-3,7", onePerPage)` / `ToolOptions.Split(mode, asZip)`.
- **Phone test plan (debug build; three PDFs, one with 10+ pages; ideally one with bookmarks and one form):**
  1. Tools tab → Merge (no "comes in a later update" any more) → pick 3 files → Next → **Merge PDFs** screen: purple
     glow, "Add files" pill, three cards with numbered badges 1–3, "24 pages", chip "All pages", ✕; switches
     (bookmarks on, blank page off, A4 off); "3 files · N pages · about X MB"; button "Merge 3 files".
  2. Drag card 3 by its handle above card 1: it lifts (slightly larger, shadow) and the others slide; badges renumber.
     TalkBack: a card reads "File 1 of 3" and offers Move up / Move down actions.
  3. Tap card 2 → sheet "Pages from <name>" → type "1-3" → Done → chip "Pages 1-3", summary pages drop. Type "0" or
     "99" → error under the field + shake. "Use all pages" → chip back to "All pages".
  4. ✕ on two cards → button disabled with "Add 1 more file to merge". "Add files" → picker with the remaining file
     preselected → add two → Next → Merge screen again in that order.
  5. Merge with defaults → Processing ("Working on page 12 of 36") → Result "<first>_merged.pdf", N pages. Open it:
     pages in the chosen order, only pages 1–3 of the limited file; the bookmark panel (in Chrome or another PDF app)
     lists one entry per file name and each opens that file's first page.
  6. Again with "Blank page between files" + "Make every page A4" (include a Letter or landscape file): a blank page
     between files; every page A4 (landscape pages landscape A4), content centred, links still clickable.
  7. Bookmarks off with a file that has its own bookmarks: the merged file keeps them. A fillable form merged with
     another file: fields still fillable.
  8. Big merge (Phase 8 "Done when"): 10 files / 300+ pages → no crash; leave the app mid-job → notification
     finishes; Cancel mid-job → back on the Merge screen, no output folder left.
  9. A password-protected file in the list → the card shows "Password required" in red; Start → that error above
     the button + shake. An owner-password-only (restricted, opens without password) file merges if it allows page
     assembly.
  10. Output opens in Chrome and one other PDF app. Dark mode, font scale 2.0 (cards grow, chip ellipsizes), "Remove
      animations" (drag still works, no lift scale).
  11. Regression: Copy PDF (debug) still runs; generic configure still works for an unbuilt tool (Compress shows
      "comes in a later update"); Result "Continue with → Merge" opens the picker, then the Merge screen.
- **Commit message (ready to paste):**
  ```
  P8.1: Merge + Phase 8 groundwork (session 8A, Claude Code)

  - core:model: ToolOptions (None/Merge/Split/Extract, SplitMode, MergeFile), encoded to one string
    with kotlinx-serialization; Merge marked Built
  - core:domain: ToolJobRequest.options, ToolRunInput.options
  - core:work: options in the job input (ToolWorkData), passed to processors; .zip output names
  - core:pdf tools/: MergeProcessor (page ranges, PDFMergerUtility, blank page, A4Fitter,
    bookmark per file), SplitProcessor (ranges/every N/single/by size, PDFs or ZIP),
    ExtractProcessor, ToolDocuments, PageSubsetWriter; di/PageToolsModule
  - feature:tools: Processing route carries options; popToolFlow returns Boolean
  - new module feature:tools-pages: Merge screen (reorder, page picker sheet, switches, summary)
  - core:ui: LIFTED_SCALE, merge sizes; app: route tools to their own configure screen by ToolId
  - Docs: BUILD_PLAN As built, PROGRESS, READMEs

  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  ```

### 2026-12-03 — 7D: Phase 7 review and "Done when"
- **Status:** written, **not build-verified** (debug-only change). No Gradle run, no commit, no tests (owner rules).
- **Done:** removed the debug Settings-tab shortcuts "Try file picker: Merge / Compress / Unlock" (`DebugMenu.kt`
  entries + their three strings in `app/src/debug/res/values/strings.xml`); the hub opens those tools now. "Try tool:
  Copy PDF" and "Copy PDF (fails)" stay (developer tools are never in the hub). Docs: BUILD_PLAN (P7.3 note, Phase 7
  "Done when" checked), `feature:tools` README.
- **Review:** 7C-1 (agent) was reviewed before its commit (see its entry); 7C-2 was Claude-built, so no agent diff is
  left to review.
- **Phase 7 "Done when" (owner's phone, 2026-12-03):**
  1. Copy PDF passes all four steps (pick → configure → Processing → Result): passed (7B step 1, 7C-2 step 1).
  2. Leaving the app mid-job still finishes with a notification: passed (7B step 2).
  3. Cancel leaves no partial file: passed (7B step 3, no job / output folder left).
  4. "Continue with" passes the output to the next tool: passed (7C-2 step 8, Copy PDF → Copy PDF).
- **Open follow-ups (not blocking):** the "finished" notification opens the app, not the Result; Result renames /
  saved copies aren't kept across process death; Files could reuse `core:ui/system/sharePdf`.
- **Phone check after the build:** Settings tab shows "Component gallery", "Try tool: Copy PDF", "Try tool: Copy PDF
  (fails)" only; both still run; Tools tab → Merge / Compress / Unlock still open their pickers.

### 2026-12-03 — P7.6 Result + P7.7 Save as sheet (session 7C-2)
- **Owner change:** the owner decided on 2026-12-03 that Claude Code builds 7C-2 instead of the Android Studio agent
  the plan named (BUILD_PLAN Phase 7 session list and P7.6 / P7.7 owners updated). No `Result.md` / `SaveAs.md` specs
  were written; Claude read the canvas screens `Result` and `SaveAs` directly.
- **Status:** written; **build-verified 2026-12-03** by the owner in Android Studio (build passed, app launches);
  **phone test plan passed 2026-12-03** (owner: "phone test complete"); committed as `9a20e10`. No Gradle run, no commit, no tests by Claude (owner rules). The uncommitted 7C-1
  review fix (hub glow tokens in `PaperloomDimens` / `ToolsHubScreen`) is left in place and builds with this step.
  `PdfPrintAdapter.kt` was moved with `git mv`, so that rename is already staged; everything else is unstaged.
- **What was built:**
  - `feature:tools/result/` (P7.6): `ToolResultRoute(toolKey, inputUris, outputUris)` (`ToolsNavigation.kt`, plus
    `navigateToToolResult`, `toolResultScreen`); `ResultUiState` (files with working copy + optional `SavedCopy`,
    `SizeChange`, rename dialog, delete index, open Save as request), `ResultViewModel` (describe + page count per
    output, input size for the size line; Open, Share via `shareableUri`, Print via `copyTo`, Rename via
    `FileRepository.rename` on the shown file, Delete with confirmation, Saved from the sheet, Continue with),
    `ResultScreen` / `ResultContent`, `ResultCards.kt` (output card, Open/Share buttons, Save to/Print/Delete,
    Continue-with chips), `ResultPreviews.kt` (also the Save as body). Drawables `ic_result_*`; strings `result_*`.
  - `feature:tools/saveas/` (P7.7): `SaveAsUiState` (`SaveLocation`, `SaveMode`, `SaveAsRequest`), `SaveAsViewModel`
    (validate → `findInDownloads` → conflict or `saveCopy(SaveTarget.Downloads)`; Keep both / Replace; system "Save
    to…" → `SaveTarget.Document`; Replace original → `SaveTarget.Document(input)`; Android 9 storage permission),
    `SaveAsSheet` + `SaveAsSheetContent`. Strings `save_as_*`. `feature:tools` now depends on `core-ktx` (`toUri`).
  - `feature:tools` `toolProcessingScreen`: `onFinished(tool, inputs, outputs)` (inputs read from the route;
    `ProcessingScreen` itself unchanged).
  - `:app` `toolDestinations`: Processing `onFinished` → `popToolFlow()` + `navigateToToolResult` (**replaces the
    viewer stand-in**); Result `onClose` = pop, `onBackToHome` = pop + Home tab, `onOpen` = viewer, `onContinueWith` =
    picker with files preselected (multi-select tools) or configure. Debug gallery: `FileNameField` demo in "Tool
    framework".
  - `core:domain` `FileRepository.findInDownloads(displayName)` (default body returns null, so fakes compile);
    `core:data` `ContentFileRepository` + `DownloadsWriter.find` (MediaStore query on `Download/Paperloom/` on 10+,
    `File.isFile` on 9).
  - `core:ui`: new `system/PdfSystemActions.kt` (`sharePdf`, `printPdf`, `PDF_MIME_TYPE`); `PdfPrintAdapter` moved
    here from `feature:files` (now public; Files imports it, behaviour unchanged); new `FileNameField` (extracted
    from `FileNameDialog`, which now uses it); tokens `gradients.success` / `successGlow` (defaults in the data class),
    `BrandPalette.EmeraldLight` / `EmeraldDeep`, sizes `resultGlowHeight`, `resultSuccessBadge`,
    `resultSuccessIcon`, `resultSuccessHalo`, `resultContinueIcon`; strings `share_pdf_title`, `share_pdf_none`,
    `print_pdf_failed`, `file_name_label`.
  - Docs: BUILD_PLAN *As built* for P7.6 / P7.7 and the owner change; READMEs of `feature:tools`, `core:ui`,
    `core:data`, `core:domain`, `feature:files`.
- **Differences from the canvas:** Rename opens the kit `FileNameDialog` instead of editing on the card. Open / Share
  are custom 52 dp buttons with icons (kit `PrimaryButton` has no icon); Open uses the inverse surface (ink in light,
  light in dark). No "Compare" action (not in this plan). Saves go to `Download/Paperloom` (existing
  `DownloadsWriter`), not "Documents/[App Name]". The Save as sheet adds a New copy / Replace original switch (plan
  behaviour; the canvas doesn't draw it) and only shows the conflict after Save is tapped. The size line only shows
  for one input → one smaller output; the card thumbnail is the placeholder page (no rendered thumbnail for outputs yet).
  "Sign" chip = the registry's Fill & sign; Compress added as a fifth candidate.
- **Notes / watch-outs:**
  - Possible build findings to fix (not baseline): detekt `LongMethod` / `CyclomaticComplexMethod` on
    `ResultViewModel.onEvent` / `rename`, `SaveAsViewModel.onEvent`; Compose rules on `ResultContent` emitting a
    `Box` plus dialogs (same pattern as `ProcessingContent`, which passed); lint `UnusedResources` should be clean.
  - Result state (renames, saved copies) is not in `SavedStateHandle`: after process death the screen reloads from
    the route, and an output renamed before that is dropped (its old path is gone). Unsaved outputs still expire
    after 7 days (`ToolOutputStore`).
  - "Replace original" is offered for any `content://` input; a provider without write access fails with the
    catalogue E02 / E05 text under the note.
  - The "finished" notification still opens the app's task, not the Result (possible follow-up).
  - Files keeps its own `sharePdf`; it could switch to `core:ui/system/sharePdf` later.
- **Phone test plan (debug build, a PDF with 10+ pages):**
  1. Settings → "Try tool: Copy PDF" → pick a PDF → Copy PDF → Processing finishes → **Result**: green tick pops in
     over a soft green/indigo glow, "Done!", one card "<name>_copy.pdf", "N pages · Not saved yet", no size line
     (it only shows when the output is smaller, e.g. Compress later). ✕ and system back return to Settings (not to Processing or configure).
  2. Open → viewer shows the copy; back → Result again. Share → share sheet with the PDF. Print → print dialog.
  3. Rename (pencil) → dialog with the name selected → type "Report?" → error under the field + shake → type
     "Report_final" → Rename → card shows "Report_final.pdf".
  4. Save to → sheet "Save as": name = card name, folder row "Save to · Download/Paperloom", Save → sheet closes,
     snackbar "Saved to Download/Paperloom", card details "… · Download/Paperloom". Check the file in the Files app
     (Download/Paperloom). Save to again with the same name → "A file with this name already exists" + Keep both /
     Replace, Save greyed. Keep both → saved as "Report_final (1).pdf". Again → Replace → overwrites the first one.
  5. Save to → "New copy / Replace original" switch (input picked from storage, so `content://`) → Replace original →
     note "Overwrites <original name> …" → Replace original → snackbar "Original replaced"; the original now has the
     copied content. (With an input that can't be written to, an error shows under the note and shakes.)
  6. Save to → folder row → system "Save to…" picker with the name filled in → pick a folder → snackbar "Saved",
     card "… · Saved".
  7. Delete → "Delete <name>?" (body mentions the saved copy when there is one) → Delete → screen closes (last
     output); the saved copy in Download/Paperloom is gone, the original is untouched.
  8. "Continue with": chips Copy PDF, Protect, Fill & sign, Page numbers (Copy PDF first because it's a dev tool).
     Protect → snackbar "Protect comes in a later update.". Copy PDF → configure with the result preselected →
     Start → Processing → a new Result; ✕ → back to the first Result; ✕ → Settings.
  9. "Back to home" → Home tab, bottom bar visible; the Settings tab no longer shows the Result.
  10. Android 9 phone or emulator (if available): Save to → storage permission prompt → allow → saves.
  11. Dark mode (Open button turns light, glow still soft), "Remove animations" (tick appears without the pop, glow
      still), font scale 2.0 (card text wraps/ellipsizes, chips wrap to new lines), TalkBack (buttons and the rename
      button named; the size line reads "24.6 MB, now 7.9 MB, 68% smaller" once a shrinking tool exists).
  12. Debug gallery → "Tool framework (P7.3, P7.4, P7.7)": the name field shows the error and shakes when "?" is typed;
      Files tab → a file's actions → Rename still works (dialog now uses `FileNameField`) and Print still works
      (adapter moved to `core:ui`).

### 2026-12-03 — P7.2 Tools hub (session 7C-1)
- **Status:** written by the agent; **build-verified and run on a phone 2026-12-03** by the owner (commit `1a90e17`).
- **Claude review (2026-12-03):** no PROGRESS.md history lost (only Current status lines changed); scope kept to the
  allowed files. Fixed after review (not yet rebuilt): the hub glow used hard-coded `340.dp / 100.dp / 120.dp` →
  new tokens `toolsHubGlow`, `toolsHubGlowOffsetX`, `toolsHubGlowOffsetY` in `PaperloomDimens`. Notes, no change:
  localised tool names for search are read once via the application context, so an in-app language change only
  applies after the screen's ViewModel is recreated; `take(4)` repeats `MAX_RECENTLY_USED`. The agent's phone test
  steps 4–5 mention Copy PDF, but dev tools never appear in the hub or in Recently used (by design, P7.5).
- **What was built:**
  - `feature:tools/hub/`: `ToolsHubUiState` (query, selected chip, recently used, visible sections, no-results flag), `ToolsHubEvent`, `ToolsHubEffect`, `ToolsHubViewModel` (@HiltViewModel; observes `ToolHistoryRepository.observeRecentlyUsedTools(limit = 4)`; filtering via `ToolRegistry` with `computeToolsHubUiState` pure helper), `ToolsHubScreen` + public `ToolsHubRoute` + previews (soft radial glow at top-start, search field, 6 category chips, Recently used section with tiles coloured by group, 4-column tool grid per group, no-results message).
  - `core:ui`: `ToolGridItem.kt` (gained optional `category: ToolCategory? = null`), `ToolGridCard.kt` (`ToolGridTile` uses `tool.category ?: category` so Recently Used tiles keep their own group colours).
  - `:app`: `PaperloomNavHost.kt` replaced `ToolsRoute` placeholder with `ToolsHubRoute(onOpenTool = { navController.navigateToToolPicker(it) }, modifier = padded)`.
  - `feature:tools`: `strings.xml` added 5 string resources (`tools_title`, `tools_search_hint`, `tools_recently_used`, `tools_chip_all`, `tools_no_matches`); README updated.
- **Differences from the canvas:** Search hint is "Search tools" (canvas: "Search 60+ tools", as registry currently has 38 tools). Glow uses top-start radial sky-blue gradient.
- **Phone test plan (debug build):**
  1. Open app -> tap Tools tab on bottom bar -> Tools hub loads with title "Tools", search field, 6 chips (All, Organize, Merge & Split, Security & Optimize, Create & Convert, Edit) and tool cards for all 5 groups.
  2. Tap category chips: tapping "Organize" filters screen to show only Organize section; tapping "All" shows all sections.
  3. Search: type "merge" into search field -> screen filters to show only Merge & Split section containing Merge. Type non-existent query "xyz" -> shows "No tools match \"xyz\"".
  4. Tap available tool (e.g. Merge / Copy PDF) -> navigates to file picker. Tap unavailable tool (e.g. Crop) -> snackbar "Crop comes in a later update.".
  5. Recently used: complete a tool run (e.g. Copy PDF) -> return to Tools tab -> "Recently used" section appears at top with Copy PDF tile, keeping its original group colours.
  6. Dark mode and font scaling test.

### 2026-12-03 — P7.5 Processing + P7.8 Failure path + developer Copy PDF (session 7B)
- **Status:** written; **build-verified 2026-12-03** by the owner in Android Studio (`spotlessApply`, then
  `spotlessCheck detekt lint assembleDebug assembleRelease test`) and run on a phone ("working fine"). No tests
  (owner rule). No Gradle run and no commit by Claude (owner rule).
- **What was built:**
  - `core:model/tool/`: `ToolProgress` + `ToolStep` (Reading / Processing / Saving). Developer tools `ToolId.CopyPdf`
    (`copy_pdf`) and `ToolId.CopyPdfFails` (`copy_pdf_fails`) in `ToolRegistry.devTools` (Built): `get`/`find` know
    them, `all`/`search`/`popular` don't, `recentlyUsed` drops them, so the hub (P7.2) never shows them.
  - `core:domain/tool/`: `ToolJobRepository` (start → job id, observe → `ToolJobState` Queued / Running(progress) /
    Succeeded(outputs) / Failed(AppError) / Cancelled, cancel), `ToolJobRequest`; `ToolProcessor` (one per tool,
    `tools: Set<ToolId>`, `process(ToolRunInput, onProgress) → AppResult<List<ProcessedFile>>`).
  - `core:work` (was empty): `ToolWorker` (@HiltWorker CoroutineWorker; expedited with
    `RUN_AS_NON_EXPEDITED_WORK_REQUEST` fallback; `setForeground` with `dataSync` type, refused-from-background
    caught; temp job ended in `finally` under `NonCancellable`; E44 `TimedOut` from the 4th attempt; E41 for unknown
    tools), `ToolJobReporter` (history record, "finished" notification only if no activity is visible via
    `ActivityManager.getMyMemoryState`, logs with tool key + code only), `ToolNotifications` (channels "Tools in
    progress" low / "Finished tools" default, progress bar + step text + Cancel action =
    `WorkManager.createCancelPendingIntent`, tap opens the app's task, POST_NOTIFICATIONS checked), `ToolOutputStore`
    (`filesDir/outputs/tool-results/<job id>/<name>.pdf`, rename-or-copy move, names cleaned + de-duplicated,
    results older than 7 days deleted when a new job starts), `ToolWorkData` (all `Data` keys; errors travel as
    codes), `WorkManagerToolJobRepository`, `copy/CopyPdfProcessor` (copies via the job folder in one step per page,
    ~10 s total, min 50 ms/step, max 300 steps; the "fails" variant stops halfway with E41), `di/WorkModule`.
    Manifest: FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC, POST_NOTIFICATIONS, `SystemForegroundService`
    `foregroundServiceType="dataSync"`. Depends on `core:ui` now (tool names + step texts for notifications); README
    updated.
  - `:app`: `PaperloomApplication` implements `Configuration.Provider` with `HiltWorkerFactory`; manifest removes
    `WorkManagerInitializer`; app depends on `work-runtime-ktx` + `hilt-work`. `toolDestinations`: configure
    `onStart` → `navigateToToolProcessing`; Processing `onFinished` → `popToolFlow()` + open the first output in the
    viewer (**stand-in until P7.6 Result**); `onLeave` → back to configure; `onChangeFiles` → picker. Debug Settings
    tab: "Try tool: Copy PDF" and "Try tool: Copy PDF (fails)" (keep these after P7.2).
  - `feature:tools/processing/`: `ToolProcessingRoute(toolKey, documentUris)`, `ProcessingViewModel` (starts the job
    once, job id in `SavedStateHandle`, re-attaches after process death; cancel confirmation; a cancel during queueing
    cancels the queued job; Retry = new job), `ProcessingUiState` (Working / Failed / Leaving, step list statuses),
    `ProcessingScreen` + previews (mesh background, 220 dp ring with %, tool name, live step text, step list,
    glass tip card, outlined Cancel in `onGradient`; failure = `ErrorView` with ✕ that shakes; system back = ✕;
    asks for POST_NOTIFICATIONS once on Android 13+). `ToolsNavigation`: `navigateToToolProcessing`, `popToolFlow`,
    `toolProcessingScreen`.
  - `core:ui`: `ToolUi.kt` `ToolProgress?.stepText` / `ToolStep.labelRes` (shared by screen and notification),
    Copy PDF names (reuse `ic_tool_extract`); strings `tool_step_*`, `tool_copy_pdf*`; sizes `processingRing`,
    `processingStepMarker`, `processingTipIcon`; `SecondaryButton` got an optional `color` (default unchanged).
  - Docs: BUILD_PLAN "As built" for P7.5 / P7.8; READMEs of `core:work` and `feature:tools`.
- **Differences from the canvas:** Processing title is the tool name ("Copy PDF"), not "Compressing your PDF" (would
  need one string per tool); steps are the generic Read file / Work on pages / Save file; the ring has no tool icon
  above the %. Failure view is the kit `ErrorView` (icon, title, body, code, catalogue buttons) without the torn-page
  illustration, the file name in the body and the "Things to try" card; E41's body stays generic ("This action
  couldn't finish…"). "Report" when no app can receive it does nothing (no snackbar on this screen).
- **Notes / watch-outs for the build:** detekt may flag `CopyPdfProcessor.copySlowly` (5 params) or
  `ToolWorkData.errorsByCode` size — fix rather than baseline. Hilt needs `ksp(androidx.hilt.compiler)` only in
  `core:work` (already there). The viewer stand-in adds the app-private output to Recents; P7.6 should open a Result
  screen instead and may deep-link the notification to it.
- **For 7C-2 (P7.6 / P7.7, agent):** Result receives `(ToolId, List<PdfDocumentRef>)` from `toolProcessingScreen`'s
  `onFinished` — replace the viewer stand-in in `PaperloomNavHost.toolDestinations`. Outputs are `file://` refs in
  `ToolOutputStore` (names via `FileRepository.describe`, share via `shareableUri`, save via `saveCopy`). Default
  Save-as name = `{name}_{tool}`; Copy PDF already names its output `{name}_copy.pdf`.
- **Phone test plan (debug build, use a PDF with 10+ pages):**
  1. Settings → "Try tool: Copy PDF" → pick a PDF → configure shows "Copy PDF" with an enabled button → tap it.
     Android 13+: notification permission prompt (once). Processing: mesh background, ring fills, "Working on page
     7 of 24", steps tick from Read file → Work on pages → Save file. When done the copy opens in the viewer named
     "<name>_copy.pdf"; Back returns to Settings.
  2. Start again, press Home mid-job: the notification shows progress; it finishes and "Copy PDF finished" appears;
     tap it → app opens (viewer with the copy).
  3. Start again, tap Cancel → "Stop Copy PDF?" → Keep going (continues) → Cancel → Stop: back on configure. Device
     File Explorer: `/data/data/com.paperloom.pdf.debug/cache/paperloom-temp/` has no job folder left and
     `files/outputs/tool-results/` has no new folder. Also cancel from the notification's Cancel action, and with ✕
     and system back.
  4. "Try tool: Copy PDF (fails)": stops about halfway → "Something went wrong · Code E41" with Retry / Report; the
     error shakes; Retry runs again (fails again); Report opens the share sheet (code, version, device only); ✕ goes
     back to configure. No partial files (as in 3). In the background it posts "Copy PDF (fails) couldn't finish".
  5. Process death: start Copy PDF, press Home, run `adb shell am kill com.paperloom.pdf.debug` (or "Stop" via
     Android Studio's Terminate on the app process only after the notification shows), reopen the app: Processing
     comes back and shows progress or the result (the job restarts from the beginning).
  6. Delete the source file between configure and Start (or revoke access): inline "File not found"-type error on
     configure (7A check, now reachable).
  7. Dark mode and "Remove animations" (mesh still, ring jumps) on Processing and the failure view; TalkBack reads
     the step text and "Read file, done".

### 2026-12-03 — P7.1 Tool registry + P7.3 File picker + P7.4 ToolScaffold (session 7A)
- **Status:** written; **build-verified 2026-12-03** by the owner in Android Studio (spotlessApply, then spotlessCheck
  detekt lint assembleDebug assembleRelease test). No tests (owner rule). Phone test plan below passed (owner,
  2026-12-03).
- **What was built:**
  - P7.1 `core:model/tool/`: `Tool` (group, min/max files, `AcceptedFiles` Any / EncryptedOnly / NotEncrypted, isPro,
    `ToolStatus` Built / ComingSoon, keywords, `takesFiles` / `isMultiSelect` / `checksFiles` / `isAvailable`,
    `rejectionFor(FileState)` → `FileRejection`), `ToolId` (stable keys such as `merge` = `ToolUsage.toolId`),
    `ToolGroup` and `ToolRegistry` (38 tools from Phases 8–18 + the `Tools` canvas, all ComingSoon; Merge 2–20 files;
    Unlock EncryptedOnly, Protect NotEncrypted; Scan / Images to PDF / Text to PDF / Blank PDF take no files; PRO: Crop,
    N-up, Digital ID, OCR, Permissions, Bates, Add link; `all`, `inGroup`, `search(query, extraMatches)`,
    `recentlyUsed(keys)`, `find(key)`, `popular`). `core:ui/tool/ToolUi.kt`: `ToolGroup.category` (1:1 to `ToolCategory`),
    `ToolGroup.labelRes` / `.gradient`, `ToolId.labelRes` / `.iconRes` (29 `ic_tool_*` drawables, canvas paths where the
    canvas has the tool), `FileRejection.labelRes`; `strings_tools.xml`. `HomeTool` got a `toolId` (no behaviour change).
  - P7.3 new module `feature:tools` (settings + app dependency, empty lint baseline): `ToolPickerRoute(toolKey,
    preselectedUris)`, `FilePickerViewModel`, `PickerListing` (rows, folders, toggle order), `FileEligibility` (cached
    `PdfRepository.inspect`: E21/encrypted → Encrypted, E10/E20/E27 → Unreadable), `FilePickerScreen` + `PickerLists` +
    previews. Kit `PickerFileRow` (core:ui) with gradient order badge / empty ring and disabled reason; sizes
    `pickerOrderBadge`, `pickerRowHeight`.
  - P7.4 kit `ToolScaffold` (+ `ToolCta`, `SelectedFileInfo`): `ToolScreenHeader` with group glow, `SelectedFileCard`
    with Change, options slot (`scrollable = false` for own lazy lists), inline validation line (error colour, shake,
    polite live region), `StickyBottomCta` with disabled reason. `PrimaryButton` / `StickyBottomCta` got an optional
    `gradient` (the "per-tool gradient CTA" left over from P4K). Generic configure screen in `feature:tools`
    (`ToolConfigureRoute(toolKey, documentUris)`, ViewModel reads name/size/pages, re-checks access on Start → E01/E02
    inline + shake; unbuilt tools: button disabled with "… comes in a later update.").
  - `:app`: `PaperloomNavHost.toolDestinations` (picker → configure, Change → `returnToToolPicker`, `onStart` no-op =
    P7.5 hook); bottom bar shows on the four tab roots only (was: hidden only in the viewer). Debug: Settings tab
    "Try file picker: Merge / Compress / Unlock" (until P7.2) and a "Tool framework" gallery section.
- **Differences from the canvas:** picker title is "Select PDFs for Merge" / "Select a PDF for Compress" (canvas "Select
  PDFs to merge"; per-tool verbs would need one string per tool); order hint is "Numbers show the order" (canvas "… merge
  order"); the canvas Browse tab isn't drawn, so Browse = folders + system picker; single-select rows have no trailing
  control. Configure: the glow starts under the status bar; the CTA sits on the kit's raised surface (canvas: fade).
  Tools without a canvas icon share a related icon (e.g. PDF to text = Text to PDF).
- **For P7.2 (agent):** read `ToolRegistry` + `ToolUi.kt`; recently used = `ToolRegistry.recentlyUsed(keys from
  ToolHistoryRepository.observeRecentlyUsedTools())`; search = `ToolRegistry.search(query)` (English keywords; pass
  localised-name matches in `extraMatches`); open a tool via a callback that `:app` turns into `navigateToToolPicker`;
  `!tool.isAvailable` → snackbar `tool_coming_soon_message`. Remove the debug picker shortcuts afterwards.
- **Phone test plan:** Settings → "Try file picker: Merge": Recent tab lists recents (or empty → "See all PDFs"); tap 3
  files in All PDFs → badges 1-2-3 in tap order, "Next · 3 selected"; untap #2 → badges renumber; with 1 picked the
  button is grey with "Select 1 more file"; Next → Merge configure (violet glow, "3 files · size · pages", button grey
  with "Merge comes in a later update."); Change → back to the picker with the same 3 ticked. Browse → folders (Download
  …) → open one → rows; back closes the folder first; "Phone storage & other apps" → pick 2 files → listed under
  "Picked from storage" and ticked. "Try file picker: Compress": one tap opens configure (orange glow). "Try file picker:
  Unlock": unprotected files grey out with "Not password-protected" as checks finish; a protected file opens configure.
  Delete a picked file in another app, then tap the configure button → inline "File not found"-type error that shakes
  (only reachable once a tool is Built; until then check it in the gallery demo). Bottom bar hidden on picker and
  configure, back on the tabs. Dark mode on all of it.

### 2026-12-03 — P6.5 Search in document (session 6C)
- **Status:** written; **build-verified** by the owner in Android Studio (2026-12-03) after one fix (snippet builder
  chained `AnnotatedString.Builder.append`, which returns Unit). Nothing tried on a phone. No tests (owner rule).
- **What was built:**
  - `core:model` `search/DocumentSearch.kt`: `SearchQuery` (text, match case, whole word; `normalized` collapses
    spaces), `NormalizedRect` (fractions of the displayed page), `SearchMatch` (page, one rect per line, snippet
    before / match / after), `SearchProgress` (matches so far, pages searched, pages with text, limit, done). All
    `toString`s hide text (ADR-007).
  - `core:domain` `viewer/DocumentSearchRepository`: `search(document, query, password): Flow<AppResult<SearchProgress>>`
    and `release(document)`.
  - `core:pdf` `search/`: `PageTextExtractor` (a `PDFTextStripper`, sort by position, one page per call, records each
    glyph's character and box; boxes normalised to the crop box turned by /Rotate — PdfBox already gives x/y in that
    space with 0,0 top-left, only the divisor swaps at 90°/270°; height padded ×1.35 because `heightDir` is about the
    x-height), `PageText` (text + 4 floats per char, NaN for separators), `PageTextMatcher` (non-overlapping
    `indexOf(ignoreCase)` so positions stay aligned with boxes; whole word = no letter/digit either side; boxes merged
    into one rect per line; ~32-char snippets cut at word boundaries), `PdfBoxDocumentSearchRepository` (@Singleton,
    bound in `PdfModule`; one search at a time via `Mutex`; keeps the last document's page text so later queries don't
    reopen the file; temp job + `pdfCatching(passwordSupplied)`; progress after each page with matches, every 10 pages
    and at the end; stops at 1000 matches; scanned PDF = done with `pagesWithText == 0`).
  - `feature:viewer`: `DocumentSearcher` (owns `SearchUiState`: 300 ms typing pause, chips/Retry search at once,
    next/previous wrap, result tap hides the list, failures → catalogue `UiMessage`, no text → E26 message + "Run
    OCR" → `viewer_soon` snackbar until Phase 15). `ViewerViewModel` mirrors it into `ViewerUiState.search` and scrolls
    to the current match only when `navigation` changes (so progress updates never pull the user back).
    `DocumentUnlocker.openPassword` hands search the password that opened the file.
  - UI (`ViewerSearch.kt`, `SearchHighlights.kt`, previews in `ViewerSearchPreviews.kt`): search bar replaces the top
    bar (back closes search, kit `SearchField` focused on open, "2 of 6" counter, ↑/↓); non-modal bottom sheet
    (handle toggles the list, "6 results in 3 pages" / "Searching…" / "No results", "Aa" and "Whole word" toggle chips,
    result rows with "P. 4" badge and "…before **match** after…"); highlights drawn over each page image inside the
    zoom layer (yellow matches, orange current with outline). Page pill, dock and fast-scroll handle hide while
    searching; system bars stay visible; system back closes search (the thumbnails grid first if it's open).
  - Tokens: colours `searchHighlight`, `searchHighlightCurrent`, `searchHighlightOutline` (both themes, canvas
    values); sizes `searchResultsMaxHeight`, `searchCurrentOutline`. Drawables `ic_viewer_chevron_up/down`. Strings
    `viewer_search_*`, `viewer_cd_search_*`, plurals `viewer_search_results/pages`.
  - Detekt upkeep: P6.4's four thumbnail events now share `ViewerEvent.Thumbnails` (names unchanged) and are reduced
    by top-level `afterThumbnailEvent`; `ToolSelected` goes to `onTool`; `submitPassword` folded into
    `onPasswordEvent`; the jump `LaunchedEffect` moved into `JumpToPage`. Keeps `onEvent` under the complexity limit
    and the ViewModel at 10 functions. Behaviour unchanged.
- **Differences from the canvas (`ViewerSearch`):** current result row uses a soft orange fill instead of the orange
  gradient; the sheet is non-modal with a tap-to-toggle handle instead of drag. "Run OCR" shows "comes in a later
  update" (OCR is Phase 15).
- **Notes:** PROGRESS.md history was wiped by the P6.4 agent commit (c9ad478) and restored from the previous commit in
  this session; future agent prompts should say "only add to PROGRESS.md; never delete log entries".
- **Phone test plan:** open a text PDF → Search → type a word: first match highlighted orange and scrolled to, others
  yellow, "1 of N"; ↓/↑ wrap; toggle Aa / Whole word; tap a result (list hides, page jumps); tap the handle to show the
  list again; rotated/landscape page and a cropped PDF: highlights sit on the words; zoom in: highlights stay aligned;
  protected PDF: search works after unlocking; scanned PDF: "No text found" message with Run OCR; back closes search;
  300-page PDF: typing stays smooth and results stream in.

### P6.4 — Thumbnails (3 Dec 2026)
- **Status:** Written by the Android Studio agent; **build-verified** by the owner together with P6.5 (2026-12-03).
- **What was built (files):**
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerThumbnails.kt` (3-column page grid overlay with current page outlined, organize button, and top bar).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerUiState.kt` (`showThumbnails`, `jumpToPage`).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerEvent.kt` (`OpenThumbnails`, `ThumbnailsClosed`, `PageJumpRequested`, `JumpHandled`).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerViewModel.kt` (handlers for opening, closing, and jumping to pages).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerScreen.kt` (`ViewerThumbnails` overlay, `BackHandler` for grid, `LaunchedEffect` for list jump, clickable `PageIndicator` pill).
  - `feature/viewer/src/main/kotlin/com/paperloom/pdf/feature/viewer/ViewerScreenPreviews.kt` (thumbnails preview).
  - `feature/viewer/src/main/res/values/strings.xml` (thumbnails strings).
  - `core/ui/src/main/kotlin/com/paperloom/pdf/core/ui/theme/PaperloomDimens.kt` (P6.4 size tokens).
  - `docs/BUILD_PLAN.md`, `PROGRESS.md`, `feature/viewer/README.md`.
- **Wiring:** Opened from dock's "Pages" item or by tapping the "1 / 3" page pill. Tapping a thumbnail jumps the document to that page and closes the grid. System Back closes the grid first.
- **Differences from the canvas:** Bookmark badges omitted (bookmarks come in Phase 15); Organize button shows the existing `viewer_soon` snackbar (organizer is P8.2).
- **Follow-ups:** Owner builds in Android Studio and tests on a phone; next step P6.5 Search in document.

### 2026-12-03 — P6.6 Error states (session 6B, with P6.3)
- **Status:** written; **build-verified** by the owner in Android Studio (2026-12-03). No commit by Claude. Nothing tried on a phone yet.
- **What was built:**
  - Viewer error actions (`ViewerViewModel.onErrorAction`): Retry reloads (E04 read failed, E40 out of memory, E99);
    Enter password opens the dialog; Report → `ViewerEffect.ShareReport(code)` → new `core:ui/error/ErrorReport.kt`
    `shareErrorReport(context, code)`: share sheet with error code, app version, device model and Android version only
    (no file, name, URI or stack trace, ADR-007), snackbar "No app can send the report." if nothing can take it; every
    other action (Choose another file for E01/E10/E20/E27, Open again for E02, OK, Cancel) leaves the viewer (or returns
    to the calling app, P6.2). Error after a password (e.g. damaged protected file) also lands in `ErrorView`.
  - `PdfPageImage` (core:ui): a page whose image fails (out-of-memory or damaged page; Coil `onError`) stops shimmering
    and shows "Couldn't show this page · Tap to try again"; the tap re-requests (new `key`). One bad page no longer
    looks like endless loading, and the rest of the document keeps working.
  - Strings: `error_report_subject/body/chooser` (core:ui `strings_errors.xml`), `page_image_failed/retry`,
    `viewer_report_none`.
- **Differences from the canvas (`ErrorState`):** the viewer keeps kit `ErrorView` (icon, title, body, "Code Exx",
  primary/secondary buttons) under its top bar with a back arrow. Not built: the torn-page illustration, the error-tinted
  glow, the "Things to try" card, the full-width gradient "Try again" and the "Report a problem · E01" text link (the
  catalogue's Report button does that job). The canvas screen is a tool failure (Compress); tool error screens come with
  Phase 7's ToolScaffold, which is the better place for the richer layout.
- **Follow-ups:** "Open again" (E02) and "Choose another file" only close the viewer; making them launch the system
  picker belongs with P7.3 File picker. An `ErrorView` shake on a repeated failed Retry isn't wired (the view is
  recreated by the crossfade). Report could add a sanitized stack trace later (ADR-006 rule 6 allows it).

### 2026-12-03 — P6.3 Password dialog (session 6B)
- **Status:** written; **build-verified** by the owner in Android Studio (2026-12-03). No commit by Claude. Nothing tried on a phone yet.
- **New dependency:** `tink-android` 1.15.0 (`gradle/libs.versions.toml` `tink`, used by `core:data` only). If Android
  Studio offers a newer Tink, bumping the version is fine.
- **What was built:**
  - `core:domain/viewer/RememberedPasswordRepository` (get / remember / forget) and `ViewerRepository.open(document,
    password = null)`.
  - `core:data/security/TinkRememberedPasswordRepository` (bound in `DataModule`): AES-256-GCM Tink keyset, master key in
    the Android Keystore (`android-keystore://paperloom_password_master_key`), keyset in private prefs
    `paperloom_password_keyset`; ciphertext Base64 in its own DataStore file `remembered_passwords`, entry key = SHA-256
    of the URI (also the AEAD associated data). Undecryptable entries (key wiped) are dropped and the user is asked again.
  - `core:pdf`: `SessionViewerRepository` passes the password to `RenderSessionCache.hold(document, password)`, which
    opens through `PageRenderer.open(document, password)` (PdfBox decrypts to a temp job copy, P4.2). Password sessions
    are marked `closeWhenIdle`: closed as soon as nobody holds or uses them, so the decrypted copy is deleted when the
    viewer closes (not kept as the one idle session). Trimming now happens after the hold/use is counted, so a fresh
    password session is never closed straight away.
  - `feature:viewer`: `DocumentUnlocker` (known password → remembered → none; a remembered password that stopped working
    is forgotten and the dialog opens without the "wrong" line; a typed password is stored only if "Remember" is ticked),
    `PasswordPrompt` in `ViewerUiState` + `ViewerBody.Locked`, `ViewerEvent.Password` (Changed / RememberChanged / Submit
    / Cancel), `ViewerPasswordDialog` (canvas `Password`: gradient lock tile, title, "Enter the password to open" + bold
    file name, kit `PasswordField` with focus, E22 text + shake, remember checkbox row, Cancel / Open with progress).
    The file name is looked up when the dialog first shows. Typed passwords live only in memory and never in `toString`.
  - Sizes `passwordBadge` (64 dp) / `passwordBadgeIcon` (30 dp); icon `ic_viewer_lock`; strings `viewer_password_*`.
- **Differences from the canvas:** the error line uses the catalogue E22 body ("That password didn't work. Check it and
  try again.") instead of "Wrong password. Passwords are case-sensitive." (ADR-006: one message per code). The blurred
  Files list behind the dialog is the viewer's empty page area with its top bar. The lock tile uses the brand-vivid
  linear gradient, not the canvas's two radial blobs. Tapping outside doesn't dismiss (stray taps would leave the viewer).
- **Follow-ups:** no screen to forget a remembered password yet (Settings / file actions later). P9.3 Unlock can reuse
  `PasswordCard` if it moves to `core:ui` then.

### 2026-12-03 — P6.2 Open from other apps
- **Status:** written, **not build-verified**. Claude ran no Gradle command and made no commit (owner rule). Owner:
  build in Android Studio, paste error lines; nothing tried on a phone yet.
- **What was built:**
  - `AndroidManifest.xml`: added intent filters on `MainActivity` for `ACTION_VIEW` (`content://`, `file://`, mimeType `application/pdf`) and `ACTION_SEND` (`application/pdf`).
  - `app/src/main/java/com/paperloom/pdf/intent/ExternalOpenParser.kt`: parses incoming `VIEW` and `SEND` intents securely using `IntentCompat.getParcelableExtra` into `PdfDocumentRef`.
  - `app/src/main/java/com/paperloom/pdf/intent/ExternalOpenViewModel.kt`: activity-scoped ViewModel managing external open requests, invoking `FileRepository.keepAccess(ref)` off the main thread (ADR-002) and emitting navigation events.
- **Wiring:**
  - `MainActivity`: parses intent in `onCreate` (`savedInstanceState == null`) and `onNewIntent`, passing the result to `ExternalOpenViewModel`.
  - `PaperloomApp` & `PaperloomNavHost`: observes `externalOpenRef`, navigates to the viewer via `navController.navigateToViewer(ref)`, and overrides Back (both top-bar arrow and system `BackHandler`) when opened externally to finish the activity (`finish()`) instead of returning to Home.
- **Differences from plan:** None.
- **Follow-ups:** Owner builds and tests on a phone with WhatsApp, Gmail, and Files by Google.

### 2026-12-03 — P6.1 Viewer core
- **Status:** written, **not build-verified**. Claude ran no Gradle command and made no commit (owner rule). Owner:
  build in Android Studio, paste error lines; nothing tried on a phone yet.
- New module `feature:viewer` (convention `paperloom.android.feature`, README, empty `lint-baseline.xml`), added to
  `settings.gradle.kts` and `app`. Route `ViewerRoute(documentUri)` + `NavGraphBuilder.viewerScreen(motion, onBack)` +
  `NavController.navigateToViewer(ref)`, stack slide transitions from `PaperloomTransitions`.
- **Rendering bridge (ADR-004/005):** `core:domain/viewer/ViewerRepository` (open → `DocumentPages` page sizes; close)
  implemented in `core:pdf` by `SessionViewerRepository` over the new `render/RenderSessionCache` (singleton,
  ref-counted: the viewer *holds* a document, page fetches *use* it; a session closes only when unused, one idle session
  kept; reopening a document drops a stale idle session so edited files read fresh). Page bitmaps: `core:model`
  `PdfPageRequest(document, pageIndex, widthPx)` → new Coil `PdfPageFetcher` + `PdfPageKeyer` in `:app` (registered in
  `PaperloomApplication`) render on the cached session through `RenderSession.renderPage` (memory cache only).
- **ViewModel:** opens via `ViewerRepository`, `FileRepository.describe` for name/size ("3 pages · 2.4 MB"),
  restores `ReadingPositionRepository` page + zoom (clamped), records `RecentFilesRepository.recordOpened(entry,
  pageCount)` → Home's Continue reading + Recent now fill. Position saved 0.6 s after page/zoom settle and immediately
  (non-cancellable) on pause/close/back. Session released in `onCleared`. Errors via `toUiMessage` → `ErrorView`
  (Retry reloads; EnterPassword says "later update" until P6.3; other actions close the viewer).
- **UI:** `LazyColumn` of kit `PdfPageImage`s laid out from page sizes before rendering; only composed pages render
  plus `PrefetchImages` for visible ± 2. Pinch zoom 1–5× (whole list scaled by `graphicsLayer` around the centre +
  sideways offset; vertical stays list scrolling so fling works; Initial-pass gesture handler, see `ViewerZoomState`
  KDoc for the math), one-finger sideways pan when zoomed, double tap 2.5× at the tap / back to fit, sharper 2× bitmap
  overlay while zoomed (capped 2400 px). Tap toggles bars: top bar (back, name, subtitle, Search, Bookmark, More), dock
  (Pages, Outline, Annotate gradient, Sign, Reader), "1 / 3" pill, fast-scroll handle (drag → `scrollToItem`, "Page N"
  bubble) — and the system bars (immersive, swipe to peek). Content padded with insets *ignoring visibility* so hiding
  bars doesn't move pages. Previews: pages, immersive, loading, error (light/dark).
- **Wiring:** Files row tap (`FilesEffect.OpenViewer`) and Home row / Continue (`HomeEffect.OpenViewer`) call new
  `onOpenPdf` callbacks → NavHost `navigateToViewer`. Strings `files_viewer_soon` / `home_viewer_soon` removed (unused).
  `PaperloomApp` hides the bottom bar on the viewer (expand/shrink animation); `PaperloomNavHost` now takes
  `contentPadding` and each tab destination applies it (viewer is edge to edge); `debugDestinations` got a defaulted
  `contentPadding` param (debug + release twins) for the gallery.
- `core:ui`: `PdfPageImage` + `PrefetchImages` (gallery entry "Viewer page (canvas)"), sizes `viewerTopBar`,
  `viewerDock`, `viewerDockPillWidth/Height`, `pageIndicatorHeight`, `fastScrollThumbWidth/Height`.
- **Differences from the canvas:** Search, Bookmark, More and all five dock items show "This comes in a later update."
  (P6.4/P6.5/Phases 11, 12, 15); the bookmark icon is an outline (canvas shows a filled "bookmarked" state; no
  bookmarks yet); the "1 / 3" pill is not tappable (thumbnails are P6.4); the fast-scroll "Page N" bubble shows only
  while dragging (canvas shows it at rest) and the handle hides with the bars; page corners 4 dp (canvas 6), pages have
  16 dp side margins (canvas 22); background is `surfaceVariant` (canvas grey gradient); top bar 90 % opaque
  background (canvas 82 % + blur — no blur on Compose < API 31 without extra work).
- **Follow-ups:** first-page time on a 300-page file still to measure on a phone (page sizes are read up front; if slow,
  read lazily); password files show E21 until P6.3; P6.2 enters through `ViewerRoute`.

### 2026-12-03 — P5.4 Home
- **Status:** build-verified by the owner in Android Studio 2026-12-03 (builds first time, app launches and works on a
  phone). Claude ran no Gradle command and made no commit (owner rule).
- New module `feature:home` (convention `paperloom.android.feature`, README, empty `lint-baseline.xml`), added to
  `settings.gradle.kts` and `app`. NavHost `HomeRoute` → `HomeScreen(onOpenFiles = { navigateToTopLevel(Files) })`;
  the Home placeholder is gone (the `PlaceholderScreen` helper stays for Tools and Settings).
- `HomeViewModel`: `RecentFilesRepository.observeRecent(3)` + `ReadingPositionRepository.get` (top recent) +
  `FileRepository.listPdfs` (fallback) + `TimeSource`. Greeting by hour (morning 5–11, afternoon 12–16, evening).
  Continue-reading card = most recently opened document with a saved page ("Page 14 of 40", or "Page 14" without a page
  count); hidden when nothing is saved, which is always the case until the viewer (P6.1) saves positions. Recent card =
  last 3 opened files ("size · opened date"); while there are no recents, the 3 newest PDFs on the phone ("size ·
  modified date"). Loading → `SkeletonLoader`, empty → `EmptyView` "No PDFs yet" + "Browse files" (→ Files tab), listing
  error with nothing to show → `ErrorView` (access actions → Files tab, others retry). Resume refreshes greeting, saved
  page and listing.
- UI (`HomeScreen.kt`, `HomeSections.kt`, previews in `HomeScreenPreviews.kt`: full, first launch, loading, empty,
  error; light/dark): logo tile + greeting + "Your documents", `ProUpgradeButton`, outlined Search `AppIconButton`;
  `ContinueReadingCard`; 4 `QuickActionTile`s; `SectionHeader` "Recent · See all" + `SettingsGroup(contentPadding =
  0.dp)` with `FileRow`s; popular tool chips; `CreateFab` → placeholder Create sheet (`AppBottomSheet` + `ActionListRow`s
  Scan a document / Images to PDF / Blank PDF); soft violet corner glow.
- Not wired yet (snackbar "This comes in a later update." / "Opening PDFs comes with the viewer…"): quick actions,
  tool chips, PRO, Search, Create options, Continue, row taps.
- `core:ui` additions: `text/FileDetailsText` (same output as Files' internal `FileDetailsFormatter`, which is left
  untouched) + strings `file_details`, `file_date_today/yesterday`; sizes `headerLogo`, `chipDot`, `homeGlow`.
  `feature:home` has 6 stroke icons from the canvas. BUILD_PLAN P5.4 "As built" note and kit list updated.
- **Differences from the canvas:** continue-reading card is hidden when nothing has been read (canvas always shows
  it); Recent rows have no ⋮ (the actions sheet lives in `feature:files` and features can't depend on each other) and
  show "size · date" without page count (as Files); tool chip dots use the tool-group colours (Sign emerald, Protect
  orange, Split purple, OCR sky, Rotate indigo) instead of the canvas' one-off dots; section gaps 24 dp (canvas 22) and
  side padding 16 dp (canvas 20, same as Files); logo glyph 18 dp (canvas 20); FAB opens a Create sheet instead of going
  straight to Scan (plan wins).
- **Follow-ups:** move the file actions sheet (+ rename/delete flow) to a shared place so Home rows can get ⋮; switch
  Files to `FileDetailsText` and drop its copy; popular tools from the tool registry once P7.1 exists. Nothing tried
  on a phone.

### 2026-12-03 — P5.2 File actions sheet + P5.3 Rename & Delete
- **Status:** build-verified by the owner in Android Studio (builds, app launches on a phone). Claude ran no Gradle
  command and made no commit (owner rule). The new flows themselves are still to be tried on the phone.
- Build fix 1 (detekt TooManyFunctions + LongMethod in `FilesScreen.kt`): settings page, permissions, share, print,
  consent launch and the Undo snackbar moved to new `FilesSystemActions.kt`; `FilesScreen` effect branches shortened.
- **P5.2:** ⋮ on every `FileRow`/`FileCard` opens `FileActionsSheet` (`AppBottomSheet` + `PdfThumbnail` header +
  `SheetQuickActions` + `ActionListRow`s; actions in `FileAction`). Share → `shareableUri` → system chooser (read grant
  + ClipData). Favourite toggles the Room table and keeps the sheet open (filled star / "Unfavourite"). Print →
  `PdfPrintAdapter` streams the PDF via new `FileRepository.copyTo` (spooler picks pages). Annotate, Fill & sign,
  Organize pages, Protect, Compress, Move to Vault (soft PRO tag), File info → "This comes in a later update." snackbar.
- **P5.3 rename:** kit `FileNameDialog` (new, `core:ui`, on the `AppDialog` card, which got an optional `content` slot
  and `confirmEnabled`; name selected on open, fixed ".pdf" suffix, hint = E06 text). VM validates with
  `FileNameValidator` (E06 inline + shake), checks duplicates against listed files in the same folder,
  case-insensitive (E07 inline + shake), unchanged name just closes. New `FileRepository.rename` →
  `core:data/DocumentEditor`: MediaStore `update(DISPLAY_NAME)` on 10+ (same URI), file rename + row update on 9,
  `DocumentsContract.renameDocument` for picker files (URI may change → `keepAccess`, favourite moved), `File` for
  `file://`. `NameTakenException` → E07; provider refusals → E05 (`WriteThrowableMapper`).
- **P5.3 delete:** `AppDialog` (destructive) → file hidden at once → "File deleted · Undo" snackbar (Indefinite; the VM
  ends it after 5 s with `HideUndo`) → only then `FileRepository.delete`. Failure restores the row + error snackbar.
  Deleting drops the persisted grant and the favourite. Undo-by-waiting works the same for every kind of file.
- **§9.2 (files the app doesn't own):** new `core:model/FileChange` (`Done` / `NeedsConsent(SystemConsent)`). On a
  `RecoverableSecurityException` the editor returns `createWriteRequest` / `createDeleteRequest` (11+) or the
  exception's own action (10); the screen launches it with `StartIntentSenderForResult` and the VM retries or (11+
  delete) treats it as done; declined → row restored / dialog re-enabled. With All files access and with picker
  grants no confirmation is needed, so this path is mostly Android 10 without legacy write access.
- **Android 9:** the access request now asks READ + WRITE (WRITE is needed to rename/delete there).
- Other: snackbars now launch in a screen scope so the Undo snackbar never blocks the effect collector; tokens
  `sheetThumbnailWidth/Height`; 12 stroke icons from the canvas (+ a printer icon); `feature:files` adds `core-ktx`;
  gallery "Overlays" section opens the file-name dialog; BUILD_PLAN kit list mentions `FileNameDialog`.
- **Differences from the canvas:** sheet header shows "size · date" (no page count, as P5.1); a Print row was added
  (plan asks for it); Delete dialog has no rose icon tile and uses the kit's text buttons (left-aligned title), and
  its body says the file is removed with a short Undo instead of "moves to Trash for 30 days" (no Trash until a later
  phase); Rename dialog uses the kit text buttons instead of the filled Cancel/gradient Rename pair; dialog is for one
  file (multi-select delete comes with `MultiSelect`).
- **Known limits / open:** a pending delete is dropped (file kept) if the Files ViewModel is destroyed inside the 5 s
  window; renaming a single picker-granted file whose provider changes its id may lose access after a restart
  (the provider's new grant isn't always persistable); nothing tried on a phone (share targets, print preview,
  rename/delete on 9 / 10 / 11+ and in scoped mode).

### 2026-12-03 — P5.1 Files screen
- New module `feature:files` (convention `paperloom.android.feature`, README). `FilesScreen` (Hilt VM, effects, resume
  re-check, snackbar) + stateless `FilesContent`; `FilesEmptyState.kt`; previews in `FilesScreenPreviews.kt` (list, grid,
  loading, favourites empty, access prompt; light/dark). NavHost `FilesRoute` → `FilesScreen()`.
- `FilesViewModel`: `FileRepository.listPdfs` + favourites flow + saved `libraryLayout`; load kinds Initial (skeleton) /
  Pull (indicator) / Silent (resume, after picking); a failed refresh keeps the old list and shows the error title in a
  snackbar; a failed first load shows `ErrorView` (Retry, or OpenAgain/OpenSettings → access request).
- `LibraryFilter` chips: All, Favourites (table), Scans (folder or name contains "scan"), Downloads (folder contains
  "download"), WhatsApp (folder contains "whatsapp") — heuristics on `FileEntry.folder`, no MediaStore flag exists.
- `FileDetailsFormatter`: "size · Today / Yesterday / 27 Nov / 27 Nov 2025" (locale order via `getBestDateTimePattern`).
  Summary "N PDFs · total size" (plural).
- Access (ADR-002): scoped mode with nothing chosen → "See all your PDFs" empty state (Allow access / Choose files);
  scoped with files → slim banner. Allow = system All files access page on 11+ (fallback: list page), READ permission on
  9–10. Choose = `OpenMultipleDocuments` (PDF) → `keepAccess` → reload.
- Thumbnails: `core:model/pdf/PdfThumbnailRequest` is the image model; `:app/thumbnail/PdfThumbnailFetcher` + Keyer are
  registered on Coil's singleton `ImageLoader` (`PaperloomApplication` implements `SingletonImageLoader.Factory`) and render
  page 1 via `PageRenderer` (its memory + disk caches). This is also how later features get thumbnails without `core:pdf`.
- Build: feature convention sets `failOnNoDiscoveredTests = false` (features have no tests under the owner rule; Gradle 9
  failed the empty test task). `feature/files/lint-baseline.xml` is empty (lint had auto-created it with 2 InlinedApi
  errors that were then fixed with `@RequiresApi`).
- Differences from the canvas (plan wins on behaviour): title bar has the list/grid toggle instead of Search and Sort
  (search/sort aren't in P5.1); rows show "size · date" without page count (counting pages = opening every PDF); no ⋮ yet
  (actions sheet is P5.2); empty state uses `EmptyView` with an icon, not the canvas' stacked-pages illustration; row tap
  shows "viewer comes next update" until Phase 6. `FolderRow` not used (the library is flat).
- Not done / open: not tried on a phone (access flows, thumbnails, 500-file scrolling); thumbnail opens a renderer session
  per file on first load (disk cache makes repeats cheap) — revisit if the first scroll is slow.
- Verified: `spotlessCheck detekt lint assembleDebug assembleRelease test` pass (after fixing detekt TooManyFunctions,
  TopLevelPropertyNaming, MaxLineLength, ktlint compose defaults-visibility, lint InlinedApi, empty test task).

### 2026-12-03 — Docs sync at end of day
- BUILD_PLAN rev 2.2: Phase 4K marked done with an "As built" component list; P5.1–P5.4, P7.2–P7.4, P13.2 and P15.8 now
  name their kit components (`*Kit:*`); the no-new-tests owner rule is noted under the Step DoD.
- CLAUDE.md: kit pointer under "Reuse first", the no-new-tests owner rule under Testing, and the Spotless override-map
  gotcha under Code quality.
- Still open for the owner: Inter + Space Grotesk font files, upload key + `keystore.properties` + 4 GitHub secrets,
  real-world test PDFs, Firebase project (crash reporting). Still open for Claude: 3D screenshot baselines on CI; try the
  app on a phone once Phase 5 screens exist.

### 2026-12-03 — P4K.5 Gallery & app shell (Phase 4K done)
- Visual check: rendered mock Home, Files, Tools and a tool/Settings screen from the kit in light and dark (a temporary
  Roborazzi capture, deleted afterwards — no test added) and compared them with canvas `Main`, `Files`, `Tools`,
  `Settings`, `Compress`, `HomeDark`. Bottom bar, chips, file/folder rows, sheet tiles, action rows, tool grid, settings
  rows, PRO badges and thumbnails match.
- Fixed from the check: `ToolScreenHeader` glow ended in a hard edge (radius 0.75 → 0.55 × width); file rows inside a card
  were indented twice (new `SettingsGroup(contentPadding = 0.dp)` for self-padded rows such as Home's Recent card);
  `AnimatedMeshGradient` washed out the hero (base colour no longer also a blob; blobs smaller, softer, further out — affects
  every mesh: hero, paywall, success); the hero's decorative page stays white in dark mode like `HomeDark`.
- Known small differences (accepted): `AppSwitch` rows inside a `SettingsGroup` are inset a little more than `SettingsRow`;
  hero mesh is still a touch brighter than the canvas; bottom bar is solid, not frosted; fonts are system fallback until
  Inter / Space Grotesk files are added.
- App shell uses `PaperloomBottomBar` (since P4K.2); gallery has three canvas sections (App chrome, Library pieces,
  Sheets/lists/tools). Nothing tried on a phone yet.

### 2026-12-03 — P4K.4 Sheets, lists & forms
- New in `core:ui/component`: `SheetQuickActions` + `SheetQuickAction` (pastel tone tiles, 72 dp), `ActionListRow` (muted
  icon, label, soft PRO tag, chevron), `SettingsGroup` (upper-case title + white bordered card) and `SettingsRow`
  (gradient icon square, title, value, chevron or custom trailing, divider), `SearchField` (rounded, search icon,
  placeholder doubles as TalkBack label, clear button, IME search), `ToolGridCard` + `ToolGridItem` (Tools hub section:
  coloured bar header, 4-column grid of tinted tiles with group ink and PRO tag), `ToolScreenHeader` (back row + actions,
  soft radial glow in the tool group's colours, `toolTitle`, hint), `SelectedFileCard` (thumbnail, name, details, big size
  value or "Change"). Merge's switch options = `SettingsGroup` + existing `AppSwitch` rows.
- Tokens: new `PaperloomTheme.tones` (`Tone` Indigo/Amber/Green/Rose → container + ink; dark tones are my own),
  `neutral` slate gradient, sizes `actionRowHeight` 50, `toolGlowHeight` 240, `selectedFileCardHeight` 76, text style
  `value` (display 18 bold). String `cd_clear_search`.
- `LocalPaperloomTones` added to the Compose-rules CompositionLocal allowlist — in `.editorconfig` **and** the Spotless
  override map in root `build.gradle.kts` (Spotless didn't pick up the `.editorconfig` change, same as the kdoc rule).
- Not built (left for the tool steps): dark hero header of `Protect`, amber warning card, per-tool gradient CTA (P7.4 will
  give `PrimaryButton`/`StickyBottomCta` a gradient parameter), Compress-style option cards (P9.1 restyles `OptionCard`).
- Gallery: "Sheets, lists & tools (canvas)" section. Not looked at on a phone yet.
- Check fixes: detekt LongMethod (`SettingsRow` split into helpers), MatchingDeclarationName (model classes to own files),
  MaxLineLength; ktlint compose multiple-emitters (helper wrapped in one Row).

### 2026-12-02 — P4K.3 Library pieces
- New in `core:ui/component`: `PdfThumbnail` (public; real Coil thumbnail over a drawn placeholder page — paper, pastel
  accent line picked from `tintKey`, grey lines — plus a red "PDF" tag hanging off the corner), `ProBadge` +
  `ProBadgeStyle` (Gradient / Soft) and `ProUpgradeButton` (gradient pill with crown), `QuickActionTile` (62 dp gradient
  square, coloured glow, label), `ContinueReadingCard` (172 dp hero on `AnimatedMeshGradient`, overline, title, "Page x of
  y", progress bar with TalkBack range info, white pill; decorative tilted pages), `FolderRow` (amber folder icon, name,
  count, chevron).
- Restyled to the canvas: `FileRow` (PdfThumbnail, semibold name, new `selectionMode` with a leading rounded check box —
  defaults to `selected`, so old callers still show selection; ⋮ hidden in selection mode; selected background removed),
  `FileCard` (PdfThumbnail, tile radius, subtle border), `ChipRow` (selected = solid ink via `inverseSurface`, pill shape,
  36 dp height). `PillBadge` uses the PRO gradient. The old internal `FileThumbnail` was replaced by `PdfThumbnail`.
- Tokens: `pagePaper`, `pageLine`, `pageTints` (colours); `folder` gradient; sizes `checkbox`, `folderIcon`, hero page
  78×104, hero progress 4, page line 3; row thumbnail 44×56 → 40×50 (canvas). Strings `badge_pro`, `badge_pdf`. Icons
  `ic_crown`, `ic_chevron_right`, `ic_folder`.
- Gallery: "Library pieces (canvas)" section. Not looked at on a phone yet.
- Check fixes: detekt MaxLineLength (KDoc rewrap), MatchingDeclarationName (`ProBadgeStyle` own file),
  TopLevelPropertyNaming (constant moved into an object).

### 2026-12-02 — P4K.2 App chrome
- `core:ui/component`: `PaperloomBottomBar` + `BottomBarItem` (4 tabs, brand-gradient pill fades in on the selected tab,
  white icon, `primaryStrong` label, hairline top border, `selectableGroup` + `Role.Tab`, debounced, press-scale,
  navigation-bar insets), `CreateFab` (60 dp, `brandVivid` gradient, violet glow, white plus), `ScreenTitleBar`
  (headlineLarge title as heading + trailing actions), `SectionHeader` (plain display "Recent" + "See all" link, or Tools-hub
  look with a vertical gradient bar), `AppIconButton(style = IconButtonStyle.Outlined)` (white rounded square + border;
  existing callers unchanged, default `Plain`).
- Icons traced from canvas strokes: `ic_nav_home/files/tools/settings`, `ic_add`, `ic_search`, `ic_sort` (the row chevron icon is deferred to
  P4K.4, when a component uses it — lint flags unused drawables).
- **App shell** now uses `PaperloomBottomBar` (`PaperloomApp`); `TopLevelDestination` gained `iconRes`. This pulls the
  bottom-bar part of P4K.5 forward.
- Gallery: new "App chrome (canvas)" section (`app/src/debug/.../CanvasKitDemos.kt`, one function per kit step).
- Not done: bar is solid `surface` (the canvas uses a translucent blur; Compose blur behind content isn't cheap — revisit
  in P14 if wanted). Not looked at on a phone yet.
- Check fixes: detekt MatchingDeclarationName (moved `IconButtonStyle` and `BottomBarItem` to their own files), lint
  UnusedResources (dropped the unused chevron icon).

### 2026-12-02 — P4K.1 Token check & tool groups
- Compared theme tokens with canvas `Main`, `Files`, `Tools`, `Settings`, `Paywall`, `Merge`, `HomeDark`. Brand colours, background,
  ink and muted already matched.
- **Colours** (`PaperloomColors`): new `outlineSubtle` (cards `#EEEEF4`), `divider` (`#F0F0F5`), `contentSubtle` (`#9A9AAE`,
  decorative only — below 3:1), `primaryStrong` (`#3730A3` / dark `#C7D2FE`, selected tab label), `heroBase` (`#1E1B4B`),
  `pdfBadge` (`#E5483B`), `proContainer`/`onProContainer`. `outline` `#E2E2EC` → `#E8E8F0` (controls). Dark palette moved to
  `HomeDark`: background `#0A0A12`, surface `#13131D`, surfaceVariant `#1E1E2C`, outline `#2A2A3C`, muted `#A3A3B8`.
  Selected filter chip = `inverseSurface`/`onInverseSurface` (ink in light, light in dark) — no new token.
- **Gradients**: `pro` (amber → coral), `brandVivid` (indigo → violet → coral: app mark, create button), `quickActions`
  (Scan, Images, Merge, Compress), `categoryTints` (pale tile + ink per tool group; dark tints are my own, the canvas has no
  dark Tools hub), section-bar `categories`, `GradientPair.vertical()`. Dark `brand` now stays saturated indigo → violet
  (canvas). `meshHero` = canvas hero: base `#1E1B4B` + indigo, coral, purple, sky.
- **ToolCategory** now matches the canvas groups: `Organize`, `MergeSplit`, `SecurityOptimize`, `CreateConvert`, `Edit`
  (was Organize/Optimize/Security/Convert/Edit/Create). Tool → group mapping for P7.1 is in its KDoc. `Edit` colours
  (emerald) are an assumption — the canvas has an Edit chip but no Edit section. Callers updated (ToolTile previews,
  ContentComponentsScreenshotTest, gallery).
- **Radii**: `iconButton` 14, `button` 18, `tile` 20, `card` 22, `hero` 26, `pill` (50 %). **Sizes**: `ctaHeight` 58,
  `quickActionTile` 62, `sheetActionTile` 72, `settingsIcon` 32, nav pill 56×30, `bottomBarHeight` 66, `fab` 60,
  `heroCardHeight` 172, `listRowHeight` 56, `chipHeight` 36, `searchFieldHeight` 50, section bar 6×16; tool icon 44 → 50,
  sheet handle 32×4 → 40×5. **Type**: headlines get the canvas letter-spacing, `headlineSmall` Medium → SemiBold; new
  `PaperloomTheme.textStyles` (`toolTitle`, `sectionTitle`, `overline`, `navLabel`, `badge`).
- Existing components pick up the new border/dark values automatically; their canvas restyle is P4K.2–P4K.4.
- Fonts are still the system fallback (owner TODO from P3.1: add Inter + Space Grotesk files).

### 2026-12-02 — Plan rev 2.1 (design canvas)
- Design canvas "PDF App — Premium UI Screens (v1)" (95 screens, 390×844) adopted as the visual source: BUILD_PLAN §1a has
  the link, how to read one screen (`project/<Name>.dc.html`) and what to take from it (not sample data or prototype links).
- Every step in Phases 5–13 and 15–18 now ends with `*Canvas:* ...`; checked by script: all 95 canvas screens assigned,
  no unknown names. `HomeDark` stays in P15.4 and is the dark reference for P5.4.
- New **Phase 4K — Canvas UI kit** (P4K.1–P4K.5) before Phase 5: the pieces the canvas repeats (bottom bar, FAB, title
  bar, section header, PDF thumbnail, file row, filter chips, quick-action tile, continue-reading card, PRO badge, sheet
  quick actions, action rows, settings rows, search field, tool grid). Extend existing `core:ui` components first.
- Step DoD gained "matches its canvas screens" and "light and dark look right".
- Noticed in the canvas: tool groups (Organize · Merge & Split · Security & Optimize · Create & Convert) differ from
  `ToolCategory` (6 values) → resolve in P4K.1.

### 2026-12-02 — Sessions 4B + 4C (P4.4 + P4.5 + P4.6)
- **P4.4 File layer** (ADR-002). `core:model/file`: `FileEntry` (redacted `toString`), `FileAccessMode`, `SaveTarget`
  (`Downloads(name)` / `Document(ref)`). `core:common/file/FileNameValidator` (E06; 255 UTF-8 bytes; adds `.pdf`) — reuse in P5.3 Rename.
  `core:domain/file/FileRepository`: `accessMode`, `listPdfs`, `describe`, `keepAccess` (→ Boolean, never fails),
  `keepFolderAccess`, `releaseAccess`, `checkAccess` (E01/E02 for PermissionLost recovery), `copyToLocal` (into a temp job, neutral
  name `source.pdf`), `saveCopy`, `shareableUri`.
  `core:data/file`: `AccessModeChecker` (API 30+ `isExternalStorageManager`, API 28–29 READ permission), `MediaStorePdfSource`
  (MIME or `%.pdf`, newest first, folder from RELATIVE_PATH / DATA on 28), `ScopedPdfSource` (persisted doc grants + BFS of tree
  grants, depth 6, max 5 000), `ContentMetadata`, `DownloadsWriter` (pending MediaStore row on 29+, `Download/Paperloom`;
  plain file + media scan on 28), `WriteThrowableMapper` (generic IOException → E05). Manifest (core:data): MANAGE_EXTERNAL_STORAGE
  (`tools:ignore="ScopedStorage"`), READ_EXTERNAL_STORAGE ≤29, WRITE_EXTERNAL_STORAGE ≤28, FileProvider
  `${applicationId}.fileprovider` with `file_paths.xml` (temp jobs, `files/outputs/`, API 28 Downloads/Paperloom).
  App manifest: `requestLegacyExternalStorage="true"` (Android 10).
- **P4.5 Persistence.** Room `PaperloomDatabase` v1 (`paperloom.db`; tables recent_files, favorites, reading_positions,
  signatures, tool_history); schema `core/data/schemas/.../1.json` committed; `MIGRATIONS` empty, no destructive fallback.
  Contracts in `core:domain/library` (Recent files, Favourites, Reading position, Signature index, Tool history) +
  `settings/SettingsRepository`; models in `core:model/library` + `settings/AppSettings` (theme, save location, layout,
  keep screen on, onboarding done, files-access prompt shown). Writes → `AppResult` (E03 disk full / E05), flows fall back to
  empty values on DB errors (`DbCalls.kt`). DataStore `settings.preferences_pb`, enums stored by name, corrupt file → defaults.
  `core:common/time/TimeSource` (bound to `SystemTimeSource` in `DataModule`).
- **P4.6 PageOps.** `core:model/pages`: `PageOp` (Rotate, Delete, Move, Duplicate, InsertBlank, InsertFrom, Keep, Reverse;
  0-based positions), `PagePlan`/`PlannedPage`/`PageSource`, `PageOpsResult`. `core:domain/pages/PagePlanner` (pure; validation
  → E43; undo = re-plan without the last op). `PageOpsRepository.write(doc, password, plan, output)` implemented by
  `core:pdf/pages/PdfBoxPageOpsRepository` + `PageTreeRebuilder`: rebuilds the page tree **in place** (keeps metadata/outline/
  form), materialises inherited MediaBox/CropBox/Rotate/Resources, shallow-copies duplicates and imported pages (non-widget
  annotations cloned, widgets dropped), refuses E25 if assembly isn't permitted and E41 if the page count changed since planning.
  Encrypted input → output re-protected with the typed password, same permissions, AES-256, random owner password.
- **Not done / open:**
  - No tests (owner rule) → Phase 4 "Done when" (every corpus file → page count or error; recents survive restart) is unverified.
  - No fakes in `core:testing` for the new contracts (P2.4 standard); add when a ViewModel needs them.
  - Nothing tried on a device: All files access listing, scoped listing, saving to Downloads (API 28 needs a runtime
    WRITE permission request from the UI), FileProvider sharing, PageOps output in Chrome/another reader.
  - PageOps limits (documented in `PageTreeRebuilder`): outline/destinations to deleted pages keep those objects; `/PageLabels`
    not renumbered; copied pages lose form widgets.
  - Rename/delete of files the app doesn't own (createWriteRequest/createDeleteRequest) is P5.3, not here.
  - The renderer still uses its own PdfBox-copy fallback for non-seekable URIs; switching it to `FileRepository.copyToLocal`
    is left for Phase 6 (core:pdf would need the FileRepository binding).
- Fixes during the check: detekt StringShouldBeRawString, ThrowsCount, CyclomaticComplexMethod, LoopWithTooManyJumpStatements,
  ReturnCount, ForEachOnRange; a ktlint/detekt naming clash on a top-level const (moved into `DbLog`). No baseline entries added.

### 2026-12-02 — Session 4A (P4.1 + P4.2 + P4.3)
- `core:model`: `PdfDocumentRef` (URI string, `toString` redacted), `PdfDocumentInfo` + `PdfPermissions`, `PageSize`, `TempJob`.
- `core:domain`: `PdfRepository.inspect(ref, password)`, `TempFileManager` (createJob / endJob / cleanStaleFiles / freeSpaceIfLow).
- `core:pdf`: `PdfEngine.initialize` (PdfBox resources, called in `PaperloomApplication.onCreate`); `pdfCatching {}` +
  `PdfThrowableMapper` (InvalidPassword → E21 without / E22 with password; IOException/RuntimeException whose top frame
  is in `com.tom_roush.` → E20; else `DefaultThrowableMapper`); `PdfBoxDocumentLoader` (header sniff in first 1024 bytes:
  empty → E20, no `%PDF-` → E10; load from File or stream; zero pages → E20 unless the trailer has a real `/Root → /Pages
  /Kids` tree → E27 — checked *before* touching the catalog, because PdfBox creates an empty catalog on first access);
  `PdfMemory.light` (mixed 8 MB) / `heavy` (`setupTempFileOnly`), scratch always in a temp job folder;
  `PdfBoxRepository`; `PlatformPageRenderer` + `PlatformRenderSession` (mutex, one page at a time, white background,
  memory cache, thumbnails via disk cache; if `PdfRenderer` refuses a file — encrypted or unreadable — PdfBox decrypts/
  repairs it into a temp job, deleted on close); `RenderSizeCalculator` (aspect fit, 4096² pixel cap);
  `BitmapMemoryCache` (1/8 heap, 1/16 low-RAM, 4–96 MB; `onTrimMemory`); `ThumbnailDiskCache` (SHA-256 file names,
  JPEG, 50 MB LRU); `CacheTempFileManager` (`<cacheDir>/paperloom-temp/job-<uuid>`; any folder no live job owns is
  stale; low storage < 256 MB purges stale jobs + thumbnails; checked on start and before each job); `di/PdfModule`.
- `:app`: `@ApplicationScope` CoroutineScope (SupervisorJob + default); Application runs stale cleanup + low-storage
  check in the background on start and forwards `onTrimMemory` to the bitmap cache.
- `core:testing/fake`: `FakePdfRepository`, `FakeTempFileManager`. No fake for `PageRenderer` (it's in `core:pdf`;
  core:testing must not depend on it).
- **Tests:** none added — owner asked mid-session to stop writing tests (this and later phases). So the Phase 4
  "Done when" (every corpus file → page count or error code) is **not verified by a test**; the logic was written
  against the corpus expectations in `CorpusFile`. Real `PdfRenderer` rendering has not been run (Robolectric has no
  shadow; no instrumented run). Try it on a phone when the viewer exists.
- Notes for later: `PageRenderer` returns `Bitmap`, so features (ADR-005) can't reach it yet — decide the bridge in
  Phase 6. Non-seekable content URIs fall back to the PdfBox-copy path; P4.4 should copy such URIs to cache instead.
- Verified so far: `:app:compileDebugKotlin` passed (incl. Hilt/KSP) before the lint/detekt fixes. One full check
  ran and failed only on: detekt `ReturnCount` (ThumbnailDiskCache.get, PdfBoxDocumentLoader.hasPageTree,
  PlatformPageRenderer.openViaPdfBoxCopy, PlatformRenderSession.renderThumbnail) and lint `UseKtx`
  (`Uri.parse` → `toUri`, `Bitmap.createBitmap` → `createBitmap`). All were fixed in code (refactors + `core-ktx`
  dependency in core:pdf), but the session stopped before re-checking.
- **Done 2026-12-02:** `spotlessApply` changed nothing; full check `spotlessCheck detekt lint assembleDebug assembleRelease test` → BUILD SUCCESSFUL (4m 14s). The pending items below are closed.
- **Pending (closed):**
  1. `./gradlew spotlessApply`, then `spotlessCheck detekt lint assembleDebug assembleRelease test`; fix anything left.
     Most likely spots: `PlatformPageRenderer.openViaPdfBoxCopy/openCopy` (just refactored) and spotless formatting.
  2. If green: change "Last done" above to build-verified, tick nothing else (Phase 4 checklist is already ticked).
  3. Commit the fixes and push. (3B, 3C and 4A were pushed on 2026-12-02 before the check was green, so CI on
     that push is expected to fail on the detekt/lint items until step 1 is done.)
- **Where I stopped exactly:** the last command (re-run of `spotlessApply :core:pdf:detekt :core:pdf:lintDebug
  :app:compileDebugKotlin` after restoring the `android.net.Uri` import in `DocumentSourceResolver.kt`) was
  interrupted, so it's unknown whether those three pass. Start with step 1.

### 2026-12-02 — Session 3C (P3.4 + P3.5)
- `core:ui/component`: ToolTile (category gradient icon, optional PRO badge), FileRow (thumbnail via Coil or document-icon
  placeholder, details line, selected state, overflow button), FileCard (grid variant), OptionCard (radio-style, `selected`
  semantics, badge), EmptyView, ErrorView (renders a `UiMessage`: title as polite live-region heading, body, "Code Exx",
  primary/secondary actions as buttons; crossfades on change, shakes on `shakeTrigger`). Shared internals in `ContentParts.kt`.
- `core:ui/error/ErrorSamples`: one sample `AppError` per `ErrorCode`, in catalogue order (gallery + tests).
- `AppBottomSheet`: `sheetState` parameter removed (created inside) so callers don't need the experimental opt-in.
- `:app` debug only: `debug/ComponentGalleryScreen` + `GalleryDemos` (every component, with live state) and an error demo
  (every `AppError` through `ErrorView`); `DebugMenuEntries` + `debugDestinations` in `app/src/debug`, empty twins in
  `app/src/release`. Entry point: "Component gallery" button on the Settings placeholder (debug builds only).
- Tests: ContentComponentsScreenshotTest, ErrorViewScreenshotTest, ErrorViewTest (samples cover every code, buttons report
  their actions). `UiMessageScreenshotTest` replaced by the ErrorView tests.
- Verified: full check `spotlessCheck detekt lint assembleDebug assembleRelease test` passed. Screenshots recorded locally
  with `recordRoborazziDebug` and spot-checked (ErrorView dark, SegmentedControl dark at 200 %: "Medium" ellipsizes).
- **Open:** record baselines on CI (change `.github/workflows/ci.yml` to record/verify on Linux and un-ignore
  `**/src/test/screenshots/`). Gallery not yet tried on a real phone.

### 2026-12-02 — Session 3B (P3.2 + P3.3)
- `core:ui/component`: AppTopBar, PrimaryButton (brand gradient, loading keeps width + "Loading" state, disabled), SecondaryButton,
  AppTextButton, AppIconButton (48 dp, required content description), AppSwitch (whole row toggles), ChipRow, SegmentedControl,
  SliderWithValue, PasswordField (eye toggle, shake, no autocorrect), PageRangeField (display only; error comes from the VM),
  AppBottomSheet, AppDialog (texts or `UiMessage`), AppSnackbarHost, StickyBottomCta (disabled-reason line), ProgressRing
  (gradient arc; static arc when animations are off), SkeletonBox/SkeletonLoader. Shared internals in `ComponentDefaults.kt`.
  All clickables use debouncedClickable/rememberDebouncedOnClick; buttons/chips use pressScale.
- `core:common/pagerange/PageRangeParser`: "1-3, 7" → sorted pages, or `AppError.InvalidRange` (E43). Unit-tested.
- Theme: `PaperloomSizes` (`PaperloomTheme.sizes`); `inverseSurface/onInverseSurface/inversePrimary` colours (snackbars).
- Icons: Material vector drawables in core:ui `res/drawable` (no icons library dependency).
- detekt.yml: `PreviewLightDark` added to MagicNumber / UnusedPrivateFunction `ignoreAnnotated` (same intent as `Preview`).
- Tests: Basic/FeedbackComponentsScreenshotTest (sheet/dialog/snackbar captured via their internal content composables,
  since Robolectric doesn't capture popup windows), BasicComponentsBehaviorTest, PageRangeParserTest.
- Verified: full check passed except one detekt ReturnCount finding in PageRangeParser; fixed and re-ran
  `spotlessApply :core:common:detekt :core:common:test` (pass). The full check wasn't re-run after that fix.
- 3C drafts were parked outside the repo during this check; they landed in Session 3C.

### 2026-12-02 — Session 3A (P3.1 + P3.1b)
- `core:ui/theme`: `PaperloomColors` (light/dark, + `onGradient` = white on gradients in both themes), `PaperloomGradients`
  (brand, indigo, accent, 6 `ToolCategory` gradients — check vs canvas in Phase 7, `meshHero`), `PaperloomSpacing/Radii/Elevation`,
  `PaperloomTypography` + `PaperloomFonts`, `PaperloomMotion` (120/240/400 ms, shimmer 1.2 s, ambient 12 s, `PRESSED_SCALE`,
  `Reduced` = all 0), `PaperloomTheme` (+ accessor object; reduce motion read from ANIMATOR_DURATION_SCALE; dynamic colour off).
- `core:ui/motion`: `ClickDebouncer` (500 ms), `rememberDebouncedOnClick`, `Modifier.debouncedClickable` (composed, suppression
  explained), `Modifier.pressScale` / `shake(trigger)` / `shimmer()` (Modifier.Node, no recomposition), `AnimatedMeshGradient`
  (one drawBehind pass; static if reduced/low-RAM/animate=false), `PaperloomTransitions` (screen slide, tab fade),
  `PaperloomCrossfade`, `AnimatedCounter`. Previews use Compose's `@PreviewLightDark`.
- `:app`: template theme deleted; MainActivity uses `PaperloomTheme`; NavHost uses tab crossfade.
- Tests: ClickDebouncerTest, DebouncedClickableTest (Robolectric double-tap → 1 click), ThemeScreenshotTest (checked visually).
- **Owner TODO (fonts):** Inter + Space Grotesk (OFL) files aren't in `core/ui/src/main/res/font/` yet; typography uses system
  sans until then. Downloading them needs your OK (or add them yourself), then edit `PaperloomFonts.kt`.
- Gotchas: Detekt here wants PascalCase for *top-level* consts and file name = single class → keep consts inside objects/companions;
  ktlint compose rule: multi-preview annotations must start with "Preview"; lint `SuspiciousCompositionLocalModifierRead` →
  read CompositionLocals in draw/measure, not `onAttach`.
- Verified: `spotlessCheck detekt lint assembleDebug assembleRelease test` pass.

### 2026-12-02 — Session 2B (P2.4 + P2.5)
- Catalog: Robolectric 4.18.1, Roborazzi 1.80.0 (+ plugin), androidx.test core-ktx 1.7.0.
- New convention `paperloom.android.screenshot` (Roborazzi plugin, native graphics, Android resources in unit tests,
  adds core:testing + Robolectric/Roborazzi to tests). Applied by `core:ui`; the feature plugin applies it too.
- `core:testing` (now Compose-enabled): `screenshot/captureVariants(name) { }` → light/dark × font 1.0/2.0;
  `fake/RecordingLogger`; `robolectric.properties` pins **SDK 36** for every module's tests; README documents usage.
- First screenshot test `core:ui/UiMessageScreenshotTest` (recorded locally and checked: dark + 200% font render correctly).
  **Baselines are git-ignored** (`**/src/test/screenshots/`) until P3.5 records them on CI (Windows vs Linux pixels differ);
  plain `test` renders without comparing.
- Golden corpus: 14 generated files in `core/testing/src/main/resources/corpus/` (~240 KB): simple text, 300 pages, scanned
  image-only, rotated, cropped, mixed sizes, AcroForm, XFA, AES-256, RC4-128, owner-restricted, corrupt, zero bytes, not-a-PDF.
  Catalogue `CorpusFile` (+ `Corpus` constants, password "paperloom"); `CorpusTest` checks every file; generator
  `GenerateCorpusTest` runs only with `PAPERLOOM_GENERATE_CORPUS=1`. PdfBox is `testImplementation` in core:testing.
- **Important for P4.1:** PdfBox-Android's lenient parser opens files cut short and even "header + garbage" as a document
  with 0 pages instead of throwing. The repository must map a 0-page result to E20 Corrupt (or E27 if structurally valid).
- **Owner TODO:** real-world samples (WhatsApp-forwarded, government form, Hindi text) need files you're allowed to share.
  Add them to the corpus folder + `CorpusFile`, or keep them local and untracked if they can't be shared.
- Lint: Bouncy Castle `TrustAllX509TrustManager` (via PdfBox) appeared when PdfBox was on core:testing's main classpath;
  fixed by test scope, no baseline change.
- Verified: `spotlessCheck detekt lint assembleDebug assembleRelease test` pass.

### 2026-12-02 — Session 2A (P2.1 + P2.2 + P2.3)
- `core:common`: `AppResult` (+ map/flatMap/fold/onSuccess/onFailure), `DispatcherProvider` + `DefaultDispatcherProvider`,
  `UiText` (Resource/Plural/Raw/FileSize), `ErrorCode` (all ADR-006 codes), sealed `AppError` (one subtype per code),
  `ThrowableMapper` + `DefaultThrowableMapper` (FNF, Security, OOM, ENOSPC, IO), `runCatchingApp {}` (rethrows cancellation).
- `core:ui`: `strings_errors.xml` (all titles/bodies/actions), `UiMessage` + `UiAction`, `AppError.toUiMessage()` (exhaustive),
  `UiText.asString()`, `BaseViewModel<State, Event, Effect>` (StateFlow + Channel effects), `CollectEffects` (STARTED-aware).
- `core:testing`: `MainDispatcherRule`, `TestDispatcherProvider`.
- `:app`: `di/CoroutinesModule`; `navigation/` typed routes (Home/Files/Tools/Settings), `TopLevelDestination`, `PaperloomNavHost`
  (tab save/restore rules), `PaperloomApp` (plain M3 bottom bar, labels only). Template greeting removed from MainActivity.
- Tests: AppResultTest, ErrorMappingTest, ErrorMessageMapperTest (every code covered), BaseViewModelTest.
- For P4.1: add `pdfCatching {}` in core:pdf = `runCatchingApp(mapper = PdfBox mapping ?: DefaultThrowableMapper)`.
- Gotcha: lint `TypographyDashes` wanted an en dash in "1-3, 7"; kept the hyphen (what users type) with `tools:ignore`.
- Verified: `spotlessCheck detekt lint assembleDebug assembleRelease test` pass.

### 2026-12-02 — P1.6 + P1.7 Debug safety nets & logging
- `core:common/logging`: `Logger` interface (lazy message lambdas, `LogLevel`), `NoOpLogger`, `LogRedactor`
  (URIs, absolute paths, media/PDF file names, e-mails) + 7 unit tests.
- `:app`: `TimberLogger` (bound by `di/LoggingModule`), `ReleaseTree` (WARN+ only, redacted; extends `DebugTree` so no
  `android.util.Log` import). `PaperloomApplication` plants DebugTree/ReleaseTree and enables StrictMode (penaltyLog) in debug.
  `buildConfig = true` in app. LeakCanary needs no code.
- Deferred: component-gallery debug menu entry → P3.5 (gallery doesn't exist yet). Crash-reporting hook in `ReleaseTree` → when Firebase exists.
- Gotchas: our package `com.paperloom.pdf` looks like a "*.pdf" file name — redactor uses `(?!\.?\w)` so stack frames survive;
  Timber lint `TimberExceptionLogging` flags `d/i/w/e(throwable, msg)` in adapters → use `Timber.log(priority, t, msg)`.
- Verified: `spotlessCheck detekt lint assembleDebug assembleRelease test` pass.

### 2026-12-02 — P1.5 CI
- `.github/workflows/ci.yml`: on push to main, every PR, and manual run. ubuntu-latest, JDK 25 (matches
  `gradle-daemon-jvm.properties`), `gradle/actions/setup-gradle@v6` caching (PRs read-only).
  Steps: `spotlessCheck detekt lint` → `assembleDebug assembleRelease` → `test`. Reports uploaded on failure (14 days);
  debug APK uploaded on main (7 days). Concurrency cancels superseded runs; `permissions: contents: read`.
- Release signing on CI: optional secrets `PAPERLOOM_KEYSTORE_BASE64`, `PAPERLOOM_KEYSTORE_PASSWORD`, `PAPERLOOM_KEY_ALIAS`,
  `PAPERLOOM_KEY_PASSWORD`. Keystore decoded to `$RUNNER_TEMP`; without secrets the debug-key fallback from P1.3 is used.
  **Owner TODO (when the upload key exists):** add those 4 secrets in GitHub → Settings → Secrets and variables → Actions
  (`base64 -w0 keystore/paperloom-upload.jks` gives the first one).
- Added `.gitattributes` (`* text=auto eol=lf`, `.bat` CRLF, binaries untouched). Reason: on this laptop `core.autocrlf=true`
  checked files out as CRLF and `spotlessCheck` failed on files with no real change. Line endings renormalized
  (only `.idea/*`, `gradle-wrapper.properties`, `gradlew.bat` changed in git).
- Pulled P1.3/P1.4 from the home laptop first; synced the build-after-every-step rule.

### 2026-12-01 — P1.4 Code quality
- **Spotless 8.12.0 + ktlint 1.8.0** (android_studio style, max line 120) + Compose rules 0.6.10, applied once in the root
  `build.gradle.kts` for all `*.kt` / `*.gradle.kts` incl. `build-logic`. Rules in `.editorconfig`.
  ktlint's `kdoc` rule is **off** (it rejects the file-header KDoc CLAUDE.md requires).
  `spotlessApply` reformatted the template theme files, MainActivity (preview now private), example tests (no wildcard imports).
- **Detekt 2.0.0-alpha.7** (`dev.detekt`; 1.23.x can't read Kotlin 2.4) on every module via `configureDetekt()` in
  `build-logic/.../CodeQuality.kt`. Config `config/detekt/detekt.yml` = defaults + Compose exceptions +
  ADR-007 bans (`ForbiddenImport android.util.Log` — verified it fails the build; `ForbiddenMethodCall` for Log/println under type-resolution tasks).
  Zero findings today, so no `detekt-baseline.xml` yet (`./gradlew detektBaseline` creates them).
- **Android Lint** via `configureAndroidLint()`: `warningsAsErrors`, `abortOnError`, per-module `lint-baseline.xml`,
  version-freshness checks off; app has `checkDependencies = true` and `LogNotTimber` as error.
  App baseline: 7 × UnusedResources + 1 × RedundantLabel (template leftovers, go away in P3). Library baselines are empty.
- Fixed a P1.3 regression: `ExampleInstrumentedTest` asserted package `com.paperloom.pdf`, but debug is now `.debug` — asserts the prefix.
- Commands: `./gradlew spotlessApply` (format) · `spotlessCheck detekt lint` (checks CI will run in P1.5) · `updateLintBaseline` / `detektBaseline`.
- Note: while generating baselines, lint printed `TrustAllX509TrustManager` for Bouncy Castle 1.72 (pulled in by PdfBox-Android); it doesn't fail `lint`. Revisit in P14 hardening.

### 2026-12-01 — P1.3 Build variants
- `debug`: `applicationIdSuffix = ".debug"`, `versionNameSuffix = "-debug"`, label "Paperloom Debug" via `app/src/debug/res/values/strings.xml`.
- `release`: R8 via AGP 9 `optimization {}` (unchanged scope); new `app/src/main/keepRules/pdfbox.keep` (keep `com.tom_roush.**`, `-dontwarn com.gemalto.jp2.*`).
- Signing: `app/build.gradle.kts` reads `keystore.properties` (root, git-ignored; template `keystore.properties.example`),
  else env vars `PAPERLOOM_KEYSTORE_FILE / _KEYSTORE_PASSWORD / _KEY_ALIAS / _KEY_PASSWORD` (for CI in P1.5).
  If neither is present, release is signed with the **debug key** (installable for smoke tests, rejected by Play) and Gradle prints a warning.
- `.gitignore`: `keystore.properties`, `*.jks`, `*.keystore`, `/keystore/`.
- **Owner TODO:** create the upload key (`keytool -genkeypair -v -keystore keystore/paperloom-upload.jks -alias paperloom-upload -keyalg RSA -keysize 4096 -validity 10000`), fill `keystore.properties`, back the key up outside the repo.
- **Verified 2026-12-01** (also verifies P1.2): `assembleDebug assembleRelease test` → BUILD SUCCESSFUL, configuration cache stored.
  Debug APK = `com.paperloom.pdf.debug` / `1.0-debug`; release APK signed (debug-key fallback) as `com.paperloom.pdf`.
- `gradlew` was missing its executable bit (would break CI in P1.5) — fixed.
- Harmless warning: "Failed to collect Compose stack trace mapping" for oss-licenses classes during release; Google-side, no action.
- Owner rule changed: Claude now builds + tests after every step (CLAUDE.md → Testing).

### 2026-12-01 — P1.2 Dependencies
- Version catalog rewritten with grouped sections; Kotlin 2.2.10 → **2.4.21** (current stable, so newer libraries' metadata is readable); KSP 2.3.14.
- Added: Hilt 2.60.1 (+ androidx.hilt 1.4.0), Navigation Compose 2.10.2 + kotlinx-serialization, coroutines 1.11.0,
  Room 2.8.5, DataStore 1.3.0, WorkManager 2.12.0, Coil 3.6.3, PdfBox-Android 2.0.27.0, Timber 5.0.1, LeakCanary 2.14 (debug),
  oss-licenses plugin 0.13.0 + library.
- New convention plugins: `paperloom.hilt` (KSP + Hilt, Android modules only) and `paperloom.android.room` (KSP + Room, schemas in `schemas/`).
  `paperloom.android.feature` now also applies Hilt, serialization, navigation and lifecycle-compose.
- Module wiring: common→coroutines (api); ui→Coil; data→Hilt, Room, DataStore; pdf→Hilt, PdfBox; work→Hilt, WorkManager, hilt-work;
  billing/analytics→Hilt; testing→coroutines-test; app→Hilt, navigation, Timber, oss-licenses, LeakCanary.
- `PaperloomApplication` (@HiltAndroidApp) registered in the manifest; `MainActivity` is @AndroidEntryPoint.
- **Deferred:** ML Kit is in the catalog only — attached to modules in P10.3 (scanner) and P15.1 (OCR).
  Crash reporting (Crashlytics) needs a Firebase project + `google-services.json` from the owner; add when available.
- Owner rule from now on: Claude doesn't run builds after a step (see CLAUDE.md → Testing).
- If the build fails, likely suspects: KSP 2.3.14 with AGP 9 built-in Kotlin, oss-licenses plugin with AGP 9, R8 missing-class warnings from PdfBox.

### 2026-12-01 — P1.1 Project & modules
- `build-logic/` included build with convention plugins: `paperloom.android.application`,
  `.android.application.compose`, `.android.library`, `.android.library.compose`,
  `.android.feature`, `.jvm.library`. Constants in `ProjectConfig.kt` (compile/target 37, min 28, Java 17).
- 10 empty core modules (ADR-005), each with a documented `build.gradle.kts` and `README.md`.
  Pure Kotlin: `core:common`, `core:model`, `core:domain`. Android: `ui`, `data`, `pdf`, `work`, `billing`, `analytics`, `testing`.
- `app` now uses the convention plugins and depends on all core modules; JVM target moved 11 → 17.
- Typesafe project accessors on (`projects.core.domain`); root project renamed to `Paperloom` (accessors reject spaces).
- Added a "Code documentation" section to `CLAUDE.md` (file headers, KDoc, comments on complex logic, module READMEs).
- Verified: `assembleDebug`, `assembleRelease` (R8, unsigned until P1.3) and `test` all pass.
- Gotcha: catalog plugin aliases where one name is a prefix of another (`...application` and `...application.compose`)
  can't be read with `.get()` inside build-logic; plugin ids are written as strings there.

### 2026-12-01 — Phase 0
- Added `docs/BUILD_PLAN.md` (rev 2), ADR-001…009, `CLAUDE.md`, this file.
- Project state: Android Studio template only (single `app` module, default theme). No feature code yet.
- Notes for Phase 1: move JVM target 11 → 17 (ADR-003); add `.debug` suffix; create modules from ADR-005.
