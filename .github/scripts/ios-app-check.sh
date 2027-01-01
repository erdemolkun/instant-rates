#!/usr/bin/env bash
# Checks that the iOS app starts, in English and Turkish: that it keeps running, makes its files and has Apple's
# privacy manifest. Takes a screenshot of each language. It makes a simulator of its own and deletes it again, so
# the ones on your Mac stay as they are. Needs a Mac with Xcode.
#
#   bash .github/scripts/ios-app-check.sh InstantRates.app screenshots-folder
set -euo pipefail

app=${1:?Give the app, built for the simulator} shots=${2:?Give a folder for the screenshots}
plist() { /usr/libexec/PlistBuddy -c "Print :$1" "$app/Info.plist"; }
id=$(plist CFBundleIdentifier)
echo "$(plist CFBundleDisplayName) $(plist CFBundleShortVersionString), $id"
plutil -lint "$app/PrivacyInfo.xcprivacy"
mkdir -p "$shots"
log=$(mktemp)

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
xcrun simctl install "$phone" "$app"
files="$(xcrun simctl get_app_container "$phone" "$id" data)/Library/Application Support"

# The first thing the app saves is the server's list of sources, so that is only expected when the server
# answers. Asking it first also wakes it up.
server=
if curl -fsS --max-time 30 --retry 2 -o /dev/null "$(plist RatesServerUrl)v1/sources"; then server=1; fi

start() {  # language, region
  echo "Starting in $1"
  # With --console this ends when the app does, which is how a crash shows. The app's errors are in the log.
  xcrun simctl launch --console --terminate-running-process "$phone" "$id" \
    -AppleLanguages "($1)" -AppleLocale "$2" > "$log" 2>&1 &
  local launch=$!
  for _ in $(seq 30); do
    sleep 1
    kill -0 "$launch" 2> /dev/null || break
    if [ -s "$files/alarms.db" ] && [ -s "$files/settings.preferences_pb" ]; then break; fi
  done
  # Time to get the rates and draw them, and for a late crash.
  sleep 10
  xcrun simctl io "$phone" screenshot "$shots/$1.png" || true
  if ! kill -0 "$launch" 2> /dev/null; then
    cat "$log"
    echo "The app ended by itself." >&2
    exit 1
  fi
  xcrun simctl terminate "$phone" "$id"
  wait "$launch" || true
  cat "$log"
}
start en en_US
start tr tr_TR

[ -s "$files/alarms.db" ] || { echo "The app didn't open its database." >&2; exit 1; }
if [ -z "$server" ]; then
  echo "::warning title=iOS app::The rates server couldn't be reached, so only starting was checked."
elif [ ! -s "$files/settings.preferences_pb" ]; then
  echo "The app didn't save its settings." >&2
  exit 1
fi
echo "The iOS app starts and works."
