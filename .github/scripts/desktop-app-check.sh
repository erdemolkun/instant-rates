#!/usr/bin/env bash
# Checks a packaged desktop app: that Java accepts all of its code, which shrinking can break, and that the
# app starts, keeps running without an error and makes its files. The files folder must not exist yet.
#
#   bash .github/scripts/desktop-app-check.sh program folder-with-jars files-folder
set -euo pipefail

program=${1:?Give the app\'s program} jars=${2:?Give the folder with its jars} files=${3:?Give the folder where it keeps its files}
if [ -e "$files" ]; then
  echo "$files exists: this check would use somebody's own settings and alarms." >&2
  exit 1
fi

java "$(dirname "$0")/VerifyClasses.java" "$jars"

log=$(mktemp)
"$program" > "$log" 2>&1 &
pid=$!
sleep 30
alive=
if kill -0 "$pid" 2> /dev/null; then
  alive=1
  kill "$pid"
fi
cat "$log"
[ -n "$alive" ] || { echo "The app ended by itself." >&2; exit 1; }
# After an error in a screen the app keeps running, behind a window with the error.
if grep -qE 'Exception in thread|(Verify|Linkage|NoClassDefFound|NoSuchMethod|NoSuchField)Error|ClassNotFoundException' "$log"; then
  echo "The app had an error." >&2
  exit 1
fi
[ -s "$files/alarms.db" ] || { echo "The app didn't open its database." >&2; exit 1; }
# The first thing it saves is the server's list of sources, so without the server there is nothing to see.
if grep -q 'Getting the source list failed' "$log"; then
  echo "::warning title=Desktop app::The rates server couldn't be reached, so only starting was checked."
elif [ ! -s "$files/settings.preferences_pb" ]; then
  echo "The app didn't save its settings." >&2
  exit 1
fi
echo "The packaged app starts and works."
