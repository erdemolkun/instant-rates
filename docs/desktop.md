# The desktop app

The app in a window of its own, made for the Mac. It also runs on Linux and Windows, which nobody has
looked after yet. The app itself is in `ui/`, `shared/` and `core/`, the same as on Android and iOS; `desktopApp/`
starts it and has what only a computer has. Each release has it as a `.dmg` for Macs with Apple silicon;
`docs/roadmap.md` has the next steps.

## Install it

Download `instant-rates-mac-….dmg` from the [latest release](https://github.com/erdemolkun/instant-rates/releases/latest),
open it and drag the app to Applications. Apple hasn't checked the app, because that needs a paid developer account, so
macOS refuses to open it the first time. Then go to System Settings → Privacy & Security and choose **Open Anyway**.
Installing a newer version the same way keeps the settings and alarms.

## Run it

You need Java 21 and the Android SDK, because Gradle sets up the Android modules too (`docs/testing.md`). Then:

```
./gradlew :desktopApp:run
./gradlew :desktopApp:run -PratesServerUrl=http://localhost:8080/   # with a local rates server
./gradlew :desktopApp:test                                          # its tests, which need no screen
```

## Package it

```
./gradlew :desktopApp:packageReleaseDmg        # in desktopApp/build/compose/binaries/main-release/dmg
```

This needs a Mac, and the package is for the kind of Mac it is made on. It brings its own Java, so nothing else has to be
installed. A package you made yourself opens without the detour above. The Release workflow makes the one in a release,
and the iOS workflow makes one after each merge that could break it. Both start it with
`.github/scripts/mac-package-check.sh`; don't run that on a Mac where you use the app.

**Shrinking:** the release package leaves out the library code that the app doesn't use (ProGuard), and SQLite's copies for
other systems, which makes it about a quarter smaller. What remains is mostly Java and the drawing engine. Code that is only
found by its name has to be listed in `desktopApp/proguard-rules.pro`, or it is missing while the app runs. After adding or updating a library, try
the shrunk app: `./gradlew :desktopApp:runRelease`. Android CI packages and starts it for Linux on every pull request,
and has Java check all of its code.

## How it works

- **Rates** are fetched while the window isn't minimised, also when another window has the focus.
- **Files:** the settings, alarms and last rates are in `~/Library/Application Support/Instant Rates` on a Mac. Delete
  that folder to start afresh. Don't run the app twice at the same time: both would write to the same files.
- **Alarms** are checked while rates are fetched. Java can't show a notification by itself, so the app uses the system's
  command: `osascript` on a Mac, where the notification comes from the Script Editor, and `notify-send` on Linux.
- **Quitting** waits a moment for the last rates to be saved.
- **The server** gets no proof that requests come from the app, as from iOS and the website.
