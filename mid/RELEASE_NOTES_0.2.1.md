# MiD 0.2.1

## Included

- Version bump to 0.2.1 (Android version code 3).
- Lightweight release check on every app launch, using the existing native update prompt.
- Checks only `midxbro/MiD`; runs in the background with a 3-second request timeout.
- Offline connections and repositories with no published release are ignored without interrupting startup.
- Update assets are selected by installed ABI and must use `MiD-{version}-{abi}.apk`.

## Compatibility

The existing Rust/Vulkan runtime and 26.3 game target are unchanged. This release adds no new game backend.
