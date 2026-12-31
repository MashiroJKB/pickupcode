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
    <a href="https://github.com/MashiroJKB/pickupcode/stargazers"><img src="https://img.shields.io/github/stars/MashiroJKB/pickupcode?style=flat-square&color=F59E0B&label=Stars" alt="GitHub Stars" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/v/release/MashiroJKB/pickupcode?style=flat-square&color=007AFF&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><img src="https://img.shields.io/github/downloads/MashiroJKB/pickupcode/total?style=flat-square&color=34C759&label=Downloads" alt="Total Downloads" /></a>
    <a href="https://www.coolapk.com/u/10380546"><img src="https://img.shields.io/badge/CoolApk-Yotsubato-11AB60?style=flat-square" alt="CoolApk Profile Yotsubato" /></a>
    <a href="https://qm.qq.com/q/5JsbrEMlpu"><img src="https://img.shields.io/badge/QQ%20Group-PickupCode-12B7F5?style=flat-square" alt="Join QQ Group PickupCode" /></a>
  </p>

  <p>
    <a href="https://github.com/MashiroJKB/pickupcode/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-github-dark.svg?v=2" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-github-light.svg?v=2" /><img src="docs/btn-github-light.svg?v=2" alt="GitHub Release" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://mashirojk.lanzoub.com/b00ctlhpta"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-lanzou-en-dark.svg?v=3" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-lanzou-en-light.svg?v=3" /><img src="docs/btn-lanzou-en-light.svg?v=3" alt="Lanzou Cloud (Code: 43tf)" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/btn-obtainium-en-dark.svg?v=3" /><source media="(prefers-color-scheme: light)" srcset="docs/btn-obtainium-en-light.svg?v=3" /><img src="docs/btn-obtainium-en-light.svg?v=3" alt="Obtainium Updates" height="40" /></picture></a>&nbsp;&nbsp;<a href="https://xinquji.com"><img src="https://xinquji.com/badge?lang=en" alt="Featured on Xinquji.com" height="40" /></a>
  </p>

  <p>Standard (with offline OCR) &amp; <code>lite</code> editions available&nbsp;&nbsp;·&nbsp;&nbsp;<b>Lanzou Passcode:</b> <code>43tf</code></p>

  <p>
    <a href="#why-pickupcode">Comparison</a> ·
    <a href="#key-features">Features</a> ·
    <a href="#installation--updates">Download</a> ·
    <a href="#faq">FAQ</a> ·
    <a href="#development">Development</a> ·
    <a href="#credits">Credits</a> ·
    <a href="#star-history">Star History</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/en/cover.png?v=5" alt="PickupCode Preview" width="100%" />
</p>

Parcel pickup codes are scattered across SMS messages, courier notifications, and shopping apps — and opening official courier apps at the pickup counter means sitting through splash ads. **PickupCode does one job cleanly**: it aggregates pickup codes from SMS, notifications, and offline screenshots locally on your device, groups them by customizable pickup stations (campus, residential, or office), and lets you check them off right from your home screen with zero ads or trackers.

## Why PickupCode?

| Dimension | PickupCode | Official Courier Apps |
| :--- | :--- | :--- |
| **Network & Privacy** | **No `INTERNET` permission** — physically offline | Requires sign-in, cloud sync & device telemetry |
| **Ads & Push Noise** | **Zero ads, zero splash screens, zero marketing push** | Splash ads, pop-ups & feed recommendations |
| **Multi-Source Parsing** | **SMS + Configurable App Notifications + Offline RapidOCR** | Locked to a single carrier/platform |
| **Home Screen Widgets** | **7 fixed-size layouts** (dual / single / shortcut bar), immune to OEM distortion | Fixed promo-heavy widgets |
| **Size & Editions** | **Standard + `lite`** editions, MIT + NO CLAUDE (MITNC-1.0) | 150–300 MB+ bloat |

