# MiD

MiD is a lightweight Minecraft Java launcher built with Tauri, Rust and a vanilla HTML/CSS/JS interface.

Windows x64 builds are produced by GitHub Actions. The workflow verifies the PE architecture before uploading the standalone `MiD.exe`.

## Publisher setup (one-time; players do not paste keys)

- Set GitHub repository Actions variables `MID_MICROSOFT_CLIENT_ID` and `MID_ELY_CLIENT_ID` to the publisher's registered public OAuth application IDs.
- Set `MID_ELY_REDIRECT_URI` to `http://127.0.0.1:24864/oauth/ely` and register that exact redirect URI in the Ely.by application.
- Set the Railway service's private variables `CURSEFORGE_API_KEY`, `ELY_BY_CLIENT_ID`, `ELY_BY_CLIENT_SECRET`, and `ELY_BY_REDIRECT_URI`. Never commit provider secrets to this repository or the launcher binary.
- Set the GitHub Actions variable `MID_AUTH_API_BASE` to the Railway HTTPS service URL.

Microsoft and Ely.by OAuth identifiers are publisher configuration, not per-player settings. Ely.by's client secret and the CurseForge Core API key remain server-side.

## RAM

MiD detects physical RAM on Windows and recommends total memory minus a 2 GiB OS reserve. Automatic mode is enabled by default; the safe fallback/default is 3 GiB.

## Security

Account tokens are stored in Windows Credential Manager. CurseForge requests are proxied through the secure API, keeping the Core API key out of the public EXE. The UI stays vanilla and lightweight.
