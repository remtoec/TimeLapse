# Working on TimeLapse

- Inspect the Kotlin pipeline, Android resources, JNI bridge and OpenCV module before editing. Preserve current behavior and image algorithms unless a change is requested.
- Work in the existing isolated checkout. Only create a worktree on explicit request.
- Use the configured Android SDK, JDK 11 and Gradle wrapper as described in BUILDING.md. Reserve JDK 17 for sdkmanager.
- After changes run relevant tests. After meaningful app changes build the debug APK and run scripts/verify-apk.sh. After C++ edits verify CMake actually recompiles the ARM64 library and check JNI signatures, dependencies and APK contents.
- Keep local processing functional offline. Avoid unnecessary services and document new dependencies and their sources.
- Keep credentials, signing material, local.properties and generated builds out of Git.
- Report failed or absent tests separately. Identify untested device behavior, especially storage, memory pressure, native loading and hardware encoding.
