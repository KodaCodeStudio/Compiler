# MiD Client — Official Brand Guidelines

**Official Product Name:** MiD Client

**Short Name:** MiD

**Product Category:** Premium Minecraft Java Edition Launcher & Client

**Trademark Notice:** All artwork, monogram geometry, icons, patterns, and backgrounds in this brand kit are 100% original assets created exclusively for MiD Client. No logos, trademarks, or artwork from Lunar Client, Feather Client, FastClient, Mojang AB, or Microsoft are used or referenced.

## 1. Official Logo & M+i+D Monogram

The **MiD Client** identity centers on an original geometric monogram combining the letters **M**, **i**, and **D** into a compact, forward-momentum emblem:

* **Left Wing (`M`):** Vertical chamfered pillar angled inward toward the center spine, rendered in the Electric Cyan gradient (`#42D9FF` → `#1996C7`).

* **Precision Diamond (`i`):** A 45-degree diamond suspended in the central valley of the M, subtly encoding the lowercase `i` and serving as a small-size optical focal point.

* **Right Wing (`D`):** A faceted, chamfered outer D silhouette with a hollow inner counter representing performance and clarity, rendered in the Cyan-to-Violet gradient (`#42D9FF` → `#8767FF` → `#5B3CD9`).

### Required Logo Variations

| File | Description | Recommended Surface | 
| ----- | ----- | ----- | 
| `logo.svg` | Primary horizontal lockup inside a rounded Midnight Navy badge | Documentation, websites, press kits | 
| `logo.png` | High-res raster primary lockup (`1600 × 520 px`) | Social previews, README headers, embeds | 
| `logo-transparent.png` | High-res primary lockup with alpha transparency (`1600 × 520 px`) | Dark launcher headers, overlays, videos | 
| `logo-symbol.svg` | Freestanding minimal **M+i+D** symbol (`256 × 256` viewBox) | Sidebars, watermarks, loading spinners, favicons | 
| `logo-dark.svg` | Transparent lockup tuned for dark themes (`#F4F6FC` text) | Midnight Navy & Deep Charcoal UI | 
| `logo-light.svg` | Transparent lockup tuned for light themes (`#0B1020` text) | Light mode, white docs, printable sheets | 
| `logo-monochrome.svg` | Single-color solid vector mark (`#0B1020` default) | Watermarks, embossing, single-ink print | 
| `app-icon.png` | Squircle launcher icon (`1024 × 1024 px`) | macOS/Linux dock, app stores, web manifests | 
| `app-icon.ico` | Multi-size Windows icon (`16` to `256 px`) | Windows `.exe`, taskbar, window title bar | 
| `installer-icon.ico` | Multi-size Windows installer icon with download badge | Setup `.exe`, installer wizard shortcut | 

## 2. Brand Color System

MiD Client uses a restrained, high-contrast gaming palette built for extended screen comfort without excessive neon glow.

### Dark Theme (Default)

| Role | Token | Hex | Usage | 
| ----- | ----- | ----- | ----- | 
| Primary Background | `--bg-primary` | `#0B1020` | Main window canvas, splash background, title bar | 
| Secondary Background | `--bg-secondary` | `#151B2B` | Sidebar, cards, modals, dialogs, input surfaces | 
| Primary Accent | `--accent-primary` | `#42D9FF` | Active states, primary CTAs, play button focus, `D` highlight | 
| Secondary Accent | `--accent-secondary` | `#8767FF` | Gradient endpoints, premium badges, subtle hover borders | 
| Main Text | `--text-primary` | `#F4F6FC` | Headings, body copy, button labels | 
| Secondary Text | `--text-secondary` | `#929BAD` | Captions, metadata, inactive navigation items | 

### Light Theme

| Role | Token | Hex | Usage | 
| ----- | ----- | ----- | ----- | 
| Primary Background | `--bg-primary` | `#F4F6FC` | Main light-theme canvas | 
| Secondary Background | `--bg-secondary` | `#E7ECF5` | Sidebar, cards, modal headers | 
| Primary Accent | `--accent-primary` | `#0E9FC4` | High-contrast accessible cyan for light surfaces | 
| Secondary Accent | `--accent-secondary` | `#6845E6` | Accessible violet accent for light surfaces | 
| Main Text | `--text-primary` | `#0B1020` | Headings and primary copy | 
| Secondary Text | `--text-secondary` | `#4A5568` | Muted labels and metadata | 

### Custom Accent Support

MiD Client supports user-selectable accent themes by overriding `--accent-primary` and `--accent-secondary` while keeping surface tokens neutral:

* **Default (Cyan / Violet):** `#42D9FF` / `#8767FF`

