# MiD upstream and source notice

MiD's first Android Rust game engine is based on **Starling**, the Android port of Horizon.

- Upstream repository: https://github.com/starling-client/starling
- Upstream branch: starling
- Pinned source commit: 1541394ca139a7309c1532af067bee869622fb90
- Exact source snapshot: https://github.com/starling-client/starling/tree/1541394ca139a7309c1532af067bee869622fb90
- MiD modifications: mid/branding/patch_mid.py
- Reproducible build: .github/workflows/mid-android.yml

The upstream license is PolyForm Shield 1.0.0 with Starling Additional Terms 1.0. The MiD fork must remain free, publicly source-available, and must preserve the required notice and attribution. MiD is unofficial and is not associated with Mojang or Microsoft. It does not bundle Minecraft game files, account credentials, or copyrighted game assets. Players prepare game resources from their own legally obtained copy.

The exact upstream license and third-party notices are copied into the build workspace from the pinned source before compilation. Do not remove or replace them.

MiD's visible branding does not rename upstream JNI package paths, Java class names, internal Rust modules or legacy archive identifiers required to keep native libraries, old worlds and file imports compatible. The app-facing UI labels, application ID, icon, shared data-folder display name and new archive extension are MiD-branded.
