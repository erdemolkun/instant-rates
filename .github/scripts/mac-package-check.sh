#!/usr/bin/env bash
# Checks a .dmg as a user would use it: opens it, checks its signature, starts the app in it and sees whether
# the app keeps running and makes its files. Only for a Mac without the user's own copy of the app's files.
#
#   bash .github/scripts/mac-package-check.sh app.dmg
set -euo pipefail

dmg=${1:?Give the .dmg file}
files="$HOME/Library/Application Support/Instant Rates"
if [ -e "$files" ]; then
  echo "$files exists: this check would use somebody's own settings and alarms." >&2
  exit 1
fi

disk=$(mktemp -d)
hdiutil attach "$dmg" -nobrowse -readonly -mountpoint "$disk" > /dev/null
trap 'hdiutil detach "$disk" -force > /dev/null || true' EXIT
app=$(find "$disk" -maxdepth 1 -name '*.app' | head -1)
[ -n "$app" ] || { echo "There is no app in $dmg." >&2; exit 1; }

plist() { /usr/libexec/PlistBuddy -c "Print :$1" "$app/Contents/Info.plist"; }
binary="$app/Contents/MacOS/$(plist CFBundleExecutable)"
echo "$(plist CFBundleName) $(plist CFBundleShortVersionString), $(plist CFBundleIdentifier), $(lipo -archs "$binary")"
# A broken signature is worse than none: macOS then calls the app damaged and won't open it at all.
codesign --verify --deep --strict "$app"

log=$(mktemp)
"$binary" > "$log" 2>&1 &
pid=$!
sleep 30
if ! kill -0 "$pid" 2> /dev/null; then
  echo "The app ended by itself:" >&2
  cat "$log" >&2
  exit 1
fi
kill "$pid"
cat "$log"
[ -s "$files/alarms.db" ] || { echo "The app didn't open its database." >&2; exit 1; }
# The first thing it saves is the server's list of sources, so without the server there is nothing to see.
if grep -q 'Getting the source list failed' "$log"; then
  echo "::warning title=Mac package::The rates server couldn't be reached, so saving wasn't checked."
elif [ ! -s "$files/settings.preferences_pb" ]; then
  echo "The app didn't save its settings." >&2
  exit 1
fi
echo "The packaged app starts and works."
