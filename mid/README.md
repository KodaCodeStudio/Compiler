# MiD 0.2.1 — Android Minecraft launcher / Rust client

MiD is an unofficial Android launcher around a native Rust/Vulkan Minecraft Java Edition client. User-facing name, package, icon, update identity, storage folder and theme are branded as MiD. Required upstream notices and internal JNI/package identifiers remain intact so the native Android bridge keeps working.

## Release identity

- App: **MiD 0.2.1**
- Android package: `com.kodacodestudio.mid`
- Version code: `2`
- First ABI build target: `arm64-v8a`
- Current integrated Rust game target: Minecraft Java Edition `26.3`
- Minimum Android SDK: `26`
- Game resources are prepared on-device from the player's own legally obtained Minecraft files; no game assets are bundled.

## 0.2.1 changes

- Rebranded launcher identity, app icon, dark aqua palette, system folder name and user-facing diagnostics/update text.
- Migrates an existing shared `Starling` folder to `MiD` only when the destination does not already exist; legacy `.starling` archives remain readable while `.mid` is registered as the new MiD archive extension.
- Performance-first defaults for new profiles: Super Performance mode, reduced render/simulation distance, fewer effects and disabled game animations. Players can change settings later.
- Content Hub includes the reviewed Horizon/Rust registry and Modrinth's Java mod projects. The Mods and Resource Packs shelves default to showing community projects across Minecraft versions with compatibility warnings; the **Other game versions** switch can narrow results to the integrated game target.
- Java mod jars are checksum-checked and inspected by the native content-port checker. Only supported portable content is imported; Java bytecode, Mixins and unsupported code features are not executed.
- Modrinth resource packs and shader packs remain available with compatibility warnings, checked downloads and install/remove management.
- Every app launch checks `midxbro/MiD` releases in the background; requests time out after 3 seconds, and offline/no-release cases are silently ignored. A newer matching APK is offered through Android's installer.
- Telemetry uploads and live-player-count fetching are disabled by the MiD patch.
- The APK verification workflow checks package ID, label, version name/code, APK signature/alignment and the native game library before publishing the workflow artifact.

## What can actually launch

The Rust backend currently launches the integrated target `26.3` only. The content browser may show mods/resource packs made for other game versions, but that does **not** mean those game versions can be installed or launched.

A Java runtime/renderer backend is not integrated yet. Vanilla Java versions and loaders such as Fabric, Forge, NeoForge, Quilt and OptiFine are not launchable by this Rust engine. The version selector must not enable those combinations until a Java backend is embedded and tested. See [ENGINE_SUPPORT.md](ENGINE_SUPPORT.md).

## Build and verification

Open **Actions → MiD Android APK → Run workflow** and select a device ABI. The workflow checks out the pinned source revision, applies the repeatable MiD patch, builds the native Rust client, packages the APK, then verifies the APK before uploading it.

The APK artifact is named `MiD-0.2.1-arm64-v8a.apk` for the default ABI. GitHub Actions also publishes `MiD-Source-Notice.zip` with the exact source patch and upstream license notices.

For local source builds, run `mid/build-local.sh`. See [UPSTREAM.md](UPSTREAM.md) for the pinned source and attribution terms.
