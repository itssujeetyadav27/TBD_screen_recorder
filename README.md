# TBD Screen Recorder

A modern, open-source Android screen recording and video utility application inspired by popular screen recording tools like XRecorder. Built with Kotlin, Material Design 3, and native Android APIs.

---

## 📱 Features

- **High-Quality Screen Recording:** Capture crisp screen recordings using Android's native `MediaProjection` and `MediaRecorder` APIs.
- **Foreground Service Support:** Persistent recording session management with status notifications.
- **Modern UI / Material Design 3:** Clean, intuitive interface featuring bottom navigation tabs:
  - **Video Tab:** Manage and view recorded screen videos.
  - **Photo Tab:** Access captured screenshots.
  - **Edit Tab:** Quick access to video and photo editing tools (Trim, Merge, Compress, Auto Captions, GIF conversion).
  - **Settings Tab:** Configure audio sources, resolution, bitrate, and recording preferences.
- **Floating Controls:** Quick access widget for recording state, pause, stop, and annotations.
- **Automated CI/CD Pipeline:** GitHub Actions workflow that automatically compiles and releases APKs on every push.

---

## 🛠️ Android Version Compatibility & Support

- **Minimum Android Version (`minSdk`):** **Android 8.0 (API 26 - Oreo)** — Supports ~90%+ of active Android devices.
- **Target & Compile SDK (`targetSdk` / `compileSdk`):** **Android 15 / 16 / 17 Ready (API 35+)** — Fully up-to-date with Google Play target API requirements, edge-to-edge UI enforcement, predictive back gestures, and modern security models.

### Why this version span?
- **Backward Compatibility (`minSdk` 26):** Android 8.0 introduced essential core system APIs (Notification Channels and mandatory Foreground Services) needed for reliable background screen recording. Going lower would introduce instability with foreground service requirements without significant device reach gain.
- **Forward Compatibility (`targetSdk` 35+):** Targeting the latest Android releases ensures full compliance with modern platform restrictions (such as exact alarms, photo picker APIs, restricted background services, and strict edge-to-edge display layout enforcement) while remaining fully prepared for Android 16 and 17.

---

## 📂 Project Architecture

```
TBD_screen_recorder/
├── .github/
│   └── workflows/
│       └── build_apk.yml       # Automated GitHub Actions APK build & release pipeline
├── app/
│   ├── src/main/
│   │   ├── java/com/tbd/screenrecorder/
│   │   │   ├── service/        # Screen recording & foreground services
│   │   │   ├── ui/
│   │   │   │   └── activities/ # MainActivity & navigation UI
│   │   │   └── utils/          # Helper utilities
│   │   ├── res/
│   │   │   ├── layout/         # XML layouts (Material Design 3)
│   │   │   ├── menu/           # Bottom navigation menus
│   │   │   └── values/         # Colors, themes, strings
│   │   └── AndroidManifest.xml # Permissions & component registrations
│   ├── build.gradle.kts        # App-level build configuration (minSdk 26, targetSdk 35)
│   └── build.gradle.kts
└── settings.gradle.kts
```

---

## 🚀 Building & Development

### Local Build (Requires Android SDK & JDK 17)
```bash
./gradlew assembleDebug
```
The compiled debug APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

### Automated CI/CD (GitHub Actions)
Whenever code is pushed to the `main` branch, GitHub Actions automatically runs a build runner, compiles the APK, uploads it as an artifact, and publishes a release.

---

## 📄 License & Attribution
- Built with **Kotlin** and **Android Jetpack**.
- Co-Authored-By: Claude Opus 5.5 `<noreply@anthropic.com>`
