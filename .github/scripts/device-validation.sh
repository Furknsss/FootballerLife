#!/usr/bin/env bash
set -uo pipefail
mkdir -p device-evidence
adb shell wm size 1600x2560
adb shell wm density 240
adb shell wm size > device-evidence/display.txt
adb shell wm density >> device-evidence/display.txt
adb logcat -c
status=0
bash gradlew --no-daemon --no-configuration-cache :app:connectedDebugAndroidTest || status=$?
pkg=com.aistudio.footballlife.vkrpzm
adb shell run-as "$pkg" ls files/ui-evidence | tr -d '\r' | while read -r name; do
  case "$name" in *.png) adb exec-out run-as "$pkg" cat "files/ui-evidence/$name" > "device-evidence/$name";; esac
done
adb logcat -d -v threadtime > device-evidence/logcat.txt
adb shell dumpsys gfxinfo "$pkg" > device-evidence/gfxinfo.txt || true
adb shell dumpsys meminfo "$pkg" > device-evidence/meminfo.txt || true
adb exec-out screencap -p > device-evidence/last-screen.png
exit "$status"
