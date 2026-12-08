# Paperloom release build

## Version and signing

Use `paperloomVersionCode` as a monotonically increasing integer across Play uploads. Choose a value greater
than every previously uploaded version code for this package, including test tracks. `paperloomVersionName` is
the user-facing version. Normal builds default to code 1 and version 1.0. Store build mode requires an explicit
code and a configured upload key. See `app/README.md` for signing settings.

```powershell
.\gradlew.bat :app:bundleRelease -PpaperloomStoreBuild=true -PpaperloomVersionCode=2 -PpaperloomVersionName=1.0.0
```

Use the example version only if it is available in Play. Store build mode is for producing the AAB locally; it
does not upload the bundle to Play.

## Crash reporting and mapping

Enable Crashlytics on an intentional release invocation. Supply `app/google-services.json` or
`app/src/release/google-services.json` for the Firebase Android app with package `com.paperloom.pdf`. The
normal build and CI commands leave the SDK disabled. Run the Crashlytics build separately from debug tasks if
the configuration has only a release client. Firebase Analytics is excluded from this integration.

```powershell
.\gradlew.bat :app:assembleRelease :app:uploadCrashlyticsMappingFileRelease -PpaperloomCrashlytics=true
```

Check that the mapping task succeeded and keep the exact artifact's `app/build/outputs/mapping/release/mapping.txt`.
On a disposable test install, follow Firebase's test-crash procedure using a temporary local change and synthetic
data. After reopening the app, verify the report and readable stack in the intended Firebase project. Keep the
test-only trigger out of the release source and candidate you upload. The app sends no custom user identifiers,
document information or application log streams to Crashlytics.

[Firebase test crash procedure](https://firebase.google.com/docs/crashlytics/android/test-implementation)

[Firebase mapping uploads and readable reports](https://firebase.google.com/docs/crashlytics/android/get-deobfuscated-reports)

## R8 release smoke checks

Install the release APK on a test device. Use the same Pro entitlement and launch configuration planned for release.
Use synthetic inputs and record each tested tool, output, and result.

1. Open ordinary, scanned, rotated, protected, and corrupt PDFs. Check thumbnails, page search and error paths.
2. Run Merge, Organize, Split, Extract pages, Compress, Protect and Unlock. Open the outputs in a second reader.
3. Run Images to PDF, Blank PDF, Scan, OCR, and Translation. Check page counts and searchable text where applicable.
4. Save markup, drawn and typed signatures, form values, watermarks, page numbers, stamps, ink colors, and notes.
5. Exercise Insert, Crop, Resize, Header and footer, Metadata, Bookmarks, PDF to images, and PDF to text.
6. Verify Text to PDF, Clean up, Extract images, Grayscale, Word count, Document info, Digital Sign, Permissions,
   Bates numbering, N-up and Add link.
7. Verify Vault access, recovery and sharing, and app lock. Exercise any available print, save and share actions.
8. Inspect the merged manifest and update the Data safety worksheet for the actual shipping SDK configuration.
