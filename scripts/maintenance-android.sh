#!/usr/bin/env bash
set -euo pipefail
source /workspace/.timelapse/env.sh
test -f gradlew
chmod +x gradlew
python3 - <<'PY'
import os, pathlib, re
p = pathlib.Path('local.properties')
s = p.read_bytes() if p.exists() else b''
line = b'sdk.dir=' + os.fsencode(os.environ['ANDROID_HOME'])
other = re.sub(rb'(?m)^\s*sdk\.dir\s*[:=].*(?:\n|$)', b'', s)
updated = other + (b'\n' if other and not other.endswith(b'\n') else b'') + line + b'\n'
if s != updated:
    p.write_bytes(updated)
PY
java -version
javac -version
"$JAVA17_HOME/bin/java" -version
for cmd in adb cmake ninja apksigner zipalign aapt readelf sdkmanager; do command -v "$cmd"; done
cmake --version | grep '3\.22\.1'
ninja --version
adb version
apksigner version
test -s "$ANDROID_HOME/platforms/android-30/android.jar"
ndk="$ANDROID_HOME/ndk/21.4.7075529"
grep '21\.4\.7075529' "$ndk/source.properties"
test -x "$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/clang++"
sdkmanager --list_installed
# Gradle checks inputs and resolves missing dependencies at the next build.
