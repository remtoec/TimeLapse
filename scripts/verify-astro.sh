#!/usr/bin/env bash
set -euo pipefail
apk=app/build/outputs/apk/astro/app-astro.apk
bash tools/verify-apk.sh "$apk"
aapt="$ANDROID_HOME/build-tools/35.0.0/aapt"
info=$("$aapt" dump badging "$apk")
grep -F "package: name='com.dan.timelapse.astro'" <<<"$info"
grep -Fx "application-label:'TimeLapse Astro'" <<<"$info"
grep -Fx "native-code: 'arm64-v8a'" <<<"$info"
test "$(grep -c '^launchable-activity:' <<<"$info")" -eq 1
grep -F "launchable-activity: name='com.dan.timelapse.Studio'" <<<"$info"
manifest=$("$aapt" dump xmltree "$apk" AndroidManifest.xml)
grep -F "com.dan.timelapse.astro.androidx-startup" <<<"$manifest"
if grep -E 'android:(testOnly|debuggable).*0xffffffff' <<<"$manifest"; then
    exit 1
fi
cd "$(dirname "$apk")"
sha256sum app-astro.apk | tee app-astro.apk.sha256
