# Overtime BD Automatic Update System

## How it works

1. The Android app checks `/update.json` on GitHub Pages at startup.
2. If the published version is newer, an in-app update dialog appears with release notes and the APK download link.
3. The app subscribes to the Firebase Cloud Messaging topic `overtimebd_updates`.
4. Publishing a GitHub Release updates `docs/update.json` and sends a topic notification when the Firebase service-account secret is configured.

## Required GitHub Actions secret for push notifications

Create a Firebase service account with permission to send Firebase Cloud Messaging messages, download its JSON key, and add the complete JSON content as this repository Actions secret:

- `FIREBASE_SERVICE_ACCOUNT_JSON`

Do not commit the service-account JSON file or put it in the Android app.

If the secret is not configured, release metadata is still published and in-app update checks continue to work; only the push notification step is skipped.

## Release process

1. Build and sign the APK with the same release keystore used for the currently published app.
2. Increase `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Publish a GitHub Release with a tag such as `v1.1.2` and attach the signed `app-release.apk` asset.
4. The `publish-update.yml` workflow creates `docs/update.json` from the published release and sends the FCM topic notification. Add `[MANDATORY]` anywhere in the release description to make the in-app dialog non-dismissible.

The APK must use the same Android application ID and signing certificate as the installed app. Android will not install an update signed with a different key.

## Important first rollout limitation

The update checker and FCM topic subscription are part of the new Android app code. Existing installations on v1.1.1 must install the first update-enabled APK once (v1.1.2) before they can receive topic notifications or perform in-app checks. After that, future releases are detected automatically.

Android requires the user to approve installation from the browser/download source. This system does not silently install APK files. Android 13 and newer also require notification permission for visible push notifications.
