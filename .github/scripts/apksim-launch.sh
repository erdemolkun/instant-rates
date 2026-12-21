#!/usr/bin/env bash
# Launches each APK given in apksim, the Android CLI's emulator-free runner, headless for 20 s:
# a quick check, without KVM or an emulator boot, that the app starts and keeps running.
#
#   bash .github/scripts/apksim-launch.sh app.apk [more.apk ...]
#
# apksim exits 124 when the time runs out with the app still running, which is the pass. It exits
# 1 when the app crashed and 3 on an ANR, which fail this script. apksim is experimental and
# undocumented, and the CLI has no version pin, so a problem with the tool itself (no download, or
# exit 2, "could not start") only warns. apksim-device-tests.sh runs the device tests.
set -uo pipefail

OUT=${APKSIM_OUTPUT:-apksim-output}
mkdir -p "$OUT"
CLI="${RUNNER_TEMP:-/tmp}/android-cli/android"
SUMMARY=${GITHUB_STEP_SUMMARY:-/dev/null}

warn() {
  echo "::warning title=apksim::$1"
  echo "- ⚠️ $1" >> "$SUMMARY"
}

if [ ! -x "$CLI" ]; then
  mkdir -p "$(dirname "$CLI")"
  if ! curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/android -o "$CLI"; then
    warn "Could not download the Android CLI; launch check skipped."
    exit 0
  fi
  chmod +x "$CLI"
fi
export ANDROID_CLI_APKSIM=1
echo "Android CLI $("$CLI" --version 2>/dev/null | tail -1)"
echo "### apksim launch check" >> "$SUMMARY"

failed=0
for apk in "$@"; do
  name=$(basename "$apk" .apk)
  log="$OUT/$name.log"
  "$CLI" --no-metrics apksim -- "$apk" --headless --timeout 20 --instance "$name" > "$log" 2>&1
  code=$?
  # A crash on a background thread may not end the run, so look for one in the log too.
  crash=$(grep -m1 -E "FATAL EXCEPTION|AndroidRuntime: (FATAL|Process: )" "$log" || true)
  case "$code" in
    124)
      if [ -n "$crash" ]; then
        echo "::error title=apksim $name::The app crashed: $crash"
        echo "- ❌ \`$name\`: crashed: \`$crash\`" >> "$SUMMARY"
        failed=1
      else
        echo "$name: ran 20 s without crashing"
        echo "- ✅ \`$name\`: ran 20 s without crashing" >> "$SUMMARY"
      fi
      ;;
    1)
      echo "::error title=apksim $name::The app crashed (exit 1). See $log."
      echo "- ❌ \`$name\`: crashed" >> "$SUMMARY"
      failed=1
      ;;
    3)
      echo "::error title=apksim $name::The app stopped responding (ANR, exit 3). See $log."
      echo "- ❌ \`$name\`: ANR" >> "$SUMMARY"
      failed=1
      ;;
    *)
      warn "\`$name\`: apksim could not run it (exit $code); not counted as a failure."
      ;;
  esac
  grep -E "AndroidRuntime|FATAL|droidsim-atm: Displayed|exit status" "$log" | tail -5 || true
done
exit "$failed"
