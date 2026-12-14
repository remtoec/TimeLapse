#!/usr/bin/env bash
set -euo pipefail
repo=$PWD
test -f gradlew
if [[ $(id -u) == 0 ]] && command -v apt-get >/dev/null; then
 packages=()
 for pkg in curl wget unzip zip git git-lfs build-essential ninja-build ca-certificates file binutils python3; do
    if ! dpkg-query -W -f='${db:Status-Status}' "$pkg" 2>/dev/null | grep -qx installed; then packages+=("$pkg"); fi
 done
 if (( ${#packages[@]} )); then
    apt-get update
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends "${packages[@]}"
 fi
fi
for tool in curl wget unzip zip git git-lfs make gcc g++ file readelf python3; do command -v "$tool" >/dev/null || { echo "Missing $tool" >&2; exit 1; }; done
base=/workspace/.timelapse
mkdir -p "$base"
cd "$base"
if [ ! -x jdk/bin/javac ]; then
 curl -fLsS --retry 2 https://github.com/adoptium/temurin11-binaries/releases/download/jdk-11.0.33.1%2B1/OpenJDK11U-jdk_x64_linux_hotspot_11.0.33.1_1.tar.gz -o java.tar.gz
 echo '3119b6dd17543e8e61fd0186f9325414bf2601270bf1edf8a314b9a51c5fb89d  java.tar.gz' | sha256sum -c -
 mkdir -p jdk
 tar -xzf java.tar.gz -C jdk --strip-components=1
 unlink java.tar.gz
fi
if [[ ! -x jdk17/bin/javac ]]; then
 curl -fsSL --retry 3 https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk_x64_linux_hotspot_17.0.21.1_2.tar.gz -o j17.tar.gz
 echo '0b0ac5eab6db6abaec68c9913bcddb31321e5da411c45073d520d9c125e6f7b4  j17.tar.gz' | sha256sum -c -
 mkdir -p jdk17
 tar -xzf j17.tar.gz -C jdk17 --strip-components=1
 unlink j17.tar.gz
fi
if [[ ! -x sdk/cmdline-tools/latest/bin/sdkmanager ]]; then
 curl -fsSL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-12266719_latest.zip -o cli.zip
 echo '47e61d3bb57b5e907a74f225a767a767a8b4d7a5  cli.zip' | sha1sum -c -
 mkdir -p sdk/cmdline-tools
 unzip -qo cli.zip
 mv cmdline-tools sdk/cmdline-tools/latest
 unlink cli.zip
fi
mkdir -p bin gradle/init.d
cat >bin/sdkmanager <<'SH'
#!/usr/bin/env bash
export JAVA_HOME=/workspace/.timelapse/jdk17
exec "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" "$@"
SH
chmod +x bin/sdkmanager
cat >env.sh <<'SH'
export JAVA_HOME=/workspace/.timelapse/jdk JAVA17_HOME=/workspace/.timelapse/jdk17
export ANDROID_HOME=/workspace/.timelapse/sdk ANDROID_SDK_ROOT=/workspace/.timelapse/sdk
export ANDROID_USER_HOME=/workspace/.timelapse/.android ANDROID_SDK_HOME=/workspace/.timelapse
export GRADLE_USER_HOME=/workspace/.timelapse/gradle
export PATH="/workspace/.timelapse/bin:$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmake/3.22.1/bin:$ANDROID_HOME/build-tools/30.0.3:$PATH"
if [[ -f /workspace/.timelapse/trust && -f /usr/local/share/ca-certificates/environment-proxy-ca.crt ]]; then
 export GRADLE_OPTS="-Dhttps.proxyHost=proxy -Dhttps.proxyPort=8080 -Djavax.net.ssl.trustStore=/workspace/.timelapse/trust"
 export SDKMANAGER_OPTS="$GRADLE_OPTS"
fi
SH
ca=/usr/local/share/ca-certificates/environment-proxy-ca.crt
if [[ -f $ca ]]; then
 cp jdk/lib/security/cacerts trust.new
 jdk/bin/keytool -importcert -noprompt -alias cloud -file "$ca" -keystore trust.new -storepass changeit
 mv trust.new trust
fi
source ./env.sh
cat >gradle/gradle.properties <<'PROPS'
org.gradle.daemon=false
org.gradle.parallel=false
org.gradle.workers.max=2
org.gradle.caching=true
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
PROPS
# Support the pre-merge checkout without contacting retired JCenter.
cat >gradle/init.d/timelapse.gradle <<'EOF'
beforeProject { p ->
 if (p == p.rootProject && p.buildFile.text.contains("jcenter()")) {
    p.buildscript.repositories { google(); mavenCentral() }
    p.allprojects { repositories { google(); mavenCentral() } }
 }
}
EOF
missing=()
[[ -x sdk/platform-tools/adb ]] || missing+=(platform-tools)
[[ -s sdk/platforms/android-30/android.jar ]] || missing+=('platforms;android-30')
[[ -x sdk/build-tools/30.0.3/apksigner ]] || missing+=('build-tools;30.0.3')
[[ -x sdk/ndk/21.4.7075529/ndk-build ]] || missing+=('ndk;21.4.7075529')
[[ -x sdk/cmake/3.22.1/bin/cmake ]] || missing+=('cmake;3.22.1')
if (( ${#missing[@]} )); then
 # Accept licenses only for requested packages in an authorized environment.
 (yes || true) | sdkmanager "${missing[@]}"
fi
cd "$repo"
bash scripts/maintenance-android.sh
./gradlew --version
if ./gradlew --no-daemon :app:assembleDebug --stacktrace; then
 echo PASS >"$base/build-status"
else
 echo FAIL >"$base/build-status"
 echo "APK warm-up failed. Inspect Gradle output before using any APK." >&2
fi
