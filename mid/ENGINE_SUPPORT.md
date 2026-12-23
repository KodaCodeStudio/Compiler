# MiD engine and version compatibility plan

## Backend routing

MiD is designed as a dual-backend launcher, but backend presence is an engineering fact, not a UI promise.

| Backend | Intended use | State in the first MiD build |
|---|---|---|
| Horizon/Starling Rust | Native gameplay on Android, low overhead, Vulkan | Integrated source/build path; current game target is Java Edition 26.3 |
| Java compatibility backend | Legacy Java versions and Java mod-loader ecosystems | Not integrated yet; must be ported/embedded and tested before it can be selected |

## Version policy

- Show only exact versions validated by the selected backend.
- Do not label world-upgrade compatibility as game-version launch compatibility.
- Do not claim all versions until each client version, its libraries, rendering path and mod-loader combinations have launch tests.
- Keep worlds in vanilla-compatible formats and back up worlds before version upgrades.
- A mod listing must match both Minecraft version and loader/backend. Unknown compatibility is shown as unknown, never as compatible.

## First release scope

The first APK uses the integrated Rust backend and only exposes the game target that its upstream source supports. It includes the existing profile, Microsoft sign-in, offline/local profile, touch-control, content-mod and shader workflows that survive the MiD patch. The initial APK is not an all-version Java launcher.

## Legacy backend integration requirements

1. Choose an open-source Android Java runtime/renderer backend and pin its exact source revision and license.
2. Embed it behind a stable MiD engine interface; avoid asking the user to install a second launcher.
3. Route each Minecraft version to a tested backend based on Java runtime, rendering requirements and loader.
4. Share profile storage and a consistent MiD UI without sharing authentication tokens between engines.
5. Publish compatibility tests for vanilla, Fabric, Forge, NeoForge, Quilt and OptiFine separately.
6. Test offline local profiles without bypassing Microsoft ownership checks for online-mode services.

## Authentication

Offline profiles are for local singleplayer and servers configured for offline-mode. They are not Microsoft account substitutes and must not be presented as a way to access online-mode servers without ownership verification.
