#!/usr/bin/env bash
# Builds the iOS app and goes through its screens in English and Turkish, as a user does (iosApp/iosAppUITests).
# Saves a picture of each screen in a folder. It makes a simulator of its own and deletes it again, so the ones on
# your Mac stay as they are. Needs a Mac with Xcode.
#
#   bash .github/scripts/ios-app-check.sh [folder-for-the-pictures]
set -euo pipefail
cd "$(dirname "$0")/../.."

build=iosApp/build
pictures=${1:-$build/screenshots}
mkdir -p "$pictures"
# Made here, so nobody's own; xcodebuild doesn't write over an old one.
rm -rf "$build/screens.xcresult" "$build/attachments"

run() { xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -derivedDataPath "$build" "$@"; }
# Signed for this Mac only, which a simulator accepts without an Apple account.
run -destination 'generic/platform=iOS Simulator' build-for-testing CODE_SIGN_IDENTITY=-

app=$build/Build/Products/Debug-iphonesimulator/InstantRates.app
plist() { /usr/libexec/PlistBuddy -c "Print :$1" "$app/Info.plist"; }
echo "$(plist CFBundleDisplayName) $(plist CFBundleShortVersionString), $(plist CFBundleIdentifier)"
plutil -lint "$app/PrivacyInfo.xcprivacy"

# The same iPhone and iOS as one that Xcode already has, because not every pair of them works.
read -r type runtime < <(xcrun simctl list devices available -j | python3 -c '
import json, sys
phones = [(device["deviceTypeIdentifier"], runtime)
          for runtime, devices in json.load(sys.stdin)["devices"].items() if ".iOS-" in runtime
          for device in devices if ".iPhone-" in device["deviceTypeIdentifier"]]
print(*(phones[-1] if phones else ()))')
[ -n "$runtime" ] || { echo "Xcode has no iPhone simulator: xcodebuild -downloadPlatform iOS gets one." >&2; exit 1; }
echo "$type, $runtime"
phone=$(xcrun simctl create "Instant Rates check" "$type" "$runtime")
trap 'xcrun simctl shutdown "$phone" > /dev/null 2>&1 || true; xcrun simctl delete "$phone"' EXIT
xcrun simctl bootstatus "$phone" -b
# The same in every picture.
xcrun simctl status_bar "$phone" override --time 9:41 --batteryState charged --batteryLevel 100 || true

# Without the server there are no rates, and then the test can't go on. Asking it first also wakes it up.
server=
if curl -fsS --max-time 30 --retry 2 -o /dev/null "$(plist RatesServerUrl)v1/sources"; then server=1; fi

result=0
run -destination "id=$phone" -parallel-testing-enabled NO -resultBundlePath "$build/screens.xcresult" \
  test-without-building || result=$?

# Also after a failure, when they show what went wrong. Xcode adds a number and an ID to each name.
xcrun xcresulttool export attachments --path "$build/screens.xcresult" --output-path "$build/attachments"
python3 - "$build/attachments" "$pictures" <<'PY'
import json, pathlib, re, shutil, sys
attachments, pictures = map(pathlib.Path, sys.argv[1:])
for test in json.loads((attachments / "manifest.json").read_text()):
    for file in test["attachments"]:
        name = re.sub(r"_\d+_[0-9A-Fa-f-]{36}", "", file["suggestedHumanReadableName"])
        shutil.copy(attachments / file["exportedFileName"], pictures / name.replace("/", "-"))
PY
ls "$pictures"
[ "$result" = 0 ] || { echo "Going through the app's screens failed." >&2; exit "$result"; }
if [ -n "$(find "$pictures" -name 'tr-*-theme.png')" ]; then
  echo "Every screen of the iOS app opened."
elif [ -n "$server" ]; then
  echo "The app showed no rates, though the rates server answers." >&2
  exit 1
else
  echo "::warning title=iOS app::The rates server couldn't be reached, so only the first screen was checked."
fi
