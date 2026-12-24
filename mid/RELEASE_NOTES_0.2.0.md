# MiD 0.2.0

## Included

- MiD application ID, label, icon, storage folder, theme and diagnostics branding.
- Legacy shared-folder migration from Starling to MiD when it is safe to move without overwriting existing data.
- New `.mid` archive extension while keeping legacy `.starling` archive import support.
- Performance-first defaults for new profiles, with user-adjustable graphics settings.
- Content Hub search from the reviewed Horizon/Rust registry and Modrinth.
- Modrinth Java mod checksum validation and safe portable-content conversion; Java bytecode is not executed.
- Cross-version community mod search toggle, plus resource-pack and shader-pack catalogs.
- Telemetry upload and live-player-count requests disabled.
- APK signature, alignment, package ID, version, label and native-library verification in CI.

## Compatibility boundary

The integrated runtime is the native Rust/Vulkan client and launches Minecraft Java Edition 26.3 only. The other-version content switch does not install another game runtime. A full Java runtime/renderer and loader installers are not included in 0.2.0.
