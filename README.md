# Overtime BD

<p align="center">
  <strong>শ্রমজীবী মানুষের দৈনন্দিন কাজ, আয় ও ব্যক্তিগত হিসাব রাখার সহজ Android অ্যাপ</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?logo=firebase&logoColor=black" alt="Firebase" />
</p>

**Overtime BD** একটি Android অ্যাপ, যার মাধ্যমে শ্রমজীবী মানুষ দৈনন্দিন উপস্থিতি, ওভারটাইম, বেতন এবং ব্যক্তিগত আয়-ব্যয়ের হিসাব এক জায়গায় সংরক্ষণ ও পর্যালোচনা করতে পারেন।

> **Project status:** Active development

> **Current app version:** `1.1.0` (Version Code / Build: `2`)

## ✨ প্রধান ফিচার

- **ড্যাশবোর্ড:** মাসভিত্তিক কাজ ও হিসাবের সারসংক্ষেপ।
- **উপস্থিতি (Attendance):** দৈনিক কাজের উপস্থিতি এবং সংশ্লিষ্ট তথ্য সংরক্ষণ।
- **ওভারটাইম:** অতিরিক্ত কাজের সময় ও আয়ের হিসাব।
- **বেতন হিসাব:** বেতন ও ওভারটাইমের তথ্য পর্যালোচনা এবং Salary Calculator।
- **আয় ও ব্যয়:** ব্যক্তিগত আয়-ব্যয়ের রেকর্ড তৈরি ও পরিচালনা।
- **দোকানের বাকি:** দোকানভিত্তিক বাকি কেনাকাটা ও পেমেন্টের হিসাব।
- **ধার ও ঋণ:** অন্যকে ধার দেওয়া এবং অন্যের কাছ থেকে নেওয়া টাকার হিসাব।
- **রিপোর্ট ও ব্যাকআপ:** রিপোর্ট তৈরি এবং ডেটা Backup/Restore করার সুবিধা।
- **রিমাইন্ডার:** দৈনিক ওভারটাইম, বেতন এবং বকেয়া/ধারের জন্য Reminder সেটিংস ও Android notification।
- **Notification Center:** Dashboard-এর Bell থেকে আলাদা Notification Center; unread count, Mark All as Read, individual delete এবং Clear Read সুবিধা।
- **Notification History Sync:** Google অ্যাকাউন্টে সাইন-ইন করা ব্যবহারকারীর notification history ব্যক্তিগত Firestore subcollection-এ sync হয়। Guest Mode-এ history ডিভাইসের DataStore-এ থাকে।
- **Notification Navigation:** Overtime, Salary ও Dues reminder-এ চাপ দিলে সংশ্লিষ্ট অ্যাপ স্ক্রিনে যাওয়া যায়।
- **অ্যাপ লক:** অতিরিক্ত গোপনীয়তার জন্য App Lock সুবিধা।
- **Google Sign-In ও Guest Mode:** গেস্ট হিসেবে ব্যবহার শুরু এবং Google অ্যাকাউন্ট দিয়ে সাইন-ইন।
- **বাংলা ও English:** ভাষা পরিবর্তনের সুবিধা।
- **Light ও Dark Theme:** পছন্দ অনুযায়ী অ্যাপের থিম পরিবর্তন।
- **About:** App Drawer-এর Profile & Settings-এর নিচে About স্ক্রিন থেকে অ্যাপের পরিচিতি, Version Name ও Build Number দেখা যায়।

*ফিচার ও স্ক্রিনের বিন্যাস ডেভেলপমেন্টের সঙ্গে পরিবর্তিত হতে পারে।*

## 🛠️ প্রযুক্তি

| অংশ | প্রযুক্তি |
|---|---|
| Platform | Android |
| Programming language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Authentication | Firebase Authentication |
| Database | Cloud Firestore |
| Google authentication | Android Credential Manager, Google ID |
| Local settings and guest notification history | Preferences DataStore |
| Signed-in notification history | Cloud Firestore (`users/{userId}/notification_history`) |
| Background reminders | Android AlarmManager and NotificationManager |
| Asynchronous work | Kotlin Coroutines and Flow |
| Build system | Gradle Kotlin DSL |

## 📱 App version

- Current release line: **1.1.0 (Build 2)**.
- Version details are read from Android `BuildConfig`, so the About screen reflects the version configured for each build.
- The About destination is available in the navigation drawer directly below **Profile & Settings**.

## 📁 Project structure

প্রধান Android source code এখানে:

