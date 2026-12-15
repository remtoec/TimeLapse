#!/usr/bin/env bash
set -euo pipefail
variant=${1:-astro}
case "$variant" in
  astro) label=Astro ;;
  studio) label=Studio ;;
  *) exit 2 ;;
esac
apk=app/build/outputs/apk/$variant/app-$variant.apk
bash tools/verify-apk.sh "$apk"
aapt="$ANDROID_HOME/build-tools/35.0.0/aapt"
info=$("$aapt" dump badging "$apk")
grep -F "package: name='com.dan.timelapse.$variant'" <<<"$info"
grep -Fx "application-label:'TimeLapse $label'" <<<"$info"
grep -Fx "native-code: 'arm64-v8a'" <<<"$info"
grep -F "launchable-activity: name='com.dan.timelapse.Studio'" <<<"$info"
manifest=$("$aapt" dump xmltree "$apk" AndroidManifest.xml)
grep -F "com.dan.timelapse.$variant.androidx-startup" <<<"$manifest"
if grep -E 'android:(testOnly|debuggable).*0xffffffff' <<<"$manifest"; then
    exit 1
fi
cd "$(dirname "$apk")"
sha256sum app-$variant.apk | tee app-$variant.apk.sha256
