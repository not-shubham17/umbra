# UMBRA — Battery Efficiency & Optimisation Report

**Target Device:** Nothing Phone (4a), non-Pro, India variant (Snapdragon 7s Gen 4 · Adreno 810 · 6.78" 1224×2720 adaptive 120Hz AMOLED · 5400 mAh / 50W)  
**Measurement Status:** **PENDING PHYSICAL DEVICE RUN** *(no Nothing Phone (4a) was attached via ADB during build — no battery percentages are fabricated)*

---

## Architecture-Level Power Guarantees

| Requirement | Implementation | Verified Status |
| --- | --- | --- |
| Zero continuous polling | `NotificationListenerService`, `MediaController.Callback`, `BatteryEventReceiver` | Code verified |
| Overlay removed when idle | `IslandOverlayManager.detach()` calls `windowManager.removeViewImmediate()` on `HIDDEN` (after smooth `DISMISSING` exit) | Code + unit test verified |
| Zero permanent foreground service | No `startForeground()` anywhere; Android manages NLS binding directly | Manifest + code verified |
| Zero wake locks | No `PowerManager.WakeLock` acquired anywhere | Code verified |
| Zero idle animations | `MusicWaveform` runs ONLY when `isPlaying && batteryMode == PREMIUM_ANIMATION && isScreenOn && !isLowMemory` | Unit test verified |
| Screen-off immediate stop | `ACTION_SCREEN_OFF` sets `HIDDEN`, detaches overlay, stops ticks & cancels timers | Unit test verified |
| Zero microphone / `RECORD_AUDIO` | Playback waveform driven solely by `PlaybackState == STATE_PLAYING` | Manifest verified |
| Zero network / analytics | `INTERNET` permission absent | Manifest verified |
| Runtime RAM awareness | `DeviceInfo.capture()` scales artwork LRU cache (4 / 8 / 12 entries) + `onTrimMemory()` clears caches | Code verified |
| AMOLED true black | Default `#000000` background, white/muted grey text, minimal accents, no heavy glows/shadows | Code verified |

---

## Three Battery Modes

1. **Maximum Efficiency:** Short 150 ms ease transitions, static waveform, fastest settle.
2. **Balanced *(Default)*:** Apple-inspired damped spring morphs, static waveform while playing.
3. **Premium Animation:** Fluid bouncy springs and low-cadence (~16 fps) playback waveform strictly while playing and screen is active.

---

## Physical Device Test Protocol (Nothing Phone (4a))

Compare on the actual phone with identical brightness, Wi-Fi/5G, and installed apps:
1. **Disabled baseline** — `UMBRA` toggled OFF.
2. **Enabled idle** — `UMBRA` ON, no active music/timers/notifications (verify overlay detached, no *"displaying over other apps"* notification, 0 wake locks).
3. **Active use** — 30 min Spotify/YT Music + incoming messages + 50W charging + timer.

```powershell
adb shell dumpsys batterystats --reset
# ... perform run ...
adb shell dumpsys batterystats --charged > batterystats.txt
adb shell dumpsys meminfo io.github.notshubham17.umbra.debug
adb shell dumpsys gfxinfo io.github.notshubham17.umbra.debug framestats
```

| Scenario | Baseline | Enabled Idle | Active Use | Status |
| --- | --- | --- | --- | --- |
| Screen-off 8h Doze delta | TBD | TBD | N/A | **NOT MEASURED** |
| Resident memory (PSS) | N/A | TBD | TBD | **NOT MEASURED** |
| Janky frames during expand/collapse | N/A | N/A | TBD | **NOT MEASURED** |
