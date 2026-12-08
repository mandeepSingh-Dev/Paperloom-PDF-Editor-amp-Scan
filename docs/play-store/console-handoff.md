# Play Store handoff

## Main store listing

- English listing copy is in `en-US.md` and the existing Hindi copy is in `hi-IN.md`.
- Upload `app/src/main/app_icon-playstore.png` from the project root. It is a 512 × 512 PNG with alpha below 1 MB.
- Upload `feature-graphic.png`. It is a 1024 × 500 opaque PNG.
- Use six to eight screenshots from the app with synthetic documents. Suggested order is Home, PDF viewer,
  Files, Tools, a tool configuration, and its completed result. Scanner and annotation can make up the last two.
  Confirm there are no test ads, personal documents, notifications, or debug controls in the images you upload.
  The supplied English screenshot ZIP contains six opaque 1080 × 2424 captures with synthetic documents, from
  the verified debug APK on an isolated emulator. Compare the preview set with the shipping build before upload.
- Use the verified version name and code from `release-build.md` for the AAB. Follow Play Console's requirements for
  this individual developer account and its test tracks.

[Play listing text limits](https://support.google.com/googleplay/android-developer/answer/9859152)

[Play graphic and screenshot specifications](https://support.google.com/googleplay/android-developer/answer/9866151)

## Privacy policy and App content

1. Use **Bramwell Tech** and **mandeepsinghsaggu2@gmail.com** for the listing contact. The accompanying
   `privacy-policy.html` includes that contact. Before publishing, confirm the policy reflects support retention
   and the actual SDK and ads settings. The owner will supply the public HTTPS URL for the App content form.
   That URL should work without sign-in. Keep the in-app policy consistent with the hosted version.
2. Complete the content rating questionnaire and choose the intended age groups. Describe reviewer access if
   any feature is restricted. Declare ads according to the versions distributed on Play.
3. Finalize Data safety using `data-safety.md` and the merged manifest of the exact release. Review the All files
   access permission declaration if `MANAGE_EXTERNAL_STORAGE` is present.
4. For the permission declaration, demonstrate the user opt-in, finding PDFs across shared storage, and managing
   them in Files. Explain that the Android picker supports selected files and folders, while the permission
   enables the library to discover PDFs across shared locations. Keep the picker fallback available and answer
   the policy questionnaire based on Play's actual requirements and decision.

[Prepare App content](https://support.google.com/googleplay/android-developer/answer/9859455)

[All files access declaration guidance](https://support.google.com/googleplay/android-developer/answer/10467955)

[Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311)

## Monetization and license testers

1. Create or verify subscription product `paperloom_pro`, with `monthly` and `yearly` auto-renewing base plans.
   Review the optional `7-day-trial` offer, pricing, regions, and eligibility. Create or verify
   `paperloom_pro_lifetime` as a one-time product. Match any changed IDs to the Gradle properties in
   `app/README.md`.
2. Add the authorized testers in the Play Console License testing settings. Also opt them into the chosen
   test track. Verify purchase, reinstall and Restore, and entitlement removal after a test refund.
3. If ads will ship, verify consent and Pro ad suppression against the actual launch configuration. Confirm
   the AdMob IDs, UMP options, and associated privacy disclosures before uploading.

[Google Play Billing testing](https://developer.android.com/google/play/billing/test)

Console status for this handoff is draft. Account settings, declarations, public hosting, and product
configuration have yet to be verified.
