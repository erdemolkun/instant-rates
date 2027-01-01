# The iOS app

`iosApp/` is an Xcode project with almost nothing in it: it starts the Kotlin code and puts its screens in
a window. The app itself is in `ui/`, `shared/` and `core/`, the same as on Android. What only iOS has is in
`ui/src/iosMain`; `IosApp.kt` is what the Swift code calls.

It isn't in the App Store, and is not finished. It runs on iOS 16 and newer.

## Run it

1. Install what the iOS tests need too: Xcode, Java 21 and the Android SDK (see `docs/testing.md`).
2. Open `iosApp/iosApp.xcodeproj` in Xcode, choose an iPhone simulator at the top, and press Run.

The first build takes several minutes. To run it on your own iPhone, choose your team under the `iosApp`
target's Signing & Capabilities. Don't commit that change.

From a terminal, this shows whether it builds:

```
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath iosApp/build build CODE_SIGNING_ALLOWED=NO
```

and this whether the built app starts, in a simulator of its own that it deletes again. It also takes screenshots,
in English and Turkish:

```
bash .github/scripts/ios-app-check.sh \
  iosApp/build/Build/Products/Debug-iphonesimulator/InstantRates.app iosApp/build/screenshots
```

Only a Mac can build it. Linux can compile the Kotlin code for iOS, which Android CI does for every pull
request; the iOS workflow builds and starts the app after a merge to `develop`.

## How the build works

- `build-kotlin.sh` runs Gradle before Xcode compiles the Swift code. Gradle builds the `Rates` framework
  and copies the texts and icons of `ui/` into the app.
- `set-version.sh` writes the version from `gradle.properties` into the app, so all apps have the same one.
- Files put in `iosApp/iosApp` are in the app without adding them to the project.
- The debug build has its own bundle ID, so it can be installed next to the release build.

The linker warns that `libicu.icudtl_dat.o` was built for a newer iOS. That file comes with Compose and holds only
data, so the warning should be harmless.

## What Apple asks for

- `PrivacyInfo.xcprivacy` is Apple's privacy manifest. It says that the app doesn't track anyone and collects nothing, and
  why it uses certain system functions. Only the libraries use those: SQLite, DataStore and Compose. After adding a
  library or updating one a lot, check whether it needs another entry; App Store Connect mails about a missing one after an upload.
- `ITSAppUsesNonExemptEncryption` in `Info.plist` says that the app encrypts nothing itself: it only uses `https`.
- The privacy answers in App Store Connect are given by hand there. The app sends no name, account or device ID. Google
  Cloud's own request logs do have the address that each request came from.

## What is different from Android

- Rates are fetched, and alarms checked, only while the app is on screen. iOS stops an app soon after the user leaves it.
- Requests to the rates server carry no proof that they come from the app (App Check on Android).
- `Info.plist` has the rates server's address. iOS only allows `https`.
