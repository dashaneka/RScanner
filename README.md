<p align="center">
  <img src="./logo.svg" width="128" height="128" alt="RScanner Logo" />
</p>

<h1 align="center">RScanner</h1>

<p align="center">
  A sleek, smoked-glass Android LAN scanner built with Kotlin &amp; Jetpack Compose.
</p>

<p align="center">
  <a href="https://github.com/dashaneka/RScanner/releases/latest">
    <img src="https://img.shields.io/github/v/release/dashaneka/RScanner?label=Download%20APK&color=E0825B&style=for-the-badge" alt="Download Latest APK" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
</p>

---

## Download & Install

1. Go to [**Releases**](https://github.com/dashaneka/RScanner/releases/latest) and download **`RScanner-v1.0.0-release.apk`** (universal signed APK for all Android 8.0+ devices).
2. Open the downloaded `.apk` on your Android phone and tap **Install**.
3. Connect to Wi-Fi, open **RScanner**, and tap **Scan network now**.

## Features

- **Multi-Layer Local Network Discovery:** Parallel `/24` subnet sweep combining ICMP reachability, fast TCP port probing (`80, 443, 53, 22, 445, 8080, 5555, 62078`), direct router Reverse-DNS PTR lookups, mDNS/Bonjour discovery, and NetBIOS `NBSTAT` name & MAC extraction.
- **Instant Launch with Persistent Cache:** Saves your latest scan inside Android's private app data directory (`context.filesDir/rscanner_last_scan.json`) and never auto-runs a scan on startup — tap **Scan network now** whenever you want a fresh sweep.
- **Warm Smoked-Glass Design & Typography:** Edge-to-edge warm ochre-to-espresso ambient backdrop, floating `24dp` translucent glass cards, Anthropic Sans & Mono typography, radar pulse animations, haptic feedback, category filter pills, live single-device ping, and one-tap report sharing.
- **Custom Device Notes:** Tap any device to copy its IP/hostname/MAC, run an instant live ping, or attach persistent custom notes (e.g., `TV`, `Mom's Phone`, `Work Laptop`).
- **Privacy Note (Android 11+):** Android 11+ restricts unprivileged apps from reading the system ARP table. RScanner displays real MAC addresses whenever permitted (Android 8–10 and NetBIOS hosts) without requiring root or ADB.

## Building from Source

```bash
# Debug build
gradle :app:assembleDebug

# Signed Release build (requires keystore.properties or RSCANNER_STORE_* env vars)
gradle :app:assembleRelease
```

## License

Released under the [MIT License](./LICENSE).
