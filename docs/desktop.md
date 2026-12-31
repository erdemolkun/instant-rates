# The desktop app

The app in a window of its own, made for the Mac. It also runs on Linux and Windows, which nobody has
looked after yet. The app itself is in `ui/`, `shared/` and `core/`, the same as on Android and iOS; `desktopApp/`
starts it and has what only a computer has. It isn't finished or released: `docs/roadmap.md` has the next steps.

## Run it

You need Java 21 and the Android SDK, because Gradle sets up the Android modules too (`docs/testing.md`). Then:

```
./gradlew :desktopApp:run
./gradlew :desktopApp:run -PratesServerUrl=http://localhost:8080/   # with a local rates server
./gradlew :desktopApp:test                                          # its tests, which need no screen
```

## How it works

- **Rates** are fetched while the window isn't minimised, also when another window has the focus.
- **Files:** the settings, alarms and last rates are in `~/Library/Application Support/Instant Rates` on a Mac. Delete
  that folder to start afresh. Don't run the app twice at the same time: both would write to the same files.
- **Alarms** are checked while rates are fetched. Java can't show a notification by itself, so the app uses the system's
  command: `osascript` on a Mac, where the notification comes from the Script Editor, and `notify-send` on Linux.
- **Quitting** waits a moment for the last rates to be saved.
- **The server** gets no proof that requests come from the app, as from iOS and the website.
