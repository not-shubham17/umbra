# UMBRA — Permissions, Compatibility & Known Limitations

## Permissions Explained (Least Privilege)

| Permission | Purpose | Required? |
| --- | --- | --- |
| `SYSTEM_ALERT_WINDOW` | Draws the single `TYPE_APPLICATION_OVERLAY` capsule around the front-camera cutout while an activity is active. Removed when idle. | Yes (explicit user toggle in Settings) |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Allows Android to bind `IslandNotificationListener` for notifications, active `MediaSession`s, timers, calls, recordings, and navigation alerts. | Yes (explicit user toggle in Settings) |
| `POST_NOTIFICATIONS` | Reserved only if optional in-app timer notifications are posted later. | Optional |
| `VIBRATE` | Optional subtle haptic feedback on gestures (OFF by default). | Optional |

**Intentionally NOT requested:** `INTERNET`, `BIND_ACCESSIBILITY_SERVICE`, `PACKAGE_USAGE_STATS`, `READ_CONTACTS`, `READ_CALL_LOG`, `RECORD_AUDIO`, `CAMERA`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `QUERY_ALL_PACKAGES`, `BLUETOOTH_*`.

---

## Android 16 / Nothing OS 4.1 Known Limitations

1. **System Overlay Notification (while active):** Android System may show *"UMBRA is displaying over other apps"* whenever a `TYPE_APPLICATION_OVERLAY` window is attached. Because UMBRA **auto-detaches** whenever `HIDDEN`, that notification disappears automatically when idle. Users can also silence that Android System channel manually if desired.
2. **Lock Screen:** `TYPE_APPLICATION_OVERLAY` is restricted over the secure Keyguard on modern Android. UMBRA defaults to **Hide on Lock Screen = ON** and never uses Accessibility hacks to bypass OS window security.
3. **Sensitive / OTP Notifications (Android 15/16):** Android redacts 2FA/OTP text from third-party `NotificationListenerService` apps (`RECEIVE_SENSITIVE_NOTIFICATIONS` is `signature|role`). UMBRA detects redacted placeholders cleanly and displays *"Sensitive notification — tap to open"*.
4. **Sideloaded APK "Restricted Settings":** On Android 13–16, APKs installed outside Play Store require **Settings → Apps → UMBRA → ⋮ → Allow restricted settings** before Notification Access can be enabled.
5. **Charging Wattage & ETA:** Android does not guarantee reliable raw charge-current readings across all kernels. UMBRA displays wattage *only* if `BatteryManager` reports plausible non-zero values (2W–65W) and never fabricates remaining charging time.
6. **Calls, Navigation & Recordings:** Rely strictly on fields and `PendingIntent` actions exposed by the originating app's notification. Exact layouts for **Nothing Clock** and **Nothing Recorder** should be verified on the physical Phone (4a).
7. **Status Bar & Full-Screen Games:** Standard overlays respect Android window-security limits and cannot hide system bars globally; users can toggle **Hide in Landscape** if desired.

---

## Physical Device Testing Checklist (Nothing Phone (4a))

- [ ] Centered 32MP front-camera cutout alignment (Portrait, Landscape 90°/270°)
- [ ] Status-bar icon clearance at low & high font/display scaling
- [ ] Auto-detach on idle (overlay disappears cleanly, no stuck capsule)
- [ ] Spotify / YouTube Music playback, artwork, seekbar, play/pause/skip
- [ ] WhatsApp / Telegram / Messages arrival, preview privacy, `RemoteInput` quick reply IME focus
- [ ] Incoming & ongoing calls (real notification actions, non-blocking)
- [ ] Nothing Clock timer & stopwatch chronometer accuracy
- [ ] 50W wired charging connect/disconnect/full/low battery
- [ ] Google Maps ongoing navigation turn/distance updates
- [ ] Multi-activity `MINIMAL` dual-indicator switching
- [ ] Tap-outside-to-collapse behavior without blocking underlying apps
- [ ] Screen off/on state reconstruction & overnight Doze idle drain
- [ ] Revoke & restore Overlay / Notification Access while running
- [ ] Light vs Dark system theme & brightness levels (indoor / outdoor HBM)
