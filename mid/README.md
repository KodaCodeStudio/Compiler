# MiD — Android Minecraft launcher / Rust client

MiD is an unofficial Android launcher built around a native Rust/Vulkan Minecraft Java Edition client. It is rebranded for MiD, keeps upstream attribution and license notices, and does not bundle Minecraft assets.

## Android build

- App name: MiD
- Package: `com.kodacodestudio.mid`
- First validated game target: Minecraft Java Edition `26.3`
- First validated ABI: `arm64-v8a`
- Game resources are prepared on-device from the player's own legally obtained Minecraft files.
- Sign-in uses the upstream ownership-verified Microsoft flow; local/offline profiles are for local play and offline-mode servers only.

## Included features

- Per-profile worlds and settings, touch controls, controller support, graphics settings and Vulkan rendering.
- A performance-first profile on first launch: lower render/simulation distance, reduced effects and animations. It can be changed later in MiD's settings.
- In-game content catalog with Horizon's reviewed Rust-engine mods plus Modrinth Java mods that can be safely ported as supported data. A Java mod's bytecode is **not** executed; jars are checked and unsupported/code-only mods are refused.
- Modrinth resource packs and shader packs, with version compatibility warnings and install/remove support.
- Telemetry uploads and live-player count fetching are disabled in the MiD patch.

## Version support

The Rust backend can launch only the exact game versions built and validated for it. In this build that is `26.3`. The catalog's **Other game versions** switch reveals older/newer content projects, not additional playable game versions. See [ENGINE_SUPPORT.md](ENGINE_SUPPORT.md).

A Java runtime/renderer backend is not integrated. Vanilla Java versions and Java loaders such as Fabric, Forge, NeoForge, Quilt and OptiFine cannot be launched by the Rust engine. Adding them requires a separate Java backend, runtime packaging, renderer integration, version routing and device tests; the selector will not pretend those versions are installed.

## Build

Run **Actions → MiD Android APK → Run workflow** in this repository and choose an ABI. The workflow checks out the pinned upstream source, applies the MiD patch, builds the native library, packages and verifies the APK, then uploads it as an artifact.

For local builds, use `mid/build-local.sh`. See [UPSTREAM.md](UPSTREAM.md) for the pinned source and license notices.
