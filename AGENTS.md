# AGENTS.md

Instructions for AI coding agents working in this repository. Instant Rates is an Android app showing
live USD, EUR, EUR/USD and gold (ONS) rates from Turkish sources, with charts and rate alarms.

## Layout

- `app/`: the Android app, Kotlin: the activity, notifications, App Check, and what `ui/` needs from
  Android (`di/AppModule.kt`).
- `core/`: multiplatform Kotlin (JVM and iOS) shared by the app and the server, with nothing that is
  only in Java: models, the rates server's API and client (`api/`), alarms logic.
- `shared/`: the app's data layer and ViewModels, multiplatform Kotlin for Android, iOS and the desktop: settings (DataStore), the
  list of sources, polling, and alarms (Room). What only one platform has is passed in by its Koin module.
- `ui/`: the app's look, in Compose Multiplatform for Android, iOS and the desktop: the theme, every text and icon that a
  screen shows (`composeResources/`), the screens, Navigation 3 between them
  (routes in `navigation/Routes.kt`) and the Koin modules that are the same everywhere. `RatesApp` is all of it.
- `iosApp/`: the Xcode project of the iOS app, not released yet. It only starts the code in `ui/`, whose
  `iosMain` has what is only on iOS. See `docs/ios.md`.
- `desktopApp/`: the app in a desktop window, released for the Mac as a `.dmg`. Like `iosApp/` it only starts `ui/`, and has
  what is only on a computer. See `docs/desktop.md`.
- `testing/`: test doubles and data for the tests of `app/` and `shared/`.
- `server/`: the rates server (Kotlin, JVM). It fetches the sources' sites; the app only talks to
  this server. Only the server knows the sources (`SourceCatalog.kt`): never hard-code one in the app,
  `core/` or `web/`; clients get them from `/v1/sources`. See `docs/server.md`.
- `web/`: the website the rates server serves at `/`: plain JavaScript modules with no build step or
  dependencies. It has the app's rates, chart, sources, interval and theme, but no alarms. Its
  texts and theme colours are copies of the app's: change both. It gets the sources from the server. See `docs/web.md`.
- `baselineprofile/`: startup benchmark and baseline profile generation.
- `assets/`: pictures for the README and the Play listing (`playstore/`), and their sources (`art/`). Nothing
  in it ships in the app.
- `docs/`: `development.md` (from a change to a release, with a diagram: keep it in step with the workflows),
  `roadmap.md` (what is next for iOS, the Mac and the shared code), `testing.md` (what is tested where, how
  to run it), `server.md`; `docs/plans/` holds past design plans, kept as history.

Build types: `debug` (`.debug` application ID suffix), `release` (minified, signed with the debug
key, for CI and testing) and `production` (minified, release-signed, for Play).

## Build and test

Use Java 21; Robolectric needs it for the unit tests.

```
./gradlew assembleDebug                         # debug APK
./gradlew assembleRelease                       # minified APK
./gradlew testDebugUnitTest                     # unit tests
./gradlew verifyRoborazziDebug                  # unit tests + screenshot comparison
./gradlew coverageReport                        # every module's unit tests, and how much of the code they cover
./gradlew :shared:testAndroidHostTest :ui:testAndroidHostTest   # shared code
./gradlew :desktopApp:test :shared:jvmTest :ui:jvmTest          # the desktop app
./gradlew :desktopApp:run                       # the desktop app itself
./gradlew :core:jvmTest :server:test            # core and the server
(cd web && node --test)                         # website
./gradlew lintDebug                             # lint, as CI runs it
./gradlew :server:run                           # local rates server on :8080
```

CI (`.github/workflows/android.yml`) runs the unit, screenshot, desktop, core and server tests, lint and the
release builds, and an `apksim` job that launches both APKs, runs `.github/scripts/apksim-smoke.sh`
and runs the device tests (`app/src/androidTest`) without an emulator. It also compiles
`core/`, `shared/`, `ui/` and their tests for iOS, which Linux can do. Running them there needs a Mac:
`ios.yml` does it on `develop` after a merge, and `./gradlew iosSimulatorArm64Test` on a Mac of your own
(`docs/testing.md` says what that needs). When only `web/`, `docs/`, `assets/` or Markdown files changed, CI only
runs the website's and the server's tests. Make sure a change builds
and its tests pass before calling it done.

### Screenshots

Roborazzi references live in `app/src/test/screenshots`. After a deliberate UI change, run
`verifyRoborazziDebug`, look at the `_actual`/`_compare` images it writes to
`app/build/outputs/roborazzi`, and update only the references that failed (copy each `_actual`
image over its reference). Don't commit a full `recordRoborazziDebug` run from macOS: it rewrites
many images byte for byte with no visible change.

### Running the app without an emulator

The Android CLI's apksim runs an APK directly (macOS arm64 or Linux x86_64):

```
ANDROID_CLI_APKSIM=1 android --no-metrics apksim -- app/build/outputs/apk/debug/<apk> --instance instant-rates
ANDROID_CLI=$(command -v android) bash .github/scripts/apksim-smoke.sh <apk>...   # smoke test
```

`android apksim -- help` lists its tools (`ctl <instance> dump-views`, `input`, `screenshot`, `am`).

### Local rates server

Build the app for it with `-PratesServerUrl=http://10.0.2.2:8080/` (the emulator's address for this
computer); otherwise it uses the Cloud Run server. Release builds only allow `https`.

## Code conventions

- Follow the existing style (`code_style.xml`), and match the surrounding code.
- Tests use fakes, not a mocking library: see `TestData.kt` in `testing/`. Repositories and
  settings are interfaces bound in the Koin modules.
- Behaviour that depends on the app being paused or left belongs in Robolectric tests; apksim
  doesn't pause the app on Home.
- Texts on a screen go in `ui/src/commonMain/composeResources/values/strings.xml`, with a Turkish
  translation in `values-tr`. Placeholders are numbered there: `%1$s`, not `%s`. Texts that Android shows
  itself, such as notifications, stay in the app's `res/values/strings.xml` and `res/values-tr/strings.xml`.
- Comments and docs are plain, complete sentences that say why, not what.

## Git and pull requests

- `develop` is the main branch. Work on a branch and open pull requests against `develop`; they are
  merged with merge commits.
- Branch names say what kind of work it is:
  - `fix/<short-topic>` for fixes, and only for fixes, e.g. `fix/alarm-not-firing`.
  - `feature/<short-topic>` for feature work, e.g. `feature/sources-icon`.
- Commit subjects are short imperative sentences in sentence case, with no prefix, e.g. "Dash every
  sell line in the chart". The body says why.
- A user-visible change gets a line in `CHANGELOG.md`, under the next version to release. Releases
  are tags on `develop`, made by the Release workflow: see `docs/releasing.md`.
- Merge a pull request when Android CI passes; it doesn't wait for the iOS tests. Don't start `ios.yml` on
  a branch unless asked. When it fails on `develop`, say so and fix it in a pull request of its own. If no
  Mac was free ("not acquired by Runner"), start it again once and leave it at that.
- A pull request description says what changed, why, and how it was tested.
- Never commit secrets: `signing/release.jks`, `signing/*.signing.properties`, `local.properties`
  (all git-ignored). `signing/debug.keystore` is the shared debug key and is meant to be tracked.
