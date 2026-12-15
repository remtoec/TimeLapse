#!/usr/bin/env bash
# Run on a disposable GitHub Android runner with KVM and a clean AVD.
set -euo pipefail
mkdir -p evidence
sdk="$ANDROID_HOME"
manager="$sdk/cmdline-tools/latest/bin"
export PATH="$sdk/platform-tools:$sdk/emulator:$PATH"
image='system-images;android-35;google_apis;x86_64'
(yes || true) | "$manager/sdkmanager" --sdk_root="$sdk" "$image" emulator platform-tools
echo no | "$manager/avdmanager" create avd --force --name studio --package "$image" --device pixel_6
emulator -avd studio -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -camera-back none -camera-front none >emulator.log 2>&1 &
pid=$!
trap 'tail -30 emulator.log; kill "$pid" || true' EXIT
timeout 200 adb wait-for-device
timeout 200 bash -c 'until [[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; do sleep 2; done'
adb shell input keyevent 82
adb shell wm size 1080x2200
adb shell wm density 440
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.dan.timelapse.test/androidx.test.runner.AndroidJUnitRunner | tee evidence/test.log
adb logcat -d -s AndroidRuntime:E TestRunner:E >evidence/errors.log
for i in 0 1; do adb exec-out run-as com.dan.timelapse cat "files/screen-$i.png" >"evidence/screen-$i.png" || true; done
grep -q 'OK (1 test)' evidence/test.log
for i in 0 1 2 3; do
    adb exec-out run-as com.dan.timelapse cat "files/movie-$i.mp4" > "evidence/movie-$i.mp4"
    test -s "evidence/movie-$i.mp4"
done
