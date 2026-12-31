# Instant-Rates

[![Android CI](https://github.com/erdemolkun/instant-rates/actions/workflows/android.yml/badge.svg?branch=develop)](https://github.com/erdemolkun/instant-rates/actions/workflows/android.yml)

Instant Rates is an app for Android and the Mac that shows live dollar, euro and gold rates from several Turkish
sources side by side.

- **Compare sources:** see their rates at a glance, and choose which ones to show.
- **Watch the market move:** live charts have a line for each source.
- **Set price alarms:** get a notification when a rate crosses your value while the app is open.
- **Make it yours:** pick how often rates update, and a light or dark theme. The app is in English and Turkish.

It has no ads and needs no account.

**Project page:** https://erdemolkun.github.io/instant-rates/

<p align="center">
    <img src="assets/playstore/banner_1024_500.png" alt="Instant Rates Banner"/>
</p>

# Screenshots

<!-- References of ScreenshotTest, so they are always the app as it is on this branch. -->
<p align="center">
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/Release_Main_dark.png">
        <img width="260" src="app/src/test/screenshots/Release_Main_light.png" alt="Rates">
    </picture>
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/Release_Chart_dark.png">
        <img width="260" src="app/src/test/screenshots/Release_Chart_light.png" alt="Chart">
    </picture>
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/Release_Alarms_dark.png">
        <img width="260" src="app/src/test/screenshots/Release_Alarms_light.png" alt="Alarms">
    </picture>
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/AlarmsScreen_AddAlarmDialog_dark.png">
        <img width="260" src="app/src/test/screenshots/AlarmsScreen_AddAlarmDialog_light.png" alt="Add alarm">
    </picture>
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/LandingScreen_SourcesDialog_dark.png">
        <img width="260" src="app/src/test/screenshots/LandingScreen_SourcesDialog_light.png" alt="Source selection">
    </picture>
    <picture>
        <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/LandingScreen_IntervalDialog_dark.png">
        <img width="260" src="app/src/test/screenshots/LandingScreen_IntervalDialog_light.png" alt="Interval selection">
    </picture>
</p>

Download the APK, or the app for a Mac with Apple silicon, from the
[latest release](https://github.com/erdemolkun/instant-rates/releases/latest). How to install it on a Mac is in
[docs/desktop.md](docs/desktop.md#install-it).

<p align="center">
    <a href="https://play.google.com/store/apps/details?id=dynoapps.exchange_rates">
        <img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play!"/>
    </a>
</p>

# Development

[From a change to a release](docs/development.md) shows how the app is built, checked and released, with a diagram.

An iPhone app is in the works: see the [roadmap](docs/roadmap.md).
