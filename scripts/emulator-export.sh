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
# Only CI supplies the lower-version fixture. Use a disposable AVD.
if [[ -f "${RUNNER_TEMP:-/tmp}/astro-fixture.apk" ]]; then
    adb install "${RUNNER_TEMP:-/tmp}/astro-fixture.apk"
    adb shell "run-as com.dan.timelapse.astro sh -c 'mkdir -p files && echo retained > files/upgrade-probe'"
    adb shell dumpsys package com.dan.timelapse.astro | grep 'versionCode=17 '
fi
adb install -r app/build/outputs/apk/debug/app-debug.apk
if [[ -f "${RUNNER_TEMP:-/tmp}/astro-fixture.apk" ]]; then
    aapt=$(find "$ANDROID_HOME/build-tools" -name aapt | sort -V | tail -1)
    new_code=$("$aapt" dump badging app/build/outputs/apk/debug/app-debug.apk | sed -n "s/^package: .*versionCode='\([0-9]*\)'.*/\1/p")
    (( new_code > 17 ))
    adb shell dumpsys package com.dan.timelapse.astro | grep "versionCode=$new_code "
    adb shell run-as com.dan.timelapse.astro cat files/upgrade-probe | grep retained >evidence/upgrade.log
fi
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.dan.timelapse.astro.test/androidx.test.runner.AndroidJUnitRunner | tee evidence/test.log
adb logcat -d -s AndroidRuntime:E TestRunner:E >evidence/errors.log
# ADB occasionally disconnects after instrumentation. Never upload a partial copy.
copy_evidence() {
    local name=$1 expected actual attempt
    for attempt in 1 2 3; do
        if timeout 15 adb wait-for-device &&
            expected=$(timeout 15 adb shell run-as com.dan.timelapse.astro sha256sum "files/$name") &&
            timeout 30 adb exec-out run-as com.dan.timelapse.astro cat "files/$name" >"evidence/$name.part" &&
            [[ -s "evidence/$name.part" ]]; then
            actual=$(sha256sum "evidence/$name.part")
            if [[ ${expected%% *} == "${actual%% *}" ]]; then
                mv "evidence/$name.part" "evidence/$name"
                return 0
            fi
        fi
        adb reconnect offline || true
        sleep 2
    done
    rm -f "evidence/$name.part"
    return 1
}
if ! grep -q 'OK (1 test)' evidence/test.log; then
    for i in 0 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15; do
        adb exec-out run-as com.dan.timelapse.astro cat "files/screen-$i.png" >"evidence/screen-$i.png" || true
    done
    exit 1
fi
for i in 0 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15; do copy_evidence "screen-$i.png"; done
for i in 0 1 2 3; do copy_evidence "movie-$i.mp4"; done

# The preceding suite produced a deterministic three-JPEG scan and expected result.
# Force-stop only this app on the disposable AVD after a real match has been journaled.
runner=com.dan.timelapse.astro.test/androidx.test.runner.AndroidJUnitRunner
check_restart() {
    local name=$1 flag=$2 prefix=$3 seed attempt
    adb shell am instrument -w -r -e boundary "${prefix}seed" "$runner" >"evidence/${name}interruption.log" &
    seed=$!
    for attempt in {1..90}; do
        if adb shell run-as com.dan.timelapse.astro sh -c "'test -s files/$flag'"; then
            adb shell am force-stop com.dan.timelapse.astro
            break
        fi
        kill -0 "$seed" 2>/dev/null || break
        sleep 0.5
    done
    wait "$seed" || true
    adb shell run-as com.dan.timelapse.astro sh -c "'test -s files/$flag'"
    adb shell am instrument -w -r -e boundary "${prefix}restore" "$runner" | tee "evidence/${name}recovery.log"
    grep -q 'OK (1 test)' "evidence/${name}recovery.log"
}
check_restart "" kill-ready ""
check_restart video- video-kill-ready movie-
