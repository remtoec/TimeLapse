# TimeLapse-Android

Use the universal Linux x86_64 image, custom setup, snapshot caching and maintenance when available. Select remtoec/TimeLapse on master. No cloud secrets are needed. The tested Debian 13 workspace has four CPUs and 32 GiB RAM. The writable /workspace/.timelapse directory holds both JDKs, SDK, NDK, CMake, Gradle distributions, dependencies and build cache. The bundled Ninja is sufficient. No emulator or server is required.

## Settings

```text
ANDROID_HOME=/workspace/.timelapse/sdk
ANDROID_SDK_ROOT=/workspace/.timelapse/sdk
JAVA_HOME=/workspace/.timelapse/jdk
JAVA17_HOME=/workspace/.timelapse/jdk17
GRADLE_USER_HOME=/workspace/.timelapse/gradle
ANDROID_USER_HOME=/workspace/.timelapse/.android
ANDROID_SDK_HOME=/workspace/.timelapse
```

Use restricted access. Prefer GET and HEAD for dependency downloads. Keep platform Git authentication for authorized writes. Preserve required platform presets. The requested domains are

```text
dl.google.com
maven.google.com
repo.maven.apache.org
repo1.maven.org
services.gradle.org
downloads.gradle.org
plugins.gradle.org
github.com
api.github.com
raw.githubusercontent.com
objects.githubusercontent.com
release-assets.githubusercontent.com
codeload.github.com
jitpack.io
packages.adoptium.net
api.adoptium.net
```

## Setup

Run in an environment authorized to accept the Android SDK terms for the requested packages. The saved cloud bootstrap embeds the complete scripts so it also works before merge. After merge the equivalent custom setup field is

```bash
cd /workspace/TimeLapse
bash scripts/setup-android.sh
```

The installer uses verified Temurin archives and Google command-line tools. sdkmanager runs on Java 17. Gradle 7.2 and AGP 7.1.3 use Java 11 with Kotlin 1.5.10, JVM target 1.8 and data binding. SDK 30, Build Tools 30.0.3, NDK 21.4.7075529 and CMake 3.22.1 match this project. Platform Tools track the available stable package on a fresh install. The environment uses Google Maven and Maven Central. On the managed proxy it imports the platform CA into a dedicated trust store. Never disable TLS verification.

Setup fails on tool installation errors. The Gradle warm-up records PASS or FAIL in /workspace/.timelapse/build-status so compilation errors leave the workspace accessible. Inspect the actual output before using artifacts.

## Maintenance and shell activation

```bash
cd /workspace/TimeLapse
bash scripts/maintenance-android.sh
source /workspace/.timelapse/env.sh
```

Before merge use bash /workspace/.timelapse/maintenance-android.sh instead. Source env.sh in every new shell to prepend tools while preserving PATH. Maintenance restores ignored sdk.dir and checks the installations. Run setup again for missing components. Let Gradle resolve missing dependencies on the next build. Use --offline with a warm cache. Avoid clean and --refresh-dependencies unless diagnosing stale outputs. The dedicated Gradle home uses two workers, a 3 GiB heap, caching, serial projects and no persistent daemon.
