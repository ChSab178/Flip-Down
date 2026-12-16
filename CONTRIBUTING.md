# Contributing to Flip & Down

[Open an issue](https://github.com/ChSab178/Flip-Down/issues/new/choose) to report a bug or discuss a larger change. Include a minimal reproduction, app and Android versions, phone model and expected behavior. For sensitive issues, follow [SECURITY.md](SECURITY.md).

1. Fork the repository, clone your fork and create a short-lived branch from main.
2. Follow the [build instructions](README.md#build-from-source) and [architecture notes](DECISIONS.md). Keep each change focused. Put user-facing text in Android string resources.
3. Add regression tests. Run `./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest`.
4. For sensor or timing changes, follow the [hardware checklist](docs/TESTING.md). Report screen state, task removal, elapsed time and any untested conditions. For UI changes, check large text, narrow screens and both light and dark appearances.
5. Review `git diff --cached`. Exclude signing material, credentials, local SDK paths, personal history and device logs. Use sample data for screenshots.
6. Open a pull request against main with a summary, linked issue and test results.

Submit only work you have the right to share under [GPL-3.0-only](LICENSE). Include attribution and license information for third-party material.
