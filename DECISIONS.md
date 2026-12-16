# How Flip & Down works

- The single app module uses Hilt, Navigation Compose, Material 3, coroutines and lifecycle-aware flows. AppModel combines repository data. The active service publishes immutable Timer values to SessionRepository.
- SessionTimer measures elapsed time with an injectable monotonic clock. FocusSessionService owns the sensor subscription, CPU lock, foreground notification, warning feedback and persistence. The UI does not count ticks. Deadlines are recomputed from elapsed time. Incoming communication modes suppress warning entry and countdown progression.
- FlipDetector prefers gravity. The accelerometer fallback uses a low-pass filter with alpha 0.8. At medium sensitivity the gate enters at or below −8.0 m/s² for 700 ms and leaves above −5.5 m/s² for 300 ms. Settings includes a live Z diagnostic.
- Room stores session history. DataStore stores settings. An independent checkpoint saves active transitions and progress every second.
- WorkManager queues the next daily reminder in local time. Delivery can be delayed by Android power management. CSV sharing grants temporary read access to a cache file. There is no INTERNET permission, sign-in, advertising or analytics. Android backup is disabled.

## Timing and data

- The daily target starts at 120 minutes. The separate streak minimum starts at 10 minutes for a single completed session. Days are assigned by end time in the current device zone. Changing the threshold or zone recalculates history.
- A failure ends the attempt without extending the streak. It cannot erase a qualifying day. Yesterday remains current until today ends. The best streak is the longest qualifying run under the current settings.
- Insights periods begin Monday, the first day of the month, January 1, or the earliest recorded day. The heatmap always spans the current and previous eleven weeks. The daily average uses days with focus time. Success rate excludes interrupted or abandoned sessions.
- Session IDs make history inserts idempotent. Active checkpoints use a small private preferences file separate from DataStore settings. A same-boot service restart within 15 seconds reuses elapsed time. A reboot or longer gap is recorded as interrupted on recovery. This bounds unobserved time credited after a kill. Force-stopped apps can recover only when reopened.
- Warning and arming buttons request confirmation. The required notification action also opens confirmation while running. The app never uses an overlay permission.
- The special-use foreground service describes the user-initiated screen-off orientation timer. No health, location or media permission is needed. Full-screen warning delivery depends on Android and user settings. A deadline alarm supplements the wake lock and falls back to inexact delivery where exact alarms are unavailable. The app uses USE_EXACT_ALARM on Android 13+ for its core timer and SCHEDULE_EXACT_ALARM only on earlier supported versions. Running uses the platform alarm clock surface. Arming and warning use elapsed time alarms. No battery exemption is requested. Reminders remain inexact.
- The app uses system tones, local WorkManager reminders and share-sheet CSV. Debug simulations override real orientation until that session ends. Demo rows use stable IDs.

## Appearance

[Compose theming](https://developer.android.com/develop/ui/compose/designsystems/custom) is applied around every session phase. To add a theme, add a localized name and a ThemePreset in ui/theme/Color.kt with an unused positive ID, background, foreground and dark flag. ID 0 follows the system. Keep existing IDs stable. The picker derives its rows from the registry. Test status bars, dialogs, all session phases and charts on both system appearances. A preset accent uses a nonnegative ID. Opaque ARGB values are negative, so custom colors coexist with older numeric preferences.

The editor keeps draft changes local. Only confirmation writes to DataStore. The saved raw color is adapted for a minimum 3:1 contrast against the active background for graphics. Body text uses the foreground color. The [Compose performance guidance](https://developer.android.com/develop/ui/compose/performance/bestpractices) informs caching the color scheme and typography across timer updates. This does not measure frame times.

### Release safeguards

The active service uses a non-reference-counted [partial wake lock](https://developer.android.com/develop/background-work/background-tasks/awake/wakelock/best-practices). It expires after two minutes and the active loop renews it once per minute. Normal completion and teardown still release it immediately. A stalled loop cannot renew indefinitely. Verify a session longer than two minutes with the screen off on real devices.

The version catalog owns runtime and processor coordinates. Release builds shrink unused resources with R8. When adding reflective resource lookups, verify the packaged resources in the signed APK.

### Remaining validation priorities

1. Test background recovery on separate Android 8, stock Android and vendor devices. Compare screen-off, task removal and process restart independently. Test denied notifications and blocked settings activities.
2. Measure frame time and battery draw for a long session on a low-memory device. If traces show drawing overhead, cache dial geometry before changing the service timing loop.
3. Test large text, TalkBack countdown announcements and landscape layouts. Review the privacy policy and store declarations before publication.
4. For a future custom background editor, persist a versioned palette separately from preset IDs. Validate foreground and error text contrast as well as chart colors. Provide a reset to System before allowing arbitrary backgrounds.
