#!/usr/bin/env bash
# Fills a fresh install with sample data and saves a screenshot of each main screen into shots/.
mkdir -p shots
read -r W H < <(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr 'x' ' ')
W=${W:-1080}; H=${H:-1920}
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'; }
up() { adb shell input swipe $((W / 2)) $((H * 7 / 10)) $((W / 2)) $((H * 3 / 10)) 400; sleep 1; }
down() { adb shell input swipe $((W / 2)) $((H * 3 / 10)) $((W / 2)) $((H * 8 / 10)) 400; sleep 1; }
# Taps the first element whose text or description contains the words, scrolling down up to 4 times to find it.
tap() {
  local want="$1" b n
  for n in 0 1 2 3 4; do
    b=$(dump | grep -F -- "$want" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' ')
    if [ -n "$b" ]; then
      read -r x1 y1 x2 y2 <<< "$b"
      adb shell input tap $(( (x1 + x2) / 2 )) $(( (y1 + y2) / 2 )); sleep 2; return 0
    fi
    [ "${2:-}" = "noscroll" ] && break
    up
  done
  echo "Not found on screen: $want"; return 1
}
shot() { sleep 1; adb exec-out screencap -p > "shots/$1.png"; echo "Saved $1"; }
back() { adb shell input keyevent 4; sleep 2; }

echo "Screen ${W}x${H}"
adb shell am force-stop com.thangkieu.purrse
adb shell am start -W -n com.thangkieu.purrse/.MainActivity --ez purrse.demo true
sleep 5
tap 'text="Accounts"' noscroll   # Purrse opens on Transactions; the shots start on Accounts.
shot 01-accounts
tap 'spent than' noscroll && { shot 03-compare; back; }
up; up; shot 02-folded
tap 'text="IBKR"' && { shot 04-account; back; }
down; down
tap 'text="Transactions"' noscroll && shot 05-transactions
tap 'See all' noscroll && { shot 06-categories; back; }
# The edit form closes only with its X, not with Back.
# Back should close the edit form; the script checks that Money flow is reachable after it.
tap 'Kopitiam' && { shot 07-transaction; back; }
down; down
tap 'text="Money flow"' noscroll && shot 08-money-flow
tap 'text="Settings"' noscroll && shot 09-settings
tap 'Notification parsers' && { shot 10-parsers; back; }
tap 'text="Bank apps"' && { sleep 2; shot 11-bank-apps; back; }
tap 'text="Exchange rates"' && { sleep 2; shot 12-rates; tap 'Update now' noscroll; sleep 8; shot 13-rates-updated; back; }
down; down; down
tap 'text="Accounts"' noscroll
ls shots
