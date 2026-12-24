#!/usr/bin/env bash
# Prints the Markdown for the screenshots on the release page: the app's screens, light and dark.
#
#   bash .github/scripts/release-screenshots.sh owner/repository commit
#
# They are the references of ScreenshotTest's release cases, which CI compares with the app, so they
# show what is released. The links name the commit, so an old release keeps its own screenshots.
set -euo pipefail

repository=${1:?Give the repository, such as owner/name}
commit=${2:?Give the commit being released}
dir=app/src/test/screenshots

image() {
  [ -f "$dir/$1.png" ] || { echo "::error::There is no screenshot $dir/$1.png." >&2; exit 1; }
  printf '<img src="https://raw.githubusercontent.com/%s/%s/%s/%s.png" width="240" alt="%s">' \
    "$repository" "$commit" "$dir" "$1" "$2"
}

echo "### Screenshots"
echo
echo "| Rates | Chart | Alarms |"
echo "|---|---|---|"
for theme in light dark; do
  main=$(image "Release_Main_$theme" "Rates, $theme theme")
  chart=$(image "Release_Chart_$theme" "Chart, $theme theme")
  alarms=$(image "Release_Alarms_$theme" "Alarms, $theme theme")
  echo "| $main | $chart | $alarms |"
done
