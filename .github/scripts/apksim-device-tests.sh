#!/usr/bin/env bash
# Runs the device tests (app/src/androidTest) in apksim's adb mode, without an emulator or KVM:
#
#   bash .github/scripts/apksim-device-tests.sh app.apk app-androidTest.apk
#
# Fails if a test fails. apksim is experimental and the Android CLI has no version pin, so a
# problem with the tool itself (it doesn't start, or the APKs don't install) only warns. Runs after
# apksim-launch.sh, which downloads the CLI.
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

warn() {
  echo "::warning title=apksim device tests::$1"
  echo "- ⚠️ Device tests: $1" >> "$SUMMARY"
  exit 0
}

[ -x "$CLI" ] || warn "the Android CLI isn't installed; device tests skipped."
export ANDROID_CLI_APKSIM=1

# In its own process group, so the whole tree stops at the end.
setsid "$CLI" --no-metrics apksim -- adbd --port "$PORT" --headless --instance devicetests > "$OUT/adbd.log" 2>&1 &
ADBD=$!
trap 'kill -- -"$ADBD" 2>/dev/null' EXIT

for _ in $(seq 1 60); do
  grep -q "connected to" <<<"$("$ADB" connect "$SERIAL" 2>/dev/null)" && break
  sleep 1
done
[ "$("$ADB" -s "$SERIAL" get-state 2>/dev/null)" = "device" ] || warn "apksim's adb didn't come up; device tests skipped."

if ! { "$ADB" -s "$SERIAL" install -r "$APP_APK" && "$ADB" -s "$SERIAL" install -r "$TEST_APK"; } > "$OUT/install.txt" 2>&1; then
  warn "the APKs didn't install in apksim (see install.txt); device tests skipped."
fi

RUNNER=$("$ADB" -s "$SERIAL" shell pm list instrumentation | sed -n 's/^instrumentation:\([^ ]*\) .*/\1/p' | head -1)
[ -n "$RUNNER" ] || warn "no test runner found in apksim; device tests skipped."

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
