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
    for folder, dimension in (("mipmap-mdpi", 48), ("mipmap-xxhdpi", 128), ("mipmap-xxxhdpi", 256)):
        out = ROOT / "packaging" / "icons" / "hicolor" / folder / "apps" / "mid.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        base.resize((dimension, dimension), Image.Resampling.LANCZOS).save(out, format="PNG", optimize=True)

def main() -> None:
    build = ROOT / "packaging/android/build_apk.py"
    replace_once(build, 'APPLICATION_ID = "io.github.juanluci.starling"',
                 'APPLICATION_ID = "com.kodacodestudio.mid"', "application id")
    replace_once(build, 'LABEL = "Starling"', 'LABEL = "MiD"', "app label")
    replace_once(build, 'VERSION_NAME = "0.9.0"', 'VERSION_NAME = "0.1.0"', "app version")
    replace_once(build, 'VERSION_CODE = 14', 'VERSION_CODE = 1', "version code")
    replace_once(build, 'apk = out / f"starling', 'apk = out / f"mid', "APK filename")
    replace_once(build, '"horizon.png"', '"mid.png"', "launcher icon source")

    releases = ROOT / "crates/horizon-client/src/starling_releases.rs"
    replace_once(
        releases,
        'pub const REPOSITORIES: [&str; 2] = ["starling-client/starling", "JuanLuci/starling"];',
        'pub const REPOSITORIES: [&str; 1] = ["KodaCodeStudio/Compiler"];',
        "update repository list",
    )
    replace_in_file(releases, '"starling-{version}-{abi}.apk"', '"mid-{version}-{abi}.apk"')
    replace_in_file(releases, '"starling-', '"mid-')
    replace_in_file(
        releases,
        'https://raw.githubusercontent.com/starling-client/starling/starling/packaging/android/build-server.txt',
        'https://raw.githubusercontent.com/KodaCodeStudio/Compiler/main/mid/build-server.txt',
    )
    replace_in_file(releases, "A Starling release's APK.", "A MiD release's APK.")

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
    make_icon()
    print("MiD branding, update endpoint, package id, icon and dark palette applied.")

if __name__ == "__main__":
    main()
