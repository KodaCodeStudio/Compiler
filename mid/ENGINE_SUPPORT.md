# MiD 0.2.1 — engine and compatibility matrix

## Game backends

| Backend | Runtime | Current state | Launchable game versions |
|---|---|---|---|
| MiD Rust/Vulkan | Native Rust client | Integrated | `26.3` |
| Java compatibility | Android JVM + Java renderer | Not integrated | None |

The Rust engine is not a JVM launcher. A dropdown populated from Mojang metadata is not enough to support a version: the corresponding client, libraries, asset pipeline, loader and renderer must be integrated and tested.

## Version selector rules

- Only exact backend/version combinations that pass launch tests may be selectable.
- MiD 0.2.1's playable version is `26.3` on the Rust backend.
- The Content Hub's **Other game versions** filter controls mod/resource-pack search only. It does not switch the game's runtime.
- Metadata for unsupported Java versions may be researched, but should remain visibly unavailable until the Java backend exists.
- Do not mix mod loader compatibility with vanilla client-version support.

## Mods and community content

The in-game Content Hub combines:
- Horizon's reviewed Rust-native/content mod registry.
- Modrinth Java mod projects that the native content-port checker can inspect and convert.

Modrinth jars are downloaded with published checksums, inspected and converted to portable data. The result may include blocks, items, recipes, tags, loot or world-generation when the checker reports support. Java bytecode is never executed. Fabric, Forge, NeoForge and Quilt are recognised as input mod ecosystems for this *data-porting* route, not as Java runtimes installed into MiD. Mixins, performance mods, Java libraries without portable content and code-only features are not runnable through this path.

The Mods and Resource Packs shelves default to searching across community content versions. Turning **Other game versions** off narrows those searches to the integrated game target. Every result's source and compatibility warning should be preserved.

Resource packs and shader packs use supported Modrinth/Horizon sources, checksum-verified downloads and install/remove tracking. A pack targeting another game version may still display incorrectly.

## Performance profile

New or previously unset launcher profiles start with Super Performance enabled. It caps render distance at 8 and simulation distance at 6, disables clouds, smooth lighting, entity shadows and menu blur, uses the fast graphics preset and disables game animations. The player can change the profile later. It is a safe starting point, not an FPS guarantee.

## Still required for full multi-version Java support

1. Embed and pin an Android Java runtime and compatible renderer under an appropriate license.
2. Integrate the official version manifests, per-version libraries/assets, Java launch arguments and native libraries.
3. Implement isolated installs/profiles and runtime routing.
4. Integrate loader installers for Fabric, Forge, NeoForge, Quilt and OptiFine individually.
5. Test account auth, controls, graphics, memory limits, world opening and updates on real devices.
6. Only then mark each combination selectable.

## Accounts and game files

Minecraft assets are not bundled. Players prepare game resources from their own legally obtained copy. Microsoft ownership verification remains enabled for online-mode services. Local/offline profiles are for local singleplayer and servers configured for offline mode.

## Startup update check

MiD checks `midxbro/MiD` on every launch in a background thread. The request is limited to 3 seconds; no connection or no published release is silently ignored. Release assets must be named `MiD-{version}-{abi}.apk` for the installed ABI.
