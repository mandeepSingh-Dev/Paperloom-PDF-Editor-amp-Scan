# Paperloom Firebase release setup

Sync the normal app in Android Studio, then run the configured build separately from debug tasks if your
Firebase JSON only contains the release client. The Firebase Android app package is `com.paperloom.pdf`.
Use `-PpaperloomFirebaseServices=true` to enable Remote Config, Cloud Messaging, App Check and Performance on
the release. Analytics remains separate at `-PpaperloomFirebaseAnalytics=true`. The existing Crashlytics
dependency remains separate at `-PpaperloomCrashlytics=true`; this change adds no crash hooks.

## Remote Config keys

| Key | Firebase type | Safe starting value | Effect |
|---|---|---|---|
| `force_update_message` | String | `A new update is available. Please update Paperloom to continue.` | Required dialog message. Blank uses the localized app copy. |
| `latest_version_code` | Number | Your published build's version code | Newest available integer version code. Compared with the installed version for optional prompts. |
| `latest_version_name` | String | Your published build's version name, such as `1.0` | Display label only. |
| `min_required_version_code` | Number | Oldest version still supported, such as `1` | Installed codes below this value require an update. Zero or missing means there is no required threshold. |
| `optional_update_open_interval` | Number | `5` | Shows an available optional update every N fresh launches. Zero disables optional prompts. |
| `update_url` | String | `https://play.google.com/store/apps/details?id=com.paperloom.pdf` | Paperloom's Google Play link. Invalid values use the built-in link. |
| `home_native_enabled` | Boolean | `true` | Existing Home native ad placement. |
| `result_interstitial_enabled` | Boolean | `true` | Existing Result-exit interstitial. |
| `home_banner_enabled` | Boolean | `false` | Enables the fixed Home banner. With a configured banner ID, the Home native card is suppressed for that session once the banner is dismissed. |
| `result_banner_enabled` | Boolean | `false` | Shows the Result banner on successful tool and conversion results when its ad unit is configured. |

Use integer version codes. To test with installed code 2 and an available test-track build at code 3,
set `latest_version_code` to 3, leave `min_required_version_code` at 2 and set the optional interval to 1.
To test a required update, set `min_required_version_code` to 3 only after code 3 is installable by that
audience. A required update takes precedence over the optional interval. The app counts fresh launches
on this installation and skips activity recreation and warm resumes. It uses activated values offline,
with real-time updates where available and foreground fetches with a one-hour cache interval.

## Cloud Messaging

Use the public topic **`paperloom_updates`**. Its Android notification channel ID is also
`paperloom_updates`. Install on a Play-services device, enable **Settings → Privacy → Paperloom updates**
and grant Android notification permission if asked. In Firebase Cloud Messaging, target the topic and send
a notification containing a title and body. Omit custom click actions and sensitive data. The client displays
notifications received in the foreground, while Android displays notification payloads in the background.
Check with the app foregrounded, backgrounded and removed from Recents normally. Android permission denial,
channel suppression, force-stop, and subscription or delivery delays can prevent display. Disabling the switch
requests unsubscribe; a message already queued before it completes can still appear.

[Firebase Android receive behavior](https://firebase.google.com/docs/cloud-messaging/android/receive-messages)

## App Check and Performance

Register the Android app under App Check with **Play Integrity**, use the SHA-256 of the Play App Signing
certificate for Play-installed builds, and complete the Play Console project association if prompted. Verify
valid requests from a Play installation before enforcing App Check on any supported Firebase service.
No debug provider is installed. Check automatic startup and network traces in the Firebase Performance
dashboard after installing a configured release and exercising it. Keep real document contents out of test data.

[Play Integrity setup](https://firebase.google.com/docs/app-check/android/play-integrity-provider)

[Firebase Performance Monitoring](https://firebase.google.com/docs/perf-mon/get-started-android)
