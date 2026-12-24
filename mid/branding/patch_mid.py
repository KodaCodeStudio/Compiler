#!/usr/bin/env python3
"""Apply MiD's reproducible branding and first-party endpoints to the pinned Starling source."""
from __future__ import annotations
import re
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path.cwd()

def replace_once(path: Path, old: str, new: str, label: str) -> None:
    text = path.read_text(encoding="utf-8")
    count = text.count(old)
    if count != 1:
        raise SystemExit(f"MiD patch expected exactly one {label} in {path}, found {count}")
    path.write_text(text.replace(old, new), encoding="utf-8")

def replace_in_file(path: Path, old: str, new: str) -> None:
    text = path.read_text(encoding="utf-8")
    if old in text:
        path.write_text(text.replace(old, new), encoding="utf-8")

def make_icon() -> None:
    size = 512
    base = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    pix = base.load()
    top, bottom = (7, 15, 29), (18, 35, 58)
    for y in range(size):
        t = y / (size - 1)
        color = tuple(round(top[i] * (1 - t) + bottom[i] * t) for i in range(3))
        for x in range(size):
            pix[x, y] = (*color, 255)
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((70, 42, 470, 445), fill=(73, 255, 224, 78))
    gd.ellipse((180, 120, 510, 470), fill=(128, 108, 255, 62))
    base = Image.alpha_composite(base, glow.filter(ImageFilter.GaussianBlur(54)))
    draw = ImageDraw.Draw(base)
    draw.rounded_rectangle((36, 36, 476, 476), radius=112, outline=(109, 255, 230, 220), width=8)
    draw.rounded_rectangle((58, 58, 454, 454), radius=92, outline=(132, 164, 255, 105), width=3)
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 270)
    except OSError:
        font = ImageFont.load_default()
    box = draw.textbbox((0, 0), "M", font=font)
    tw, th = box[2] - box[0], box[3] - box[1]
    draw.text(((size - tw) / 2 - box[0], (size - th) / 2 - box[1] - 12), "M",
              font=font, fill=(229, 255, 250, 255), stroke_width=3, stroke_fill=(65, 220, 204, 255))
    for folder, dimension in (("48x48", 48), ("128x128", 128), ("256x256", 256)):
        out = ROOT / "packaging" / "icons" / "hicolor" / folder / "apps" / "mid.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        base.resize((dimension, dimension), Image.Resampling.LANCZOS).save(out, format="PNG", optimize=True)

