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

shot() { sleep "${2:-6}"; adb exec-out screencap -p > "shots/$1.png"; echo "saved $1"; }

# First launch: onboarding
adb shell pm clear $PKG
adb shell am start -W -n $PKG/.MainActivity
shot 00_onboarding_en 8

TODAY=$(adb shell date +%F | tr -d '\r')
for LANG in en hi; do
  for R in today calendar festivals reminders settings "muhurat/$TODAY" "annual/${TODAY:0:4}" "festival/diwali%402027-10-29"; do
    NAME=$(echo "$R" | cut -d/ -f1)
    adb shell am force-stop $PKG
    adb shell am start -W -n $PKG/.MainActivity --ez demo true --es lang $LANG --es route "'$R'"
    shot "${LANG}_${NAME}" 7
    if [ "$NAME" = today ] || [ "$NAME" = festival ] || [ "$NAME" = muhurat ] || [ "$NAME" = settings ]; then
      adb shell input swipe 540 1800 540 600 400
      shot "${LANG}_${NAME}_2" 3
      adb shell input swipe 540 1800 540 600 400
      shot "${LANG}_${NAME}_3" 3
    fi
  done
done
ls -la shots
