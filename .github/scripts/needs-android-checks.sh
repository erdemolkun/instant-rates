#!/usr/bin/env bash
# Decides whether Android CI has to check everything, or only the website and the server that serves it, and writes
# `full=true` or `full=false` to GITHUB_OUTPUT. Only a change to nothing but the website and documents gets the
# light checks. Whenever that isn't certain, everything is checked.
#
# A pull request is compared with what it is merged into. A push to develop is compared with the last commit there
# that passed, not with the one before: a newer push cancels the checks of an older one, and a change to the website
# must not let untested code of the app through that way. The Release workflow relies on this.
set -euo pipefail

: "${GITHUB_REPOSITORY:?}" "${GITHUB_EVENT_NAME:?}"
api="repos/$GITHUB_REPOSITORY"
# GitHub lists this many changed files of a comparison at most.
MAX_COMPARED=300

decide() {
  echo "Full checks: $1 ($2)"
  echo "full=$1" >> "${GITHUB_OUTPUT:-/dev/null}"
  exit 0
}

# A renamed file counts with its old name too: moving code out of the app changes the app.
names='.filename, (.previous_filename // empty)'
case "$GITHUB_EVENT_NAME" in
  pull_request)
    files=$(gh api --paginate "$api/pulls/${PULL_REQUEST:?}/files?per_page=100" --jq ".[] | $names") ||
      decide true "couldn't list the pull request's files"
    ;;
  push)
    passed=$(gh api "$api/actions/workflows/android.yml/runs?branch=develop&event=push&status=success&per_page=1" \
      --jq '.workflow_runs[0].head_sha // empty') || decide true "couldn't find the last commit that passed"
    [ -n "$passed" ] || decide true "no commit has passed yet"
    comparison=$(gh api "$api/compare/$passed...${GITHUB_SHA:?}") || decide true "couldn't compare with $passed"
    [ "$(jq -r .status <<< "$comparison")" = ahead ] || decide true "$passed isn't an older commit"
    [ "$(jq '.files | length' <<< "$comparison")" -lt $MAX_COMPARED ] || decide true "too many files since $passed"
    files=$(jq -r ".files[] | $names" <<< "$comparison")
    ;;
  *) decide true "started by hand" ;;
esac

[ -n "$files" ] || decide true "no changed files"
while IFS= read -r file; do
  case "$file" in
    web/* | docs/* | assets/* | *.md) ;;
    *) decide true "$file changed" ;;
  esac
done <<< "$files"
decide false "only the website or documents changed"
