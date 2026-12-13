#!/usr/bin/env bash
set -euo pipefail
mkdir -p device-evidence
adb shell wm size 1600x2560
adb shell wm density 240
adb shell wm size > device-evidence/display.txt
adb shell wm density >> device-evidence/display.txt
adb logcat -c
pkg=com.aistudio.footballlife.vkrpzm
bash gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:assembleDebugAndroidTest
app_apk=$(find app/build/outputs/apk/debug -name '*.apk' -print -quit)
test_apk=$(find app/build/outputs/apk/androidTest/debug -name '*.apk' -print -quit)
test -n "$app_apk" && test -n "$test_apk"
adb install -r "$app_apk"
adb install -r -t "$test_apk"
status=0
adb shell am instrument -w -r "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee device-evidence/instrumentation.txt || status=$?
# am instrument can exit zero even if an assertion failed.
grep -Eq '^OK \(2 tests\)' device-evidence/instrumentation.txt || status=1
adb shell run-as "$pkg" ls files/ui-evidence | tr -d '\r' | while read -r name; do
  case "$name" in *.png|*-live.txt) adb exec-out run-as "$pkg" cat "files/ui-evidence/$name" > "device-evidence/$name";; esac
done
adb logcat -d -v threadtime > device-evidence/logcat.txt
adb shell dumpsys gfxinfo "$pkg" > device-evidence/gfxinfo.txt || true
adb shell dumpsys meminfo "$pkg" > device-evidence/meminfo.txt || true
adb exec-out screencap -p > device-evidence/last-screen.png
for name in 01-main-menu 02-career-hub 03-calendar 04-league 05-match-lobby 06-match-2d 07-match-3d-decision 08-match-3d-result 09-match-full-time 10-post-match; do
  if ! test -s "device-evidence/$name.png"; then echo "Missing screenshot: $name"; status=1; fi
done
exit "$status"
