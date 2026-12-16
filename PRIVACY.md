# Flip & Down privacy policy

Effective December 16, 2026 · Android app version 1.4.1

Flip & Down works offline. The app has no internet permission, account system, advertising, analytics or remote crash reporting. The developer receives no sensor readings, session history or usage reports from the app.

## What stays on your phone

- **Focus sessions.** Each history entry includes an ID, start and end times, planned and focused duration, outcome, flip count and optional label. A separate local checkpoint helps recover an interrupted timer.
- **Preferences.** The app saves setup choices, labels, goals, appearance, reminder and timer settings in private app storage.
- **Motion and calls.** The timer and diagnostics use gravity or accelerometer readings to detect orientation. Raw motion samples are processed in memory. The app checks Android’s audio mode to handle calls. It does not record audio or read contacts or call history.
- **Power management.** The app checks Android’s battery restrictions and whether supported settings screens are available so it can show appropriate shortcuts.

## Alerts and background operation

During focus, a foreground service and wake lock help the timer run with the display off. Android alarms help deliver deadlines. Notifications, full-screen warnings, vibration, tones and optional reminders provide feedback. Alerts may be visible on a locked device. You can control visibility and notification permissions in Android settings.

## When you choose to share

**Export history** creates a CSV containing the session fields above in the app cache. Android grants the receiving app temporary read access when you share. That app can keep a copy or upload it under its own policies. Review labels and timestamps before sharing.

**Give feedback on GitHub** opens an external service. GitHub receives normal connection information and any information you submit under its [privacy statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement). Issues are public. Avoid posting personal data, exports or unredacted logs.

## Retention and deletion

History stays on the phone until you clear it in Settings or remove app data. Clearing history leaves preferences, custom labels and any cached export intact. Deleting a label from the picker leaves it on past sessions. A new export replaces the cached file. Android’s Clear cache removes it.

Use Android’s Clear storage or uninstall the app to remove its private data. The app disables Android backup and excludes its data from standard cloud backup and device transfer. Copies previously shared or saved elsewhere must be deleted separately.

## Questions and changes

For general privacy questions, [contact the maintainer through GitHub](https://github.com/ChSab178/Flip-Down/issues/new). For sensitive concerns, follow the [security reporting instructions](SECURITY.md). Changes to this policy will be published here with a revised effective date.
