#!/usr/bin/env bash
# Collects the screenshots a release has as files, next to the APK: the ones its notes show (see
# release-screenshots.sh), and a zip of all of ScreenshotTest's references.
#
#   bash .github/scripts/release-screenshot-files.sh 0.6.2 output-directory
set -euo pipefail

version=${1:?Give the version, such as 0.6.2}
out=${2:?Give the directory to write to}
dir=app/src/test/screenshots

mkdir -p "$out"
# Without any, the glob stays as it is and cp fails.
for file in "$dir"/Release_*.png; do
  name=$(basename "$file" | tr '[:upper:]_' '[:lower:]-')
  cp "$file" "$out/screenshot-${name#release-}"
done
zip -qj "$out/all-screenshots-$version.zip" "$dir"/*.png
