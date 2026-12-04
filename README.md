# MOBIUS

**Your music. Your device. Your rules.**

Mobius is a native, offline-first Android music player built with Kotlin, Jetpack Compose and AndroidX Media3.

## Features
- Scan audio stored locally on the phone with Android MediaStore
- All Songs, Albums and search across titles, artists and albums
- Background playback through a MediaSessionService
- Lock-screen, notification and headset media controls
- Shuffle, repeat, seek, previous/next and mini-player
- AMOLED dark interface with crimson accents
- No account, cloud sync, network permission or streaming dependency

## Build locally
1. Open this project in Android Studio.
2. Use JDK 17 and install Android SDK 35.
3. Sync Gradle and run on an Android 8.0+ device.
4. To make an APK, choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## GitHub Actions
Every push and pull request builds a debug APK and uploads it as a workflow artifact. Push a tag to create a GitHub Release with the APK attached:

```bash
git tag v0.1.0
git push origin v0.1.0
```

## Privacy
Mobius reads local audio metadata and plays local audio. It does not upload or transmit your music. Android audio permission is requested at runtime.
