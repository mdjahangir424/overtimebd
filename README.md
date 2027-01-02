# Overtime BD

<p align="center">
  <strong>শ্রমজীবী মানুষের কাজ, বেতন ও দৈনন্দিন হিসাব রাখার Android অ্যাপ</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?logo=firebase&logoColor=black" alt="Firebase" />
</p>

**Overtime BD** বাংলাদেশের গার্মেন্টস ও অন্যান্য শ্রমজীবী মানুষের দৈনন্দিন হাজিরা, ওভারটাইম, বেতন, দোকানের বাকি, ধার-দেনা এবং ব্যক্তিগত আয়-ব্যয়ের হিসাব সংরক্ষণ ও পর্যালোচনার জন্য তৈরি একটি Android অ্যাপ।

- **বর্তমান ভার্সন:** 1.1.9
- **Version code:** 11
- **Android application ID:** `com.jannasoft.overtimebd`
- **Firebase project:** `overtime-bd`
- **অবস্থা:** Active development

## Download

[**Download Overtime BD v1.1.9 APK**](https://github.com/mdjahangir424/overtimebd/releases/download/v1.1.9/app-release.apk) · [সব Release দেখুন](https://github.com/mdjahangir424/overtimebd/releases)

APK ডাউনলোড করে Android ফোনে ইনস্টল করুন। ফোনে Play Protect বা “Install unknown apps” সংক্রান্ত সতর্কতা দেখালে ইনস্টল করার আগে ফাইলের উৎস যাচাই করুন।

## Features

- দৈনিক হাজিরা ও কাজের তথ্য সংরক্ষণ
- ওভারটাইমের সময় এবং আয়ের হিসাব
- বেতন হিসাব ও Salary Calculator
- ব্যক্তিগত আয়-ব্যয়ের রেকর্ড
- দোকানের বাকি হিসাব: দোকান Edit/Delete, লেনদেন Delete এবং ব্যালেন্স পুনর্গণনা\n- ধার-দেনার হিসাব
- রিপোর্ট, Backup ও Restore সুবিধা
- দৈনিক ওভারটাইম, বেতন এবং বকেয়া/ধারের Reminder ও Android notification
- Automatic Update Checker: অ্যাপ চালুর সময় নতুন সংস্করণ যাচাই
- About সেকশন থেকে ম্যানুয়ালি Update Check
- অ্যাপের ভিতরে APK ডাউনলোড, progress tracking এবং Android Package Installer দিয়ে ইনস্টল
- Notification Center: unread count, Mark All as Read, individual delete এবং Clear Read
- Google Sign-In এবং Guest Mode
- Signed-in ব্যবহারকারীর notification history Firestore-এ sync; Guest Mode-এ history ডিভাইসে সংরক্ষিত
- বাংলা ও English ভাষা এবং Light/Dark theme
- App Lock ও About screen

ফিচার ও ব্যবহারবিধি অ্যাপের পরবর্তী সংস্করণে পরিবর্তিত হতে পারে।

## Technology stack

| Area | Technology |
|---|---|
| Platform | Android |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Authentication | Firebase Authentication, Google Sign-In |
| Cloud database | Cloud Firestore |
| Local preferences | Preferences DataStore |
| Notifications | Android AlarmManager, NotificationManager |
| Async operations | Kotlin Coroutines and Flow |
| Build | Gradle Kotlin DSL |

## Repository structure

```text
overtimebd/
├── .github/workflows/android-release.yml
├── app/
│   └── src/main/
│       ├── java/
│       │   ├── com/example/MainActivity.kt
│       │   └── com/example/sromiksathi/
│       │       ├── core/
│       │       ├── data/
│       │       ├── notifications/
│       │       ├── reports/
│       │       └── ui/
│       ├── res/
│       └── AndroidManifest.xml
├── docs/
│   ├── AUTOMATIC_UPDATES.md
│   └── update.json                 # GitHub Pages update metadata
├── firestore.rules
├── firestore.test.js
├── firebase.json
├── gradle/
├── app/build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Local development

### Requirements

- Android Studio
- JDK 17
- Android SDK required by the project (compile SDK 36.1)
- Git

### Clone

```bash
git clone https://github.com/mdjahangir424/overtimebd.git
cd overtimebd
```

### Firebase configuration

এই repository-এর অ্যাপটি আলাদা Firebase project **`overtime-bd`** ব্যবহার করে। অন্য অ্যাপের Firebase configuration ব্যবহার করবেন না।

1. Firebase Console-এ `overtime-bd` project খুলুন।
2. Android app registration-এর package name `com.jannasoft.overtimebd` নিশ্চিত করুন।
3. ওই Android app-এর `google-services.json` ডাউনলোড করে local machine-এ `app/google-services.json` হিসেবে রাখুন।
4. Firebase Authentication-এ Email/Google provider নয়, অ্যাপে বাস্তবে ব্যবহৃত Google Sign-In provider প্রয়োজনমতো enable করুন। Google Sign-In-এর জন্য সংশ্লিষ্ট signing certificate-এর SHA fingerprint Firebase project-এ যোগ করুন।
5. Cloud Firestore চালু করুন এবং repository-এর `firestore.rules` পর্যালোচনা করে deploy করুন।
6. GitHub Actions build-এর জন্য repository secret `GOOGLE_SERVICES_JSON_BASE64`-এ JSON ফাইলের Base64-encoded content রাখুন।

Firestore rules deploy:

```bash
firebase deploy --only firestore:rules
```

**Security:** `google-services.json`, service-account key, signing keystore, private key, password বা অন্য কোনো credential public repository-তে commit করবেন না। `google-services.json`-এর পরিবর্তে GitHub Actions secret ব্যবহার করুন। Firestore rules deploy করার আগে সেগুলো পর্যালোচনা ও test করুন।

### Build a debug APK

Linux/macOS:

```bash
./gradlew :app:assembleDebug
```

Windows Command Prompt:

```bat
gradlew.bat :app:assembleDebug
```

Output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions: Release APK and AAB

Workflow: [android-release.yml](.github/workflows/android-release.yml)

GitHub repository-এর **Settings → Secrets and variables → Actions**-এ নিচের secrets যোগ করুন:

| Secret | Description |
|---|---|
| `GOOGLE_SERVICES_JSON_BASE64` | Overtime BD-এর `google-services.json` ফাইলের Base64 content |
| `RELEASE_KEYSTORE_BASE64` | Release upload keystore (.jks)-এর Base64 content |
| `STORE_PASSWORD` | Keystore store password |
| `KEY_PASSWORD` | `upload` alias-এর key password |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | Optional: update release-এর FCM push notification পাঠানোর Firebase service-account JSON |

Release signing configuration-এ key alias `upload` ব্যবহৃত হয়। ভবিষ্যৎ আপডেটে একই upload keystore ব্যবহার করুন; keystore ও password নিরাপদ স্থানে backup রাখুন।

Workflow চালানোর নিয়ম:

1. GitHub repository-এর **Actions** tab খুলুন।
2. **Overtime BD Android APK & AAB Build** নির্বাচন করুন।
3. **Run workflow** চাপুন এবং `main` branch নির্বাচন করুন।
4. Build সফল হলে workflow run-এর Artifacts থেকে নিচের ফাইলগুলো নিন:
   - `overtime-bd-release-apk`
   - `overtime-bd-release-aab`

Google Play Console-এ upload করার জন্য AAB ব্যবহার করুন। APK সরাসরি Android device-এ install করার জন্য।

## App update system

Overtime BD-এর update metadata GitHub Pages-এর `docs/update.json` ফাইলে প্রকাশিত হয়। অ্যাপ চালু হলে এটি নতুন সংস্করণ পরীক্ষা করে; ব্যবহারকারী About স্ক্রিনের **আপডেট চেক করুন** অপশন থেকেও ম্যানুয়ালি পরীক্ষা করতে পারবেন।

নতুন সংস্করণ পাওয়া গেলে অ্যাপের update dialog থেকে APK ডাউনলোড করা যায়। ডাউনলোডের অগ্রগতি অ্যাপের ভিতরে দেখা যায় এবং ডাউনলোড শেষে **এখন ইনস্টল করুন** চাপলে Android Package Installer খোলে। Android-এর নিরাপত্তা নীতিমালা অনুযায়ী প্রয়োজন হলে “Install unknown apps” অনুমতি দিতে হবে এবং ইনস্টলেশন ব্যবহারকারীকে নিশ্চিত করতে হবে; অ্যাপ নীরবে আপডেট ইনস্টল করে না।

- GitHub Release publish হলে `.github/workflows/publish-update.yml` workflow release asset থেকে `docs/update.json` তৈরি/আপডেট করে।
- Firebase service account secret configure থাকলে workflow `overtimebd_updates` topic-এ FCM push notification পাঠায়।
- পুরোনো APK আপডেট করার জন্য একই application ID এবং একই release signing key ব্যবহার করা আবশ্যক।
- সম্পূর্ণ release ও update publishing নির্দেশনা: [docs/AUTOMATIC_UPDATES.md](docs/AUTOMATIC_UPDATES.md)

### Update notification secret

Push notification পাঠাতে Actions secret `FIREBASE_SERVICE_ACCOUNT_JSON`-এ Firebase service-account JSON-এর সম্পূর্ণ content রাখুন। Secret না থাকলেও update metadata প্রকাশ ও অ্যাপের update checking কাজ করবে; শুধু FCM push পাঠানো হবে না।

## Notification history and sync

- Google account দিয়ে sign-in করা ব্যবহারকারীর notification history তার নিজস্ব Firestore path `users/{userId}/notification_history`-এ রাখা হয়।
- Guest Mode-এ notification history Preferences DataStore-এ local device-এ থাকে; এটি অন্য device-এ স্বয়ংক্রিয়ভাবে sync হয় না।
- Cloud sync ব্যবহারের আগে সঠিক Firebase project এবং Firestore Security Rules configure ও deploy করুন।

## Tests

GitHub Actions workflow-তে unit test চালানো হয়:

```bash
gradlew.bat :app:testDebugUnitTest
```

Firestore rules test file: [firestore.test.js](firestore.test.js)। Rules test চালাতে repository-এর test setup ও প্রয়োজনীয় Firebase Emulator configuration অনুসরণ করুন।

## Contributing

Bug report, feature request এবং code contribution স্বাগত। বড় পরিবর্তনের আগে Issue খুলে প্রস্তাব আলোচনা করুন; Pull Request-এ পরিবর্তনের বিবরণ ও test steps যুক্ত করুন।

## Maintainer

**Md Jahangir Alam** · [GitHub @mdjahangir424](https://github.com/mdjahangir424)

---

<p align="center"><strong>Overtime BD — আপনার কাজ ও হিসাব, আপনার হাতেই।</strong></p>
