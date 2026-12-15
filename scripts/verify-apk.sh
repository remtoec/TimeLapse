#!/usr/bin/env bash
set -euo pipefail
apk=app/build/outputs/apk/debug/app-debug.apk
test -s "$apk"
bash tools/verify-apk.sh "$apk"
stat -c '%s bytes' "$apk"
unzip -tq "$apk"
apksigner verify --verbose "$apk"
zipalign -c 4 "$apk"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
aapt dump badging "$apk" >"$tmp/info"
grep "^package: name='com.dan.timelapse.astro' versionCode=" "$tmp/info"
grep -Fx "sdkVersion:'29'" "$tmp/info"
grep -Fx "targetSdkVersion:'37'" "$tmp/info"
grep -Fx "native-code: 'arm64-v8a'" "$tmp/info"
unzip -Z1 "$apk" >"$tmp/list"
stubs="$ANDROID_HOME/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/29"
for lib in libtimelapse.so libopencv_java4.so libc++_shared.so; do
    test "$(grep -Fxc "lib/arm64-v8a/$lib" "$tmp/list")" = 1
    unzip -p "$apk" "lib/arm64-v8a/$lib" >"$tmp/$lib"
done
for lib in "$tmp"/*.so; do
    file "$lib"
    readelf -h "$lib" | grep AArch64
    readelf -lW "$lib" | awk '$1=="LOAD"{print "LOAD alignment", $NF}'
    readelf -d "$lib" >"$tmp/dynamic"
    sed -n 's/.*(NEEDED).*\[\(.*\)\]/\1/p' "$tmp/dynamic" >"$tmp/needed"
    while read -r dep; do
        [[ -s "$tmp/$dep" || -s "$stubs/$dep" ]] || { echo "Missing $dep"; exit 1; }
    done <"$tmp/needed"
done
readelf --dyn-syms -W "$tmp/libtimelapse.so" >"$tmp/symbols"
for method in measure blend trail stack; do grep "Java_com_dan_timelapse_Astro_${method}$" "$tmp/symbols"; done
for method in Lightest Darkest; do
    grep "Java_com_dan_timelapse_images_ImageTools_00024Companion_merge${method}PixelsNative$" "$tmp/symbols"
done
python3 - "$apk" <<'PY'
import struct, sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    for entry in z.infolist():
        if entry.filename.endswith('.so'):
            z.fp.seek(entry.header_offset + 26)
            offset = entry.header_offset + 30 + sum(struct.unpack('<HH', z.fp.read(4)))
            print(entry.filename, 'compressed' if entry.compress_type else f'offset mod 16384 = {offset % 16384}')
PY
cd "$(dirname "$apk")"
sha256sum app-debug.apk | tee app-debug.apk.sha256
