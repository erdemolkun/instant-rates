# Testing

How the app is tested, checked against Google's
[`testing-setup`](https://github.com/android/skills/tree/main/testing/testing-setup) Android skill.

## The setup

| What | Where | Runs on | In CI |
|---|---|---|---|
| Unit tests: the Koin modules, theme | `app/src/test` | JVM | build job |
| Unit tests of the screens' logic: alarm input, chart times and height | `ui/src/commonTest` | JVM | build job |
| Unit tests of the shared code: view models, settings, sources, polling, when alarms fire, formatting | `shared/src/commonTest` | JVM | build job |
| Polling only while the app is on screen: stops on pause, keeps going through a configuration change | `ResumedPollingTrackerTest` | JVM (Robolectric) | build job |
| Screenshot tests (Roborazzi) of every Compose screen, and every dialog open over its screen | `app/src/test/.../screenshots`, references in `app/src/test/screenshots` | JVM (Robolectric) | build job |
| `core/`, `shared/` and `ui/` on iOS: the same tests as on the JVM | their `src/commonTest` | iOS simulator | iOS workflow, on `develop`; compiled in the build job |
| The desktop app: the whole app in a window that isn't shown, with a made-up rates server; its files and notifications | `desktopApp/src/test` | JVM | build job |
| The packaged and shrunk desktop app: Java accepts its code, it starts and makes its files | `.github/scripts/desktop-app-check.sh` | JVM, in a virtual display | build job; the Mac package in the iOS workflow, on `develop` |
| The iOS app: its screens, dialogs, adding and removing an alarm, and the dark theme, in English and Turkish | `iosApp/iosAppUITests`, run by `.github/scripts/ios-app-check.sh` | iOS simulator | iOS workflow, on `develop`, with a picture of each screen |
| `shared/` and `ui/` on the desktop: the same tests again, with its own number format and database | their `src/commonTest` | JVM | build job |
| Website: rates, formatting, chart axis, polling, settings and texts | `web/test`; serving it in `server/.../WebsiteTest.kt` | Node, JVM | build job |
| Unit test coverage of all modules (JaCoCo) | `coverageReport` | JVM | build job, a table on the run's page |
| Alarms on Android: what a notification says and opens, its channel, and when it can't show | `app/src/test/.../alarm`, `.../notification` | JVM (Robolectric) | build job |
| Launch check: the debug and minified release APKs start and run 20 s without crashing or an ANR | `.github/scripts/apksim-launch.sh` | apksim | apksim job |
| Smoke test: taps through every screen and dialog (except the notification permission one) of the debug and minified release APKs, and back; reports whether live rates showed | `.github/scripts/apksim-smoke.sh` | apksim | apksim job |
| Compose UI behaviour tests: landing, alarms, theme dialog | `app/src/androidTest` | apksim | apksim job |
| The alarm database on iOS and the desktop, in a file | `shared/src/fileDatabaseTest` | iOS simulator, JVM | build job; iOS workflow, on `develop` |
| Room tests on an in-memory database | `app/src/androidTest/.../alarm/AlarmDatabaseTest.kt` | apksim | apksim job |
| Settings migration from SharedPreferences | `app/src/androidTest/.../settings` | apksim | apksim job |
| End to end: screens through the menu, back, the alarm notification intent | `ScreensSmokeTest` | apksim | apksim job |
| Live rate sources report through the rates server (never fails) | `SourcesProbeTest` | apksim | apksim job |
| Startup benchmark and baseline profile | `baselineprofile/` | emulator | on request (the **Baseline profile** workflow, or the `baseline-profile` label) |

Frameworks: JUnit 4, kotlinx-coroutines-test, Robolectric, Roborazzi, the Compose testing APIs and
AndroidX Test. There is no mocking library: tests use fakes (`TestData.kt` in `testing/`) for
the repositories and settings, which are all interfaces bound in the Koin
modules (`di/`). Koin only looks a dependency up when it is needed, so `AppModulesTest` creates every
definition to catch a missing one before a screen does. Device tests get the real graph from
`KoinPlatform.getKoin()`.

## iOS tests on a Mac

```
./gradlew iosSimulatorArm64Test
```

runs the tests of `core/`, `shared/` and `ui/` in an iOS simulator, and starts and stops the simulator by
itself. The reports are in each module's `build/reports/tests/iosSimulatorArm64Test`. The first run
downloads Kotlin's compiler for iOS and takes several minutes. It needs a Mac with Apple silicon and:

- **Xcode**, from the App Store. Open it once and let it install its components, with an iOS simulator;
  `xcodebuild -downloadPlatform iOS` gets one later. If the build can't find Xcode:
  `sudo xcode-select -s /Applications/Xcode.app`.
- **Java 21**, such as `brew install --cask temurin@21`. `java -version` shows which one is used.
- **The Android SDK**, because Gradle sets up the Android modules too. Android Studio installs it; Gradle
  finds it through `ANDROID_HOME`, usually `~/Library/Android/sdk`, or `sdk.dir` in `local.properties`.

GitHub is often short of Macs, so pull requests don't run these: Android CI compiles the shared code and
its tests for iOS on Linux, and runs the same tests on the JVM. The iOS workflow runs them in a simulator
after a merge to `develop` that touches the shared code or the build, or when started by hand.

## apksim

There is no emulator in CI. The apksim job runs the app with apksim, the Android CLI's experimental
runner, which starts an app in about a second without an emulator or KVM: it launches the debug
and minified release builds (`apksim-launch.sh`), taps through their screens with apksim's own
`input` and view dump (`apksim-smoke.sh`), then runs the device tests in apksim's adb mode
(`apksim-device-tests.sh`). A crash, an ANR or a failing test fails the job. A problem with the
tool itself only warns in the launch check and the smoke test, since the CLI can't be pinned to a version. The device
tests are stricter: when they can't run, apksim is started once more, and then the job fails. Otherwise a run passes
without them. If it was apksim's fault, re-run the failed job.

Two things to know, from trying it in December 2026 (Android CLI 1.1.17205650, apksim on Android
17):

- **Espresso 3.7 is required.** Compose's test library brings Espresso 3.5, whose idling setup
  looks up `android.hardware.input.InputManager.getInstance`, which apksim lacks; every Compose UI
  test then fails before its first step. `app/build.gradle.kts` forces 3.7.
- **App lifecycle isn't reliable.** Pressing Home doesn't pause the app, so tests of what happens
  when the app is left belong on Robolectric, like `ResumedPollingTrackerTest`.

[`reports/apksim-vs-emulator.md`](reports/apksim-vs-emulator.md) compares the smoke test's time and
memory use in apksim and on an emulator.

Not covered any more since the emulator job was removed: comparing how many rates the debug and
minified builds show (it read the screen with `uiautomator`, which apksim lacks). The launch check
still catches the minified build crashing.

## What Android CI leaves out

A change to nothing but the website and documents doesn't need the Android checks, so the `build` and `apksim` jobs are
skipped, and the `website` job runs the website's and the server's tests. The run still passes, which releasing needs. On
`develop` the change is compared with the last commit that passed, so a website change can't hide app code whose
checks were cancelled. To check everything anyway, start Android CI by hand from the Actions tab.

## Running them

The unit tests need Java 21: Robolectric runs Android 16 only on Java 21 or later.

```
./gradlew testDebugUnitTest                          # unit tests (skips the screenshot captures)
./gradlew coverageReport                             # all modules' unit tests + coverage: build/reports/jacoco
./gradlew verifyRoborazziDebug                       # screenshot tests, compared with src/test/screenshots
./gradlew recordRoborazziDebug                       # re-record the screenshots after a UI change
./gradlew connectedDebugAndroidTest                  # device tests, with a device or emulator attached
```

`coverageReport` prints the coverage of each module, and the HTML reports show it line by line. With
`-Proborazzi.test.verify=true` it also compares the screenshots, which cover most of the screens. Code that Room, Compose
and others generate doesn't count, and neither do the device tests.

After a deliberate UI change, re-record the screenshots and review the changed images in the diff
before committing them. A failing screenshot test writes the expected, actual and difference
images to `app/build/outputs/roborazzi`.

CI uploads a `screenshots` artifact on every run, holding only the images from
`app/src/test/screenshots`, which are what the screens look like when the tests pass. When a
screenshot differs, a `screenshot-diffs` artifact has the actual and comparison images. Roborazzi's
HTML report is in `reports`.

## Screenshots

`ScreenshotTest` renders each case on Robolectric (native graphics, Android 16) with Roborazzi's
Compose options. The screens (landing, chart, alarms) are captured at nine window sizes, widths
400, 610 and 900 dp by heights 400, 500 and 1000 dp, on a tablet (1280 × 800 dp), and at a phone size in the dark theme and at
1.5× font scale; the alarms screen's empty, switched-off and notifications-off states in the dark
theme and at 1.5× font. Each case is its own test, so one capture's configuration never carries
over to the next.

Every picture shows the whole app window. Dialogs and the navigation sheet are captured open over
their screen, as the user sees them, at phone size (400 × 800 dp) in the light and dark themes and
at 1.5× font: `LandingScreen_<dialog>_*` for the navigation sheet and the theme,
sources, interval and add-alarm dialogs, and `AlarmsScreen_AddAlarmDialog_*`. Roborazzi captures
all of the app's windows together, so the dimmed screen and the dialog's own window are in one
image.

Robolectric doesn't apply Android's preferred dialog width (320 dp on phones), so dialogs would fill
the screen; `PlatformDialogWidth` applies it before each capture.

The chart is the app's own `RateChart`, filled with fixed sample rates instead of live ones.

## Not done yet

The skill suggests these too; they are left for later because each needs a decision or changes
how tests run:

- **Fakes in device tests.** Loading a Koin module that overrides the real definitions would let
  device tests replace the rates server with a fake, so they don't depend on it and the rate
  sites being up. Today the device tests use the deployed server on purpose, as a live check.
- **Compose UI tests on Robolectric.** Robolectric is set up now; moving the behaviour tests to
  the JVM would make them part of the build job.
- **Window-size behaviour tests** with `DeviceConfigurationOverride`, once the UI adapts to large
  screens.
- **Device screenshot tests** (Dropshots) for what only a device shows: edge-to-edge system bars and
  notifications.
