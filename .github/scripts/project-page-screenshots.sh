#!/usr/bin/env bash
# Copies the screenshots of the project page (https://erdemolkun.github.io/instant-rates/) from
# ScreenshotTest's references, which CI compares with the app.
#
#   bash .github/scripts/project-page-screenshots.sh gh-pages-checkout
set -euo pipefail

page=${1:?Give the directory with a checkout of the gh-pages branch}
from=app/src/test/screenshots
to=$page/screenshots

[ -f "$page/index.html" ] || { echo "::error::$page has no index.html, so it isn't the page."; exit 1; }
mkdir -p "$to"
# The name on the page, then the test's.
while read -r name test; do
  for theme in light dark; do
    cp "$from/${test}_$theme.png" "$to/$name-$theme.png"
  done
done <<'LIST'
rates Release_Main
chart Release_Chart
alarms Release_Alarms
add-alarm AlarmsScreen_AddAlarmDialog
sources LandingScreen_SourcesDialog
LIST
