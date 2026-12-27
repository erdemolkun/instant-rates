# Roadmap: iPhone, Mac and the shared code

What comes next for the app outside Android, in the order that makes sense today. Nothing here has a date.

## Where it stands

| | Shares the code | State |
|---|---|---|
| Android | Yes | Released |
| iPhone and iPad | Yes | Runs in the simulator, not on a real device yet, and not released ([ios.md](ios.md)) |
| Mac | It could | Not started; the shared code compiles for it (below) |
| Website | No, a copy in JavaScript | Released with the server ([web.md](web.md)) |

The screens, navigation, settings, alarms and networking are in `core/`, `shared/` and `ui/`. A platform adds
only its start, its notifications, its network engine and the places where its files are.

## Next steps for the shared code

1. **Try the iOS app on a real iPhone.** Still untested there: the chart, an alarm with its notification, Turkish
   texts, and swiping an alarm.
2. **Remove what is left over from the move.** The interval texts are in both the app's `plurals.xml` and `ui/`, and
   comments in the build files of `core/` and `shared/` still say that there is no iOS app.
3. **Release to TestFlight.** This needs a paid Apple Developer account, signing in CI, Apple's privacy answers, and
   screenshots of the iOS app.
4. **Prove that requests come from the app.** Android sends a Firebase App Check token; iOS sends nothing. App Attest is
   Apple's way to do it. By default the server only counts requests without a token. It must not refuse them
   before the iPhone and Mac apps can send one.
5. **Release to the App Store**, once testers have used it for a while.

Later, if users ask for it: alarms that work while the app is closed. They are checked on the device, so this needs
the server to check them and send push notifications. That is a project of its own, on every platform.

## The Mac app

### Which way

| Way | For | Against |
|---|---|---|
| **Compose for desktop** (recommended) | The same screens and code, a real Mac window and menu, and Windows and Linux could follow | Brings its own Java runtime, so the download is large |
| The iPad app on a Mac | Almost no work, and it comes with the App Store release | Only on Macs with Apple silicon, and it feels like an iPad app |
| A new app in SwiftUI | The most like a Mac app | Every screen written and kept up to date a second time |

A trial on 27 December 2026 added a desktop (JVM) target to `shared/`, `testing/` and `ui/`. All the code compiled
without changing the shared part, and its 92 tests passed. It needed only two small files: the number format and
opening the database. The app has not been opened in a window yet, and Mac packages can only be made on a Mac.

### Steps

1. **Look at the iPad app on a Mac.** In Xcode, choose "My Mac (Designed for iPad)" and press Run. It needs a team for
   signing. It shows at once how the screens feel in a window.
   *Done when* we know whether that is already good enough.
2. **Open the app in a window.** Add the desktop target and a small `desktopApp/` module that starts Koin and shows
   `RatesApp`. It provides what `CommonModules.kt` lists: the app's name and version, the database and settings files in
   `~/Library/Application Support`, the network client and a clock.
   *Done when* rates, the chart, alarms and settings work after a restart, and Android CI runs the desktop tests.
3. **Make it feel like a Mac app.** The window remembers its size and place, and has a menu with About, Settings and Quit
   and the usual shortcuts. Wide windows already get the tablet layout. Things that need a touch today, such as swiping an
   alarm to delete it, also need a way with the mouse and keyboard.
   *Done when* everything can be done without a touch screen.
4. **Alarms and the menu bar.** Show alarms as Mac notifications. Let the app keep running in the menu bar, with a rate
   next to the clock, so that alarms also work with the window closed. Check first how well notifications work from Java.
   *Done when* an alarm shows while the window is closed.
5. **Package and release it.** Build a `.dmg` with the app's icon, sign it and have Apple notarize it, so that it opens
   without a warning. This needs the same paid account as iOS. Building needs a Mac: do it in the Release workflow only,
   because GitHub is often short of them.
   *Done when* a GitHub release has a `.dmg` that opens on a Mac that never saw the project.
6. **Updates.** Start with a message that a new version is out, which links to the release page.

Steps 1 and 2 are cheap, and decide the rest. Stop after them if a Mac app isn't worth keeping up.

### To decide

- Is it for the Mac App Store, or only a download from GitHub? The download is simpler to start with.
- Should it run on Macs with Intel? It would need a second package.
- Is the rate in the menu bar the main point? Then step 4 should come before step 3.
