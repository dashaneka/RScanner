<p align="center">
  <img src="./logo.svg" width="128" height="128" alt="RScanner Logo" />
</p>

<h1 align="center">RScanner</h1>

<p align="center">
  A sleek, smoked-glass Android LAN scanner built with Kotlin &amp; Jetpack Compose.
</p>

## Features

- **Multi-Layer Local Network Discovery:** Parallel `/24` subnet sweep combining ICMP reachability, fast TCP port probing (`80, 443, 53, 22, 445, 8080, 5555, 62078`), direct router Reverse-DNS PTR lookups, mDNS/Bonjour discovery, and NetBIOS `NBSTAT` name & MAC extraction.
- **Instant Launch with Persistent Cache:** Saves your latest scan inside Android's private app data directory (`context.filesDir/rscanner_last_scan.json`) and never auto-runs a scan on startup — tap **Scan network now** whenever you want a fresh sweep.
- **Warm Smoked-Glass Design & Typography:** Edge-to-edge warm ochre-to-espresso ambient backdrop, floating translucent glass cards, radar pulse animations, haptic feedback, category filter pills, live single-device ping, and one-tap report sharing.
- **Custom Device Notes:** Tap any device to copy its IP/hostname/MAC, run an instant live ping, or attach persistent custom notes (e.g., `TV`, `Mom's Phone`, `Work Laptop`).

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Edge-to-Edge)
- **Concurrency:** Kotlin Coroutines (`Dispatchers.IO` + `Semaphore`)
- **Build:** Android Gradle Plugin 9 + Gradle 9

## Build

```bash
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
