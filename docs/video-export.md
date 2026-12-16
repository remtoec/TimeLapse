# TimeLapse Astro export implementation

## Workflow and thumbnail reuse in 2.9

The same action plan drives both labels and tap handlers. On an empty timeline, import actions occupy the bottom bar. A missing reference leads to Show base. No visible candidates leads to manual tracing. An accepted streak enables merge. Export modes retain separate preview and save actions. A background-only still remains available through Save background.

The timeline keeps a single decoder worker and one pending request. Every selection receives a monotonically increasing ticket. A stale worker may finish decoding the JPEG in progress, but its result cannot replace the current image. Only a private, undisplayed preview is recycled directly. Thumbnails in the LRU cache can also be held by the five visible ImageViews. Eviction releases the cache reference, leaving Android to reclaim unreferenced bitmaps. Memory pressure evicts the cache. Import and project replacement clear the cached URI mapping.

## Sky boundary and storage in 2.8

**Geometry.** The sky boundary is defined on the EXIF-oriented image. The centre height and right-minus-left height are stored as fractions. At horizontal fraction x the height is centre + tilt × (x − 0.5). Drag events are converted through the live zoom rectangle. Moving the centre preserves the slope until an endpoint reaches the permitted range. Each ring pivots the line around its centre. The numeric control rounds to the nearest percentage for display. Earlier projects default to zero tilt.

**Processing.** Each native pass derives the last sky row for each column. Star quality statistics, centroid screening and positive residuals use this boundary. Meteor extraction clips the source signal and the transformed layer. Denoising selects the aligned sky or stationary ground per pixel. Both trail accumulation and fixed-window combination use the same cut. The line and handles exist in the viewer only. Sky edits apply to a new meteor analysis. Existing transforms retain their scanned geometry. A separate freehand foreground mask still clips the final image.

**Local saves.** Completed grouping and meteor scans replace one private `scan.json`. The manual slot is `sequence.json`. Data is written to a sibling temporary file, synced and renamed. Later keep/skip or trace edits require the manual save. A failed autosave displays a warning. The snapshots contain private content URIs and analysis data, with no copies of the original JPEGs. A scan can be deleted separately via its confirmation dialog.

**Cleanup.** WorkingFiles limits deletion to numbered movie MP4s under the app cache, the closed classic editor’s tmp_video.mp4 and the two private temporary save names. Active files are tracked in process and checked again when the user confirms. This operation never traverses user directories or published MediaStore items. Space in private saves is separate from the cleanup estimate.

**Reproduction.** Run `bash tests/run.sh` for the synthetic sky masks and JPEG tests. The Android test checks saved group assignments, dispatches centre and ring drags and restores the last analysis before review and merge. JVM tests check clamping, movement and cleanup exclusions.

## Unified Android identity in 2.7

All builds use the existing Astro application ID and one launcher. The Kotlin namespace stays `com.dan.timelapse` to preserve the existing classes and JNI symbols. `Studio` is the internal activity name. The test package and emulator file retrieval use the Astro ID. The optimized download, notification and launcher share the same product name. No image processing or export format changed.

## Problem and scope

In 2.0, Mode and Export were below import, presets and review controls in the same short scroll area. The preview consumed vertical gestures, the export selector initially pointed at a still, and import, preview and export all finished with the same message. A successful import did not prove that rendering had started. No device log established an encoder crash in that build.

The 2.1 changes affect the offline Studio screen and the shared video writer. They preserve the classic editor and the original application ID. Separate development variants allow independent installs when an earlier GitHub runner's signing key is unavailable.

## Studio controls in 2.6

The mode selector, segmented tabs and processing strip share a context guide. Each Studio action registers its current topic key. The header collects topics from visible parts of the active tab and the action strip. A tap on a field label opens one topic. A long press on a registered button consumes the gesture to prevent starting that action. Guide text and option summaries live in `Guide.kt`, with display labels in `Language.kt`. Existing key strings and preset indices remain stable.

The pre-scan slider writes to the same sky percentage field used by the analyzer. The numeric field, slider, explanation and display line stay together. The line is drawn in the image view's current zoom rectangle, outside bitmap storage. It is limited to the Settings tab in meteor modes before analysis. After analysis, the saved boundary belongs to that analysis. Save the project before running a replacement scan. The detector, native rendering and encoding paths are unchanged.

To add a parameter, wrap it in `field`, add the English and Hong Kong labels and a bilingual explanation, then include its key in `GuideTest`. For an action with multiple states, refresh the key when its displayed label changes. Keep the existing indices when extending presets. Use the emulator export test to check screen 7 before scanning and screen 8 with the guide open.

## Tripod detection in 2.5

Registration continues to use grayscale stars. The line detector uses the brighter of luminance and a 50/50 luminance-blue mix to improve cool streak visibility. No color enhancement is written into the final photograph. In source coordinates, the detector compares the positive residual against the warped sky with a second residual against the unwarped reference. The latter compares local bright detail relative to a 25-pixel box average, allowing a one-pixel neighborhood around reference details. Taking the minimum before Hough detection suppresses fixed foreground edges introduced by the stellar warp. A real line crossing a static bright object may lose some pixels. The procedure assumes a stable tripod.

A candidate must show a peak above both sides of the line in the original detection image and in the residual. This guards against cloud boundaries. Duplicate suppression accounts for direction to retain intersecting streaks. The threshold floor varies with sensitivity between 2 and 6 intensity units.

`Tripod.kt` spatially indexes line midpoints before any celestial transform. It compares orientation modulo 180 degrees, lengths, perpendicular distance and displacement along a fixed anchor. A track needs three distinct frames and a span of at least five index steps to be labelled a fixed-position repeat. The interval refers to the selected sequence in scan order. Multiple detections on one exposure count once. This conservative heuristic can still flag a lingering train. Reviewers can reveal these lines and retain individual exceptions. Earlier projects preserve their prior decisions and require reanalysis to run the updated detector.

## Composition grouping in 2.4

