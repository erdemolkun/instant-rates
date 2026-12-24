#!/usr/bin/env bash
# A black-box smoke test in apksim: drives each APK given the way a user does, by tapping what's on
# screen, and checks every screen and dialog opens and Back returns to the landing screen.
#
#   bash .github/scripts/apksim-smoke.sh app.apk [more.apk ...]
#
# Unlike the device tests it needs no test APK, so it runs on the minified release build too, where
# R8 can break what the debug build gets right. It reads the screen with apksim's own view dump
# (`ctl dump-views`) and taps with `input`, so it needs jq. Fails if a step doesn't show what it
# expects, or the app crashes or stops responding. A problem with the tool itself (no CLI, apksim
# unable to start the app, or its view dump or input failing while the app runs) only warns, as in
# apksim-launch.sh, which downloads the CLI.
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
RUN=        # apksim's process, which ends with the app
RUN_CODE=   # its exit code, once it ended
TOOL_FAULT= # set when a step stopped because of apksim, not the app
VIEWS=      # the last view dump

# Reads what's on screen into VIEWS. Fails if apksim gives no usable view dump.
read_screen() {
  VIEWS=$(sim ctl "$INSTANCE" dump-views 2>/dev/null) &&
    jq -es 'length > 0 and ([.. | objects | select(.bounds != null)] | length > 0)' <<< "$VIEWS" > /dev/null 2>&1
}

# The centre of the first node in VIEWS whose text or content description is $1, as "X Y".
find_node() {
  jq -r --arg l "$1" '
    [.. | objects | select(.shown != false and .bounds != null and (.text == $l or .desc == $l))]
    | first // empty | .bounds | "\((.[0] + .[2]) / 2 | floor) \((.[1] + .[3]) / 2 | floor)"' <<< "$VIEWS"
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

# Whether the run is still going; keeps its exit code once it isn't.
alive() {
  [ -z "$RUN_CODE" ] || return 1
  kill -0 "$RUN" 2>/dev/null && return 0
  wait "$RUN" 2>/dev/null
  RUN_CODE=$?
  return 1
}

# Ends the current step because the run ended or apksim couldn't do $1. It's the app's failure if it
# crashed (exit 1) or stopped responding (exit 3); otherwise the tool's, which only warns.
broken() {
  # An app that hangs also stops answering: give apksim time to end the run with an ANR.
  local end=$((SECONDS + 15))
  while alive && [ $SECONDS -lt $end ]; do sleep 0.5; done
  case "$RUN_CODE" in
    1) fail "the app crashed (exit 1). See $LOG." ;;
    3) fail "the app stopped responding (ANR, exit 3). See $LOG." ;;
    *)
      TOOL_FAULT="$STEP: apksim ${RUN_CODE:+ended (exit $RUN_CODE) and }couldn't $1"
      return 1
      ;;
  esac
}

# Waits up to $2 seconds (default 15) for $1 on screen.
wait_for() {
  local end=$((SECONDS + ${2:-15})) readable=
  while [ $SECONDS -lt $end ]; do
    alive || { broken "show \"$1\""; return 1; }
    if read_screen; then
      readable=1
      [ -n "$(find_node "$1")" ] && return 0
    else
      readable=
    fi
    sleep 0.5
  done
  [ -n "$readable" ] || { broken "read the screen"; return 1; }
  fail "\"$1\" didn't appear"
}

# Waits up to 10 seconds for $1 to leave the screen. A screen that can't be read doesn't count.
wait_gone() {
  local end=$((SECONDS + 10)) readable=
  while [ $SECONDS -lt $end ]; do
    alive || { broken "show the screen without \"$1\""; return 1; }
    if read_screen; then
      readable=1
      [ -z "$(find_node "$1")" ] && return 0
    else
      readable=
    fi
    sleep 0.5
  done
  [ -n "$readable" ] || { broken "read the screen"; return 1; }
  fail "\"$1\" is still on screen"
}

tap() {
  local at
  wait_for "$1" || return 1
  at=$(find_node "$1")
  # shellcheck disable=SC2086 # "X Y"
  sim input "$INSTANCE" tap $at > /dev/null || { broken "tap \"$1\""; return 1; }
}

back() { sim input "$INSTANCE" key BACK > /dev/null || broken "press Back"; }

shot() { sim screenshot "$INSTANCE" "$OUT/$INSTANCE-$1.png" > /dev/null 2>&1; }

