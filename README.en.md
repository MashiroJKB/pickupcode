> [!NOTE]
> **Looking for an iOS version?** This project is Android-only. For iPhone, check out **[PickupCodes](https://github.com/beibianyang886/pickup-codes)** by [@beibianyang886](https://github.com/beibianyang886) — an open-source iOS 16+ pickup code app with Shortcuts SMS parsing, on-device Vision OCR, Dynamic Island Live Activities, and home screen widgets.

<div align="center">
  <a href="https://github.com/MashiroJKB/pickupcode/releases">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg?v=2" />
      <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg?v=2" />
      <img src="docs/logo-light.svg?v=2" alt="PickupCode Logo" width="128" />
    </picture>
  </a>

  <h1>PickupCode · 取件码</h1>

  <p><a href="README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <b>English</b></p>

  <p><b>100% Offline · Zero Internet Permission · Open-Source Android Parcel Pickup Code Manager</b></p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="app/src/main/AndroidManifest.xml"><img src="https://img.shields.io/badge/INTERNET%20Permission-None-0A84FF?style=flat-square" alt="Zero Internet Permission" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10+" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MITNC--1.0-D93E3E?style=flat-square" alt="MIT + NO CLAUDE License (MITNC-1.0)" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/CoolApk-Yotsubato-11AB60?style=flat-square" alt="CoolApk Profile Yotsubato" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg?v=2" /><img src="docs/btn-github-light.svg?v=2" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-light.svg?v=2" /><img src="docs/btn-lanzou-light.svg?v=2" alt="Lanzou Cloud (Code: 43tf)" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-obtainium-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-obtainium-light.svg?v=2" /><img src="docs/btn-obtainium-light.svg?v=2" alt="Track with Obtainium" height="40" /></picture></a>
  </p>

  <p><b>Lanzou Passcode:</b> <code>43tf</code>&nbsp;&nbsp;·&nbsp;&nbsp;Available in Full (with offline OCR) &amp; Lite editions</p>

  <p>
    <a href="#why-pickupcode">Comparison</a> ·
    <a href="#key-features">Features</a> ·
    <a href="#installation--updates">Download</a> ·
    <a href="#faq">FAQ</a> ·
    <a href="#development">Development</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/cover.png?v=3.8.1" alt="PickupCode Preview" width="100%" />
</p>

Parcel pickup codes are scattered across SMS messages, courier notifications, and shopping apps — and opening official courier apps at the pickup counter means sitting through splash ads. **PickupCode does one job cleanly**: it aggregates pickup codes from SMS, notifications, and offline screenshots locally on your device, groups them by customizable pickup stations (campus, residential, or office), and lets you check them off right from your home screen with zero ads or trackers.

## Why PickupCode?

| Dimension | PickupCode | Official Courier Apps |
| :--- | :--- | :--- |
| **Network & Privacy** | **No `INTERNET` permission** — physically offline | Requires sign-in, cloud sync & device telemetry |
| **Ads & Push Noise** | **Zero ads, zero splash screens, zero marketing push** | Splash ads, pop-ups & feed recommendations |
| **Multi-Source Parsing** | **SMS + Whitelisted Notifications + Offline RapidOCR** | Locked to a single carrier/platform |
| **Home Screen Widgets** | **7 fixed-size layouts** (dual / single / shortcut bar), immune to OEM distortion | Fixed promo-heavy widgets |
| **Size & Editions** | **Full + Lite** editions, MIT + NO CLAUDE (MITNC-1.0) | 150–300 MB+ bloat |

> [!IMPORTANT]
> **Physically Offline Privacy**: PickupCode never declares `INTERNET`, location, or photo-gallery storage permissions. [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) only requests local SMS reading (`READ_SMS` / `RECEIVE_SMS`) plus local notifications, exact alarms, and optional battery optimization exemption. Optional whitelisted notification reading and embedded RapidOCR (PP-OCRv4) screenshot scanning run **100% on-device**.

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/permissions.png?v=3.8.1" alt="Minimal Permissions and Zero Network Guarantee" width="92%" />
</p>

## Key Features

### 1. Three-Source Parsing & Smart Station Grouping

- **3-Stage SMS Pipeline**: Automatically scans pickup SMS from the past 7 days through negative filtering, explicit tag matching, and weak-context heuristics. Filters out OTPs, promos, in-transit updates, and hyphenated street numbers while splitting multi-code messages and supporting composite shelf codes and Pinduoduo light-up pickup stations.
- **Whitelisted Notification Merge (Optional)**: Locally parses notifications from major Chinese courier & shopping apps (Pinduoduo, Cainiao, Taobao, JD, SF Express, REDnote, Poizon, Vipshop, Bilibili, Kuaishou, Meituan, and controlled WeChat service notices) and deduplicates them against SMS. Optionally enable **SMS App Notification Fallback** for 5G RCS messages or **Auto-Complete on Pickup Confirmation**.
- **Offline Screenshot OCR (RapidOCR PP-OCRv4)**: Pick a screenshot via Android's zero-permission Photo Picker or share directly from your gallery:
  - Layout-aware anchor parser extracts item titles from Cainiao detail screens, strips promo prefixes and masked phone numbers, and splits multi-parcel screenshots by card boundaries.
  - Re-scanning updates auto-extracted remarks while preserving manually edited remarks, with an optional **Auto-Delete Screenshot After OCR** prompt.
- **Overdue Alerts & Fast Completion**: Full multi-line item remarks on cards and history, local overdue highlighting (default 3 days), automatic new station creation, manual split for merged stations, one-tap station completion, and a pinned top bar during multi-selection.

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/home-light-dark.png?v=3.8.1" alt="Light and Dark Home Screen" width="92%" />
</p>

### 2. 7 Fixed-Size Home Screen Widgets

To prevent custom Android launchers from stretching widgets out of shape, PickupCode ships **7 fixed-size widgets** with adaptive light/dark previews and an in-app **Add Home Widgets** picker (`requestPinAppWidget`). Tap **Done** directly on the desktop to sync instantly, or hide item remarks on widgets for privacy:

- **4-Column Dual Cards**: `4×4` All-in-One (top shortcut bar + two-column cards), `4×3` Clean Dual, `4×2` Compact Dual
- **3-Column Single Cards**: `3×3` Clean Single, `3×2` Compact Single (grouped by station)
- **Shortcut Bars**: `4×1` and `3×1` quick-launch platform icon bars

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/widgets-4x4-4x2.png?v=3.8.1" alt="Home Screen Widgets Preview" width="92%" />
</p>

### 3. 15 Quick-Launch Platform Shortcuts

- Built-in **15 deep-link shortcuts** synced across the home screen and widgets: ID/pickup codes & orders for Cainiao, Taobao, Pinduoduo, and JD, plus order pages for Douyin (incl. Lite), REDnote, Poizon, Vipshop, Bilibili Mall, Kuaishou (incl. Lite), and Meituan. Toggle or long-press drag to reorder freely.
- Unified pure-vector corner barcode badges distinguish ID/pickup code entries from order links, with a toggle to display original clean icons.

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/shortcuts.png?v=3.8.1" alt="Platform Shortcuts and Reordering" width="92%" />
</p>

### 4. 63 Pure-Vector Artist App Icons & Daily Rotation

- Includes **63 handcrafted XML `VectorDrawable` launcher icons** (default: *Kenya Hara · Natural Kraft Box*) grouped into 6 art movements with search, preview, and shuffle.
- Optional **Daily Random Rotation** switches to a fresh icon on your first launch each day with zero background service overhead.

<p align="center">
  <img src="docs/screenshots/app-icons.png" alt="63 Pure-Vector Artist App Icons" width="100%" />
</p>

### 5. Android 16 Live Updates & Lightweight Keep-Alive

- **Scheduled Reminders & Lockscreen Persistence**: Displays as a status-bar Live Island pill on supported Android 16+ ROMs and gracefully falls back to a silent persistent notification elsewhere. Syncs notification icon style with your active app icon, defaults to daily `17:30–22:00` (customizable) or Always-While-Pending, and clears automatically once all parcels are picked up.
- **Event-Driven Background Control**: Zero idle background polling. Built-in two-step keep-alive guide (Ignore Battery Optimizations + Auto-Start) and Hide-from-Recents toggle.

| OS / ROM | Live Update Support | Notes |
| :--- | :--- | :--- |
| **Stock / AOSP Android 16+** | **Supported** | Uses standard `POST_PROMOTED_NOTIFICATIONS` API |
| **Samsung One UI 8+** | **Supported** | Standard Live Updates in status bar & lockscreen Now Bar |
| **OPPO ColorOS 16+ / OnePlus OxygenOS 16+ / Realme** | **Supported** | Maps to Fluid Cloud / Live Alerts (enable Live Updates in app notification settings) |
| **Xiaomi HyperOS 3+** | **Supported** | Supports Android 16 standard Live Updates natively |
| **Other ROMs** | **Persistent Notification** | Silent pinned notification with full scheduled & auto-clear support |

### 6. Structured Settings, Trilingual UI, Local JSON Backup & QR Rules

- **Clean Sub-Page Settings, Trilingual UI & Winter Theme**: Organized into 5 sub-pages (*Appearance & Layout*, *Parsing & Rules*, *Notifications & Keep-Alive*, *Data & Backup*, *About & Updates*), with instant in-app switching across **简体中文 / 繁體中文 / English** (including all 63 artist icon names/styles, widgets, and notifications), a toggleable **Winter Christmas Theme** (lightweight snowfall, Santa-hat action button, and vector empty-state tree), plus App Shortcuts and Quick Settings Tile support.
- **Zero-Permission Local JSON Backup**: Export and restore `pickupcode-backup-YYYYMMDD.json` via Android's Storage Access Framework (SAF) with no storage permissions — backing up station rules, ignored tokens, preferences, and all pending/archived parcels.
- **Presets & QR Rule Sharing**: Built-in Campus and Community station presets, parser simulator with stage explanations, and one-tap text token or local QR code export/import.

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/settings-rules.png?v=3.8.1" alt="Settings and Custom Parsing Rules" width="92%" />
</p>

### 7. Privacy-Safe Proxy Pickup Image & Parcel History

- Select parcels to generate a clean grouped share image (matching light/dark theme) with **Hide Item Remarks** checked by default.
- Picked-up parcels are permanently archived locally in **History** with full search and one-tap restore.

<p align="center">
  <img src="https://raw.githubusercontent.com/MashiroJKB/pickupcode/main/docs/screenshots/share-poster.png?v=3.8.1" alt="Privacy-Safe Share Image" width="92%" />
</p>

## Installation & Updates

### Editions

| Edition | APK Filename | Size | Highlights |
| :--- | :--- | :--- | :--- |
| **Full (Recommended)** | `pickupcode-v3.8.2-full.apk` | ~34.3 MB | Embedded offline RapidOCR (16 KB page-aligned), 63 vector icons, 15 shortcuts, locker/shelf sub-location prefix, full trilingual UI, Winter Christmas Theme, local JSON backup & Android 16 Live Updates |
| **Lite** | `pickupcode-v3.8.2-lite.apk` | ~3.95 MB | Excludes offline OCR engine for minimal footprint; feature-identical on SMS/notification parsing, sub-location prefix, full trilingual UI, Winter Christmas Theme, JSON backup & Live Updates |

### Download Channels

- **Direct Download**: [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) or [Lanzou Cloud](https://mashirojk.lanzoub.com/b00ctlhpta) (passcode `43tf`).
- **Obtainium**: [**Add to Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D) (tracks Full by default; set APK filter regex to `lite` to track Lite).
- **Requirement**: Android 10 (API 29) or higher.

> [!TIP]
> **Android 15+ Sideload Tip**: When granting SMS or Notification Access for the first time, open **App Info → ⋮ (top-right) → Allow restricted settings**. An interactive step-by-step guide is built into the app.

## FAQ

### Full vs. Lite — can I upgrade between them?

- Choose **Lite (~3.9 MB)** if you only rely on SMS/notifications, or **Full (~34.2 MB)** if you also scan parcel screenshots offline.
- Within the 3.x series, both editions share the same package ID and signing key and can be installed directly over each other without losing data. Upcoming **v4.0.0** will migrate to a formal release keystore — export a JSON backup under *Settings → Data & Backup* before upgrading to v4.0.0.

### Granted SMS permission but messages are still missed?

- **Xiaomi / HyperOS**: Also enable *App Info → Permissions → Other permissions → Service SMS → Always allow*.
- **5G RCS / Carrier Service Messages**: Disable 5G/Service messages in your Messages app, or enable *Notification Access* and *SMS App Notification Fallback* in *Settings → Notifications & Keep-Alive*.

### Background refresh pauses when the screen is locked?

- Follow *Settings → Notifications & Keep-Alive* to enable **Ignore Battery Optimizations** and **Allow Auto-Start**, and lock PickupCode in your Recents screen.

## Development

```bash
# Build both Full & Lite Release APKs
./gradlew assembleRelease

# Run unit tests
./gradlew testDebugUnitTest
```

See [PRD.md](PRD.md) for architecture details. Feedback, missed SMS templates, and PRs are welcome via [GitHub Issues](https://github.com/MashiroJKB/pickupcode/issues) or [CoolApk (Yotsubato)](https://www.coolapk.com/u/10380546).

## Credits & Related Projects

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / PaddleOCR (PP-OCRv4) for on-device OCR
- [Obtainium](https://github.com/ImranR98/Obtainium) for open-source update tracking
- **[PickupCodes (iOS)](https://github.com/beibianyang886/pickup-codes)** by [@beibianyang886](https://github.com/beibianyang886)
- **[Xiaomi-HyperOs-pickup-code-grabber (LSPosed)](https://github.com/O-kai/Xiaomi-HyperOs-pickup-code-grabber)** by [@O-kai](https://github.com/O-kai)

## Star History

<a href="https://www.star-history.com/?repos=MashiroJKB%2Fpickupcode&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=MashiroJKB/pickupcode&type=date&legend=top-left" />
 </picture>
</a>

## License & Disclaimer

- Licensed under the [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE). Runs 100% offline with zero network permissions.
- **Icon Artwork Notice**: All 63 launcher icons are original XML `VectorDrawable` artworks inspired by various art movements around a parcel-box motif, with no affiliation, endorsement, or commercial sponsorship from any artist or estate. Please open an [Issue](https://github.com/MashiroJKB/pickupcode/issues) if any icon raises concerns.
- Third-party platform names and icons belong to their respective owners and are used solely for local quick-launch identification.
