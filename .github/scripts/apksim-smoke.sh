#!/usr/bin/env bash
# A black-box smoke test in apksim: drives each APK given the way a user does, by tapping what's on
# screen, and checks every screen and dialog opens and Back returns to the landing screen.
#
#   bash .github/scripts/apksim-smoke.sh app.apk [more.apk ...]
#
# Unlike the device tests it needs no test APK, so it runs on the minified release build too, where
# R8 can break what the debug build gets right. It reads the screen with apksim's own view dump
# (`ctl dump-views`) and taps with `input`, so it needs jq. Fails if a step doesn't show what it
# expects, or the app crashes or stops responding. A problem with the tool itself (no CLI, or apksim
# unable to start the app) only warns, as in apksim-launch.sh, which downloads the CLI.
#
# Locally: ANDROID_CLI=$(command -v android) bash .github/scripts/apksim-smoke.sh app.apk
set -uo pipefail

OUT=${APKSIM_OUTPUT:-apksim-output}/smoke
mkdir -p "$OUT"
CLI=${ANDROID_CLI:-"${RUNNER_TEMP:-/tmp}/android-cli/android"}
SUMMARY=${GITHUB_STEP_SUMMARY:-/dev/null}
export ANDROID_CLI_APKSIM=1

if [ ! -x "$CLI" ]; then
  echo "::warning title=apksim smoke::The Android CLI isn't installed; smoke test skipped."
  echo "- ⚠️ Smoke test: the Android CLI isn't installed; skipped." >> "$SUMMARY"
  exit 0
fi
command -v jq > /dev/null || { echo "::error title=apksim smoke::jq is required."; exit 1; }

sim() { "$CLI" --no-metrics apksim -- "$@"; }

INSTANCE=
LOG=
STEP=

# The centre of the first node on screen whose text or content description is $1, as "X Y".
find_node() {
  sim ctl "$INSTANCE" dump-views 2>/dev/null | jq -r --arg l "$1" '
    [.. | objects | select(.shown != false and .bounds != null and (.text == $l or .desc == $l))]
    | first // empty | .bounds | "\((.[0] + .[2]) / 2 | floor) \((.[1] + .[3]) / 2 | floor)"'
}

# Fails the current step: records why, with a screenshot and the view tree.
fail() {
  local shot="$OUT/$INSTANCE-failed.png"
  sim screenshot "$INSTANCE" "$shot" > /dev/null 2>&1
  sim ctl "$INSTANCE" dump-views > "$OUT/$INSTANCE-failed-views.json" 2>&1
  echo "::error title=apksim smoke $INSTANCE::$STEP: $1"
  echo "- ❌ \`$INSTANCE\`: $STEP: $1" >> "$SUMMARY"
  return 1
}

alive() { sim input "$INSTANCE" state > /dev/null 2>&1; }

# Waits up to $2 seconds (default 15) for $1 on screen.
wait_for() {
  local end=$((SECONDS + ${2:-15}))
  while [ $SECONDS -lt $end ]; do
    alive || { fail "the app stopped while waiting for \"$1\""; return 1; }
    [ -n "$(find_node "$1")" ] && return 0
    sleep 0.5
  done
  fail "\"$1\" didn't appear"
}

# Waits up to 10 seconds for $1 to leave the screen.
wait_gone() {
  local end=$((SECONDS + 10))
  while [ $SECONDS -lt $end ]; do
    [ -z "$(find_node "$1")" ] && return 0
    sleep 0.5
  done
  fail "\"$1\" is still on screen"
}

tap() {
  local at
  at=$(find_node "$1")
  [ -n "$at" ] || { fail "\"$1\" isn't on screen to tap"; return 1; }
  # shellcheck disable=SC2086 # "X Y"
  sim input "$INSTANCE" tap $at > /dev/null || { fail "tapping \"$1\" failed"; return 1; }
}

back() { sim input "$INSTANCE" key BACK > /dev/null || fail "Back failed"; }

shot() { sim screenshot "$INSTANCE" "$OUT/$INSTANCE-$1.png" > /dev/null 2>&1; }

# Each step starts and ends on the landing screen.
step_landing() {
  STEP="Landing screen"
  wait_for "Menu" 30 && wait_for "Sources" && shot landing
}

step_chart() {
  STEP="Chart (Menu → USD)"
  tap "Menu" && wait_for "USD" && tap "USD" && wait_for "Graph" && wait_gone "Menu" && sleep 2 && shot chart &&
    back && wait_for "Menu"
}

