# MOBIUS

**Your music. Your device. Your rules.**

Mobius is a native, offline-first Android music player built with Kotlin, Jetpack Compose and AndroidX Media3.

## Download APK

[**⬇ Download the latest Mobius APK**](https://github.com/suji0028/WebDev/releases/latest/download/app-debug.apk)

See all versions and release notes on the [Releases page](https://github.com/suji0028/WebDev/releases).

> The APK link becomes active after the first successful GitHub Actions build and release.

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
Every push and pull request builds a debug APK and uploads it as a workflow artifact. A successful push to main also publishes or updates the v0.1.0 GitHub Release with the APK attached. Pushing a version tag (for example v0.1.1) publishes a separate versioned release.

## Privacy
Mobius reads local audio metadata and plays local audio. It does not upload or transmit your music. Android audio permission is requested at runtime.
