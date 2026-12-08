# Paperloom closed testing

## Before opening the track

- Record the candidate version code, version name, signing fingerprint and build commit. Build and sign the AAB
  using the Store build configuration in [release-build.md](release-build.md). Verify that the bundle contains
  the intended package, the intended ad and Firebase configuration, and the matching R8 mapping file for that build.
- Finish the app setup shown in Play Console, including the public privacy policy URL, permissions, Data safety
  and Ads declaration. Use [console-handoff.md](console-handoff.md) and verify the release candidate reflects
  the declarations. Check [data-safety.md](data-safety.md) again if the shipping SDK set changes.
- Confirm which newly listed P14.5 and P14.6 items must ship in this candidate. The project has opt-in Crashlytics
  build wiring. Firebase Analytics, Remote Config, FCM, App Check and Performance Monitoring are separate scope
  described in the updated build plan. The expanded store phase also calls for hosted legal materials, a
  promotional video and more coverage of exports and legacy Android versions.
- Keep synthetic fixtures ready for password, scan, page tools, recovery and external-reader tests.

## Set up the closed test

1. Select the app in Play Console and go to **Test and release → Testing → Closed testing**. Create or select the
   track, set the intended regions, add the authorized tester list, and set a private feedback channel.
2. Upload the signed candidate and complete the track release. Share the Console opt-in link with approved
   testers. Have them opt in and install through Play using the same account. Use license testers separately
   where the test plan needs Play Billing test purchases.
3. For personal developer accounts created after November 13, 2023, Google currently requires at least
   **12 testers opted in continuously for 14 days** before applying for production access. Use the number and
   current eligibility status shown in the app's Play Console dashboard. Record opt-ins and the earliest eligible
   date using the actual dashboard rather than the date the AAB was first uploaded.
4. Capture tester feedback and confirm it applies to the exact candidate. Review the pre-launch report for
   stability, compatibility, performance and accessibility. Verify each fix in the next uploaded candidate.

[Play Console testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334)

[Production access for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465)

[Play pre-launch report](https://support.google.com/googleplay/android-developer/answer/9842757)

## Tester scenarios

| Scenario | Evidence to record |
|---|---|
| Cold launch, onboarding, opening PDFs, dark mode | Device and Android version, startup behavior, page rendering and any crash or UI flash |
| Scanning, OCR, annotate, sign and form fill | Save a test copy and reopen it in another reader. Confirm expected text, fields or annotations |
| Tool output and scoped access | Test a 300-page viewer, 10-file merge and 40-image job on a lower-memory phone. Verify chosen export destinations. Open PDFs in a file manager or external reader and image exports in a gallery |
| Accessibility and older devices | TalkBack navigation and 200% text. Exercise file picking, broad access denied and saving on supported older Android versions |
| Vault and app lock | Verify recovery, restart, biometric changes and protection of private documents |
| Ads, Billing and native review | Test consent, Pro ad suppression, purchase, Restore and refund. Verify the review integration from a Play-installed build when eligible |

Use disposable documents for all reports. Include version code, device model, Android version, steps, expected and
actual outcome, and the app error code if shown. Avoid attaching real documents or credentials.

## Exit evidence

Record installed build and tester versions, any fixes and retests, and the pre-launch report result. The project
also requires one full crash-free day of closed testing and at least **99.5% crash-free beta sessions**. Collect
those metrics for the candidate with reporting enabled and record the period and session count. Phase 14 release
acceptance also requires the v1.0 production release. Leave the phase open until these are evidenced.

**Current status** Play track and AAB upload have yet to be verified. The owner reported that the P14.6 build
passed and the app works on the phone. That confirmation covers the local app and policy changes.
