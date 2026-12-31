#!/usr/bin/env bash
# Installs the release APK on the running emulator and checks that it starts.
set -euo pipefail
PKG=com.ediz.koruma
mkdir -p smoke

adb install PhoneGuard-*.apk
adb logcat -c || true # fails now and then on old emulators
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$PKG/.MainAlias"
sleep 5
adb exec-out screencap -p > smoke/launch.png
adb logcat -d > smoke/logcat.txt

if grep -A5 "FATAL EXCEPTION" smoke/logcat.txt | grep -q "$PKG"; then
  echo "::error::The app crashed on launch"
  grep -A20 "FATAL EXCEPTION" smoke/logcat.txt
  exit 1
fi
adb shell pidof "$PKG"
adb shell dumpsys activity activities | grep -i "resumed" | tee smoke/resumed.txt
grep -qE "$PKG/\.Main(Alias|Activity)" smoke/resumed.txt