# Says whether a rate from the live server, such as "41.8500 TL", shows within 15 seconds. The minified
# build could fail to read the server's answers while its screens still open. Only warns without one:
# the server or the network being down must not break CI.
report_rates() {
  local end=$((SECONDS + 15)) rate
  while [ $SECONDS -lt $end ] && alive; do
    rate=$(read_screen && jq -r '[.. | objects | (.text?, .desc?) | strings | select(test("[0-9] TL"))] | first // empty' <<< "$VIEWS")
    if [ -n "$rate" ]; then
      echo "$INSTANCE: ✓ Rates from the server, such as $rate"
      echo "- ✅ \`$INSTANCE\`: rates from the server, such as $rate" >> "$SUMMARY"
      return 0
    fi
    sleep 0.5
  done
  echo "::warning title=apksim smoke $INSTANCE::No rates from the server. It may be down, or the app can't read its answers."
  echo "- ⚠️ \`$INSTANCE\`: no rates from the server" >> "$SUMMARY"
}

# Each step starts and ends on the landing screen.
step_landing() {
  STEP="Landing screen"
  wait_for "Menu" 30 && wait_for "Sources" && { report_rates; shot landing; }
}

step_chart() {
  STEP="Chart (Menu → USD) and its interval and sources dialogs"
  tap "Menu" && wait_for "USD" && tap "USD" && wait_for "Dollar / TL Graph" && wait_gone "Menu" && sleep 2 && shot chart &&
    tap "Time Interval" && wait_for "Select Update Interval" && shot interval &&
    back && wait_gone "Select Update Interval" &&
    tap "Sources" && wait_for "Select Sources" && shot chart_sources &&
    back && wait_gone "Select Sources" && wait_for "Dollar / TL Graph" &&
    back && wait_for "Menu"
}

step_alarms() {
  STEP="Alarms (Menu → Alarms) and the add alarm dialog"
  tap "Menu" && wait_for "Alarms" && tap "Alarms" && wait_gone "Menu" && wait_for "Add Alarm" && shot alarms &&
    tap "Add Alarm" && wait_for "Enter Value" && shot add_alarm &&
    tap "Dismiss" && wait_gone "Enter Value" && wait_for "Add Alarm" &&
    back && wait_for "Menu"
}

step_theme() {
  STEP="Theme dialog (Menu → Theme)"
  tap "Menu" && wait_for "Theme" && tap "Theme" && wait_for "System default" && shot theme &&
    back && wait_gone "System default" && wait_for "Menu"
}

step_about() {
  STEP="About screen (Menu → About)"
  tap "Menu" && wait_for "About" && tap "About" && wait_for "Rate sources" && wait_gone "Menu" && shot about &&
    back && wait_for "Menu"
}

step_sources() {
  STEP="Sources dialog (bottom bar)"
  tap "Sources" && wait_for "Select Sources" && shot sources &&
    back && wait_gone "Select Sources" && wait_for "Menu"
}

step_alarm_intent() {
  STEP="Alarm notification intent"
  sim am --instance "$INSTANCE" start -n "$COMPONENT" -a dynoapps.exchange_rates.action.OPEN_ALARMS > /dev/null ||
    { broken "send the intent"; return 1; }
  wait_for "Add Alarm" && wait_gone "Menu" && back && wait_for "Menu"
}

failed=0
echo "### apksim smoke test" >> "$SUMMARY"
for apk in "$@"; do
  INSTANCE="smoke-$(basename "$apk" .apk)"
  LOG="$OUT/$INSTANCE.log"
  STEP="Start"
  RUN_CODE=
  TOOL_FAULT=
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
  for step in step_landing step_chart step_alarms step_theme step_about step_sources step_alarm_intent; do
    if $step; then
      echo "$INSTANCE: ✓ $STEP"
    else
      echo "$INSTANCE: ✗ ${TOOL_FAULT:-$STEP}"
      ok=0
      break
    fi
  done

  # A crash on a background thread may not end the run, so look for one in the log too.
  crash=$(grep -m1 -E "FATAL EXCEPTION|AndroidRuntime: (FATAL|Process: )" "$LOG" || true)
  if [ -n "$crash" ] && { [ $ok = 1 ] || [ -n "$TOOL_FAULT" ]; }; then
    [ $ok = 1 ] && STEP="After the steps"
    TOOL_FAULT=
    fail "the app crashed: $crash"
    ok=0
  fi

  sim ctl "$INSTANCE" quit > /dev/null 2>&1
  wait "$RUN" 2>/dev/null
  if [ $ok = 1 ]; then
    echo "- ✅ \`$INSTANCE\`: every screen and dialog opened, and Back returned" >> "$SUMMARY"
  elif [ -n "$TOOL_FAULT" ]; then
    echo "::warning title=apksim smoke $INSTANCE::$TOOL_FAULT; the rest is skipped and not counted as a failure."
    echo "- ⚠️ \`$INSTANCE\`: $TOOL_FAULT; the rest is skipped" >> "$SUMMARY"
  else
    failed=1
  fi
done
exit "$failed"