`Compositions.kt` scans one EXIF-oriented JPEG preview at a time on Studio's foreground worker with the existing cancellation, pause, memory and thermal checks. The long-edge target is 384 pixels. Native OpenCV converts the preview to grayscale and applies a median filter before resizing to a 48 × 48 grid and measuring gradients. `framing.hpp` uses the lower 32 rows and four signed edge directions. When there are few horizontal gradients, variation in edge height across the frame distinguishes a shallow ridge from a flat horizon. Weak and spatially sparse responses yield an empty fingerprint.

`FramingIndex` compares packed bit sets against one fixed representative per framing of the same oriented pixel dimensions. The score is the intersection bit count divided by the geometric mean of the two bit counts. An existing group requires a score of at least 0.80 and a lead of at least 0.04 over the next anchor. Low-detail and tied views stay separate. A new distinct view becomes an anchor. The threshold is heuristic. Anchor order can affect results. Sorting after grouping retains assignments. Matching requires 768 bytes of signature data per anchor plus object overhead. The worst case for unrelated images is quadratic in the number of pictures. The picker decodes representative thumbnails on one thread with a bounded queue.

The full sequence stays in the project. Element 8 (zero-based) of each frame array is an optional group ID. Missing IDs default to zero for older projects. The top-level group is the chosen view, with zero for all frames. The active meteor session uses the original sky field and other sessions are indexed by group in otherSkies. Selection, reordering and switching views operate on the same frame objects, preserving manual exclusions. Grouping uses metadata and preview pixels in memory and never writes to the source folder.

## Full HD+ layout in 2.2

The window supplies the layout dimensions. Studio uses a two-pane layout when the available window is at least 600 dp wide and wider than it is tall. Otherwise the panes stack. Insets reserve space for system bars, the cutout and the on-screen keyboard. In narrow windows with the keyboard open, Studio temporarily prioritizes the editor. Expanding the preview intentionally hides the editor until the user collapses it. The mode, tabs and action row are outside the settings scroll area during ordinary editing.

* `StudioLayout.kt` remeasures the same viewer and editor on rotation. It does not restart the processing worker. `StudioStyle.kt` contains shared colors, buttons, dropdowns and the empty import illustration. The illustration never enters an export.
* `Studio.show` keeps the selection summary across scrub events. Replacing the sequence, changing sort order or changing exclusions invalidates it. This avoids sorting thousands of capture times on every slider movement.
* `OutputPlan.kt` computes playback frame counts with the same stride, hold and fade rules as the renderer. Keep `OutputPlanTest` in sync with changes to movie timing. The estimate assumes a successful export and does not predict processing speed.
* The emulator script requests 1080 × 2340 at 440 dpi. The instrumentation test checks screenshot dimensions, the mode selector and the full visible rectangle of the export button on the empty screen, loaded timeline, trail settings, after landscape rotation and on returning to portrait. It runs the export after returning to portrait.

## Meteor Finder in 2.3

`Sky.analyze` estimates the automatic reference using the existing image quality scoring pass. Before settling on it, the detector tests the reference against up to four nearby frames. A line in the proposed reference can prompt a switch to an aligned alternative with no reverse-direction detection. This bounded check cannot guarantee a clean background. An explicitly chosen reference is always honored. Each other frame is registered directly against the final reference. Unreliable transforms stay available for manual recovery.

`MeteorFinder.kt` groups candidates by immutable analysis index, omits excluded frames, and sorts by class, descending line score and frame index. The list and the existing review UI share the same streak objects. A decision changes only the streak. The sequence, reference and unmarked sky frames remain available to the background estimator. The project stores an optional eighth field in each streak record for the reviewed flag. Older accepted lines load as reviewed. Older unchecked lines load as undecided because earlier versions did not distinguish rejections. Bulk acceptance ignores reviewed lines.

`Workspace` maps its two actions to Scan and Choose merge in this mode. Selection of a merge changes the mode and blend or animation style. Export still requires a separate user action. Returning to Finder reuses the active session until the user replaces the analysis or imports another sequence. Only a completed scan replaces the prior review. An excluded reference blocks the merge step.

## Routing and state

* `Studio.kt` owns the source list, foreground processing, one worker and the preview queue. `Workspace.kt` puts the mode spinner, three page tabs, status and actions outside the scroll view. The initial mode is Timelapse. The first four enum indices preserve old saved recipe indices. Meteor Composite is the fifth entry. Meteor Finder is the sixth and routes to a rendering mode only after the merge choice. Keep this order stable when extending the project.
* `MovieControls` and `Review` share sky and format controls. Each mode shows its relevant settings. Pressing Export takes a snapshot of controls and the selected frame list. During processing the action row switches to pause and cancellation controls.
* `Renderer` streams source frames and reuses the native accumulation path for trails. It clips output to source dimensions and the orientation-aware bounding box. Codec alignment can further reduce dimensions. Timelapse and trails apply stride after exclusions. Meteor events use the analyzed source indices and ignore stride.
* The timelapse frame count is ceil(selected / stride). Trails add hold × fps, plus two seconds for Build and Fade. Meteor animation emits (duration + hold) × fps. Preview is a separate reduced-resolution run. A preview or import has no publication step.
* `Export.kt` publishes via a pending MediaStore record, clears pending after write and cancellation checks, and deletes the row on a handled write failure. The result contains the content URI, MIME type, relative path and technical details. `Studio.showOutput` passes read access for that URI to the user's chosen app. Original JPEGs are opened read-only.

## Codec and MP4

`VideoEncoder.kt` orders non-alias encoders by hardware acceleration and checks Surface input, width and height alignment, size/rate support and bitrate range. HEVC selection permits AVC fallback. The chosen codec is reported by name. No proprietary device SDK is required.

