# MiD — Android Minecraft launcher / Rust client

MiD is an unofficial, free, open-source Android launcher built around the Starling/Horizon Rust game client.

## Current build target

- Android package: com.kodacodestudio.mid
- App label: MiD
- Initial ABI: ARM64-v8a (selectable in GitHub Actions)
- Rust game client: pinned Starling source commit in UPSTREAM.md
- Current Rust-engine game target: Minecraft Java Edition 26.3
- Account modes inherited from the upstream port: Microsoft ownership-verified sign-in and local/offline profiles.
- Mods: upstream Horizon content-mod/catalog features supported by this engine build. Native-mod compilation is not enabled until MiD has its own build service.
- Game data: not bundled; downloaded/prepared on the device from Mojang using the player's own legally obtained Java Edition files.

## Build

Open Actions → MiD Android APK → Run workflow in this repository. Choose the device ABI. The workflow clones the exact pinned upstream source, applies MiD's repeatable branding/service patch, builds the native Rust library, packages the APK, verifies its package ID and signature, and uploads the APK as a workflow artifact.

For a local source build, use mid/build-local.sh. It uses the same pinned upstream commit and patch.

## Engine compatibility status

The Rust client is the first integrated backend. A Java compatibility backend for legacy versions and loaders (Fabric/Forge/NeoForge/Quilt/OptiFine) is a separate integration project; it is not represented as already integrated in this initial APK. The version selector must only offer versions the selected backend can actually launch. See ENGINE_SUPPORT.md.

## Branding

MiD uses its own application ID, label, icon, storage folder, updater endpoint, and visual palette. Its code is based on Starling; see UPSTREAM.md and the retained upstream license/notice files in every source build.