> [!IMPORTANT]
> **Physically Offline Privacy**: PickupCode never declares `INTERNET`, location, `QUERY_ALL_PACKAGES`, or photo-gallery storage permissions. First-run setup has zero forced permission popups—every optional permission lives in **Settings → Permissions** under your full control. [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) only requests local SMS reading (`READ_SMS` / `RECEIVE_SMS`) plus local notifications, one-shot screen capture, exact alarms, and optional battery optimization exemption. Optional notification listening (with per-app toggles, strict filtering of login/payment OTPs, banking alerts, and chat counters, an offline-only 7-day cache limited to confirmed/explicit parcel notices, and one-tap clear) and embedded RapidOCR (PP-OCRv4) scanning run **100% on-device**.

<p align="center">
  <img src="docs/screenshots/en/permissions.png?v=4" alt="Minimal Permissions and Zero Network Guarantee" width="92%" />
</p>

## Key Features

### 1. Three-Source Parsing & Smart Station Grouping

- **3-Stage SMS Pipeline**: Scans pickup SMS from the past 7 days via negative filtering, explicit tag matching, and weak-context heuristics; filters OTPs, promos, in-transit alerts, and hyphenated street numbers while supporting multi-code splits, composite shelf codes, Pinduoduo light-up stations, and trailing-5-digit tracking-number queries.
- **Configurable Notification Merge & History Rescan (Optional)**: Locally monitors third-party app notifications by default (requiring parcel context for general apps to prevent false positives; system SMS apps are gated separately by *Read SMS Notifications*), with per-app toggles and an *Express & Shopping Only* preset under *Settings → Permissions → Monitored Apps*. *Notification History* supports one-tap active status-bar rescanning plus an offline 7-day cache strictly limited to recognized, signed, or explicit parcel arrival notices (blocking OTPs, banking/payment alerts, and chat counts, with one-tap clear). Also supports *Auto-Complete on Pickup Confirmation* under *Settings → Parsing & Rules*.
- **Offline Screenshot OCR (RapidOCR PP-OCRv4)**: Trigger one-shot capture via the **Screenshot OCR** tile, import via **Import from Photos** or Android's zero-permission Photo Picker, or share straight from your gallery:
  - Supports Cainiao, Taobao, Pinduoduo, JD, and WeChat Shop logistics screenshots, strips masked phone numbers and promo prefixes, and splits multi-parcel screenshots by card boundaries.
  - Updates auto-extracted remarks on re-scan while preserving manually edited remarks; optional **Auto-Delete Screenshot After OCR**.
- **Sub-Location, Remark Presets & Safe Completion**: Optional locker/shelf sub-location prefixes with natural sorting (`1–9` → `A–Z`, global or per-station); quick **item-remark preset chips** (tap to fill, auto-remember, long-press to remove) and a home display toggle; 1–7 day overdue alerts, accidental-swipe-protected mark-done, one-tap station completion, and multi-select actions.

<details>
<summary>Built-in Express & Shopping App Preset (30+ Apps, Configurable under Monitored Apps)</summary>

- **Shopping & Local Delivery**: Pinduoduo, Cainiao, Taobao, Tmall, Alibaba (1688), Xianyu, Taote, JD, Jingxi, Douyin (incl. Lite), REDnote, Poizon, Vipshop, Xiaomi Youpin, Suning, Bilibili, Kuaishou (incl. Lite), Meituan (incl. Delivery / Select), Taobao Instant (Ele.me)
- **Couriers & Lockers**: SF Express, Hive Box, JD Logistics, Deppon, Kuaidi100, ZTO, YTO, STO, Yunda, J&T Express, China Post EMS, Tuxi
- **Controlled Entry Points**: Alipay (Cainiao mini-program notices), WeChat (strictly limited to service notices containing pickup/parcel keywords)

</details>

<p align="center">
  <img src="docs/screenshots/en/home-light-dark.png?v=5" alt="Light and Dark Home Screen" width="92%" />
</p>

### 2. 7 Fixed-Size Home Screen Widgets

To prevent custom Android launchers from stretching widgets out of shape, PickupCode ships **7 fixed-size widgets** with adaptive light/dark previews and an in-app **Add Home Widgets** picker (`requestPinAppWidget`). Tap **Done** directly on the desktop to sync instantly, or hide item remarks on widgets for privacy:

- **4-Column Dual Cards**: `4×4` All-in-One (top shortcut bar + two-column cards), `4×3` Clean Dual, `4×2` Compact Dual
- **3-Column Single Cards**: `3×3` Clean Single, `3×2` Compact Single (grouped by station)
- **Shortcut Bars**: `4×1` and `3×1` quick-launch platform icon bars