step_alarms() {
  STEP="Alarms (Menu → Alarms)"
  tap "Menu" && wait_for "Alarms" && tap "Alarms" && wait_gone "Menu" && wait_for "Add Alarm" && shot alarms &&
    back && wait_for "Menu"
}

step_theme() {
  STEP="Theme dialog (Menu → Theme)"
  tap "Menu" && wait_for "Theme" && tap "Theme" && wait_for "System default" && shot theme &&
    back && wait_gone "System default" && wait_for "Menu"
}

step_rates_server() {
  STEP="Rates server dialog (Menu → Rates server)"
  tap "Menu" && wait_for "Theme" || return 1
  # Not every build has the item (NavigationBottomSheet's onRatesServerSelected): close the menu.
  if [ -z "$(find_node "Rates server")" ]; then
    STEP="$STEP: not in this build, skipped"
    back && wait_gone "Theme" && wait_for "Menu"
    return
  fi
  tap "Rates server" && wait_for "Server address" && shot rates_server &&
    back && wait_gone "Server address" && wait_for "Menu"
}

step_sources() {
  STEP="Sources dialog (bottom bar)"
  tap "Sources" && wait_for "Select Sources" && shot sources &&
    back && wait_gone "Select Sources" && wait_for "Menu"
}

step_alarm_intent() {
  STEP="Alarm notification intent"
  sim am --instance "$INSTANCE" start -n "$COMPONENT" -a dynoapps.exchange_rates.action.OPEN_ALARMS > /dev/null ||
    { fail "am start failed"; return 1; }
  wait_for "Add Alarm" && wait_gone "Menu" && back && wait_for "Menu"
}

failed=0
echo "### apksim smoke test" >> "$SUMMARY"
for apk in "$@"; do
  INSTANCE="smoke-$(basename "$apk" .apk)"
  LOG="$OUT/$INSTANCE.log"
  STEP="Start"
  # --fresh: no saved sources, theme or alarms from an earlier run. The timeout is a backstop.
  sim "$apk" --headless --fresh --timeout 300 --instance "$INSTANCE" > "$LOG" 2>&1 &
  RUN=$!

  # The launched component (pkg/activity) comes from apksim's log; the alarm intent needs it.
  COMPONENT=
  for _ in $(seq 1 60); do
    COMPONENT=$(sed -n 's/.*DROIDSIM-RUN idle component=\([^ ]*\).*/\1/p' "$LOG" | head -1)
    [ -n "$COMPONENT" ] && break
    kill -0 "$RUN" 2>/dev/null || break
    sleep 0.5
  done
  if [ -z "$COMPONENT" ]; then
    wait "$RUN"
    code=$?
    if [ "$code" = 1 ] || [ "$code" = 3 ]; then
      echo "::error title=apksim smoke $INSTANCE::The app crashed or stopped responding at start (exit $code). See $LOG."
      echo "- ❌ \`$INSTANCE\`: failed at start (exit $code)" >> "$SUMMARY"
      failed=1
    else
      echo "::warning title=apksim smoke::\`$INSTANCE\`: apksim could not start it (exit $code); not counted as a failure."
      echo "- ⚠️ \`$INSTANCE\`: apksim could not start it (exit $code)" >> "$SUMMARY"
    fi
    continue
  fi

  ok=1
  for step in step_landing step_chart step_alarms step_theme step_rates_server step_sources step_alarm_intent; do
    if $step; then
      echo "$INSTANCE: ✓ $STEP"
    else
      echo "$INSTANCE: ✗ $STEP"
      ok=0
      break
    fi
  done

  # A crash on a background thread may not end the run, so look for one in the log too.
  crash=$(grep -m1 -E "FATAL EXCEPTION|AndroidRuntime: (FATAL|Process: )" "$LOG" || true)
  if [ $ok = 1 ] && [ -n "$crash" ]; then
    STEP="After the steps"
    fail "the app crashed: $crash"
    ok=0
  fi

  sim ctl "$INSTANCE" quit > /dev/null 2>&1
  wait "$RUN" 2>/dev/null
  if [ $ok = 1 ]; then
    echo "- ✅ \`$INSTANCE\`: every screen and dialog opened, and Back returned" >> "$SUMMARY"
  else
    failed=1
  fi
done
exit "$failed"
