# Changelog

What changed for users in each version, newest first. The Release workflow
(`docs/releasing.md`) puts a version's section in its GitHub release, so add one before releasing.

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
- New colours and text styles, easier to read in both themes, in the app and on the website.
- Redesigned main screen, with a floating toolbar. Wide windows show all of a rate's cards.
- Redesigned chart screen, with the update interval under the title.
- Redesigned alarms screen, with a labelled switch for all alarms.
- New icons, and livelier transitions between screens.
- Redesigned dialogs and menu. Mistakes are explained in the dialog itself.
- Source colours are clearer, with lighter ones in the dark theme.
- Tapping an alarm notification opens the alarms.
- Rates update, and alarms are checked, only while the app is open. It no longer runs in the
  background.

### Removed
- Enpara, TlKur, Yahoo and Paragaranti, whose data is no longer available.
