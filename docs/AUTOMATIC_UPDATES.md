# Overtime BD Automatic Update System

## How it works

1. The Android app checks `/update.json` on GitHub Pages at startup.
2. If the published version is newer, an in-app update dialog appears with release notes.
3. Selecting **আপডেট ডাউনলোড** starts an Android DownloadManager download into the app-specific `updates` folder. Progress is shown in the dialog and Android also displays a download notification.
4. When the download completes, the dialog offers **এখন ইনস্টল করুন**. The APK is opened through the app's non-exported AndroidX FileProvider.
5. Android may ask the user to allow this app to install unknown apps. The app opens that system settings page and continues to the package installer after the user grants permission.
6. The user must confirm installation in Android. The app never silently installs APKs.

The update APK must use the same Android application ID and signing certificate as the installed app. Android will reject an APK signed with a different key. The app-specific download directory is private to Overtime BD; no broad storage permission is requested.


## Website download links

The landing page at `docs/index.html` loads `docs/latest-release.js`. This script
fetches the same-origin `/update.json` with browser caching disabled and updates:

- All website APK download buttons from `apk_url`.
- The latest release / release-notes link from `release_url`.
- Visible version labels from `version`.

The HTML contains a static fallback link to the latest known APK, so the page remains
usable if JavaScript or the metadata request is unavailable. The script validates
the version format and requires release URLs from this repository before applying them.
When the `publish-update.yml` workflow publishes a new `update.json`, GitHub Pages
serves the new metadata and the website buttons follow it automatically. No separate
website edit is needed for future releases.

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

## Important first rollout limitation

The update checker and FCM topic subscription are part of the new Android app code. Existing installations on v1.1.1 must install the first update-enabled APK once (v1.1.2) before they can receive topic notifications or perform in-app checks. After that, future releases are detected automatically.

Android 13 and newer also require notification permission for visible push notifications.
