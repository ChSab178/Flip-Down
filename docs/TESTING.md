# Testing on Android

Install the [debug app](../README.md#build-from-source) first. Use a dedicated test device or profile.

```sh
./gradlew assembleDebugAndroidTest
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.flipanddown.app.test/androidx.test.runner.AndroidJUnitRunner
```

Run instrumentation on an unlocked device with motion sensors between sessions. The tests recreate the activity, sample real motion and exercise an isolated in-memory Room database. The one-minute service tests simulate a lift and recovery and check the completion deadline, both in the foreground and after task removal. Each test deletes its own uniquely labeled test row after inspecting it. On devices that freeze the entire process, reopen the app after the deadline to let the test finish. Unit tests cover elapsed-time transitions, debouncing, calls, recovery, DST, zones, CSV escaping and qualifying days.

### Five-minute screen-off check

Run this separately on an unlocked device with no active session. It turns off the display and removes the task. Leave the phone alone until the command finishes. The test simulates face-down orientation in the debug service, uses the real Android power and task APIs, and deletes only its uniquely identified test row.

```sh
adb shell am instrument -w -e screenOff true -e class 'com.flipanddown.app.ServiceTest#fiveMinutesScreenOffWithoutTask' com.flipanddown.app.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s FlipTiming:I
```

The test compares elapsed realtime with the requested 300,000 ms starting at the first running state. It checks progress, display interactivity and task absence at five-second intervals. A gap of three seconds or more between observed service updates fails the test. Completion must be within 200 ms early to two seconds late, including the database write. Recorded focus must equal exactly five minutes. Keep the phone connected for this check. Separately verify real motion and deep idle on battery power.

For manual checks, choose Custom, enter 1 on the in-app keypad and tap Done. Start and place the phone screen down. Lift it to check the frozen remaining time and warning. Put it back down to resume or leave it up to check expiry. If you never place the phone down, the timeout screen should offer a retry without writing history. Debug controls are absent from the UI. Instrumentation can simulate orientation exclusively in debug builds.

## Screenshot fixtures

The documentation test renders Compose screens with sample data. It is opt-in and captures only the tagged app content. With the debug app and test APK installed, run the following from the project root.

```sh
adb shell am instrument -w -e screenshots true -e class 'com.flipanddown.app.PersonalizationDeviceTest#documentationScreens' com.flipanddown.app.test/androidx.test.runner.AndroidJUnitRunner
for screen in welcome timer focus insights; do
  adb exec-out run-as com.flipanddown.app cat "cache/docs-$screen.png" > "docs/screenshots/$screen.png"
done
```

Inspect each image before committing. Keep personal labels, notifications and real session history out of screenshots.

## Known limitation

A five-minute test on Android 15 with version 1.3.1 recorded 300 seconds of focus and finished after 300.152 seconds with the task removed. The display woke during the run, so the uninterrupted screen-off check failed. A 1.4 retest also encountered a wake. Verify this separately on each target device.
