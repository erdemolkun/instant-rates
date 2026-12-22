# Smoke test: apksim vs emulator

Measured on 22 December 2026 with `develop` at 42a0d26, on an Apple M4 Pro with 48 GB, on battery.
[`apksim-vs-emulator.html`](apksim-vs-emulator.html) shows the same results with charts; open it in
a browser.

Both runners passed all six steps on every counted run, for the debug and release APKs.

| Median | apksim | Emulator |
|---|---|---|
| Debug APK: install, launch and six steps | 29.0 s | 88.6 s |
| Release APK: install, launch and six steps | 27.8 s | 83.6 s |
| Cold boot | none | 9.0 s |
| Whole session, both APKs | 57 s | 183 s |
| Memory freed across the Mac on quit | 1.0 GB | 5.0 GB |
| Peak process memory, kernel counter | 0.85 GB | 6.4–6.6 GB |

## What explains the difference

- **Time:** mostly screen reading, not the app. The test reads the screen at least 39 times per APK.
  A read takes about 2.05 s with `uiautomator dump` and 0.30 s with apksim's `dump-views`, which
  roughly accounts for the gap.
- **Memory:** mostly the emulated phone's 4 GB of RAM, so another emulator configuration would give a
  different figure. The tools disagree on the emulator: macOS `footprint` reports 2.6–2.7 GB. The
  cause isn't established; memory freed on quit doesn't depend on how a process is counted.
- **The app itself:** on the emulator, `dumpsys meminfo` shows 102–107 MB (PSS) for debug and
  38–39 MB for release. Debug includes LeakCanary. apksim has no `meminfo` to compare with.

## How it was measured

- Three apksim and two emulator sessions, one at a time. This is enough for gaps this large, not for
  differences of a few percent.
- apksim ran `.github/scripts/apksim-smoke.sh` unchanged. The emulator ran a copy with the same steps
  and waits that reads, taps and takes screenshots over adb. That copy isn't in the repository.
- The emulator was API 37 with 4 cores, 1080×2400, without a window, cold booted each time. Booting
  from a snapshot wasn't measured.
- Some apksim runs were discarded and repeated because the Mac slept during them. One of those
  reported an app crash; its log shows apksim's engine failing after the sleep, with no app exception.
- Rates came from the live server, so network time varies slightly.