def main() -> None:
    build = ROOT / "packaging/android/build_apk.py"
    replace_once(build, 'APPLICATION_ID = "io.github.juanluci.starling"',
                 'APPLICATION_ID = "com.kodacodestudio.mid"', "application id")
    replace_once(build, 'LABEL = "Starling"', 'LABEL = "MiD"', "app label")
    replace_once(build, 'VERSION_NAME = "0.9.0"', 'VERSION_NAME = "0.2.0"', "app version")
    replace_once(build, 'VERSION_CODE = 14', 'VERSION_CODE = 2', "version code")
    replace_once(build, 'apk = out / f"starling', 'apk = out / f"mid', "APK filename")
    replace_once(build, '"horizon.png"', '"mid.png"', "launcher icon source")

    releases = ROOT / "crates/horizon-client/src/starling_releases.rs"
    replace_once(
        releases,
        'pub const REPOSITORIES: [&str; 2] = ["starling-client/starling", "JuanLuci/starling"];',
        'pub const REPOSITORIES: [&str; 1] = ["KodaCodeStudio/Compiler"];\\n\\n/// The repository for MiD APK releases, separate from native mod builds.\\npub const UPDATE_REPOSITORIES: [&str; 1] = ["midxbro/MiD"];',
        "update repository list",
    )
    replace_in_file(releases, '"starling-{version}-{abi}.apk"', '"MiD-{version}-{abi}.apk"')
    replace_in_file(releases, '"starling-', '"MiD-')
    replace_in_file(
        releases,
        'https://raw.githubusercontent.com/starling-client/starling/starling/packaging/android/build-server.txt',
        'https://raw.githubusercontent.com/KodaCodeStudio/Compiler/main/mid/build-server.txt',
    )
    replace_in_file(releases, "A Starling release's APK.", "A MiD release's APK.")

    update_offer = ROOT / "crates/horizon-client/src/game/starling/update_offer.rs"
    replace_once(
        update_offer,
        'for repository in releases::REPOSITORIES {',
        'for repository in releases::UPDATE_REPOSITORIES {',
        "use the MiD APK release repository",
    )
    replace_once(
        update_offer,
        'if errors.len() == releases::REPOSITORIES.len() {',
        'if errors.len() == releases::UPDATE_REPOSITORIES.len() {',
        "count MiD APK release repositories",
    )
    replace_once(
        update_offer,
        '.timeout(Duration::from_secs(15))',
        '.timeout(Duration::from_secs(3))',
        "startup update-check timeout",
    )
    replace_once(
        update_offer,
        'use std::time::{Duration, SystemTime, UNIX_EPOCH};',
        'use std::time::Duration;',
        "startup update-check imports",
    )
    replace_once(
        update_offer,
        '/// How long Tomorrow keeps the prompt away.\nconst LATER: Duration = Duration::from_secs(24 * 60 * 60);\n\n',
        '',
        "check updates on every launch",
    )
    replace_once(
        update_offer,
        '/// Written by Tomorrow: the time (Unix seconds) before which the prompt is not made.\nfn later() -> PathBuf {\n    horizon_client::logging::private_home().join("update-later")\n}\n\nfn now() -> u64 {\n    SystemTime::now()\n        .duration_since(UNIX_EPOCH)\n        .map_or(0, |d| d.as_secs())\n}\n\n',
        '',
        "remove daily update snooze",
    )
    replace_once(
        update_offer,
        '            let until = std::fs::read_to_string(later())\n                .ok()\n                .and_then(|t| t.trim().parse::<u64>().ok());\n            if until.is_some_and(|t| now() < t) {\n                return;\n            }\n',
        '',
        "check for updates on every app start",
    )
    replace_once(
        update_offer,
        '&["Update", "Tomorrow", "No"]',
        '&["Update", "Later", "No"]',
        "per-launch update prompt action",
    )
    replace_once(
        update_offer,
        '            (Stage::Ask, 1) => {\n                let _ = std::fs::write(later(), (now() + LATER.as_secs()).to_string());\n                offer.stage = None;',
        '            (Stage::Ask, 1) => {\n                offer.stage = None;',
        "dismiss update prompt for this launch only",
    )
    replace_in_file(
        update_offer,
        "Tomorrow asks again in a day; No, at the next start.",
        "Later closes this prompt; every new app launch checks again.",
    )

    update_ui = ROOT / "crates/horizon-client/src/game/starling/update_offer.rs"
    text = re.sub(r"\bStarling\b", "MiD", update_ui.read_text(encoding="utf-8"))
    update_ui.write_text(text, encoding="utf-8")

    java_root = ROOT / "packaging/android/java/io/github/juanluci/starling"
    for path in java_root.glob("*.java"):
        text = path.read_text(encoding="utf-8")
        text = re.sub(r"\bStarling\b", "MiD", text)
        text = text.replace('"StarlingDev"', '"MiDDev"').replace('"StarlingPreview"', '"MiDPreview"')
        text = text.replace('"Starling"', '"MiD"').replace('"starling-', '"mid-')
        path.write_text(text, encoding="utf-8")

    telemetry = ROOT / "crates/horizon-telemetry/src/lib.rs"
    replace_once(
        telemetry,
        'pub fn endpoint() -> Option<String> {\n    resolve(std::env::var("HORIZON_TELEMETRY_URL").ok().as_deref())\n}',
        'pub fn endpoint() -> Option<String> {\n    None\n}',
        "telemetry upload endpoint",
    )

    live = ROOT / "crates/horizon-telemetry/src/live.rs"
    replace_once(
        live,
        'pub fn send(endpoint: &str, ping: &Ping) -> Result<(), String> {\n    agent()\n        .post(&format!("{endpoint}/v1/live"))\n        .set("Content-Type", "application/json")\n        .send_string(&serde_json::to_string(ping).map_err(|e| e.to_string())?)\n        .map(drop)\n        .map_err(|e| e.to_string())\n}',
        'pub fn send(_endpoint: &str, _ping: &Ping) -> Result<(), String> {\n    Ok(())\n}',
        "anonymous live telemetry sender",
    )
    replace_once(
        live,
        'pub fn fetch(endpoint: &str) -> Result<Count, String> {\n    let body = agent()\n        .get(&format!("{endpoint}/v1/live"))\n        .call()\n        .map_err(|e| e.to_string())?\n        .into_string()\n        .map_err(|e| e.to_string())?;\n    serde_json::from_str(&body).map_err(|e| e.to_string())\n}',
        'pub fn fetch(_endpoint: &str) -> Result<Count, String> {\n    Ok(Count::default())\n}',
        "live player count fetch",
    )

    theme = ROOT / "crates/horizon-theme/src/lib.rs"
    theme_text = theme.read_text(encoding="utf-8")
    start = theme_text.index("pub const DARK: Palette = Palette {")
    end = theme_text.index("};", start) + 2
    dark = theme_text[start:end]
    palette = {
        "page": "080B14", "plate_soft": "121B2A", "plate": "18273A",
        "surface": "0D1522", "rule": "26384B", "ink": "EAF7FF",
        "ink_soft": "B7D3E2", "muted": "7898AD", "accent": "5CF2D6",
        "on_accent": "07151B", "danger": "FF718D", "success": "54E39A",
    }
    for field, color in palette.items():
        dark, count = re.subn(rf"(?m)^(\s*{re.escape(field)}:\s*)0x[0-9a-fA-F]{{6}}", rf"\g<1>0x{color}", dark)
        if count != 1:
            raise SystemExit(f"MiD theme patch expected one DARK.{field}, found {count}")

    theme.write_text(theme_text[:start] + dark + theme_text[end:], encoding="utf-8")

    # Replace the standalone upstream product name in Rust-side UI strings and diagnostic text.
    # Lowercase file extensions and JNI/package identifiers are intentionally retained.
    rust_sources = ROOT / "crates/horizon-client/src"
    rust_files = list((rust_sources / "game/starling").rglob("*.rs"))
    rust_files += list((rust_sources / "ha_launcher").rglob("*.rs"))
    rust_files += [rust_sources / "starling_releases.rs"]
    for path in rust_files:
        if not path.is_file():
            continue
        text = path.read_text(encoding="utf-8")
        branded = re.sub(r"\bStarling\b", "MiD", text)
        if branded != text:
            path.write_text(branded, encoding="utf-8")

    # Keep the app-facing identity MiD while retaining upstream namespaces, license notices,
    # JNI symbols and legacy file formats needed to read old data safely.
    manifest = ROOT / "packaging/android/AndroidManifest.xml"
    replace_in_file(manifest, "The Starling folder", "The MiD folder")
    replace_in_file(manifest, "shared to\n     Starling", "shared to\n     MiD")
    replace_in_file(manifest, "Starling's own extension", "MiD's own extension")
    replace_in_file(manifest, "Starling's folder", "MiD's folder")

    replace_once(
        manifest,
        '                <data android:pathPattern=".*\\\\.starling" />',
        '                <data android:pathPattern=".*\\\\.mid" />\n'
        '                <data android:pathPattern=".*\\\\..*\\\\.mid" />\n'
        '                <data android:pathPattern=".*\\\\..*\\\\..*\\\\.mid" />\n'
        '                <data android:pathPattern=".*\\\\.starling" />',
        "MiD archive extension with legacy support",
    )
    replace_in_file(
        manifest,
        "MiD's own extension (.starling: any of them, told apart by what it holds)",
        "MiD archive extension (.mid; legacy .starling files remain supported)",
    )
    replace_in_file(manifest, "@style/Starling.Game", "@style/MiD.Game")

    diagnostics = ROOT / "packaging/android/res/values/diagnostics.xml"
    replace_in_file(diagnostics, "Starling did not finish starting", "MiD did not finish starting")
    replace_in_file(diagnostics, "Starling starts with", "MiD starts with")

    for theme_path in (
        ROOT / "packaging/android/res/values/themes.xml",
        ROOT / "packaging/android/res/values-v31/themes.xml",
    ):
        replace_in_file(theme_path, "Starling.Game", "MiD.Game")

    folders = ROOT / "packaging/android/res/values/folders.xml"
    replace_once(
        folders,
        "choose Starling in its menu.",
        "choose MiD in its menu.",
        "game-folder picker label",
    )

    onboarding = ROOT / "crates/horizon-client/src/game/starling/setup/onboarding.rs"
    replace_in_file(onboarding, '"Starling: ', '"MiD: ')

    # The public shared-storage folder is MiD/. Migrate old data once, without overwriting it.
    activity = java_root / "StarlingActivity.java"
    replace_once(
        activity,
        '        return allowed\n'
        '                ? new File(Environment.getExternalStorageDirectory(), name).getPath()\n'
        '                : null;',
        '        File root = Environment.getExternalStorageDirectory();\n'
        '        File current = new File(root, name);\n'
        '        String legacyName = id.endsWith(".dev") ? "StarlingDev"\n'
        '                : id.endsWith(".preview") ? "StarlingPreview" : "Starling";\n'
        '        File legacy = new File(root, legacyName);\n'
        '        if (!current.exists() && legacy.isDirectory()) {\n'
        '            legacy.renameTo(current);\n'
        '        }\n'
        '        return allowed ? current.getPath() : null;',
        "legacy game-folder migration",
    )

    # Show more community mods. Java jars are only inspected and ported as data; bytecode is
    # never executed by the Rust engine. The existing installer rejects unsupported/code-only mods.
    catalog = ROOT / "crates/starling-catalog/src/lib.rs"
    replace_once(
        catalog,
        '        Shelf::Mods => {\n'
        '            // Left out first, then paged: a page that lost all its rows would look like the end.\n'
        '            let mut query = Query::new(text, Kind::Mod);\n'
        '            query.limit = usize::MAX;\n'
        '            Ok(Registry\n'
        '                .search(&query)?\n'
        '                .into_iter()\n'
        '                .filter(|p| p.support().installable())\n'
        '                .filter(|p| NATIVE_MODS_BUILD || !is_native_mod(p))\n'
        '                .filter(|p| !hidden_native_mod(p))\n'
        '                .skip(offset)\n'
        '                .take(limit)\n'
        '                .collect())\n'
        '        }\n',
        '        Shelf::Mods => {\n'
        '            // Reviewed native mods first, then Java mods whose portable content can be checked.\n'
        '            let mut query = Query::new(text, Kind::Mod);\n'
        '            query.limit = usize::MAX;\n'
        '            let registry = Registry.search(&query).map(|rows| {\n'
        '                rows.into_iter()\n'
        '                    .filter(|p| p.support().installable())\n'
        '                    .filter(|p| NATIVE_MODS_BUILD || !is_native_mod(p))\n'
        '                    .filter(|p| !hidden_native_mod(p))\n'
        '                    .collect::<Vec<_>>()\n'
        '            });\n'
        '            let (registry_rows, registry_error) = match registry {\n'
        '                Ok(rows) => (rows, None),\n'
        '                Err(error) => (Vec::new(), Some(error)),\n'
        '            };\n'
        '            let registry_count = registry_rows.len();\n'
        '            let mut page = registry_rows.into_iter().skip(offset).take(limit).collect::<Vec<_>>();\n'
        '            if page.len() < limit {\n'
        '                let mut java_query = Query::new(text, Kind::Mod);\n'
        '                java_query.everything = everything;\n'
        '                java_query.offset = offset.saturating_sub(registry_count);\n'
        '                java_query.limit = limit - page.len();\n'
        '                match Modrinth.search(&java_query) {\n'
        '                    Ok(rows) => page.extend(rows.into_iter().filter(|p| p.support().installable())),\n'
        '                    Err(error) if page.is_empty() => {\n'
        '                        return Err(registry_error.unwrap_or(error));\n'
        '                    }\n'
        '                    Err(_error) => {},\n'
        '                }\n'
        '            }\n'
        '            Ok(page)\n'
        '        }\n',
        "Mods catalog search",
    )

    # First-run performance profile: keep the game responsive on mobile hardware.
    settings = ROOT / "crates/horizon-client/src/ha_launcher/catalog.rs"
    replace_once(
        settings,
        '        let mut config: Self = serde_json::from_value(value.clone()).unwrap_or_default();',
        '        let mut config: Self = serde_json::from_value(value.clone()).unwrap_or_default();\n'
        '        if value.get("super_perf_mode").is_none() {\n'
        '            config.super_perf_mode = true;\n'
        '        }\n'
        '        if value.get("disable_game_animations").is_none() {\n'
        '            config.disable_game_animations = true;\n'
        '        }',
        "first-run performance defaults",
    )

    catalog_ui = ROOT / "crates/horizon-client/src/game/starling/mod_catalog.rs"
    replace_once(
        catalog_ui,
        'let about = starling_catalog::caution(project).unwrap_or_else(|| project.summary.clone());',
        'let versions = if project.game_versions.len() > 4 {\n'
        '            format!("{} +{} more", project.game_versions.iter().take(4).cloned().collect::<Vec<_>>().join(", "), project.game_versions.len() - 4)\n'
        '        } else {\n'
        '            project.game_versions.join(", ")\n'
        '        };\n'
        '        let versions = if versions.is_empty() { "unknown".to_owned() } else { versions };\n'
        '        let loaders = if project.loaders.is_empty() { "unspecified".to_owned() } else { project.loaders.join(", ") };\n'
        '        let summary = starling_catalog::caution(project).unwrap_or_else(|| project.summary.clone());\n'
        '        let about = format!("[{}] MC {} | {} | {}", project.source.label(), versions, loaders, summary);',
        "catalog source, game-version and loader metadata",
    )
    replace_once(
        catalog_ui,
        '    if card.shelf == Shelf::ResourcePacks {\n'
        '        let name = if card.everything {\n'
        '            "Other game versions: On"\n'
        '        } else {\n'
        '            "Other game versions: Off"\n'
        '        };',
        '    if matches!(card.shelf, Shelf::ResourcePacks | Shelf::Mods) {\n'
        '        let name = if card.everything {\n'
        '            "Other game versions: On"\n'
        '        } else {\n'
        '            "Other game versions: Off"\n'
        '        };',
        "catalog other-version toggle for mods",
    )
    replace_once(catalog_ui, '"Catalog",', '"MiD Content Hub",', "catalog title")
    replace_once(
        catalog_ui,
        '    pub(super) fn open_catalog_on(&mut self, shelf: Shelf) {\n'
        '        self.catalog.shelf = shelf;\n'
        '        self.open_catalog();\n'
        '    }',
        '    pub(super) fn open_catalog_on(&mut self, shelf: Shelf) {\n'
        '        self.catalog.shelf = shelf;\n'
        '        self.catalog.everything = matches!(shelf, Shelf::Mods | Shelf::ResourcePacks);\n'
        '        self.open_catalog();\n'
        '    }',
        "show compatible community mod versions by default",
    )

    make_icon()
    print("MiD branding, update endpoint, package id, icon and dark palette applied.")

if __name__ == "__main__":
    main()
