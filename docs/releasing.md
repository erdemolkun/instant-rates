# Releasing

A release is a tag on `develop`, such as `v/0.5`, with a GitHub release holding the APK and the
changelog. There is no release branch, because only the latest version is maintained. If an old
version ever needs a fix that can't include newer work, branch from its tag then.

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

After publishing, the **Project page** workflow copies the current screenshots to
https://erdemolkun.github.io/instant-rates/. That page is the `gh-pages` branch: change its text there.
The workflow can also be run by itself, from the Actions tab.

## Firebase App Distribution

After publishing, the **App Distribution** workflow sends the APK to the testers, with the version's
changelog section as its notes. It can also be run by itself, from the Actions tab, for a version that
is already released. It signs in the way the server's deploy does, so there is no key to store.

It is skipped until this is set up, once:

1. In the [Firebase console](https://console.firebase.google.com), add Firebase to the server's Google
   Cloud project, and register an Android app with the package name `dynoapps.exchange_rates`.
2. Open App Distribution there and press **Get started**. Under **Testers & Groups**, add a group with
   the alias `testers`, and the testers' email addresses.
3. In Cloud Shell, run `bash server/deploy/setup-gcp.sh PROJECT_ID` again. It lets the deploy account
   upload releases, and leaves the rest as it is.
4. In GitHub, under Settings → Secrets and variables → Actions → Variables, add `FIREBASE_APP_ID`:
   the App ID from Firebase's project settings, such as `1:1019368434528:android:…`. For other tester
   groups, add their aliases as `FIREBASE_TESTER_GROUPS`, separated by commas.

## Signing

The APK is the `release` build: minified like the Play one, but signed with the shared debug key in
`signing/debug.keystore`, because CI has no release key. That means:

- it can't be installed over the Play version, or the other way round;
- the key is public, so only install APKs from the releases page.

Signing it with the real key needs the `RELEASE_PATH_ENCODED` (the keystore, in base64),
`RELEASE_STORE_PASSWORD`, `RELEASE_ALIAS` and `RELEASE_PASSWORD` repository secrets, which Android
CI already reads for the app bundle, and the workflow building the `production` APK instead.
Phones with a debug-signed APK then have to uninstall it once.
