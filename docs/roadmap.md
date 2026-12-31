# Roadmap: iPhone, Mac and the shared code

What comes next for the app outside Android, in the order that makes sense today. Nothing here has a date.

## Where it stands

| | Shares the code | State |
|---|---|---|
| Android | Yes | Released |
| iPhone and iPad | Yes | Runs in the simulator, not on a real device yet, and not released ([ios.md](ios.md)) |
| Mac | Yes | Runs in a window from the source code, not packaged or released ([desktop.md](desktop.md)) |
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

`desktopApp/` goes the first way. The shared code needed only two small files for it: the number format and opening the database.
Mac packages can only be made on a Mac.

### Steps

1. **Decide between the ways above.** Done: Compose for desktop.
2. **Open the app in a window.** Done: rates, the chart, alarms and settings work, also after a restart, and Android CI runs
   the desktop tests. It has only run on Linux so far, so the first look at it on a Mac is still to come.
3. **Make it feel like a Mac app.** The window remembers its size and place, and has a menu with About, Settings and Quit
   and the usual shortcuts. Wide windows already get the tablet layout. Things that need a touch today, such as swiping an
   alarm to delete it, also need a way with the mouse and keyboard.
   *Done when* everything can be done without a touch screen.
4. **Alarms and the menu bar.** Show alarms as the app's own Mac notifications, not the Script Editor's. Let the app keep running in the menu bar, with a rate
   next to the clock, so that alarms also work with the window closed. Check first how well notifications work from Java.
   *Done when* an alarm shows while the window is closed.
5. **Package and release it.** Build a `.dmg` with the app's icon, sign it and have Apple notarize it, so that it opens
   without a warning. This needs the same paid account as iOS. Building needs a Mac: do it in the Release workflow only,
   because GitHub is often short of them.
   *Done when* a GitHub release has a `.dmg` that opens on a Mac that never saw the project.
6. **Updates.** Start with a message that a new version is out, which links to the release page.

Look at the app on a Mac before step 3, and stop there if it isn't worth keeping up.

### To decide

- Is it for the Mac App Store, or only a download from GitHub? The download is simpler to start with.
- Should it run on Macs with Intel? It would need a second package.
- Is the rate in the menu bar the main point? Then step 4 should come before step 3.