```text
OVERTIME-BD/
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── com/example/sromiksathi/
│           │       ├── core/
│           │       ├── data/
│           │       ├── ui/
│           │       ├── AppNavigation.kt
│           │       └── MainActivity.kt
│           └── res/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🚀 Local setup

### প্রয়োজনীয় সফটওয়্যার

- Android Studio
- JDK 17 (GitHub Actions build environment)
- Android SDK (প্রকল্পে নির্ধারিত compile SDK)
- Git

### Repository clone করুন

```bash
git clone https://github.com/mdjahangir424/overtimebd.git
cd overtimebd
```

### Firebase configuration

1. Overtime BD-এর জন্য তৈরি করা আলাদা Firebase project-টি ব্যবহার করুন; Sromik Sathi-এর Firebase project ব্যবহার করবেন না।
2. Android app-এর package name হিসেবে `com.jannasoft.overtimebd` ব্যবহার করে অ্যাপটি রেজিস্টার করুন।
3. Firebase থেকে পাওয়া `google-services.json` ফাইলটি `app/google-services.json` পথে রাখুন। GitHub Actions-এর জন্য repository secret `GOOGLE_SERVICES_JSON_BASE64`-এ একই ফাইলের Base64 value যোগ করুন; JSON ফাইলটি public repository-তে commit করবেন না।
4. Firebase Authentication-এ প্রয়োজনীয় Sign-in provider চালু করুন এবং Google Sign-In-এর জন্য সংশ্লিষ্ট SHA certificate fingerprint যোগ করুন।
5. Cloud Firestore চালু করুন। Repository-এর `firestore.rules` ফাইলে থাকা rules Firebase project-এ deploy করুন।
6. Notification History cloud sync ব্যবহারের জন্য Google Sign-In চালু রাখুন। Guest Mode-এর notification history শুধু ওই ডিভাইসে সংরক্ষিত থাকে।
7. Firebase CLI-তে Overtime BD-এর নতুন project select করে Firestore Rules deploy করুন:

   ```bash
   firebase deploy --only firestore:rules
   ```
8. Repository-তে থাকা `.env.example` ফাইলের নির্দেশনা অনুসারে প্রয়োজনীয় local configuration তৈরি করুন, যদি build-এর জন্য প্রয়োজন হয়।

**নিরাপত্তা:** `google-services.json`-এর পাশাপাশি কোনো service-account key, private key, signing keystore, password, API secret বা ব্যক্তিগত credential কখনো public repository-তে commit করবেন না। Firebase Security Rules দিয়ে ব্যবহারকারীর ডেটা সুরক্ষিত রাখুন।

### Build

Debug APK তৈরি করতে:

```bash
./gradlew assembleDebug
```

Windows Command Prompt-এ:

```bat
gradlew.bat assembleDebug
```

APK সাধারণত এখানে পাওয়া যাবে:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Signed Release APK and Play Store AAB

GitHub Actions workflow Release APK এবং Play Store AAB তৈরি করে। Release build চালু করতে repository-এর **Settings → Secrets and variables → Actions**-এ নিচের তিনটি repository secret যোগ করুন:

| Secret name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Upload keystore (`.jks`) ফাইলের Base64-encoded সম্পূর্ণ content |
| `STORE_PASSWORD` | Keystore তৈরির সময় দেওয়া store password |
| `KEY_PASSWORD` | `upload` alias-এর key password |

Keystore-টি `upload` alias দিয়ে তৈরি হতে হবে, কারণ Gradle signing configuration এই alias ব্যবহার করে। Keystore এবং password নিরাপদে backup রাখুন; এগুলো repository-তে commit করবেন না এবং কারও সঙ্গে share করবেন না।

তিনটি secret সংরক্ষণের পর workflow নতুন commit push হলে স্বয়ংক্রিয়ভাবে চলবে। GitHub-এর **Actions → Overtime BD Android APK & AAB Build → Run workflow** থেকেও `main` branch নির্বাচন করে manually চালানো যায়।

সফল run-এর Artifacts থেকে `overtime-bd-release-apk` এবং `overtime-bd-release-aab` ডাউনলোড করা যাবে। Google Play Console-এ প্রকাশের জন্য AAB ব্যবহার করুন। Play App Signing চালু করে upload key-টি নিরাপদে সংরক্ষণ করুন।

## 🔔 Notification Center: data and sync

- Notification records are kept separately from reminder preferences.
- Signed-in Google users sync notification records under their own `users/{userId}/notification_history` Firestore subcollection.
- Guest users keep notification history locally with Preferences DataStore; it is not automatically shared across devices.
- Read/unread changes and deletion are synchronized for eligible signed-in users when Firestore access is configured.
- Firestore Security Rules restrict notification-history access to the owning authenticated account. Deploy the repository rules before expecting cloud sync to work.
- The app keeps a bounded recent history (up to 100 items) and avoids near-time duplicate reminder entries.

## 🔐 Privacy and data

অ্যাপটি Firebase Authentication এবং Cloud Firestore ব্যবহার করে। বাস্তবে কোন তথ্য কীভাবে সংরক্ষিত ও ব্যবহৃত হবে, তা Firebase configuration, Firestore Security Rules এবং অ্যাপের বর্তমান implementation-এর ওপর নির্ভর করে। ব্যবহারকারীর তথ্য সুরক্ষিত রাখতে যথাযথ access control ও নিরাপদ backup ব্যবস্থাপনা বজায় রাখা জরুরি।

## 🧪 Build and CI

GitHub Actions workflow: [Android APK & AAB Build](https://github.com/mdjahangir424/overtimebd/actions/workflows/android-release.yml). The workflow runs unit tests and builds Overtime BD Android APK/AAB artifacts. Release artifacts require the repository's signing configuration and secrets.

## 🤝 Contributing

Bug report, feature suggestion বা code contribution স্বাগত। পরিবর্তনের প্রস্তাব দেওয়ার আগে:

1. Repository-এর সর্বশেষ code pull করুন।
2. একটি আলাদা feature বা fix branch তৈরি করুন।
3. পরিবর্তনের উদ্দেশ্য ও পরীক্ষার ধাপ স্পষ্টভাবে লিখুন।
4. Pull Request খুলুন।

## 👨‍💻 Maintainer

**Md Jahangir Alam**

- GitHub: [@mdjahangir424](https://github.com/mdjahangir424)

---

<p align="center">
  <strong>Overtime BD — আপনার কাজ ও হিসাব, আপনার হাতেই।</strong>
</p>
