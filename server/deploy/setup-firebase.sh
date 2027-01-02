#!/usr/bin/env bash
# One-time Firebase setup for App Check (docs/plans/app-check.md). Run it in Cloud Shell
# (console.cloud.google.com, the >_ button), signed in as the project's owner:
#
#   bash server/deploy/setup-firebase.sh PROJECT_ID [PLAY_SIGNING_SHA256]
#
# PLAY_SIGNING_SHA256 is the app signing key's SHA-256 from Play Console → Test and release → App
# integrity → App signing (with or without colons). Without it, the release app gets only the
# repository's debug key, which signs CI's APKs; run the script again with it later.
#
# It is safe to run again. It:
# - adds Firebase to the Google Cloud project;
# - registers the Android apps dynoapps.exchange_rates and dynoapps.exchange_rates.debug, with
#   their signing keys' fingerprints;
# - registers the release app with App Check's Play Integrity provider;
# - prints the three values for gradle.properties.
# Two steps stay in the consoles: linking the project in Play Console, and registering the debug
# build's debug token (see the end of the output).
#
# If adding Firebase fails because the account hasn't accepted Firebase's terms, open
# console.firebase.google.com, choose "Add project", pick this Google Cloud project, accept the terms,
# and run the script again.
set -euo pipefail

PROJECT_ID=${1:?usage: bash setup-firebase.sh PROJECT_ID [PLAY_SIGNING_SHA256]}
PLAY_SHA=${2:-}
RELEASE_PACKAGE=dynoapps.exchange_rates
DEBUG_PACKAGE=dynoapps.exchange_rates.debug
# signing/debug.keystore: signs debug builds, and the release builds CI uploads.
DEBUG_KEY_SHA=3c7a7ec32a0bfe69cfe57408936f575a2faa2358416ae96082a78c44f043feb6

FIREBASE=https://firebase.googleapis.com/v1beta1
APP_CHECK=https://firebaseappcheck.googleapis.com/v1

gcloud config set project "$PROJECT_ID" >/dev/null
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')

# Calls a Google API as the signed-in user, billed to the project. Prints the response; fails on an
# HTTP error, after printing it.
api() {
  local method=$1 url=$2 body=${3:-}
  local out status
  out=$(mktemp)
  status=$(curl -sS -o "$out" -w '%{http_code}' -X "$method" "$url" \
    -H "Authorization: Bearer $(gcloud auth print-access-token)" \
    -H "x-goog-user-project: $PROJECT_ID" \
    -H "Content-Type: application/json" \
    ${body:+--data "$body"})
  if [ "$status" -ge 400 ]; then
    echo "$method $url failed with $status:" >&2
    cat "$out" >&2
    rm -f "$out"
    return 1
  fi
  cat "$out"
  rm -f "$out"
}

# Reads a field from the JSON on stdin, e.g. json '["appId"]'; prints nothing if it's missing.
json() {
  python3 -c "import json, sys
try:
    value = json.load(sys.stdin)$1
except (KeyError, IndexError, TypeError):
    value = ''
print(value if isinstance(value, str) else json.dumps(value))"
}

# Waits for a Firebase long-running operation and prints its response.
wait_for() {
  local name=$1 op
  while true; do
    op=$(api GET "$FIREBASE/$name")
    if [ "$(echo "$op" | json '["done"]')" = "true" ]; then
      if [ -n "$(echo "$op" | json '["error"]')" ]; then
        echo "Operation $name failed: $(echo "$op" | json '["error"]')" >&2
        return 1
      fi
      echo "$op" | json '["response"]'
      return
    fi
    sleep 3
  done
}

echo "Enabling the APIs..."
gcloud services enable firebase.googleapis.com firebaseappcheck.googleapis.com playintegrity.googleapis.com

echo "Firebase..."
if api GET "$FIREBASE/projects/$PROJECT_ID" >/dev/null 2>&1; then
  echo "Firebase is already on for $PROJECT_ID."
else
  wait_for "$(api POST "$FIREBASE/projects/$PROJECT_ID:addFirebase" '{}' | json '["name"]')" >/dev/null
  echo "Added Firebase to $PROJECT_ID."
fi

# Prints the app ID of the Android app for package $1, registering it as $2 if it doesn't exist.
android_app() {
  local package=$1 name=$2 id
  id=$(api GET "$FIREBASE/projects/$PROJECT_ID/androidApps?pageSize=100" |
    python3 -c "import json, sys
apps = json.load(sys.stdin).get('apps', [])
print(next((a['appId'] for a in apps if a.get('packageName') == '$package'), ''))")
  if [ -z "$id" ]; then
    id=$(wait_for "$(api POST "$FIREBASE/projects/$PROJECT_ID/androidApps" \
      "{\"packageName\": \"$package\", \"displayName\": \"$name\"}" | json '["name"]')" | json '["appId"]')
  fi
  echo "$id"
}

# Adds the SHA-256 fingerprint $2 to app $1 unless it has it.
add_sha() {
  local app=$1 sha
  sha=$(echo "$2" | tr -d ':' | tr '[:upper:]' '[:lower:]')
  if grep -qi "\"$sha\"" <<<"$(api GET "$FIREBASE/projects/$PROJECT_ID/androidApps/$app/sha")"; then
    return
  fi
  api POST "$FIREBASE/projects/$PROJECT_ID/androidApps/$app/sha" \
    "{\"shaHash\": \"$sha\", \"certType\": \"SHA_256\"}" >/dev/null
  echo "  added fingerprint $sha"
}

echo "Android apps..."
RELEASE_APP=$(android_app "$RELEASE_PACKAGE" "Instant Rates")
DEBUG_APP=$(android_app "$DEBUG_PACKAGE" "Instant Rates (debug)")
echo "$RELEASE_PACKAGE: $RELEASE_APP"
add_sha "$RELEASE_APP" "$DEBUG_KEY_SHA"
if [ -n "$PLAY_SHA" ]; then add_sha "$RELEASE_APP" "$PLAY_SHA"; fi
echo "$DEBUG_PACKAGE: $DEBUG_APP"
add_sha "$DEBUG_APP" "$DEBUG_KEY_SHA"

echo "App Check (Play Integrity for the release app, 1-hour tokens)..."
api PATCH "$APP_CHECK/projects/$PROJECT_NUMBER/apps/$RELEASE_APP/playIntegrityConfig?updateMask=tokenTtl" \
  '{"tokenTtl": "3600s"}' >/dev/null

API_KEY=$(api GET "$FIREBASE/projects/$PROJECT_ID/androidApps/$RELEASE_APP/config" |
  python3 -c "import base64, json, sys
config = json.loads(base64.b64decode(json.load(sys.stdin)['configFileContents']))
print(config['client'][0]['api_key'][0]['current_key'])")

cat <<DONE

Done. Put these in gradle.properties (or send them to whoever does), none of them secret:

  firebaseApiKey         = $API_KEY
  firebaseAppId          = $RELEASE_APP
  firebaseAppIdDebug     = $DEBUG_APP

Two steps left, in the consoles:
1. Play Console → Test and release → App integrity → Play Integrity API: link the Google Cloud
   project $PROJECT_ID. Until then Play Integrity can't vouch for the release app.$( [ -z "$PLAY_SHA" ] && printf '\n   Also run this script again with the App signing key'"'"'s SHA-256 from the same page.')
2. Once a debug build with these values runs, it logs a debug secret (logcat tag
   DebugAppCheckProvider). In the Firebase console → App Check → Apps → $DEBUG_PACKAGE →
   Manage debug tokens, add it, so the debug build's tokens are valid.
DONE