`CodecSurface.kt` creates an EGL window on the MediaCodec input Surface. One OpenGL ES 2.0 textured quad uploads each Android bitmap and corrects vertical orientation. The bitmap is reused by the caller only after texture upload. EGL provides a presentation timestamp of frame index × 1,000,000,000 / fps nanoseconds before each swap. This replaces the UI-oriented hardware Canvas path. It is a presentation layer with a bitmap upload, not a zero-copy image pipeline. Native registration and trail accumulation remain CPU operations.

The encoder drains output before and after submission, skips configuration buffers, requests no B frames, assigns constant-rate timestamps and signals end of input before stopping. It checks output and input counts. MediaMuxer writes an app-private temporary MP4. MediaExtractor reopens it and checks the single track's sample count before publishing. The temporary file is deleted in a finally block. The runtime count check cannot guarantee every decoder will play the file. Unsupported EGL configurations, storage shortages, interruption and device-specific codec failures still require phone testing.

## Reproduction

Use the toolchain in [BUILDING.md](../BUILDING.md). On an ARM64 build host or a cross-compiling workstation run the following from the repository root.

```sh
./gradlew :app:assembleAstro :app:testDebugUnitTest :app:lintDebug
bash scripts/verify-astro.sh
```

For a disposable x86_64 emulator, Android API 35, with KVM and Android command-line tools on PATH, the CI job builds a separate ABI. Do not pass the emulator property to a phone build.

```sh
./gradlew -PemulatorTest :app:assembleDebug :app:assembleDebugAndroidTest
bash scripts/emulator-export.sh
```

Use a clean test runner with no other device connected. The script creates or replaces the test AVD named studio, sets its display size and density, installs debug packages and stops that emulator when finished. Use separate SDK directories for compilation and emulation if AGP encounters a platform 37.0 parsing issue. The workflow contains the complete setup.

`StudioExportTest` generates 61 portrait JPEGs at 360 × 480, marks one excluded and invokes the visible export action. It exercises Timelapse, progressive and comet Star Trails Video, Meteor Animation and both still modes. Meteor Animation uses a manual candidate and identity alignment to isolate rendering from detection. The separate Finder test for Meteor Composite generates three 360 × 480 JPEGs with a moving seeded star field, a stationary branch above the cutoff and a blue streak in the middle photo. It runs Scan with the native detector, checks the shortlist, skips and keeps that streak, round-trips session JSON, opens Choose merge, clicks Add, exports and checks that the line is present in decoded pixels. It checks published MIME, decoded dimensions, frame count, duration and the position of a red marker. Test files are copied to app-private test storage before deleting the test MediaStore rows. The workflow collects four synthetic movies, screenshots and the test log. It does not access user images.

| Evidence file | Content |
| --- | --- |
| screen-0.png | Loaded timelapse timeline |
| screen-1.png | Star Trails Video settings |
| screen-2.png | Landscape split view |
| screen-3.png | New session |
| screen-4.png | Back in portrait |
| screen-5.png | Meteor Finder after automatic screening |
| screen-6.png | Group chooser for a mixed JPEG import |
| movie-0.mp4 | Timelapse |
| movie-1.mp4 | Progressive |
| movie-2.mp4 | Comet |
| movie-3.mp4 | Meteor animation using a fixed review fixture |

## Samsung acceptance test

1. Open TimeLapse Astro. Select a small folder. Check that the mode picker and export button stay visible while scrolling each tab.
2. Export ten portrait JPEGs with AVC, 1080p and 30 fps. Play the saved file in Samsung Gallery, confirm orientation and inspect the first and last pictures. Try sharing the same file.
3. Repeat with 435 selected photos, stride 1. Expect 435 video frames and 14.5 seconds before any holds. Record codec name, dimensions and measured time. Repeat with HEVC and 4K if the phone accepts those settings.
4. Test progressive and comet trails. Check that the horizon stays fixed. Analyze a short meteor sequence, accept a streak, export both a composite and animation and inspect alignment.
5. Cancel during rendering. Confirm there is no completed output and originals are unchanged. Check thermal pause and screen-off behavior. The app cannot continue a half-written MP4 after process death.

## Verified build 951fb9ae

