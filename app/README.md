# :app

The application module: the single `MainActivity`, `PaperloomApplication` (Hilt, PdfBox init, `HiltWorkerFactory`),
and the wiring that joins the feature modules together. Added 2026-12-04 (docs sync); the module itself exists since
P1.1.

- **Type:** Android application (`com.paperloom.pdf`; debug adds `.debug`)
- **May depend on:** every `core:*` module and every `feature:*` module (it is the only module allowed to see them
  all, ADR-005); `core:testing` for tests only.
- **Used by:** nothing (top of the module graph).
- **What lives here:**
  - `navigation/`: `PaperloomApp`, `PaperloomNavHost` (every feature's destinations, the shared NavHost transitions,
    tool routing by `ToolId`: picker vs a tool's own configure screen, `minFiles = 0` tools skip the picker),
    `TopLevelDestination` (bottom bar tabs).
  - `intent/`: `ExternalOpenParser` + `ExternalOpenViewModel` (open a PDF from `ACTION_VIEW` / `ACTION_SEND`, P6.2).
  - `thumbnail/`: Coil fetchers `PdfThumbnailFetcher` and `PdfPageFetcher` (render `PdfThumbnailRequest` /
    `PdfPageRequest` from `core:model`).
  - `logging/`: `TimberLogger` (the `Logger` implementation) and `ReleaseTree` (redaction in release, ADR-007).
  - `di/`: application scope, coroutines and logging Hilt modules.
  - R8 keep rules for PdfBox in `src/main/keepRules/pdfbox.keep`.
- **New feature module:** add it to `settings.gradle.kts` and this module's `build.gradle.kts`, then wire its
  destinations in `PaperloomNavHost`; the owner runs Gradle sync before building.
- **Status:** wiring for Phases 0–10 built, build-verified and run on the owner's phone 2026-12-04.
- **P11.3 (2026-12-04, not build-verified):** new module `:feature:annotate` in `settings.gradle.kts` and
  `build.gradle.kts`; `annotateScreen(...)` destination; opened from the viewer's dock (`viewerScreen(onAnnotate)`),
  the Files sheet (`FilesScreen(onOpenAnnotate)`) and the Tools hub (`openConfigure` sends Annotate's picked file to
  `navigateToAnnotate` and removes the picker). **Gradle sync needed.**
- **P11.4 (2026-12-05, not build-verified):** debug gallery only — `TextEntryDemo` (kit `TextEntryDialog`) in
  `CanvasKitDemos.kt`, listed in `ComponentGalleryScreen`. No navigation change.
- **P12.1 (2026-12-05, not build-verified):** new module `:feature:sign` in `settings.gradle.kts` and
  `app/build.gradle.kts`; `signScreen` destination; Fill & Sign opens `navigateToSign()` from `openTool` (Tools hub,
  Home) and `openConfigure` (Result's "Continue with") without a file until P12.2. **Gradle sync needed.**
- **P12.2 (2026-12-05, not build-verified):** Fill & Sign goes through the file picker (`openTool` no longer special-
  cases it) and `openConfigure` opens `navigateToSign(file)` after `popToolFlow()`, like Annotate (Result's "Continue
  with" too); the Files sheet's "Fill & sign" row (`onOpenFillSign`) and the viewer's Sign button (`onSign`, with the
  password handle) open it as well. No new module: no Gradle sync.
- **P12.3 (2026-12-05, not build-verified):** Form fill (`ToolId.FormFill`, now `Built`) goes through the file picker
  and `openConfigure` opens `navigateToFormFill(file)` after `popToolFlow()`; `formFillScreen(...)` destination added
  (`feature:sign`). No new module: no Gradle sync.
- **P12.4 (2026-12-05, not build-verified):** Watermark (`ToolId.Watermark`, now `Built`) goes through the file picker;
  `openConfigure` already reaches it through `navigateToSecurityTool`; `watermarkScreen(...)` destination added in
  `securityToolDestinations` (`feature:tools-security`). No new module: no Gradle sync.
- **Phase 12 (P12.5, 2026-12-06, not build-verified):** Registers the Page Numbers configure destination with the existing picker, Processing and Result navigation.
- **Phase 13 (P13.1, 2026-12-06, not build-verified):** Native splash and `firstrun/` gate the navigation shell using saved onboarding flags and the Files access rationale.
- **Phase 13 (P13.2, 2026-12-06, not build-verified):** Settings applies saved appearance to the activity, changes the new-copy default, and manages preview caches. It preserves the debug gallery and opens the About placeholder.
- **Phase 13 (P13.3, 2026-12-06, not build-verified):** About shows build metadata and opens bundled policy, terms and PdfBox-Android notices, upstream links and the generated OSS licenses viewer.
- **Phase 13 (P13.4, 2026-12-06, not build-verified):** The activity refreshes the Play entitlement when foregrounded.
  Play Billing 9.1.0 requires Gradle sync. The paywall and its purchase and restore controls are in P13.5.

### Play Console billing configuration

Set these Gradle properties in your developer or CI Gradle configuration. The values must match the catalog for
the installed package. The debug variant uses `com.paperloom.pdf.debug`.

| Property | Default | Play Console value |
|---|---|---|
| `paperloomPlaySubscriptionId` | `paperloom_pro` | Subscription product ID |
| `paperloomPlayMonthlyBasePlanId` | `monthly` | Auto-renewing monthly base plan ID |
| `paperloomPlayYearlyBasePlanId` | `yearly` | Auto-renewing yearly base plan ID |
| `paperloomPlayYearlyTrialOfferId` | `7-day-trial` | Yearly offer ID with one seven-day free phase before annual renewal |
| `paperloomPlayLifetimeId` | `paperloom_pro_lifetime` | One-time product ID with one regular buy option |
| `paperloomPlayLicensingPublicKey` | Empty | Base64 RSA app licensing public key from Play Console |

The defaults are suggested identifiers. An empty or invalid licensing key leaves billing unavailable. A Play test
build needs the matching application ID, an active catalog and a configured license tester. The key is public
verification material. Play handles payment, and Paperloom verifies receipts on the device. A successful query
without an active purchase clears the local entitlement after Play applies the revocation.
- **Phase 13 (P13.5, 2026-12-06, not build-verified):** Home PRO and Settings open the Play paywall. Registry Pro gating, the locked sheet and the success destination preserve tool context. Test checkout on a configured Play build.
- **Phase 13 (P13.6, 2026-12-06, not build-verified):** Home native ads and the Result exit interstitial
  are gated by UMP and entitlement. A configured release needs both AdMob and Play.

### AdMob configuration

Debug uses Google's sample ad units. Set `paperloomAdMobTestAds=false` to disable the debug ad path.
The debug Home banner uses Google's banner sample by default; release uses its own ID and the Home banner switch in Firebase.

| Gradle property | Purpose |
|---|---|
| `paperloomAdMobAppId` | AdMob application ID. Set it on debug too when testing a UMP message published for this app. |
| `paperloomAdMobNativeId` | Production native ad unit on Home. |
| `paperloomAdMobHomeBannerId` | Production adaptive banner on Home. |
| `paperloomAdMobResultBannerId` | Production adaptive banner on successful standard and conversion results. |
| `paperloomAdMobResultId` | Production interstitial ad unit for Result exits. |

Release keeps ads disabled until all three production IDs are configured and Play confirms the account is Free.
Publish the required Privacy & messaging form for the app ID in AdMob. UMP determines whether ads can be
requested and whether Settings must show Ad privacy options. Follow Google's test-device and test-geography
setup when exercising a published consent message.

- **Phase 15 (P15.1, 2026-12-06, not build-verified):** Routes the OCR tool and Viewer/Scan entry points and updates Pro and on-device privacy copy.

- **Phase 15 (P15.2, 2026-12-06, not build-verified):** Opens Annotate with the Viewer selection bounds.

- **Phase 15 (P15.4, 2026-12-06, not build-verified):** Keeps startup on the branded surface until stored appearance is ready and matches the activity backdrop and system icons.

- **Phase 15 (P15.7, 2026-12-06, not build-verified):** Routes Viewer More Pages and Protect through existing tool access.

- **Phase 15 (P15.8, 2026-12-06, not build-verified):** Routes the Files selection into Merge configure.

- **Phase 15 (P15.9, 2026-12-06, not build-verified):** Opens global search from Home and Files and routes its PDF and tool results.

- **Phase 16 (P16.3, 2026-12-07, not build-verified):** Organizer receives the one-page document scanner launcher from the NavHost.

- **Phase 16 (P16.4, 2026-12-07, not build-verified):** The tool picker opens Crop and Resize through the shared page sizing destination.

- **Phase 16 (P16.5, 2026-12-07, not build-verified):** The picker opens Header & footer, Metadata and Bookmarks through the shared editor destination.

- **Phase 16 (P16.6, 2026-12-07, not build-verified):** The tool graph routes image configuration and image/text files to conversion-specific Result screens.

- **Phase 17 (P17.1, 2026-12-07, not build-verified):** Settings → Private vault prepares and verifies encrypted storage; file actions are wired in P17.3.

- **Phase 17 (P17.2, 2026-12-07, not build-verified):** Settings opens the protected vault PIN, biometric and recovery flow.

- P17.3 adds the authenticated Vault workspace, picker and chooser actions, and inactivity locking.

- **Phase 17 (P17.4, 2026-12-07, not build-verified):** Added an activity-scoped unlock gate, background
  timeouts, device authentication and Recents privacy settings.

- **Phase 18 (Batch A, 2026-12-07, not build-verified):** Adds the Batch A tool screens, navigation, draft state and translation output actions.

- **Phase 18 (Batch B, 2026-12-07, not build-verified):** Adds four Tools screens and routes, grayscale previews and image selection.

- **Phase 18 (Batch C, 2026-12-07, not build-verified):** Adds Pro configuration for certificate signing, permissions, Bates, N-up and drag-to-place PDF links.

- **Phase 18 (Batch D, 2026-12-07, not build-verified):** Adds language selection, Trash, FAQ and consented feedback drafts.

## Phase 18 Batch E

First run includes Scan and Tools pages. Existing installs see versioned What's new notes on Home, with a replay entry in Settings. Tool info opens from a long press. A successful result can request Google Play's native review sheet when the successful job count reaches three.

- **Phase 14 (P14.1, 2026-12-08, not build-verified):** Baseline Profile consumer and ProfileInstaller; see benchmark/README.md for the procedure.

- **Phase 14 (P14.4, 2026-12-08, not build-verified):** Hardens private backup, PDF intents and diagnostics. See docs/play-store/data-safety.md for release checks.

- **Phase 14 (P14.5, 2026-12-08, not build-verified):** Adds store build validation, explicit release versioning and opt-in Crashlytics. See docs/play-store/release-build.md.

- **Splash follow-up (2026-12-08, not build-verified):** Plays the bundled Lottie mark once at activity startup and waits for its completion.

- **Icon refresh (2026-12-08, not build-verified):** Uses the new SVG mark for the launcher and its five-second Lottie intro for the splash.

- **Phase 14 (P14.6, 2026-12-08):** The in-app privacy policy includes the Bramwell Tech contact and local retention information.

- **P19.1 (2026-12-08, not build-verified):** Use -PpaperloomFirebaseAnalytics=true with the release Firebase client, then enable Share usage data in Settings for DebugView. Standard builds leave usage collection disabled.

- **Phase 19B (2026-12-08, not build-verified):** See docs/firebase-setup.md for the configured release flags, Remote Config keys and FCM topic.

- **P20.2 (20B, 2026-12-08, not build-verified):** Shares the banner control across Home and successful Results, with independent process-session dismissal.

- **Phase 20 (P20.3, 2026-12-08, not build-verified):** Gates standard Result interstitials at load and explicit exit, with one show per process and navigation fallback.

- **Phase 19 (P19.1, 19C, 2026-12-08, not build-verified):** Maps typed editor outcomes to the existing opt-in Firebase collection path.

- **Phase 19 (P19.1, 19D, 2026-12-08, not build-verified):** Reports paywall presentation and displayed error codes, and maps verified purchase plans through the usage opt-in.

- **Notification permission (2026-12-09, not build-verified):** Home hosts the notification disclaimer and Settings offers Android notification permission recovery.

- **Phase 3 (P3.1b, 2026-12-09, not build-verified):** Applies the shared scroll edge fade to the Settings viewport.
