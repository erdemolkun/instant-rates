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
  -destination 'generic/platform=iOS Simulator' build CODE_SIGNING_ALLOWED=NO
```

Only a Mac can build it. Linux can compile the Kotlin code for iOS, which Android CI does for every pull
request; the iOS workflow builds the app after a merge to `develop`.

## How the build works

- `build-kotlin.sh` runs Gradle before Xcode compiles the Swift code. Gradle builds the `Rates` framework
  and copies the texts and icons of `ui/` into the app.
- `set-version.sh` writes the version from `gradle.properties` into the app, so both apps have the same one.
- Files put in `iosApp/iosApp` are in the app without adding them to the project.
- The debug build has its own bundle ID, so it can be installed next to the release build.

The linker warns that `libicu.icudtl_dat.o` was built for a newer iOS. That file comes with Compose and holds only
data, so the warning should be harmless.

## What is different from Android

- Rates are fetched, and alarms checked, only while the app is on screen. iOS stops an app soon after the user leaves it.
- Requests to the rates server carry no proof that they come from the app (App Check on Android).
- `Info.plist` has the rates server's address. iOS only allows `https`.
