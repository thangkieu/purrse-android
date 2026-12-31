#!/usr/bin/env bash
# Taps through the first-time setup on the emulator, so the tap test reaches the main tabs.
dump() {
  # The wavy progress line keeps animating, so the dump may not wait for the screen to be idle.
  adb shell uiautomator dump /sdcard/ui.xml 2>&1 | tail -1
  adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'
}
tap() {
  local want="$1"
  local b
  b=$(dump | grep -F "text=\"$want\"" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' ')
  set -- $b
  if [ -n "${4:-}" ]; then adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 2; echo "Tapped $want"; else echo "No button: $want"; fi
}
tap "Next"; tap "Skip"; tap "Skip"; tap "Go to my accounts"
adb exec-out screencap -p > main.png
if dump | grep -q 'Your accounts'; then echo "Reached the Accounts tab"; else echo "::warning::The tap test did not reach the Accounts tab"; dump | grep -oE 'text="[^"]+"' | head -20; fi
tap "Spending"; tap "Flows"; tap "Accounts"
