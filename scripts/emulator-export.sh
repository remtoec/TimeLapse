#!/usr/bin/env bash
# Run on a disposable GitHub Android runner with KVM and a clean AVD.
set -euo pipefail
mkdir -p evidence
sdk="$ANDROID_HOME"
manager="$sdk/cmdline-tools/latest/bin"
export PATH="$sdk/platform-tools:$sdk/emulator:$PATH"
image='system-images;android-35;google_apis;x86_64'
(yes || true) | "$manager/sdkmanager" --sdk_root="$sdk" "$image" emulator platform-tools
export ANDROID_AVD_HOME="${RUNNER_TEMP:-$HOME/.android}/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | "$manager/avdmanager" create avd --force --name studio --package "$image" --device pixel_6 --path "$ANDROID_AVD_HOME/studio.avd"
test -s "$ANDROID_AVD_HOME/studio.avd/config.ini"
# Recent command-line tools may place their index in a different user directory.
if [[ ! -s "$ANDROID_AVD_HOME/studio.ini" ]]; then
    printf 'avd.ini.encoding=UTF-8\npath=%s/studio.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/studio.ini"
fi
emulator -list-avds | grep -Fx studio
emulator -avd studio -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader -camera-back none -camera-front none >emulator.log 2>&1 &
pid=$!
trap 'tail -30 emulator.log; kill "$pid" 2>/dev/null || true' EXIT
adb start-server
for i in {1..100}; do
    kill -0 "$pid"
    if adb get-state 2>/dev/null | grep -q device; then break; fi
    sleep 2
done
adb get-state
timeout 200 bash -c 'until [[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; do sleep 2; done'
adb shell input keyevent 82
adb shell wm size 1080x2340
adb shell wm density 440
adb shell wm dismiss-keyguard
# Let the launcher settle after the density change on a cold software-rendered AVD.
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
sleep 12
adb shell input keyevent KEYCODE_BACK
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.dan.timelapse.test/androidx.test.runner.AndroidJUnitRunner | tee evidence/test.log
adb logcat -d -s AndroidRuntime:E TestRunner:E >evidence/errors.log
for i in 0 1 2 3 4 5; do adb exec-out run-as com.dan.timelapse cat "files/screen-$i.png" >"evidence/screen-$i.png" || true; done
grep -q 'OK (1 test)' evidence/test.log
for i in 0 1 2 3; do
    adb exec-out run-as com.dan.timelapse cat "files/movie-$i.mp4" > "evidence/movie-$i.mp4"
    test -s "evidence/movie-$i.mp4"
done
