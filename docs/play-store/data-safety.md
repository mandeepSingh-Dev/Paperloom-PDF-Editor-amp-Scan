# Paperloom Data safety worksheet

**P19.2–P19.6 update.** Configured builds add Remote Config, optional Cloud Messaging, Play Integrity App Check,
and Performance Monitoring. Verify SDK-specific diagnostics, installation identifiers, opt-in notification behavior,
and network measurements in the shipping build before submitting declarations.

**P19.1 update.** A configured release can collect opt-in Firebase Analytics app and tool interactions.
Advertising ID collection and automatic screen reports are disabled. Review Firebase's disclosure for
installation identifiers and any other SDK data before submitting the form.

Use this worksheet with the actual release bundle before submitting the Play Console form. Check the shipped
dependency graph, the merged release manifest, SDK settings and each build Track carrying this package.

**P14.5 update.** Release builds made with the Crashlytics option include Firebase Crashlytics. The default build
described in the original review below has no crash SDK. For enabled builds, review Crashlytics crash logs,
diagnostics, and installation identifiers against the SDK disclosure before completing the form.

[Firebase Android SDK Data safety guidance](https://firebase.google.com/docs/android/play-data-disclosure)

| Feature | Observed behavior | What to verify for Play |
|---|---|---|
| PDF tools and Vault | PDF processing, editing, OCR and model inference run on-device. Private app data is excluded from Android backup and transfer. | Document whether any shipping feature uploads files or extracted text. Review user-chosen cloud providers, sharing, printing and Vault exports under the user-initiated transfer guidance. |
| Optional error reports and feedback | Android's chooser or an email draft opens at user request. Error reports have an error code, app build and device details. Feedback may include device details and a screenshot selected by the user. | Verify the release recipient, whether the developer receives or retains reports, and how the published privacy policy describes that handling. |
| Google ML Kit | Scan, text recognition and translation use local processing. Language packs may be downloaded. | Check the disclosure for each SDK version and include applicable SDK telemetry. |
| Google Play Billing and In-App Review | Play handles purchase and review flows. The app caches entitlement status. | Check the shipping Billing and Review SDKs and whether the app or developer backend receives or retains purchase information. |
| Google Mobile Ads and UMP | Ad loading is conditional on release configuration, entitlement and consent. | For ad-enabled distribution, review IP-derived approximate location, app interactions, diagnostics, device or account identifiers, purposes, collection and sharing against Google's disclosure. Confirm mediation and privacy choices if configured. |
| Crash reporting and product analytics | The reviewed Gradle configuration has no Crashlytics integration, and the analytics module has no reporting source. | Recheck dependencies and behavior before submission, especially if Firebase is enabled during P14.5. Add applicable diagnostics and identifiers to the declaration. |

## Android component review

- MainActivity is exported for the launcher and PDF VIEW and SEND through a content URI. The parser checks the scheme
  even for explicit intents. Local PDFs are available through the in-app Files library.
- The source startup provider, FileProvider, and viewer playback service declare themselves private. Check the
  merged release manifest for SDK-added providers, receivers, services, exported attributes, and protections.
- FileProvider grants access to selected URIs. Configured roots are the temporary job cache, the app's output
  directory, and legacy Downloads/Paperloom. Ordinary job outputs are moved to the output directory. Vault sharing
  still uses a short-lived cache file. Review moving the Vault share to a dedicated cache root if removing the
  shared scratch root later. Vault storage, Trash, signatures and drafts are outside these roots.
- Verify the two backup rule files with the release manifest and ensure private files are excluded from transfer.
- Use a release build and synthetic documents to inspect app-tagged logs and opt-in diagnostic previews. If a crash
  SDK is added, verify the SDK's events separately.

[Google Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)

[Google Mobile Ads Android data disclosure](https://developers.google.com/admob/android/privacy/play-data-disclosure)

[Android Backup and data extraction rules](https://developer.android.com/identity/data/autobackup)
