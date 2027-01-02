# Changelog

What changed for users in each version, newest first. The Release workflow
(`docs/releasing.md`) puts a version's section in its GitHub release, so add one before releasing.

## 1.1

### Changed
- The Android app is a new app for your phone, with the ID `com.dynoapps.currencies`. It installs next to an older version
  instead of updating it, and starts without its alarms and settings. Uninstall the older version when you no longer
  need it.

## 1.0.3

### Changed
- On the website, choosing another currency no longer adds a step to the browser's history: Back returns to the page
  you came from. On a phone, where the chart covers the list, Back returns to the list first.

### Fixed
- The Mac app's window can't be made so small that its content no longer fits.

## 1.0.2

### Changed
- All rate cards are equally wide, and their text is a little smaller, so that more of them fit on the screen. The
  website has the same.
- Tapping a currency's icon opens its chart, as tapping one of its cards does. The website's headings do the same.

### Fixed
- The chart of gram gold has its own title, instead of the dollar's.

## 1.0.1

### Changed
- The app for the Mac is a smaller download.

Nothing changes on Android in this version.

## 1.0

### New
- The app for the Mac, with rates and the live chart side by side, alarms and the dark theme. It needs a Mac with
  Apple silicon (M1 or newer).

Nothing changes on Android in this version.

## 0.7.1

### Changed
- When the app opens, it shows the last known rates in grey until new ones arrive, instead of empty cards. The
  website does the same.

## 0.7

### Changed
- Rates, buttons and switches are now blue instead of amber, in both themes and on the website.

## 0.6.8

### Changed
- On a tablet, the chart is next to the rates. Tap a rate to see its chart there.
- On a tablet, the chart screen's chart fills the screen, and the alarms and the sources on the About
  screen are no longer stretched across it.

## 0.6.7

Nothing looks or works differently in this version. Most of the app's code is now shared with an iPhone
app, which isn't released yet.

## 0.6.6

### Changed
- Swiping an alarm to the left, or long-pressing it, now shows a delete button. The alarm is only
  deleted when you tap the button.
- The switches on the alarms screen no longer have a check mark.

## 0.6.5

Nothing looks or works differently in this version. It updates the libraries the app is built with,
and changes how the app is put together inside.

## 0.6.4

### New
- An About screen, in the menu, lists every source with its website.

## 0.6.3

### Changed
- Swipe an alarm to the left to delete it. This replaces the delete button.

## 0.6.2

The app is the same as 0.6. Releases now have the screenshots as files too. This is what 0.6 brought:

A new look for the whole app, in Google's Material 3 Expressive style.

### New
- A "Use alarms" switch turns all alarms on or off, and says what off means.
- The main screen shows all of a rate's cards on wide windows, such as tablets.

### Changed
- New colours, text styles and icons, easier to read in both themes, in the app and on the website.
- The main screen has a floating toolbar, which shrinks to the add alarm button as you scroll.
- The chart has a surface of its own, with the rate and the update interval in the title.
- The dialogs and the menu are clearer, and explain mistakes in the dialog itself.
- Long source names are no longer cut off in the alarms at large text sizes.
- Screens slide and fade as you move between them.
- Screen readers say which alarm a switch is for, and that a long press on a rate adds an alarm.

## 0.6.1

The app is the same as 0.6. Releases now show screenshots of it.

## 0.6

A new look for the whole app, in Google's Material 3 Expressive style.

### New
- A "Use alarms" switch turns all alarms on or off, and says what off means.
- The main screen shows all of a rate's cards on wide windows, such as tablets.

### Changed
- New colours, text styles and icons, easier to read in both themes, in the app and on the website.
- The main screen has a floating toolbar, which shrinks to the add alarm button as you scroll.
- The chart has a surface of its own, with the rate and the update interval in the title.
- The dialogs and the menu are clearer, and explain mistakes in the dialog itself.
- Long source names are no longer cut off in the alarms at large text sizes.
- Screens slide and fade as you move between them.
- Screen readers say which alarm a switch is for, and that a long press on a rate adds an alarm.

## 0.5

**Needs Android 13 or later.**

### New
- A website with the live rates and chart, at https://rates-1019368434528.europe-west1.run.app
- TCMB, the Central Bank's daily rates, as a source.
- Choose a light, dark or system theme.
- The app gets all its rates, and the list of sources, from its own server. New sources can appear
  without an app update.

### Changed
- All screens are redesigned, with a new live chart. Sell lines are dashed.
- Source colours are clearer, with lighter ones in the dark theme.
- Tapping an alarm notification opens the alarms.
- Rates update, and alarms are checked, only while the app is open. It no longer runs in the
  background.

### Removed
- Enpara, TlKur, Yahoo and Paragaranti, whose data is no longer available.