<p align="center">
  <img src="docs/screenshots/en/widgets-4x4-4x2.png?v=4" alt="Home Screen Widgets Preview" width="92%" />
</p>

### 3. 18 Quick-Launch Platform Shortcuts

- Built-in **18 deep-link shortcuts** synced across the home screen and widgets: ID/pickup codes & orders for Cainiao, Taobao, Pinduoduo (ID Code, Pending Pickup, and Orders), and JD, plus order pages for Douyin (incl. Lite), Meituan, Taobao Instant Orders, REDnote, Kuaishou (incl. Lite), Alibaba Receiving (1688), Vipshop, Poizon, and Bilibili Mall. Toggle or drag smoothly to reorder under *Settings → Shortcuts & Widgets*.
- Unified pure-vector corner barcode badges distinguish ID/pickup code entries from order links, with a toggle to display original clean icons.
- **Dual Quick Settings Tiles**: Pull down your notification shade for **Screenshot OCR** (one-shot capture & scan) and **Import from Photos**, styled with a custom monochrome parcel-box icon featuring the hidden `"34"` ITF-25 barcode easter egg.

<p align="center">
  <img src="docs/screenshots/en/shortcuts.png?v=5" alt="18 Quick Shortcuts and Appearance Settings" width="92%" />
</p>

### 4. 63 Pure-Vector Artist App Icons & Daily Rotation

- Includes **63 handcrafted XML `VectorDrawable` launcher icons** (default: *Kenya Hara · Natural Kraft Box*) grouped into 6 art movements with search, preview, and shuffle.
- Optional **Daily Random Rotation** switches to a fresh icon on your first launch each day with zero background service overhead.

<p align="center">
  <img src="docs/screenshots/en/app-icons.png?v=5" alt="63 Pure-Vector Artist App Icons" width="100%" />
</p>

### 5. Android 16 Live Updates, Closing-Time Alerts & Lightweight Keep-Alive

- **Live Island & Persistent Notifications**: Shows a status-bar Live Updates pill on supported Android 16+ ROMs and falls back to a silent persistent notification elsewhere; supports daily schedule (default `17:30–22:00`, overnight supported) or Always-While-Pending, auto-repost if accidentally swiped away while pending, and auto-clear once all parcels are picked up.
- **Per-Station Hours & Closing Alerts**: Configure **global or per-station business hours** with a wheel-picker **before-closing lead-time reminder** so you never miss pickup hours.
- **Event-Driven Background & Permissions Hub**: Zero idle polling—refreshes only on incoming messages or scheduled triggers. *Settings → Permissions* groups SMS/notification access (with Android 15+ Restricted Settings guide), exact alarms, battery optimization exemption, auto-start, and Hide from Recents in one place.

| OS / ROM | Live Update Support | Notes |
| :--- | :--- | :--- |
| **Stock / AOSP Android 16+** | **Supported** | Uses standard `POST_PROMOTED_NOTIFICATIONS` API |
| **Samsung One UI 8+** | **Supported** | Standard Live Updates in status bar & lockscreen Now Bar |
| **OPPO ColorOS 16+ / OnePlus OxygenOS 16+ / Realme** | **Supported** | Maps to Fluid Cloud / Live Alerts (enable Live Updates in app notification settings) |
| **Xiaomi HyperOS 3+** | **Supported** | Supports Android 16 standard Live Updates natively |
| **Other ROMs** | **Persistent Notification** | Silent pinned notification with full scheduled & auto-clear support |

### 6. Structured Settings, Trilingual UI, Local JSON Backup & QR Rules

