# MiD engine and version compatibility

## Backends

| Backend | What it runs | State |
|---|---|---|
| MiD Rust/Vulkan | Native Rust client; exact validated Minecraft game revisions | Integrated: `26.3` |
| Java compatibility | Vanilla Java Edition plus Java mod loaders | Not integrated |

The Rust client is not a JVM launcher. It does not load arbitrary Java game jars. The all-version Java selector depends on a separately embedded Android Java runtime and rendering backend; it cannot be implemented by displaying version names alone.

## Version list policy

- The currently selectable Rust game target is `26.3`.
- Other versions may appear in a future metadata browser, but remain non-selectable until a backend for that exact version passes launch tests.
- The **Other game versions** switch in the content catalog filters resource packs and Java mod projects. It does not change the installed game version.
- Versions, loaders and mod files must be checked independently; Minecraft game-version compatibility is not the same as data-pack/mod compatibility.

## Community mods

The Mods catalog now combines:
- MiD's reviewed Horizon/Rust content and native mod registry.
- Modrinth Java mod projects for the portable 1.21+ data formats.

For Modrinth mods, the installer downloads the chosen jar, checks its checksum, reads its contents with the upstream port-checker, and only installs supported data. Blocks, items, recipes, tags, loot and world-generation may port when the checker reports support. Java bytecode, Mixins, performance mods, libraries with no portable content, custom machines/entities and unsupported hooks do not become executable Rust mods. A failed/unsupported check blocks installation. Results display their source and compatibility warning.

Resource packs and shader packs remain installable through their supported formats and checksum-verified sources. Modrinth projects made for other Minecraft versions are shown only when **Other game versions** is enabled, and may render incorrectly.

## Performance-first defaults

New or previously unset MiD profiles start with Super Performance enabled. It caps render distance at 8 and simulation distance at 6, disables clouds, smooth lighting, entity shadows and menu blur, uses the fast graphics preset, and disables game animations. The user can change the profile in MiD settings. This is a mobile-oriented starting point, not a promise of a particular FPS on every device.

## Java backend requirements

1. Integrate and pin an Android Java runtime/renderer under a compatible license.
2. Route each game version to a tested Java runtime and graphics path.
3. Support and test loader combinations separately: Fabric, Forge, NeoForge, Quilt, OptiFine and others.
4. Keep version-specific libraries and assets isolated per profile.
5. Test login, worlds, controls, memory use, GPU compatibility and performance on real devices.

## Authentication and game files

Minecraft assets are not bundled. Players prepare resources from their own legally obtained copy. Microsoft ownership checks remain enabled for online-mode services. Offline profiles are for local singleplayer and offline-mode servers.