* **Glacier (Ice / Cobalt):** `#5CE1E6` / `#3B82F6`

* **Amethyst (Lavender / Magenta):** `#A78BFA` / `#E879F9`

* **Emerald (Mint / Teal):** `#34D399` / `#06B6D4`

* **Amber (Gold / Sunset):** `#FBBF24` / `#F97316`

> Avoid heavy outer bloom or multi-layer neon drop shadows. Limit glow opacity to `15–25%` on key focal actions only.

## 3. Typography

| Role | Primary Font | Fallback Stack | Weight | Tracking | 
| ----- | ----- | ----- | ----- | ----- | 
| Wordmark (`MiD`) | Plus Jakarta Sans | Inter, Segoe UI, Arial | `800` ExtraBold | `-0.02em` | 
| Sub-label (`CLIENT`) | Plus Jakarta Sans | Inter, Segoe UI, Arial | `600` SemiBold | `+0.35em` | 
| UI Headings | Inter | Segoe UI, system-ui | `700` Bold | `-0.01em` | 
| Body & Controls | Inter | Segoe UI, system-ui | `400–500` | Normal | 
| Version / Logs / Code | JetBrains Mono | Cascadia Code, Consolas | `400–500` | Normal | 

## 4. Iconography & Pattern System

* **`navigation-icons.svg`**: 12 unified `24 × 24` geometric UI icons (Home, Play, Versions, Mods, Servers, Skins, Friends, Captures, Updates, Alerts, Settings, About).

* **Stroke weight:** `2px` crisp miter joins and square caps for sharp, architectural precision at small sizes.

* **Color rule:** Base strokes use `#F4F6FC` (or `#0B1020` in light theme); active highlight segments use `#42D9FF` (or `#0E9FC4` in light theme).

* **`brand-pattern.svg`**: Seamless `160 × 160` tileable dark geometric grid with subtle diamond/i-dot accents for empty states, drawer headers, and installer panels.

## 5. Clear Space, Minimum Size & Usage Rules

* **Clear Space:** Maintain an unobstructed margin of at least `0.5×` the height of the `i` diamond (`≈ 24px` at standard lockup scale) on all four sides of the logo.

* **Minimum Sizes:**

  * Full horizontal lockup: `140px` width (digital) / `36mm` (print).

  * Minimal **M+i+D** symbol: `16px × 16px` (taskbar/favicon).

* **Do:**

  * Use `logo-dark.svg` or `logo-transparent.png` on dark backgrounds (`#0B1020`, `#151B2B`).

  * Use `logo-light.svg` on white or light backgrounds (`#FFFFFF`, `#F4F6FC`).

  * Keep exact aspect ratios locked when scaling.

* **Don't:**

  * Do not stretch, skew, rotate, or re-space the `MiD CLIENT` wordmark.

  * Do not apply heavy drop shadows, bevels, or unapproved rainbow fills.

  * Do not place the full-color dark lockup on busy, low-contrast photographs without a dark scrim.

  * Do not mix MiD Client assets with Mojang, Minecraft, Lunar Client, Feather Client, or FastClient trademarks.

## 6. Application Branding Standards

Apply MiD Client identity consistently across every surface:

| Surface | Asset / Standard | 
| ----- | ----- | 
| Window Title | `MiD Client` (never generic Electron/Java launcher names) | 
| Window / Taskbar Icon | `app-icon.ico` (embedded as PE icon resource in final `.exe`) | 
| Sidebar Header | `logo-symbol.svg` (collapsed) / `logo-dark.svg` (expanded) | 
| Loading & Splash Screen | `splash-screen.png` (`1920 × 1080`) with centered M+i+D mark | 
| Launcher Main Backdrop | `launcher-background.png` (`1920 × 1080`) under `60–80%` dark UI panels | 
| Login & Onboarding | `logo-transparent.png` + `brand-pattern.svg` subtle header texture | 
| Play Screen & Navigation | `navigation-icons.svg` with `#42D9FF` active indicators | 
| Settings, About & Dialogs | `logo-symbol.svg`, Midnight Navy / Deep Charcoal surfaces, unified toast styling | 
| Update Notifications | `app-icon.png` thumbnail + Electric Cyan progress accent | 
| Windows Installer | `installer-banner.png` (`1280 × 720`), `installer-icon.ico`, Product Name = `MiD Client` | 

### Windows Executable Metadata Checklist

```
ProductName:      MiD Client
FileDescription:  MiD Client — Minecraft Java Edition Launcher
InternalName:     MiDClient
OriginalFilename: MiDClient.exe
Icon:             app-icon.ico
Installer Icon:   installer-icon.ico

```