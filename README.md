<div align="center">

<img src="docs/assets/umbra-banner.svg" alt="UMBRA — iPhone-Grade Dynamic Island for Nothing Phone (4a)" width="100%" />

<br /><br />

[![License: MIT](https://img.shields.io/badge/License-MIT-F5F5F7?style=for-the-badge&labelColor=09090D)](LICENSE)
[![Target](https://img.shields.io/badge/Nothing_Phone_(4a)-Android_16_(API_36)-F5F5F7?style=for-the-badge&labelColor=09090D)](COMPATIBILITY.md)
[![Network](https://img.shields.io/badge/Network-0%25_Offline-F5F5F7?style=for-the-badge&labelColor=09090D)](COMPATIBILITY.md)
[![Overlay](https://img.shields.io/badge/Idle_Overlay-Auto--Detached-F5F5F7?style=for-the-badge&labelColor=09090D)](BATTERY_REPORT.md)
[![Release](https://img.shields.io/github/v/release/not-shubham17/umbra?style=for-the-badge&color=F5F5F7&labelColor=09090D)](https://github.com/not-shubham17/umbra/releases)

**Pure `#000000` AMOLED darkness fused to the Nothing Phone (4a) camera cutout.**  
An independent, battery-first, iPhone-inspired Dynamic Island built natively with **Kotlin**, **Jetpack Compose**, and public Android APIs.

</div>

---

## Highlights

- **Exact Runtime Display Calibration:** Measures `WindowMetrics`, `WindowInsetsCompat.Type.displayCutout()`, `DisplayCutout.boundingRects`, `safeInsetTop`, and status/navigation bar heights — **zero hardcoded coordinates** and **zero PPI→dp assumptions**. Includes a live visual calibration screen persisted in DataStore.
- **5-State Machine:** `HIDDEN` → `COMPACT` → `MINIMAL` (dual simultaneous activities) → `EXPANDED` → `DISMISSING` (smooth contraction back into the cutout).
- **Auto-Detaching Single Overlay:** Uses ONE `TYPE_APPLICATION_OVERLAY` window. When no activity remains (or screen turns off), `windowManager.removeViewImmediate()` detaches it completely — no idle overlay, no permanent foreground service, no wake locks.
- **Pure iPhone-Inspired Aesthetics:** Seamless `#000000` AMOLED capsule, crisp white/grey typography, zero clutter, damped spring morphs, and subtle playback waveform driven strictly by `PlaybackState` (**no microphone permission**).
- **Genuine Integrations (Event-Driven, Zero Polling):**
  - **Music:** `MediaSessionManager` + `MediaController.Callback` (artwork, title/artist/album, elapsed-time seekbar, play/pause/next/prev, tap to open).
  - **Notifications:** `NotificationListenerService` (allowlist/blocklist, preview privacy, Android 15/16 OTP-redaction fallback, `RemoteInput` quick replies, duplicate suppression).
  - **Calls:** Real `CATEGORY_CALL` notification info & legitimate `PendingIntent` actions.
  - **Timers & Stopwatches:** Chronometer-based live display + optional in-app 1-min timer & stopwatch using `elapsedRealtime`.
  - **Battery & Charging:** Event-driven connect/disconnect/full/low alerts (no fabricated wattage or ETA).
  - **Navigation & Recordings:** Best-effort Google Maps ongoing turn info & voice/screen recording alerts (zero location/capture permissions).
  - **Other Live Alerts:** Optional delivery, ride-hailing, travel, score, and Bluetooth ongoing notification support.
- **3 Battery Modes:** `Maximum Efficiency`, `Balanced` *(default)*, and `Premium Animation`.

---

## Setup & Install

1. Download **`umbra-v1.0.0.apk`** from **[GitHub Releases](https://github.com/not-shubham17/umbra/releases)** and tap to install on your **Nothing Phone (4a)** (Android 12+ supported; calibrated for Android 16 / Nothing OS 4.1).
2. Open **UMBRA → Home** and try the **Test Dynamic Island** buttons first.
3. Grant **Display Over Other Apps**.
4. *(Android 13–16 sideload rule)* Open **Settings → Apps → UMBRA → ⋮ → Allow restricted settings**, then grant **Notification Access**.
5. Toggle **ON** in the top-right corner, then fine-tune alignment in **Calibrate**.

---

## Build & Test

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

---

## Documentation

- [BATTERY_REPORT.md](BATTERY_REPORT.md) — Event-driven guarantees & Nothing Phone (4a) measurement protocol
- [COMPATIBILITY.md](COMPATIBILITY.md) — Least-privilege permissions, Android 16 / Nothing OS limitations & physical QA checklist

---

## License

[MIT](LICENSE)
