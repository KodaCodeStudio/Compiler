# Task Manager

A lightweight Android task and startup monitor with a Rust native core.

## Features
- Live device RAM, CPU and storage overview.
- Installed user-app list with recent-use information (Usage Access is optional).
- Boot receiver inventory for user-installed apps.
- Root-only enable/disable controls for individual boot receivers.
- App details shortcut for normal Android app management.

## Android restrictions
Android does not let ordinary third-party apps silently stop other apps or change their startup receivers. Startup receiver toggles therefore require a rooted device and explicit root approval. Without root, the app remains read-only for startup entries and links to Android's app settings. Per-app memory/process control is not advertised because modern Android restricts those details.

## Build
The GitHub Actions workflow builds a debug-signed APK for arm64-v8a and armeabi-v7a. The Rust core is built with cargo-ndk and then packaged by Gradle.

Package: `com.kodacode.taskmanager`

Build trigger: Android APK pipeline.
