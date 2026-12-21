# Testing

How the app is tested, checked against Google's
[`testing-setup`](https://github.com/android/skills/tree/main/testing/testing-setup) Android skill.

## The setup

| What | Where | Runs on | In CI |
|---|---|---|---|
| Unit tests: view models, repositories, converters, polling, settings, formatting | `app/src/test` | JVM | build job |
| Unit test coverage (JaCoCo, built into AGP) | `createDebugUnitTestCoverageReport` | JVM | build job, summary in the job page |
| Screenshot tests (Compose Preview Screenshot Testing, as an AGP test suite) | `app/src/screenshotTest`, references in `app/src/screenshotTestDefaultDebug/reference` | JVM (Layoutlib) | build job |
| Compose UI behaviour tests: landing, alarms, theme dialog | `app/src/androidTest` | device | emulator job |
| Room tests on an in-memory database | `app/src/androidTest/.../alarm/AlarmDatabaseTest.kt` | device | emulator job |
| Settings migration from SharedPreferences | `app/src/androidTest/.../settings` | device | emulator job |
| End to end: screens through the menu, back, the alarm notification intent, polling only while the app is on screen | `ScreensSmokeTest`, `PollingDeviceTest` | device | emulator job |
| Live rate sources report through the rates server (never fails) | `SourcesProbeTest` | device | emulator job, printed in the log |
| Release build check: the minified APK shows as many rates as the debug build | `.github/scripts/emulator-smoke.sh` | device | emulator job |
| Launch check: the debug and minified release APKs start and run 20 s without crashing or an ANR | `.github/scripts/apksim-launch.sh` | apksim, no emulator | apksim job, next to the build |
| Startup benchmark and baseline profile | `baselineprofile/` | device | on request (`baseline-profile` label) |

Frameworks: JUnit 4, kotlinx-coroutines-test, the Compose testing APIs and AndroidX Test. There is
no mocking library: tests use fakes (`app/src/test/.../TestData.kt`) for the repositories and
settings, which are all interfaces bound with Hilt. Dependency injection is Hilt; device tests
reach the real graph through `AppEntryPoint`.

## apksim

The apksim job runs the APKs with apksim, the Android CLI's experimental runner, which starts an
app in about a second without an emulator or KVM. It gives a launch result in a few minutes, before
the emulator job finishes.

It can't replace the emulator job yet. Tried in December 2026 (Android CLI 1.1.17205650, apksim on
Android 17), 6 of the 21 device tests passed: the Room, settings, notification channel and sources
report tests. Every Compose UI test failed with `NoSuchMethodException:
android.hardware.input.InputManager.getInstance`, since AndroidX Test injects taps through that
hidden method, and a test of the (since removed) background polling service failed. A tool problem (no download, or
apksim unable to start the app) only warns, since the CLI can't be pinned to a version; a crash or
ANR fails the job.

## Running them

```
./gradlew testDebugUnitTest                          # unit tests
./gradlew createDebugUnitTestCoverageReport          # unit tests + coverage: app/build/reports/coverage/test/debug
./gradlew testDebugScreenshotTestDefaultTestSuite    # screenshot tests
./gradlew updateDebugScreenshotTestDefaultTestSuite  # re-record the screenshot references after a UI change
./gradlew connectedDebugAndroidTest                  # device tests, with a device or emulator attached
```

After a deliberate UI change, re-record the screenshot references and review the changed images in
the diff before committing them. A failing screenshot test writes an HTML report with the
difference to `app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite`, which CI uploads in
the `reports` artifact.

## Screenshots

Following the skill, each screen (landing, chart, alarms) is captured at nine window sizes, widths
400, 610 and 900 dp by heights 400, 500 and 1000 dp, and at a phone size in the dark theme and at
1.5× font scale. The dialogs are captured as components in both themes and at 1.5× font scale. The
size and variant sets are the `@ScreenSizes`, `@ScreenVariants` and `@ComponentVariants`
annotations in `app/src/screenshotTest`. Preview names must not contain a dot: the engine keeps
only what follows it.

The chart is a placeholder in screenshots, since the live chart needs its view model; the device
tests and the CI emulator screenshots cover it.

## Not done yet

The skill suggests these too; they are left for later because each needs a decision or changes
how tests run:

- **Hilt test runner and fakes in device tests.** A `HiltTestRunner` with `@HiltAndroidTest` would
  let device tests replace the rates server with a fake, so they don't depend on it and the rate
  sites being up. Today the device tests use the deployed server on purpose, as a live check.
- **Robolectric.** Running the Compose UI tests on the JVM would make them part of the build job.
- **Window-size behaviour tests** with `DeviceConfigurationOverride`, once the UI adapts to large
  screens.
- **Device screenshot tests** (Dropshots) for what only a device shows: edge-to-edge system bars and
  notifications.