- **Clean Sub-Page Settings, Trilingual UI & New Year Theme**: Organized into 7 clean sub-pages (*Appearance & Layout*, *Shortcuts & Widgets*, *Parsing & Rules*, *Notifications*, *Permissions*, *Data & Backup*, *About & Updates* — with zero clutter text on the top-level menu beyond the version number), instant in-app switching across **简体中文 / 繁體中文 / English** (covering all 63 artist icons, widgets, sub-location tags, and QS tiles), a toggleable **New Year Theme**, home item-remark display toggle, and App Shortcuts configuration.
- **Zero-Permission Local JSON Backup**: Export and restore `pickupcode-backup-YYYYMMDD.json` via Android's Storage Access Framework (SAF) with no storage permissions — supporting both **Overwrite** and **Merge** restore modes for station rules, sub-location toggles, remark presets, ignored tokens, preferences, and all pending/archived parcels.
- **Streamlined First Run & QR Rule Sharing**: Fresh installs simply ask for your station count and let you choose **Default Rules** or jump straight into **Custom Rules** without forced permission dialogs. Includes a parser simulator and one-tap text token or local QR code rule sharing.

<p align="center">
  <img src="docs/screenshots/en/settings-rules.png?v=4" alt="Settings and Custom Parsing Rules" width="92%" />
</p>

### 7. Privacy-Safe Proxy Pickup Image

- Select parcels to generate a clean grouped share image (matching light/dark theme) with **Hide Item Remarks** checked by default.

<p align="center">
  <img src="docs/screenshots/en/share-poster.png?v=4" alt="Privacy-Safe Share Image" width="92%" />
</p>

### 8. Elder Mode & Monthly Parcel Statistics

- **Elder Mode (High-Contrast Accessibility)**: Scales home typography and status subtitles together, displays high-contrast green **Done** action buttons on every card, and automatically switches the floating dock to an opaque frosted surface with crisp borders.
- **Parcel History & Monthly Stats**: Near full-screen local **History** sheet with search, month filter, one-tap restore, and an optional **Scan All Historical SMS** tool under *Data & Backup* to backfill stats; switch to **Stats** for a monthly heatmap calendar and station breakdown computed 100% offline.

<p align="center">
  <img src="docs/screenshots/en/elder-and-stats.png?v=4" alt="Elder Mode and Monthly Parcel Statistics" width="92%" />
</p>

## Installation & Updates

### Editions & APK Naming

Only the lightweight build carries the `_lite` suffix; the standard APK has no edition suffix:

| Edition | APK Filename | Size | Differences & Highlights |
| :--- | :--- | :--- | :--- |
| **Standard (Recommended)** | `pickupcode-v4.0.10.apk` | ~35.5 MB | **Includes embedded offline RapidOCR** (16 KB page-aligned), dual QS OCR tiles, 63 vector icons, 18 shortcuts, locker/shelf sub-location prefix, Elder Mode, closing-time alerts, monthly history stats, full trilingual UI, New Year Theme, local JSON backup (overwrite/merge) & Android 16 Live Updates |
| **Lite (`lite`)** | `pickupcode-v4.0.10_lite.apk` | ~4.7 MB | **Excludes offline OCR engine** for a minimal footprint; feature-identical on SMS/notification parsing, sub-location prefix, Elder Mode, closing-time alerts, monthly history stats, full trilingual UI, New Year Theme, JSON backup & Live Updates |

### Download Channels

