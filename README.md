# Task Manager

Lightweight Android system monitor and optimizer with a Rust native core.

## Features
- Live RAM, CPU and storage overview.
- User-app manager: force-stop selected apps and open app details.
- Startup receiver controls directly inside the app.
- Advanced per-app service component controls for user-installed apps.
- Reversible UI animation profiles (0x, 0.5x, original).
- Root support plus optional Shizuku / ADB shell access.

## Advanced access
Android restricts ordinary apps from disabling other apps' components. To use Startup and Advanced Services on a non-rooted phone, install Shizuku, start it with Wireless debugging (Android 11+), then approve Task Manager's permission request. On rooted phones, grant root access. The app never pretends these controls work without elevated access.

Shizuku project: https://shizuku.rikka.app/

## Safety
System packages are excluded from app and service disabling. Services are opt-in because disabling one can break notifications, sync or other app features. RAM is managed by Android; aggressively killing cached apps can make the phone slower, so the app only force-stops apps selected by the user. No automatic background cleaner or kernel tweaks are run.

## Build
GitHub Actions builds a debug APK for arm64-v8a and armeabi-v7a. Rust native metrics are compiled with cargo-ndk; Gradle packages the app and Shizuku integration.

Package: `com.kodacode.taskmanager`
