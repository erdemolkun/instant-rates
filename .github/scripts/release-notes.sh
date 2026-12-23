#!/usr/bin/env bash
# Prints the section of CHANGELOG.md for a version, without its heading. Fails if there is none.
#
#   bash .github/scripts/release-notes.sh 0.5 [CHANGELOG.md]
set -euo pipefail

version=${1:?Give the version, such as 0.5}
notes=$(awk -v heading="## $version" '
  /^## / { found = ($0 == heading); next }
  found
' "${2:-CHANGELOG.md}")

if [ -z "${notes//[[:space:]]/}" ]; then
  echo "CHANGELOG.md has no notes under \"## $version\"." >&2
  exit 1
fi
printf '%s\n' "$notes"
