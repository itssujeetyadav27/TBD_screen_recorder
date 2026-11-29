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

- **Minimum Android Version (`minSdk`):** **Android 8.0 (API 26 - Oreo)**
- **Target Android Version (`targetSdk`):** **Android 14 (API 34)**

### Why API 26 (Android 8.0)?
- **Maximum Device Reach:** Supports ~90%+ of active Android devices worldwide.
- **Required System APIs:** Android 8.0 introduced **Notification Channels** and mandatory **Foreground Services**, which are core architectural requirements for stable background screen recording.
- **Modern Compatibility:** Fully compatible with modern Android security models, permission handling, and scoped storage guidelines up to Android 14 and 15 without hitting breaking API deprecations.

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
│   ├── build.gradle.kts        # App-level build configuration (minSdk 26, targetSdk 34)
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
