#!/usr/bin/env bash
# Runs the device tests (app/src/androidTest) in apksim's adb mode, without an emulator or KVM:
#
#   bash .github/scripts/apksim-device-tests.sh app.apk app-androidTest.apk
#
# Fails if a test fails, and also if the tests can't run: a run that passes without them looks as if they had passed.
# apksim is experimental, so it gets a second try first.
# Runs after apksim-launch.sh, which downloads the CLI.
set -uo pipefail

APP_APK=${1:?usage: apksim-device-tests.sh app.apk test.apk}
TEST_APK=${2:?usage: apksim-device-tests.sh app.apk test.apk}
OUT=${APKSIM_OUTPUT:-apksim-output}
CLI="${RUNNER_TEMP:-/tmp}/android-cli/android"
SUMMARY=${GITHUB_STEP_SUMMARY:-/dev/null}
PORT=5601
SERIAL="127.0.0.1:$PORT"
ADB=$(command -v adb || echo "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/platform-tools/adb")
mkdir -p "$OUT"

cannot_run() {
  echo "::error title=apksim device tests::The device tests didn't run: $1. If it is apksim's fault, re-run the failed job."
  echo "- ❌ The device tests didn't run: $1" >> "$SUMMARY"
  exit 1
}

[ -x "$CLI" ] || cannot_run "the Android CLI isn't installed"
export ANDROID_CLI_APKSIM=1

ADBD=
stop_apksim() {
  [ -z "$ADBD" ] || kill -- -"$ADBD" 2>/dev/null
  ADBD=
}
trap stop_apksim EXIT

# Starts apksim with both APKs, and finds their test runner. Otherwise says in PROBLEM what went wrong.
RUNNER=
PROBLEM=
prepare() {
  # In its own process group, so the whole tree stops at the end.
  setsid "$CLI" --no-metrics apksim -- adbd --port "$PORT" --headless --instance devicetests > "$OUT/adbd-$1.log" 2>&1 &
  ADBD=$!
  PROBLEM="apksim's adb didn't come up (see adbd-$1.log)"
  # Until the device is ready, not only connected: for a moment after connecting, adb still calls it offline.
  local state=
  for _ in $(seq 1 60); do
    "$ADB" connect "$SERIAL" > /dev/null 2>&1
    state=$("$ADB" -s "$SERIAL" get-state 2>/dev/null)
    [ "$state" = "device" ] && break
    sleep 1
  done
  [ "$state" = "device" ] || return 1

  PROBLEM="the APKs didn't install in apksim (see install-$1.txt)"
  { "$ADB" -s "$SERIAL" install -r "$APP_APK" && "$ADB" -s "$SERIAL" install -r "$TEST_APK"; } > "$OUT/install-$1.txt" 2>&1 || return 1

  PROBLEM="no test runner found in apksim"
  RUNNER=$("$ADB" -s "$SERIAL" shell pm list instrumentation | sed -n 's/^instrumentation:\([^ ]*\) .*/\1/p' | head -1)
  [ -n "$RUNNER" ]
}

if ! prepare 1; then
  echo "::warning title=apksim device tests::$PROBLEM; trying once more."
  stop_apksim
  # A connection of the first try would look like the second one's.
  "$ADB" kill-server > /dev/null 2>&1
  sleep 2
  prepare 2 || cannot_run "$PROBLEM, twice"
fi

echo "::group::Device tests ($RUNNER)"
"$ADB" -s "$SERIAL" shell am instrument -w "$RUNNER" | tee "$OUT/instrumentation.txt"
echo "::endgroup::"

# am instrument exits 0 even when tests fail; its summary line says.
if result=$(grep -m1 -E "^OK \(" "$OUT/instrumentation.txt"); then
  echo "Device tests in apksim: $result"
  echo "- ✅ Device tests: $result" >> "$SUMMARY"
  exit 0
fi
failures=$(grep -m1 -E "^Tests run: " "$OUT/instrumentation.txt" || echo "no summary; the run may have crashed")
echo "::error title=apksim device tests::Device tests failed: $failures. See the output above."
echo "- ❌ Device tests: $failures" >> "$SUMMARY"
grep -E "^[0-9]+\) " "$OUT/instrumentation.txt" | sed 's/^/  - /' >> "$SUMMARY" || true
exit 1
