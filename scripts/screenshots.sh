#!/usr/bin/env bash
# Fills a fresh install with sample data and saves a screenshot of each main screen into shots/.
mkdir -p shots
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'; }
# Taps the first element whose text (or content description) contains $1.
tap() {
  local b
  b=$(dump | grep -F -- "$1" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' ')
  set -- $b
  if [ -n "${4:-}" ]; then adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); sleep 2; return 0; fi
  echo "Not found on screen: $1"; return 1
}
shot() { sleep 1; adb exec-out screencap -p > "shots/$1.png"; echo "Saved $1"; }
back() { adb shell input keyevent 4; sleep 2; }

adb shell am force-stop com.thangkieu.purrse
adb shell am start -W -n com.thangkieu.purrse/.MainActivity --ez purrse.demo true
sleep 5
shot 01-accounts
adb shell input swipe 540 1700 540 700 400; shot 02-folded
adb shell input swipe 540 700 540 1900 300; sleep 1
tap 'spent than' && { shot 03-compare; back; }
tap 'UOB One' && { shot 04-account; back; }
tap 'text="Transactions"' && shot 05-transactions
tap 'See all' && { shot 06-categories; back; }
tap 'Kopitiam' && { shot 07-transaction; back; }
tap 'text="Money flow"' && shot 08-money-flow
tap 'text="Settings"' && shot 09-settings
tap 'Notification parsers' && { shot 10-parsers; back; }
tap 'text="Bank apps"' && { sleep 2; shot 11-bank-apps; back; }
tap 'text="Accounts"'
ls shots
