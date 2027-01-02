# Releasing

A release is a tag on `develop`, such as `v/0.5`, with a GitHub release holding the APK and the
changelog. There is no release branch, because only the latest version is maintained. If an old
version ever needs a fix that can't include newer work, branch from its tag then.

[development.md](development.md) shows where releasing fits in, with a diagram.

## Steps

1. In a pull request, raise `versionMinor` or `versionPatch` in `gradle.properties` if that version
   is already released, and add its section to `CHANGELOG.md`, headed `## 0.6` or `## 0.6.1`.
   A patch of 0 is left out: `0.6`, not `0.6.0`.
2. Merge it, and wait until Android CI passes on `develop`.
3. Actions → **Release** → Run workflow, on `develop`.

The workflow checks that CI passed for that commit, the version isn't released yet and the
changelog has its section. Then it builds the APK, creates the tag and publishes the release at
https://github.com/erdemolkun/instant-rates/releases. GitHub adds the merged pull requests to the
notes.

The notes also show the app's screens. Those are the `Release_` images in `app/src/test/screenshots`,
which `ScreenshotTest` keeps up to date with the app like the others, so there is nothing to do for
them. They are also attached as files, next to the APK, with a zip of all the test's screenshots.

The iOS app's screenshots are attached as `ios-screenshots-<version>.zip`, but aren't in the notes while the iOS app isn't
released. They come from the newest iOS run on `develop` that passed, and the job's summary says of which commit. If that
run was still going when you released, run the `ios-screenshots` job again afterwards to replace them.

After publishing, the **Project page** workflow copies the current screenshots to
https://erdemolkun.github.io/instant-rates/. That page is the `gh-pages` branch: change its text there.
The workflow can also be run by itself, from the Actions tab.

## The Mac package

The workflow's `mac` job builds the `.dmg` after the release is published, starts it once and adds it. GitHub is often
short of Macs: if the job found none, open the run later and choose **Re-run failed jobs**. The Android release is
complete without it. The iOS workflow builds the same package on `develop`, so check that it passed before releasing.
All apps have the version in `gradle.properties`.

## Baseline profile

The APK includes the baseline profile in `app/src/main/generated/baselineProfiles`, which tells Android
what to compile ahead of time for a faster start. Releasing doesn't record a new one. After changes to
the main screens or the libraries, run Actions → **Baseline profile** on `develop` before releasing. If
the profile changed, it opens a pull request with it, or updates the open one, and starts Android CI
there. It needs **Allow GitHub Actions to create and approve pull requests**, in Settings → Actions →
General.

## Google Play

The Android app's ID there is `dynoapps.exchange_rates`, while the code's package is `com.dynoapps.currencies`. Only the ID
matters to Google Play and to phones: with another one it would be another app. No workflow uploads the bundle.

Android CI builds it on `develop`, as `app-bundle` on the run's page. It is signed with the key in four **repository
secrets** (not environment secrets or variables), in Settings → Secrets and variables → Actions:

- `RELEASE_PATH_ENCODED`: the keystore file in base64, not a path;
- `RELEASE_STORE_PASSWORD`: the keystore's password;
- `RELEASE_ALIAS`: the key's name in it;
- `RELEASE_PASSWORD`: the key's password.

The run fails when one is missing or the bundle isn't signed, and then that commit can't be released either. Its summary
shows the key's fingerprints, to compare with the upload key in Play Console.

## Signing

The APK is the `release` build: minified like the Play one, but signed with the shared debug key in
`signing/debug.keystore`. That means:

- it can't be installed over the Play version, or the other way round;
- the key is public, so only install APKs from the releases page.

Signing it with the real key needs the Release workflow to build the `production` APK instead, with the
secrets that Android CI uses for the app bundle (see [Google Play](#google-play)).
Phones with a debug-signed APK then have to uninstall it once.
