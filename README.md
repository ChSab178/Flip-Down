# Flip & Down

**A face-down focus timer for Android.** Pick a duration, tap Start and put your phone face down. Lift it and the clock pauses. Put it back down before the warning ends to keep going.

[![Android CI](https://github.com/ChSab178/Flip-Down/actions/workflows/android.yml/badge.svg)](https://github.com/ChSab178/Flip-Down/actions/workflows/android.yml)
[Android 8.0+](#build-from-source) · [GPL-3.0-only](LICENSE) · [Privacy](PRIVACY.md) · [Contribute](CONTRIBUTING.md)

<p align="center">
  <img src="docs/screenshots/welcome.png" width="23%" alt="Welcome and introduction to face-down focus">
  <img src="docs/screenshots/timer.png" width="23%" alt="Choosing a focus duration and label">
  <img src="docs/screenshots/focus.png" width="23%" alt="Active focus session with a countdown ring">
  <img src="docs/screenshots/insights.png" width="23%" alt="Focus trends and a twelve-week activity calendar">
</p>

<p align="center"><em>Android screenshots with sample sessions.</em></p>

## Install on Android

**[Download the signed APK](https://github.com/ChSab178/Flip-Down/releases/latest/download/Flip-and-Down.apk)** · [Release notes and SHA-256 checksum](https://github.com/ChSab178/Flip-Down/releases/latest)

Requires Android 8.0 or later and a gravity sensor or accelerometer. Open the downloaded APK and tap **Install**. If Android asks, allow the browser or file manager to install apps from this source. You can turn that permission off afterward.

For updates, install the new APK over the previous release to keep your history. If you installed a debug build, export your history before uninstalling it. CSV exports are for your records and cannot be imported back into the app.

## Start a session

1. Choose a preset or enter **1–240 minutes**. Add a label such as Reading, create your own or leave it blank.
2. Tap **Start** and place the phone screen down before the countdown ends. If you miss it, retry without adding a failed session to your history.
3. Let the screen sleep. If you pick the phone up, the warning shows how long you have to resume. Time spent in the warning does not count toward your goal.
4. Open **Insights** to see daily totals, streaks, recent sessions and a 12-week heatmap. A daily target and the minimum session length for a streak are separate settings.

Choose a theme and accent in Settings, or tap and drag in the custom color picker. Your preferences and session history stay on the device. You can export a CSV through Android’s share sheet. There are no accounts, ads or analytics.

### If the timer stops in the background

Allow notifications for background warnings. Open **Settings → Help** to check battery restrictions and follow the shortcuts available on your device. Relaxing restrictions can increase battery use. Some phones still suspend apps after removal from Recents. Force-stopping the app interrupts the timer. See [device testing and known limitations](docs/TESTING.md#known-limitation).

## Build from source

Use JDK 25, Android SDK Platform 37.2, Build Tools 37.0.0 and Platform Tools. Set `ANDROID_HOME` or specify `sdk.dir` in an untracked `local.properties`. The included Gradle wrapper downloads the build dependencies on first use.

```sh
git clone https://github.com/ChSab178/Flip-Down.git
cd Flip-Down
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Use a device with a gravity sensor or accelerometer and USB debugging enabled. On Windows use `gradlew.bat`. A debug build cannot replace an installation signed with a different key. Export any history you want to keep before uninstalling.

## Development

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

[Android CI](.github/workflows/android.yml) runs these checks on pull requests and pushes to main. It compiles the device tests. [Run them on hardware](docs/TESTING.md) to check motion, task removal and screen-off behavior.

The app uses Kotlin and Jetpack Compose. A foreground service tracks orientation and elapsed time independently of the UI. Room stores history and DataStore holds preferences. See [architecture and timing rules](DECISIONS.md).

[Report a bug or suggest a feature](https://github.com/ChSab178/Flip-Down/issues/new/choose) · [Report a security issue](SECURITY.md)

## License

Flip & Down is distributed under the [GNU GPL version 3 only](LICENSE). See [notices and branding](NOTICE.md) for third-party licenses and guidance for forks.
