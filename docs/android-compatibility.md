# Android 17 and Galaxy S25 Ultra review

Static inspection and ARM64 APK analysis only. No phone was connected. Check the actual device page size with adb shell getconf PAGE_SIZE or a trusted device diagnostic. Model and Android version alone do not establish page size.

## P0 — installation, native loading and updates

- The baseline targets API 30, minimum 29. The debug APK is v2 signed. Use a dedicated stable testing certificate before storing important data.
- All LOAD segments of libtimelapse.so, libopencv_java4.so and libc++_shared.so have 0x1000 alignment. In the inspected APK the first and third uncompressed libraries also have nonzero offsets modulo 16384. This fails native 16 KiB readiness. Compatibility mode may vary. Test installation, cold start and both JNI effects on 4 and 16 KiB systems.
- In a separate migration use AGP 8.5.1 or newer with its required Gradle and Java, and NDK r28 or newer. Rebuild OpenCV from a documented compatible source, or validate an official aligned SDK against the current 4.5.5-dev headers and Java bindings. Preserve reference image outputs. Rebuilding only the JNI bridge leaves incompatible prebuilt dependencies.
- Verify every LOAD alignment is at least 0x4000 and check ZIP alignment using recent Build Tools with zipalign -c -P 16 -v 4. See [Android page size guidance](https://developer.android.com/guide/practices/page-sizes).
- Before raising target SDK explicitly declare launcher activity exported status, review incoming SEND and VIEW URIs, resolve the existing MIME filter lint finding and retest sharing.

## P1 — reliable local import and export

MainFragment uses ACTION_OPEN_DOCUMENT and ACTION_OPEN_DOCUMENT_TREE. Retain SAF for directory batches and persist grants when supported for resumed work. Offer Photo Picker for selected media where available. Handle revoked access, unavailable providers and limited photo access. Avoid broad media permissions for user-selected URIs. Review READ_MEDIA_IMAGES and READ_MEDIA_VIDEO only for direct library browsing after retargeting.

Settings uses legacy public Movies and Pictures paths. WRITE_EXTERNAL_STORAGE cannot grant unrestricted writes at target 30. Test current exports under scoped storage. Prefer MediaStore with RELATIVE_PATH and IS_PENDING or ACTION_CREATE_DOCUMENT. Finalize only complete videos and remove failed pending entries. Test full storage and interrupted writes.

ImagesFramesInput sorts names and decodes full JPEGs. At 5184 × 3888 an ARGB bitmap, RGBA Mat and RGB Mat together can consume about 211 MiB before alignment buffers, filters and encoder surfaces. largeHeap cannot guarantee headroom. Profile Java and native memory separately. Bound queues and filter history, downsample before conversion when possible, reuse buffers and close streams and Mats on errors. Compare 10, 100 and 1,000 OM-1 files with corrupt files, EXIF rotation and varied exposures.

## P2 — long exports

VideoEncoder requests AVC or HEVC via MediaCodec with a surface and MediaMuxer. Hardware selection and sustained 4K throughput need device checks. Query codec capabilities, dimensions, bitrate and frame rates. Test 1080p first, then 4K with both codecs. Check timestamps, EOS drain, playback duration, color, cancellation and thermal throttling.

MainFragment uses GlobalScope and the manifest declares no export service. Test screen lock, navigation, backgrounding and process death. Plan structured cancellation, checkpoints and a user-visible job. Evaluate mediaProcessing foreground service requirements, start restrictions, notification and timeout handling for the selected target SDK. Do not assume unlimited background execution.
