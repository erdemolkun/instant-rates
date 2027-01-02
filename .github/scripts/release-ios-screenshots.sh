#!/usr/bin/env bash
# Makes the zip with the iOS app's screenshots that a release has next to the APK. The iOS workflow already took them
# on develop, so this needs no Mac: it gets them from the newest run there that passed and still has them. Without
# one it only warns and makes no zip, because a release doesn't depend on them.
#
#   bash .github/scripts/release-ios-screenshots.sh 1.0.4 output-directory
set -euo pipefail

version=${1:?Give the version, such as 1.0.4}
out=${2:?Give the directory to write to}
repo=${GITHUB_REPOSITORY:?}
summary=${GITHUB_STEP_SUMMARY:-/dev/null}

mkdir -p "$out"
pictures=$(mktemp -d)
runs=$(gh api "repos/$repo/actions/workflows/ios.yml/runs?branch=develop&status=success&per_page=10" \
  --jq '.workflow_runs[] | "\(.id) \(.head_sha)"')
while read -r run commit; do
  [ -n "$run" ] || continue
  # GitHub deletes them after a while. Runs from before they had the run's ID in the name only have two pictures.
  has=$(gh api "repos/$repo/actions/runs/$run/artifacts?name=ios-screenshots-$run" \
    --jq '[.artifacts[] | select(.expired | not)] | length')
  [ "$has" != 0 ] || continue
  gh run download "$run" --repo "$repo" --name "ios-screenshots-$run" --dir "$pictures"
  # Videos or other files of the test aren't for a release.
  zip -qj "$out/ios-screenshots-$version.zip" "$pictures"/*.png
  echo "iOS screenshots: $(find "$pictures" -name '*.png' | wc -l | tr -d ' ') from run $run, of commit ${commit:0:7}" | tee -a "$summary"
  exit 0
done <<< "$runs"
echo "::warning title=iOS screenshots::No iOS run on develop has screenshots, so the release has none. After one has passed, run this job again."
