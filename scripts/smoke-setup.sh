#!/usr/bin/env bash
# Taps through the first-time setup on the emulator, so the tap test reaches the main tabs.
tap() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -F "text=\"$1\"" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' ')
  set -- $1 $b
  if [ -n "${5:-}" ]; then adb shell input tap $(( ($2 + $4) / 2 )) $(( ($3 + $5) / 2 )); sleep 2; else echo "No button: $1"; fi
}
tap Next; tap Skip; tap Skip; tap "Go to my accounts"
adb exec-out screencap -p > main.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
if adb shell cat /sdcard/ui.xml | grep -q 'Your accounts'; then echo "Reached the Accounts tab"; else echo "::warning::The tap test did not reach the Accounts tab"; fi
tap Spending; tap Flows; tap Accounts
