#!/usr/bin/env bash
# Checks a .dmg as a user would use it: opens it, checks its signature, and checks the app in it with
# desktop-app-check.sh. Only for a Mac where nobody uses the app.
#
#   bash .github/scripts/mac-package-check.sh app.dmg
set -euo pipefail

dmg=${1:?Give the .dmg file}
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

bash "$(dirname "$0")/desktop-app-check.sh" "$binary" "$app/Contents/app" "$HOME/Library/Application Support/Instant Rates"