[Workflow](https://github.com/remtoec/TimeLapse/actions/runs/49900320187) · [2.26 download](https://github.com/remtoec/TimeLapse/actions/runs/49900320187/artifacts/17045619451)

The downloaded ARM64 APK passed checksum, signing and 16 KiB ZIP and ELF checks for all three native libraries. Version code 34, target API 37, one launcher for com.dan.timelapse.astro. The temporary signer differs from 2.25. [Back up first](../BUILDING.md#existing-installations).

* APK SHA-256 `6c50a2df07020b7e707018409146e4085294505f55a84c0ef335ff5156ba5289`
* Certificate SHA-256 `197e096df4ee36830232434134e53f8e58043f2dae0b24229b0ac259460daf13`

[Android 15 emulator evidence](https://github.com/remtoec/TimeLapse/actions/runs/49900320187/artifacts/17047378660) includes 16 synthetic screenshots. The export test and two recovery tests passed. Mask checks covered a restored polygon, brush dot, erased hole, inversion, ground cutoff, transparent clearing and cancelling an edit. The review filter was opened and captured. Individual filter membership was tested on the JVM. The fixture retained its upgrade marker within this CI run. Each of four H.264 MP4 files decoded with FFprobe to 60 frames at 360 × 480, 30 fps and 2 seconds.

## Verified build c41518ad

[GitHub run](https://github.com/remtoec/TimeLapse/actions/runs/49818543979) and [2.25 download](https://github.com/remtoec/TimeLapse/actions/runs/49818543979/artifacts/17008484171). The APK has version code 33, package com.dan.timelapse.astro and a single Studio launcher. Checksum, signing and 16 KiB ZIP and ELF alignment checks passed for ARM64. The target SDK is 37. The temporary certificate differs from 2.24. Follow [backup instructions](../BUILDING.md) before switching.

* APK SHA-256 `c7e5f906198638bfb1885f09300b6a059de4e365b9abb6bc60b0808c83d02c23`
* Certificate SHA-256 `5875661835383adc3618c10759b11244db50829870d4d27016546a3d82138305`

[Test evidence](https://github.com/remtoec/TimeLapse/actions/runs/49818543979/artifacts/17008534306) includes 14 synthetic captures. The Android emulator export test and both recovery tests passed. Interruption logs record deliberate process stops. The upgrade marker was retained in the test environment. That check does not establish signer compatibility between hosted APKs. FFprobe decoded 60 frames from each of four 360 × 480 AVC clips at 30 fps, 2 seconds each. These small fixtures do not establish Galaxy hardware encoder performance.

## Verified build 67f5e1ba

[GitHub build](https://github.com/remtoec/TimeLapse/actions/runs/49812544572) and [TimeLapse Astro 2.24 ARM64 package](https://github.com/remtoec/TimeLapse/actions/runs/49812544572/artifacts/17005984813). The downloaded app-astro.apk passed checksum, signing, 16 KiB ZIP and ELF alignment checks on all three libraries. Version code 32 targets API 37. Package com.dan.timelapse.astro has one Studio launcher. The temporary certificate differs from 2.23 and 2.20. Read [installation and backup instructions](../BUILDING.md) before changing builds.

* APK SHA-256 `6d2daa77a6fd12c362f30b0283bec5c42adbf731e763a02950134f9929e04091`
* Certificate SHA-256 `db1f95c86c1fbe9574a8dc673e232b970d993233d872603a329c5771b382ae3e`

The [Android 15 emulator suite](https://github.com/remtoec/TimeLapse/actions/runs/49812544572/artifacts/17005784951) passed in 88.729 seconds, including screen replacement during grouping and MP4 export, old settings and portable relinking, and JNI mask checks. Fresh processes recovered a scan in 4.259 seconds and restarted a movie in 7.251 seconds on these synthetic fixtures. The in-place same-key upgrade probe survived. Ten portrait 1080 × 2340 and one landscape 2340 × 1080 screenshots were captured. Independent FFprobe decoding confirmed four 360 × 480 H.264 clips, each 60 frames at 30 fps and two seconds. The emulator ran the x86_64 debug variant. These results do not establish Galaxy screen-off reliability or 4K hardware performance.

## Intermediate package checks for 2.21 through 2.23

The following GitHub APKs passed downloaded checksum, signing, launcher, ARM64 and 16 KiB alignment checks. Each used a different temporary certificate. The table records static package checks only. See [progress](../PROGRESS.md) for test limitations.

| Source | Version code | Downloaded APK SHA-256 |
| --- | ---: | --- |
| [d427999f](https://github.com/remtoec/TimeLapse/actions/runs/49810910381) | 29 | `019fae69a1e320d69ea6d6e8256c5a0402361c4623a8d52d576d507982f21e49` |
| [59c2e560](https://github.com/remtoec/TimeLapse/actions/runs/49811223225) | 30 | `914fc7141b1cbb81e406ccb4d410f4c7f1860c530d37d4da0ce7acfd8911cb84` |
| [b68d1b5e](https://github.com/remtoec/TimeLapse/actions/runs/49811673082) | 31 | `ebb45786bdfa29c029c0ae42d5abc0e5e58a94278c3bd641cd30c1ed406c2dde` |

## Verified build 2bf3513c

[Workflow](https://github.com/remtoec/TimeLapse/actions/runs/49808632227) and [2.20 ARM64 package](https://github.com/remtoec/TimeLapse/actions/runs/49808632227/artifacts/17006331135). Verified version code 28, target API 37, one Studio launcher, package com.dan.timelapse.astro, checksum, signing and 16 KiB ZIP and ELF alignment for libc++_shared, libopencv_java4 and libtimelapse. The temporary certificate differs from 2.19. Read [installation and backup instructions](../BUILDING.md) before replacing any build.

* APK SHA-256 `5ab1389bf2e4b98a4fe0fe80bbb6649eef103b8c2d326699e332cdc6f670abef`
* Certificate SHA-256 `99010f7bae958c90429949f5b8c6723c996993aac786443b4fa69557e225dbaa`

The [Android 15 x86_64 test evidence](https://github.com/remtoec/TimeLapse/actions/runs/49808632227/artifacts/17005761633) contains the passing all-mode test (82.551 s), independent scan and movie restart tests (3.854 and 8.416 s), the retained upgrade probe, ten portrait 1080 × 2340 screenshots and one landscape 2340 × 1080 screenshot. FFprobe decoded all four H.264 files, each 360 × 480, 60 frames, 30 fps and 2 seconds. At row 160, columns 297–303 of movie-3, maximum green values at frames 0, 12, 28 and 40 were 45, 206, 54 and 10. This confirms a visible rise and fall on the synthetic fixture. Physical HEVC, 4K and screen-off behaviour remain unverified.

## Verified build e5161287

[Workflow](https://github.com/remtoec/TimeLapse/actions/runs/49808032198) and [2.19 ARM64 package](https://github.com/remtoec/TimeLapse/actions/runs/49808032198/artifacts/17005302736). Verified version 27, target API 37, one Studio launcher, signature, checksum and 16 KiB ZIP and ELF alignment for all three libraries. Temporary signer differs from 2.18.

* APK SHA-256 `d06c193b6681473095a3f6f91ded6dfed3fa71441cf86fe5e8af6a3b8f9e0949`
* Certificate SHA-256 `0c73275fc69489e43d7fe8441764bacb971171ef28ae0dbb4e1fca431460d79f`

The [Android 15 emulator results](https://github.com/remtoec/TimeLapse/actions/runs/49808032198/artifacts/17006831530) include mask blending via JNI, project option restoration and a zero fallback for older options. The suite and both force-stop recovery checks passed. FFprobe counted four AVC files with 60 frames each, 360 × 480 at 30 fps, 2 seconds.

## Verified build e2be3cf2

[Workflow](https://github.com/remtoec/TimeLapse/actions/runs/49752182900) and [2.18 ARM64 package](https://github.com/remtoec/TimeLapse/actions/runs/49752182900/artifacts/16977476230). Verified version 26, target API 37, one Studio launcher, signature, checksum and 16 KiB ZIP and ELF alignment for all three libraries. Temporary signer differs from 2.17. The first emulator attempt stopped at the group picker when a Pixel Launcher system dialog covered the expected row. The [fresh emulator run](https://github.com/remtoec/TimeLapse/actions/runs/49752182900/artifacts/17006585249) passed the all-mode suite, including both robust sky modes, median ground and cancelling the stack. Scan and video process recovery passed. Four AVC clips decoded to 60 frames each at 360 × 480, 30 fps, 2 seconds.

* APK SHA-256 `0b671d459caae110fad5de164d9449c2933ee8ec33df9e990a27eaff48c9cbc2`
* Certificate SHA-256 `3879c5bf0e833736066bc630aea8fb0dea8f25e73e5716b0205f5a7758b62c92`

## Verified build f29c795c

[Workflow](https://github.com/remtoec/TimeLapse/actions/runs/49751071015) and [2.17 ARM64 package](https://github.com/remtoec/TimeLapse/actions/runs/49751071015/artifacts/16977375204). Verified version 25, target API 37, one Studio launcher, v2 signature, checksum and 16 KiB ZIP and ELF alignment for all three libraries. Temporary signer differs from 2.16.

* APK SHA-256 `2e72d75049ffd32c1c9c9aaf9d966e076eb2f1d94e1e52e49de61b7b33c69306`
* Certificate SHA-256 `8f9734800ce2e54e11e3c7a14c5c9d20f57ce88baa38759b40b7ebde1867c814`

## Verified build 3f3acf71

[Actions run 49749533937](https://github.com/remtoec/TimeLapse/actions/runs/49749533937) built [Astro 2.16-dev](https://github.com/remtoec/TimeLapse/actions/runs/49749533937/artifacts/16975123717). Version code 24 targets API 37 with the existing launcher. The downloaded ARM64 APK passed signature, checksum and 16 KiB ZIP and library alignment checks. Temporary certificate differs from 2.15.

* APK SHA-256 `713a780218244660c80453b7399be10b997520b269c46af54c6b95fb47de8727`
* Certificate SHA-256 `5949b84aa7ada7a335dada479231c368bca7652c21bf92f44221f7bd1affa0e4`

The [Android 15 emulator tests](https://github.com/remtoec/TimeLapse/actions/runs/49749533937/artifacts/16975818307) passed including separate process kills during scan and video work. The new process recovered a 61-photo timeline with one exclusion and 3 Mbps bitrate, restarted from frame zero and verified 60 frames and removal of the request. FFprobe decoded four AVC files, each 360 × 480, 60 frames, 30 fps, 2 seconds.

## Verified build d577c0e3

[Actions run 49748513524](https://github.com/remtoec/TimeLapse/actions/runs/49748513524) built [Astro 2.15-dev](https://github.com/remtoec/TimeLapse/actions/runs/49748513524/artifacts/16975222646). The downloaded ARM64 package passed checksum, signature and 16 KiB ZIP and ELF alignment checks. Version code 23 targets API 37 with one launcher. The temporary signer differs from 2.14.

* APK SHA-256 `56b315202894666f046d65e84d54ee4b726f6a7fee11c8d7539eb46faccfc1e3`
* Certificate SHA-256 `9db9a345449cad90bf165b94b1d9e879bd92ad5b1286e6e09a1140dc7229d37c`

The [Android 15 suite](https://github.com/remtoec/TimeLapse/actions/runs/49748513524/artifacts/16976101216) passed in 80.154 seconds plus 3.733 seconds for scan recovery. It reopened a MediaStore PNG to check alpha, empty sky, ground and a blue synthetic streak. It restored a selected foreground and checked a known landscape color in the linear-light output.

## Verified build 02ae6efc

[Actions run 49747516338](https://github.com/remtoec/TimeLapse/actions/runs/49747516338) built [Astro 2.14-dev](https://github.com/remtoec/TimeLapse/actions/runs/49747516338/artifacts/16975228566). The downloaded ARM64 package passed checksum, signature and 16 KiB ZIP and ELF alignment verification. Version code 22 targets API 37 with one launcher. The development certificate differs from 2.13.

* APK SHA-256 `a241c6dcf5715e9ac2675df658720da883dd27f64d9a94ed0c0abe15d8884e6e`
* Certificate SHA-256 `a853933f675792a6597d11690cfee30b8b11b107b951aeb7dff5ba8a2a92c7d7`

The [Android 15 tests](https://github.com/remtoec/TimeLapse/actions/runs/49747516338/artifacts/16975236667) passed including an invalid JPEG, renamed duplicate, missing file, mixed size, EXIF gap, a cycled diagnostic run and report privacy checks. The ordinary suite took 81.774 s. Recovery after an intentional force stop took 3.663 s in the test process. Independent ffprobe decoding counted 60 frames at 30 fps, 360 × 480, two seconds for all four H.264 movies.

## Verified build 76126a07

[Actions run 49746471603](https://github.com/remtoec/TimeLapse/actions/runs/49746471603) built [Astro 2.13-dev](https://github.com/remtoec/TimeLapse/actions/runs/49746471603/artifacts/16974698407). The downloaded ARM64 package passed checksum, signature, ZIP and ELF alignment checks for 16 KiB pages. Version code 21 targets API 37 with one launcher. The temporary certificate differs from 2.12.

* APK SHA-256 `81279738789042b79d7a43fd9b371276b8ef0efb49e9f1b3fa8e0f1a500ac214`
* Certificate SHA-256 `cd8e620b2cc5615bc0de5cea120549e2b111479b4e29fb5900c84da6412f49c5`

The [Android 15 evidence](https://github.com/remtoec/TimeLapse/actions/runs/49746471603/artifacts/16974452769) includes an intentional process termination in interruption.log. The disposable emulator driver force-stops the app after a match is checkpointed. recovery.log confirms that a different process verified the same reference and candidate JSON, then removed unfinished progress. The ordinary suite took 78.521 s and the recovery test 4.164 s. Independent ffprobe counts gave 60 H.264 frames at 30 fps and 360 × 480 for all four two-second clips. In movie-3.mp4 the peak green sample at y=160 and x=297…303 was 45, 206, 54 and 10 on frames 0, 12, 28 and 40 respectively. This measures the synthetic injected streak after encoding.

## Verified build 0a6a736f

[Actions run 49745253729](https://github.com/remtoec/TimeLapse/actions/runs/49745253729) built [Astro 2.12-dev](https://github.com/remtoec/TimeLapse/actions/runs/49745253729/artifacts/16974253394). The downloaded ARM64 package passed checksum, signature, ZIP and ELF alignment checks for 16 KiB pages. The single launcher and application ID are unchanged. Version code 20 targets API 37.

* APK SHA-256 `d9419693babf6918a8f214f5c070870971fb8db1951d05993eb59e9715293085`
* Certificate SHA-256 `28554d1ae59027246e90b29c55b029a69bf00cb1dc6d7f9565583b82732490ba`

This temporary certificate differs from 2.11. Finish pending scans before changing installations. See [backup instructions](studio.md#back-up-a-night-of-work).

The [Android 15 emulator suite](https://github.com/remtoec/TimeLapse/actions/runs/49745253729/artifacts/16974652720) passed in 80.614 seconds. It rejected a request containing an inaccessible file and a dimension change without replacing Last scan, closed a screen during a paused scan, attached a new screen, ignored cancellation from the old one and finished. It exercised the aligned comparison, undo, redo, recovery and merge. Independent ffprobe counts gave 60 H.264 frames, 360 × 480, 30 fps and two seconds for each of the four exports. This exercised screen replacement within one x86_64 process.

## Verified build 2774d96e

[Actions run 49705143311](https://github.com/remtoec/TimeLapse/actions/runs/49705143311) built [TimeLapse Astro 2.11-dev](https://github.com/remtoec/TimeLapse/actions/runs/49705143311/artifacts/16957332238). The downloaded package passed checksum, signature and 16 KiB ZIP and ELF alignment checks for libc++_shared, OpenCV and timelapse. It targets API 37 and uses the same ARM64 package and single Studio launcher with version code 19.

* APK SHA-256 `84bc97d7de79a63a76263f4b2915b93b86561690ec1793cc358f1ebd3b9ec979`
* Certificate SHA-256 `48b0e529aaef50a536092326ecb4e09aa3ece6912d6987bd8a8143b014e419f3`

The hosted build has a different signer from the 2.10 artifact below. Keep existing installations with important data. Use [project backups](studio.md#back-up-a-night-of-work) before replacing a 2.10 installation. An interrupted scan is private to its installation.

The [Android 15 emulator evidence](https://github.com/remtoec/TimeLapse/actions/runs/49705143311/artifacts/16956349230) records 75.821 seconds for the x86_64 instrumentation suite. The test interrupted automatic quality scoring and registration via the progress callback. Fresh journal instances read saved records, verified a changed JPEG blocked recovery and confirmed the prior completed scan survived. After restoring the JPEG, the resumed reference, measurements (tolerance 0.00001) and candidate JSON agreed with a continuous scan. This simulates worker interruption within a process. It does not exercise a force stop or physical USB. The debug upgrade fixture retained a private file. Independent ffprobe checks counted 60 H.264 frames at 360 × 480, 30 fps and 2 seconds in each of four movies.

## Verified build 8949735b

[Actions run 49681802413](https://github.com/remtoec/TimeLapse/actions/runs/49681802413) built [TimeLapse Astro 2.10-dev](https://github.com/remtoec/TimeLapse/actions/runs/49681802413/artifacts/16947370237). The downloaded APK passed checksum, signature and 16 KiB ZIP and ELF alignment checks for all three ARM64 libraries. One launcher opens Studio in package `com.dan.timelapse.astro`, version code 18, target API 37.

* APK SHA-256 `d59fd3950d8f709156ed4bfee1d39fea97107a8de563ab3da53d60288e009196`
* Certificate SHA-256 `e74f64fa1771c60c2c5cd5464a097ced33e90b52be01019a392ec21f3004599e`

The temporary signer differs from 2.9. Android will reject an in-place update from the 2.9 artifact below. The protected signing job was skipped. See [existing installations](../BUILDING.md#existing-installations).

The [Android 15 x86_64 emulator evidence](https://github.com/remtoec/TimeLapse/actions/runs/49681802413/artifacts/16947565814) includes a retained private file after the same-key debug upgrade fixture and a passing 72.151-second instrumentation run. It exercised MediaStore JSON round-trip, reordered and renamed JPEG matching, missing files, invalid references, cancellation, framing groups, restoration of a tilted sky and a kept meteor, merging and exports. The test invokes the transfer logic directly. System picker dialogs, USB and physical ARM64 performance remain untested. Independent ffprobe decoding counted 60 H.264 frames at 30 fps, 360 × 480 and 2 seconds in each of the four MP4s.

## Verified build cf5bb4ed

[Actions run 49679526443](https://github.com/remtoec/TimeLapse/actions/runs/49679526443) built [TimeLapse Astro 2.9](https://github.com/remtoec/TimeLapse/actions/runs/49679526443/artifacts/16944873795). The downloaded APK passed checksum, APK signature, ZIP alignment and ARM64 ELF alignment checks. It has one launcher, package `com.dan.timelapse.astro`, version code 17 and target API 37.

* APK SHA-256 `9df449052f93c6e4bb13f2f47ec5a7bd6223d784ab91503b1aad7fe2d8d4d348`
* Certificate SHA-256 `36c401499c4ad61b610aec94aefb6da191686835375f745d9d8a0d1d06cf45ed`

This development certificate differs from the 2.8 build below. Android blocks a direct upgrade between those two packages. Preserve any installation containing private project data. See [signing and compatibility](../BUILDING.md#existing-installations).

The [Android 15 emulator suite](https://github.com/remtoec/TimeLapse/actions/runs/49679526443/artifacts/16943829163) passed in 89.775 seconds. It checked import, scan, candidate list and merge actions, reusing the same cached thumbnail during a forward and reverse step, grouped import, recovery, tilted geometry, photo exports and four MP4s. Independent ffprobe checks returned H.264, 360 × 480, 60 frames at 30 fps and 2 seconds for each movie. The emulator used the x86_64 debug build. Physical ARM64 timing, heat and codec behavior remain unmeasured.

## Verified build 3a6e7f02

[Actions run 49677602282](https://github.com/remtoec/TimeLapse/actions/runs/49677602282) built [TimeLapse Astro 2.8](https://github.com/remtoec/TimeLapse/actions/runs/49677602282/artifacts/16943859570). The extracted APK matched its checksum. The package is `com.dan.timelapse.astro`, version code 16, with one launcher and target API 37. APK signature, ZIP alignment, and all three ARM64 libraries passed the 16 KB checks.

* APK SHA-256 `0c001205abd3fc26d8cd499434af74f81ae4331bcc579021f964eb15d9ef5c73`
* Certificate SHA-256 `8a2f0a7558edb6dd6327485f12ba1d0a0da4af4dbabe4a5a787e605a8e67a4a8`

The certificate differs from the published 2.6 development build. See [compatibility](../BUILDING.md#existing-installations) before installing.

The [Android 15 emulator test](https://github.com/remtoec/TimeLapse/actions/runs/49677602282/artifacts/16945185580) passed in 68.894 seconds. On a synthetic portrait photo, the test dragged the centre and right handle, scanned, cleared the live analysis, restored the automatic save, verified the tilt and candidate, checked the manual file was unchanged and completed a merge. The four test videos decoded with ffprobe as H.264 at 360 × 480, 30 fps, 60 frames and 2 seconds each. These checks cover x86_64 debug execution. They do not measure Samsung hardware performance.

## Verified build 6543a9f0

[GitHub Actions](https://github.com/remtoec/TimeLapse/actions/runs/49505629042) passed the Android 15 export suite and produced one Astro APK artifact. Local checks confirmed one launcher, the Astro package and label, ARM64, API 37 and 16 KB alignment.

## Verified build 69375109

[Actions run 49503971623](https://github.com/remtoec/TimeLapse/actions/runs/49503971623) produced both ARM64 packages. The downloaded checksums, APK signatures, version code 14, target API 37, package IDs, ZIP alignment and 16 KB ELF segment alignment for all three bundled libraries were verified independently. See the [signing limitations](legacy-builds.md#studio-26-installation-compatibility).

| Variant | APK SHA-256 |
| --- | --- |
| [Studio](https://github.com/remtoec/TimeLapse/actions/runs/49503971623/artifacts/16859869661) | `775c20caf3d5036715c77caa18435483fba33422100ad16935409acaa50e8911` |
| [Astro](https://github.com/remtoec/TimeLapse/actions/runs/49503971623/artifacts/16860074579) | `7390b6b3e6974cc58e1ed8c327379a0a2f690d1068466144f0d064c33e8f9180` |

The [Android 15 emulator run](https://github.com/remtoec/TimeLapse/actions/runs/49503971623/artifacts/16862285351) passed in 70.372 seconds. Screens 7 and 8 show the new sky line and context guide at 1080 × 2340. The test dismissed the guide, scanned three synthetic frames, checked the blue streak, made review decisions and exported the merged photo. The four MP4 files were independently read with ffprobe, each H.264 at 360 × 480, 60 frames, 30 fps and 2.000 seconds. The emulator uses a debug x86_64 package. Android 17 hardware encoding, Samsung layout and installation still require a physical phone. Download the artifacts before GitHub retention expires.

## Verified build 26ec1746

[Actions run 49501343742](https://github.com/remtoec/TimeLapse/actions/runs/49501343742) generated two ARM64 APKs. Both downloads passed checksum, signing, ZIP alignment and 16 KB ELF load segment checks. APK artifacts require GitHub sign-in and expire after 30 days. See [installation compatibility](legacy-builds.md#studio-25-installation-compatibility).

| Download | SHA-256 of extracted APK |
| --- | --- |
| [Studio](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16860126885) | `d6d6f2e692858b6cc77d09d4afe342a9329b437462130eedabc88ced897fc4b7` |
| [Astro](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16859549342) | `b6e2fe9c227a854a5e8de05596e199387d89f1da2661469b2972ed645323a0e3` |

The [Android 15 emulator test](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16860650911) passed in 64.707 seconds. The [synthetic tripod screenshot](screens/meteor-finder.png) shows the detected blue streak with a stationary branch extending above the sky limit. Only the middle exposure appeared in the shortlist. The test checked the location of all detected lines, then verified blue signal along the expected path in the decoded Add composite. FFprobe reported 60 frames per movie at 30 fps, 360 × 480 and 2.000 seconds. All four AVC movies decoded without FFmpeg errors. The evidence ZIP expires after 14 days. The emulator uses x86_64 and synthetic images. Physical Android 17 and real camera data still require validation.

## Verified build b937ac84

[Actions run 49498136074](https://github.com/remtoec/TimeLapse/actions/runs/49498136074) produced two ARM64 packages with the same grouping feature. GitHub requires sign-in. APK artifacts expire after 30 days. See [installation compatibility](legacy-builds.md#studio-24-installation-compatibility). The downloaded APKs matched the checksums below and passed signature verification, 16 KB ZIP alignment and load segment checks on all three libraries. Local debug lint reported 0 errors and 156 warnings.

| Download | SHA-256 of extracted APK |
| --- | --- |
| [Studio](https://github.com/remtoec/TimeLapse/actions/runs/49498136074/artifacts/16859466503) | `27b7571b5428f8bc5f9a5bfda766cac6f434a7a4eb6047ae90da5aaa76c1021f` |
| [Astro](https://github.com/remtoec/TimeLapse/actions/runs/49498136074/artifacts/16859566560) | `921a332ae023c1e729027c51df6329e3432e81af7f668ac17936dcd6f7c4ba09` |

The Android 15 emulator test passed in 84.812 seconds. [See the group chooser](screens/framing.png) or download the [test evidence](https://github.com/remtoec/TimeLapse/actions/runs/49498136074/artifacts/16859397250) within 14 days. FFprobe counted 60 frames at 30 fps in each of four 360 × 480 AVC movies. FFmpeg decoded all four without errors. ADB collection now compares SHA-256 digests and retries interrupted transfers.

The Android test uses six locally generated JPEGs. Two camera views alternate and one image has no foreground detail. After grouping, the test taps the first thumbnail row, verifies that the timeline contains three photos and the active set contains two, saves, reopens and uses Show all. The complete timeline has six photos and the original manual exclusion remains in effect. Inputs are provided directly to the activity. The actual Android document picker and real USB import remain device tests.

## Verified build 7afc9630

[Actions run 49494722892](https://github.com/remtoec/TimeLapse/actions/runs/49494722892) built both 2.3 ARM64 variants. After download, both extracted APKs matched their checksums and passed signature and 16 KB ZIP and native library alignment checks. The artifacts are retained for 30 days and require GitHub sign-in. [Installation compatibility](legacy-builds.md#studio-23-installation-compatibility) explains how to choose one.

| Download | SHA-256 of the extracted APK |
| --- | --- |
| [Studio](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/artifacts/16857841972) | `4ee25cf4a0553172ec58f0f6c314836a24f29284d625b14c47b50a9e46b7e294` |
| [Astro](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/artifacts/16857567449) | `5f35e75c38a8ef6a6cc21268a5fcf0536f1add9195922a655f664a9129d47915` |

The first Android 15 test run reported success in 56.814 seconds. The emulator disconnected while ADB copied the evidence back, so the collection step failed. The [rerun](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/attempts/2) passed at the same commit with 58.024 seconds of instrumentation time. Use the [complete evidence ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49494722892/artifacts/16857697241) within 14 days. The earlier partial artifact has the same name. The [Finder screenshot](screens/meteor-finder.png) shows a single unreviewed candidate in the second exposure. FFprobe counted 60 H.264 frames per movie at 360 × 480, 30 fps and 2.000 seconds. FFmpeg decoded all four movies without errors.

The test bypasses the Android folder picker. Only the Add merge choice goes through the complete Finder flow in this test. The animation fixture checks MP4 output separately. Real-world detection accuracy and hardware encoding on the Galaxy S25 Ultra remain device tests.

## Verified build e4b01396

[Actions run 49459335430](https://github.com/remtoec/TimeLapse/actions/runs/49459335430) passed the build and Android 15 emulator jobs. Sign in to GitHub to download the [Studio ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49459335430/artifacts/16842331979) within 30 days and the [emulator evidence](https://github.com/remtoec/TimeLapse/actions/runs/49459335430/artifacts/16841787315) within 14 days. See [installation compatibility](legacy-builds.md#studio-22-installation-compatibility) before updating. The extracted APK matched the checksum file and passed `bash tools/verify-apk.sh` including signature, ZIP alignment and ELF load segments for all three ARM64 libraries.

SHA-256 of app-studio.apk

```text
60947ad01b5166429cc8fe38295ca9ebadfe62077127a5fb764346befc05cf72
```

The x86_64 instrumentation test passed in 49.975 seconds. The [initial screen](screens/start.png), [timeline](screens/timelapse.png) and [settings](screens/trail-video.png) measured 1080 × 2340. The [split view](screens/landscape.png) measured 2340 × 1080. The test checked the export button's entire rectangle in both orientations and again upon returning to portrait. Two still images decoded. Independent FFprobe counts for all four MP4s were 60 H.264 frames each at 360 × 480, 30 fps, 2.000 seconds. FFmpeg decoded each file without errors using `-v error -xerror -f null` on output.

These are English emulator captures with synthetic source files. Screen size does not set movie resolution. Physical Android 17, the Hong Kong locale on One UI, sustained hardware encoding, real folder import and quality on the Hokkaido photos still require device testing.

## Verified build 71be0582

[Actions run 49457175058](https://github.com/remtoec/TimeLapse/actions/runs/49457175058) passed both the ARM64 build and x86_64 emulator job. GitHub requires sign-in for artifact downloads. The [Studio APK ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49457175058/artifacts/16840459733) has a 30-day retention period. The [emulator evidence ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49457175058/artifacts/16840741836) has a 14-day retention period. When an artifact expires, use a newer successful build or rebuild from the commit hash above. A different development certificate can prevent in-place updates.

The extracted app-studio.apk checksum was independently verified against the runner's checksum file. The APK signature, ARM64 packaging and 16 KB alignment were also checked after download. SHA-256 of the APK inside the ZIP follows.

```text
f2f65c764a2003a5ee90366b9da825a0871540ce23cf33999061e223f0650464
```

The emulator test passed in 47.672 seconds on Android 15. Both still outputs decoded. FFprobe independently counted 60 H.264 frames in each of the four MP4s, 360 × 480, 30 fps, 2.000 seconds. FFmpeg decoded all four files to the null output without errors. [Timelapse screen](https://github.com/remtoec/TimeLapse/blob/ff6e9a3/docs/screens/timelapse.png) and [trail settings](https://github.com/remtoec/TimeLapse/blob/ff6e9a3/docs/screens/trail-video.png) were captured from the emulator with synthetic inputs.

The test loaded fixture metadata directly, including one exclusion. It bypassed the document picker and automated meteor analysis. The emulator was running a debug build with the same Studio code. This validates real Android file creation and decoding in that configuration. Physical S25 Ultra hardware encoding, Samsung Gallery, real OM-1 data, 4K, HEVC and sustained 435-frame exports remain device checks.