- **Direct Download**: [GitHub Releases](https://github.com/MashiroJKB/pickupcode/releases) or [Lanzou Cloud](https://mashirojk.lanzoub.com/b00ctlhpta) (passcode `43tf`).
- **Obtainium**: [**Add to Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D) (tracks Standard `pickupcode-v*.apk` by default; set APK filter regex to `lite` to track Lite).
- **Requirement**: Android 10 (API 29) or higher.

> [!IMPORTANT]
> **Upgrading from v3.x to v4.x**: Since `v4.0.0`, PickupCode uses an official release keystore and cannot directly overwrite v3.x. Install the bridge build first ([Full v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5.apk) / [Lite v3.8.5](https://github.com/MashiroJKB/pickupcode/releases/download/v4.0.6/upgrade-backup-pickupcode-v3.8.5_lite.apk)), export a JSON backup under *Settings → Data & Backup*, uninstall the old build, install v4.x, and restore. Existing v4.x users can update directly in place.

> [!TIP]
> **Android 15+ Sideload Tip**: When granting SMS or Notification Access for the first time, open **App Info → ⋮ (top-right) → Allow restricted settings**. An interactive step-by-step guide is built into the app.

## FAQ

### Standard vs. `lite` — can I upgrade between them?

- Choose **`lite` (~4.7 MB)** if you only rely on SMS/notifications, or **Standard (~35.5 MB)** if you also scan parcel screenshots offline.
- Within the `4.x.x` series, both editions share the same package ID and formal release keystore and can be installed directly over each other without losing data. **Starting with `v4.0.0`, the app uses a formal release signing key and cannot coexist with or directly overwrite `3.x.x`**: export a JSON backup under *Settings → Data & Backup*, uninstall 3.x, install 4.x, and import your backup to restore everything.

### Granted SMS permission but messages are still missed?

- **Xiaomi / HyperOS**: Also enable *App Info → Permissions → Other permissions → Service SMS → Always allow*.
- **5G RCS / Carrier Service Messages**: Disable 5G/Service messages in your Messages app, or enable both *Notification Access* and *Listen to SMS App Notifications* under *Settings → Permissions*.

### Missing a pickup SMS or false-positive OTP?

- Add custom station keywords or ignored tokens under *Settings → Parsing & Rules*, and verify immediately with the built-in parser simulator.
- For common carrier or station templates that aren't recognized yet, feel free to redact personal details and open an [Issue](https://github.com/MashiroJKB/pickupcode/issues) with a sample.

### Background refresh pauses when the screen is locked?

- Open *Settings → Permissions* to enable **Ignore Battery Optimizations** and **Allow Auto-Start**, and lock PickupCode in your Recents screen.

## Development

### Tech Stack

- **Language & UI**: Kotlin · Jetpack Compose · Material 3
- **Local Storage**: Room · DataStore
- **Offline OCR**: RapidOCR (PP-OCRv4)

### Build Locally

```bash
# Build both Full & Lite Release APKs (falls back to debug signing when keystore.properties is absent)
./gradlew :app:assembleFullRelease :app:assembleLiteRelease

# Run unit tests for both editions
./gradlew :app:testFullDebugUnitTest :app:testLiteDebugUnitTest
```

See [PRD.md](PRD.md) for architecture details. Feedback, missed SMS templates, and PRs are welcome via [GitHub Issues](https://github.com/MashiroJKB/pickupcode/issues), [CoolApk (Yotsubato)](https://www.coolapk.com/u/10380546), or our [QQ Group (PickupCode)](https://qm.qq.com/q/5JsbrEMlpu).

## Credits

- [RapidOCR](https://github.com/RapidAI/RapidOCR) / [RapidOCR4J](https://github.com/hzkitty/RapidOCR4J) (Apache-2.0), [ONNX Runtime](https://github.com/microsoft/onnxruntime) (MIT) & [OpenCV](https://github.com/opencv/opencv) (Apache-2.0) for on-device OCR and local image processing
- [ZXing](https://github.com/zxing/zxing) (Apache-2.0) for offline QR code generation and decoding
- [Reorderable](https://github.com/Calvin-LL/Reorderable) (Apache-2.0) for smooth drag-and-drop list reordering
- [compose-wheel-picker](https://github.com/zj565061763/compose-wheel-picker) (MIT) for wheel picker controls
- [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji) (MIT) as the source for the derived New Year sparkles and fireworks flat vector drawables
- [miuix](https://github.com/compose-miuix-ui/miuix) (Apache-2.0) for overlay dialog and pull-to-dismiss interaction references
- [takegai-fastcode](https://github.com/ranhou2/takegai-fastcode) (MIT) for multi-platform DeepLink route references and feature inspiration
- [Obtainium](https://github.com/ImranR98/Obtainium) for open-source update tracking
- [@beibianyang886](https://github.com/beibianyang886) for developing the open-source iOS app [PickupCodes](https://github.com/beibianyang886/pickup-codes)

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
- **Third-Party Notices**: Third-party open-source libraries and vector drawables derived from [Microsoft Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji) (MIT) remain subject to their respective licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full notices.
- **Icon Artwork Notice**: All 63 launcher icons are original XML `VectorDrawable` artworks inspired by various art movements around a parcel-box motif, with no affiliation, endorsement, or commercial sponsorship from any artist or estate. Please open an [Issue](https://github.com/MashiroJKB/pickupcode/issues) if any icon raises concerns.
- Third-party platform names and icons belong to their respective owners and are used solely for local quick-launch identification.
