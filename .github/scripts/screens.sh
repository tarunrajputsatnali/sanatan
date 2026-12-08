#!/usr/bin/env bash
# Opens each main screen in the emulator and saves a screenshot to shots/.
set -u
PKG=org.sanatan.app
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p shots
adb install -r "$APK"
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb shell setprop persist.sys.timezone Asia/Kolkata || true

tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')
  [ -n "$b" ] || { echo "no '$1' on screen"; return 1; }
  set -- $b
  adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
}

shot() { sleep "${2:-6}"; adb exec-out screencap -p > "shots/$1.png"; echo "saved $1"; }

# First launch: onboarding
adb shell pm clear $PKG
adb shell am start -W -n $PKG/.MainActivity
shot 00_onboarding_en 8

# Cold-start timing: first run (nothing cached) and a second run (cache on disk, new process)
adb shell pm clear $PKG
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route today | tee shots/timing-cold.txt
sleep 20
adb logcat -d -s SanatanTiming:I ActivityTaskManager:I | grep -E "SanatanTiming|Displayed" >> shots/timing-cold.txt
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route today | tee shots/timing-warm.txt
sleep 8
adb logcat -d -s SanatanTiming:I ActivityTaskManager:I | grep -E "SanatanTiming|Displayed" >> shots/timing-warm.txt

TODAY=$(adb shell date +%F | tr -d '\r')
for LANG in en hi; do
  for R in today calendar festivals reminders settings "muhurat/$TODAY" "annual/${TODAY:0:4}" "festival/diwali%402027-10-29"; do
    NAME=$(echo "$R" | cut -d/ -f1)
    adb shell am force-stop $PKG
    adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang $LANG --es route "'$R'"
    shot "${LANG}_${NAME}" 10
    if [ "$NAME" = today ] || [ "$NAME" = annual ] || [ "$NAME" = festival ] || [ "$NAME" = muhurat ] || [ "$NAME" = settings ]; then
      adb shell input swipe 540 1800 540 600 400
      shot "${LANG}_${NAME}_2" 3
      adb shell input swipe 540 1800 540 600 400
      shot "${LANG}_${NAME}_3" 3
    fi
  done
done
# Today with the Panchang details opened
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route today
sleep 10
adb shell input swipe 540 1700 540 900 300
sleep 2
tap_text "More details" && shot en_today_expanded 3
adb shell input swipe 540 1800 540 700 400
shot en_today_expanded_2 3
# Festival art on hero cards
for K in "festival/diwali%402027-10-29" "festival/holi%402027-03-22" "festival/janmashtami%402027-08-25" "festival/raksha_bandhan%402027-08-17" \
         "festival/makar_sankranti%402027-01-15" "festival/ganesh_chaturthi%402027-09-04" "festival/christmas%402026-12-25" "festival/republic_day%402027-01-26" \
         "festival/sharad_navratri%402027-09-30" "festival/maha_shivaratri%402027-03-06" "day/2027-10-29" "day/2027-08-15"; do
  N=$(echo "$K" | sed 's/%40.*//; s/[^a-z0-9_]/_/g')
  [ "$N" = day_2027-10-29 ] && N=day_diwali
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route "'$K'"
  shot "art_${N}_${RANDOM}" 6
done

# Automatic notifications and the reminder alarm
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es demo_notify daily
sleep 8
adb shell cmd statusbar expand-notifications
shot en_notifications 4
adb shell cmd statusbar collapse
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es demo_notify alarm
shot en_alarm 6
adb shell am force-stop $PKG
# The same in Hindi
adb shell cmd notification cancel_all 2>/dev/null || adb shell service call notification 1 || true
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang hi --es demo_notify daily
sleep 8
adb shell cmd statusbar expand-notifications
shot hi_notifications 4
adb shell cmd statusbar collapse
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang hi --es demo_notify alarm
shot hi_alarm 6
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route settings
sleep 8
adb shell input swipe 540 1800 540 500 400
sleep 2
tap_text "What to notify" && shot en_settings_notify 3
tap_text "What to notify"
tap_text "When to notify" && shot en_settings_when 3
tap_text "7:00 AM" && shot en_time_picker 3
adb shell input keyevent KEYCODE_BACK
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang hi --es route settings
sleep 8
adb shell input swipe 540 1800 540 500 400
sleep 2
shot hi_settings_advanced 2
tap_text "कब सूचित करें" && shot hi_settings_when 3

# Re-tapping a tab returns it to its first screen
tap_desc() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -F "content-desc=\"$1\"" | head -1 | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')
  [ -n "$b" ] || { echo "no '$1' on screen"; return 1; }
  set -- $b
  adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
}
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang en --es route today
sleep 8
adb shell input tap 324 2230; sleep 3
tap_desc "Next month"; sleep 1; tap_desc "Next month"; sleep 1; tap_desc "Next month"
shot en_calendar_lost 3
adb shell input tap 324 2230; shot en_calendar_retap 3
adb logcat -d -t 400 '*:E' > shots/logcat-errors.txt || true
ls -la shots
