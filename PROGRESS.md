# TimeLapse development record

## 2.26 Local detection, protected areas and filtered review

* **IMPLEMENTED AND TESTED** — [Verified APK and Android 15 emulator results](docs/video-export.md#verified-build-951fb9ae). Restored polygon, brush, eraser, inversion and transparent output checks passed. Inspected mask and queue screenshots. Both interruption recovery tests passed. All four AVC clips decoded with the expected 60 frames each.

* **IMPLEMENTED AND TESTED** — Detector revision 2, adaptive local thresholds and matching shorter fragments of recurring branches. The previously failing changing-sky regression now detects the planted streak. The tripod scene passed six JPEG settings from quality 80 to 100 with eight alignments, one hit and zero extra proposals at each setting. The separate mixed sequence still found two meteors among six proposals. Raw line scores alone cannot identify a meteor.
* **IMPLEMENTED AND TESTED** — 25 JVM tests passed, including fragment containment, crossing and moving exceptions, decision filters, multiple streaks per photo and hidden repeats. The full native test run with FULL_ASTRO=1 passed including the 20 MP registration and stack fixtures. Local ARM64 assembly and Android instrumentation compilation passed. Debug lint reported 0 errors and 190 warnings. New warnings include draw allocations, custom touch accessibility and string formatting.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Evaluate thin branches, drawn masks, long filenames, missed streak tracing, translated layouts, touch precision and thermal behaviour on the S25 Ultra. Back up projects before switching hosted builds. Completed scans still load. Interrupted older scans require a fresh analysis.

### Changing-sky comparison

The experiment isolates the line stage with known identity alignment. It uses 720 × 960 synthetic grayscale frames, a variable bright region, a stationary branch, Gaussian noise and a thin 60-pixel-high streak at 24 seeded positions per contrast. Each target is compared with a corresponding control without the streak. A match requires length above 25 pixels and midpoint error under 22 pixels. The same controls are reused across contrasts. These deliberately difficult glare scenes are not an estimate for real OM-1 photos.

| Added intensity on an 8-bit scale | 2.25 hits | 2.26 hits | Extra proposals in 2.26 | Control proposals in 2.26 |
| --- | --- | --- | --- | --- |
| 4 | 0/24 | 0/24 | 0 | 0 |
| 6 | 0/24 | 23/24 | 0 | 0 |
| 8 | 0/24 | 24/24 | 0 | 0 |
| 12 | 0/24 | 24/24 | 0 | 0 |

Run from the repository root with host OpenCV 4 development packages. The original regression is in tests/tripod.cpp. The comparison prints observations for both detector revisions.

```bash
tmp=$(mktemp -d)
git show cbbfde7:app/src/main/cpp/sky.hpp > "$tmp/sky.hpp"
for headers in "$tmp" app/src/main/cpp
do
    g++ -I"$headers" -I/usr/include/opencv4 -std=c++17 -O2 tests/local_sky.cpp \
        -lopencv_calib3d -lopencv_imgproc -lopencv_core -o "$tmp/sweep"
    "$tmp/sweep"
done
```

## 2.25 Responsive editor and meteor review

* **IMPLEMENTED AND TESTED** — [Editor layout](docs/editor-layout.md), collapsible controls, pinned filmstrip, adjustable viewer, output summary and streamlined meteor review. All 23 local JVM tests passed. ARM64 assembly and Android test compilation passed. Debug lint reported 0 errors and 183 warnings.
* **IMPLEMENTED AND TESTED** — [Workflow and APK](docs/video-export.md#verified-build-c41518ad). Android emulator workflow and both recovery tests passed. Inspected synthetic portrait and landscape captures and decoded four AVC videos.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check physical Galaxy ergonomics, accessibility, translated layouts, keyboard and low-light contrast. Hosted signing differs from 2.24. Back up before switching.

## 2.24 Selective aircraft and satellite masks

* **IMPLEMENTED AND TESTED** — [Final workflow and verified download](docs/video-export.md#verified-build-67f5e1ba) passed with the isolated recovery fixture. Screen replacements during grouping and video encoding, independent force-stops, four decoded AVC clips and portrait and landscape captures passed.

* **IMPLEMENTED AND TESTED** — 23 JVM tests passed. The expanded host suite passed including 20 MP registration and stacking. Trail tests cover both intensity and lighten paths, tile boundaries at rows 128 and 256, protected crossings and two decay factors. Android test compilation, ARM64 assembly and debug lint passed with zero errors and 168 warnings.
* **PARTIALLY IMPLEMENTED** — The optional filter operates on explicit Aircraft and Satellite labels. A marked streak in the base requires a different first image. Overlapping unprotected stars can lose a segment. Check the result at original size on a real tripod sequence.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check the real Hokkaido photos under a slope, mixed exposures and thermal limits. No physical Samsung device was available.

### Cost of suppressing a crossing

Run `bash tests/run.sh` for the deterministic 1296 × 972 control in tests/trail_mask.cpp. It accumulates 24 exposures with 501 moving stars, including a deliberate crossing. Five exposures have one added vertical streak each. The mask follows the exact injected coordinates with a four-pixel radius. Counts compare only the final red channel against the corresponding clean image.

| Style | Extra bright pixels before masking | Extra bright after masking | Dimmer than clean | Lit control pixels |
| --- | ---: | ---: | ---: | ---: |
| Progressive | 8,575 | 0 | 42 (0.083%) | 50,564 |
| Comet, 0.93 decay | 8,548 | 0 | 54 (0.107%) | 50,564 |

These are pixel counts on a specific synthetic case. They do not measure lost flux, detection precision, visual quality or performance on a real flight path. The gaps are local and can be visible even when the total fraction is small.

## 2.23 Live MP4 export

* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Video encoding uses an application-scoped worker and snapshot of group, selection, export settings and sky. A new screen can attach to the running job. Process death requires a fresh encode. The host build and emulator screen replacement passed with 30 encoded frames, one excluded frame and a restored 3 Mbps setting. The separate recovery test encountered the shared fixture issue described below. Test real One UI screen-off limits and HEVC.

## 2.22 Live grouping

* **IMPLEMENTED AND TESTED** — The Android 15 all-mode test passed with pause, screen replacement, stale cancellation and grouping completion. The separate recovery test failed when it assumed Last scan still held meteor data. The 2.24 instrumentation fix uses an independent expected scan file. A grouped timeline legitimately replaces the automatic save.

## 2.21 Compare scan settings

* **IMPLEMENTED AND TESTED** — 21 JVM tests and [Android 15 tests](https://github.com/remtoec/TimeLapse/actions/runs/49810910381/artifacts/17006328691) passed. Confirmed threshold comparison after portable relinking, legacy handling and retained review decisions. Both process checks passed. Four AVC clips each decoded to 60 frames at 30 fps and 360 × 480.

## 2.20 Moving tracks

* **IMPLEMENTED AND TESTED** — [Artifact and emulator checks](docs/video-export.md#verified-build-2bf3513c) passed, including decoded playback, restart after two separate force-stops and Full HD+ captures. ARM64 hardware behaviour still needs a physical device.

* **IMPLEMENTED AND TESTED** — Local ARM64 assembly, 19 JVM tests and Android test compilation passed. Debug lint reported 0 errors and 168 warnings.

* **IMPLEMENTED AND TESTED** — MotionTest replays six rounded detections from the synthetic JPEG fixture. Frames 3–6 receive the steady-motion label. The injected streaks in frames 2 and 7 retain their original labels. Tests also check reverse order, uneven intervals, crossing objects, repeated positions, missing detections and manual decisions. Raw native precision on the original fixture remains 2/6. A label does not prove the physical identity of a moving object.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Evaluate consecutive OM-1 exposures including persistent meteor trains, missing EXIF, branches moving in wind and lens distortion. Check the small-screen labels at large font sizes.

## 2.19 Feathered horizon

* **IMPLEMENTED AND TESTED** — [ARM64 artifact](docs/video-export.md#verified-build-e5161287), local assembly, 17 JVM tests, instrumentation compilation, debug lint and the extended native suite passed. Synthetic masks checked both scales and isolated alpha. Zero is the default. Stills only.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Inspect a real low meteor near the trees and snow in preview and original-size export. Moving subjects in a separately selected foreground can still leave double edges.

## 2.18 Background stacking

* **IMPLEMENTED AND TESTED** — Host native suite passed, including invalid warp borders, foreground rejection, outlier clipping, tripod JPEG checks and the full-resolution synthetic stack below. Local ARM64 assembly, Android test compilation and 17 JVM tests passed. Debug lint reported 0 errors and 168 warnings, including a suggestion to count reclaimable cache space. The stack checks currently free space.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check peak rotated JPEG memory, cache throughput, cancellation on large files, high-contrast terrain edges and variable exposure on the phone. No real Hokkaido accuracy was measured.

### Reproducible cloud CPU measurements

Use a Linux host with OpenCV 4 development headers. Run from the repository root.

```sh
for name in bench stack; do
  g++ -std=c++17 -O3 tests/$name.cpp -I/usr/include/opencv4 -lopencv_calib3d -lopencv_imgproc -lopencv_core -o /tmp/$name
done
for frames in 100 500 1000 3000; do /tmp/bench "$frames"; done
/tmp/stack
```

The 2.17 trail kernel ran with two OpenCV threads on three reused 5184 × 3888 RGBA buffers. Each row used a fresh process. Compilation and other benchmarks overlapped some runs, including running 1,000 and 3,000 concurrently. Throughput varies with contention.

| Trail frames | Seconds | Frames/s | Peak process RSS (KiB) |
| ---: | ---: | ---: | ---: |
| 100 | 30.3401 | 3.296 | 243,268 |
| 500 | 111.080 | 4.501 | 243,148 |
| 1,000 | 296.889 | 3.368 | 242,984 |
| 3,000 | 696.622 | 4.307 | 243,088 |

The 2.18 host test combines eight synthetic neighbours with a reference at the same dimensions. It injects a bright line into the reference and a second streak into one neighbour. Both modes checked every pixel including the final 38-row strip and found zero values outside ±1 RGB or with incorrect alpha. Median took 11.491 seconds and clipped mean 10.216 seconds. Combined process peak RSS was 173,016 KiB. A second run of the complete suite returned 5.432 and 8.027 seconds with 172,848 KiB peak, illustrating shared host timing variation. The test builds sample strips directly in memory. The Android path writes 644,972,544 bytes of temporary data for this size and sample count, plus a free-space margin.

These runs do not measure JPEG input, managed heap, disk I/O, Android bitmap copies, MediaCodec or phone speed. Process RSS includes libraries. Use the in-app diagnostics for actual device measurements.

### Independent full-resolution registration check

Run `FULL_ASTRO=1 bash tests/run.sh` with Python OpenCV and NumPy to include the stack and registration tests. The two 5184 × 3888 synthetic grayscale JPEGs use quality 95, seeded noise, 1,400 points, a stationary branch, ground and a transient line. A known rotation and ideal pinhole projection generate the second sky. The production detector and homography fit use reduced JPEG decodes. The test scales the matrix back using the app convention and measures Euclidean errors on a separate 47 × 24 grid. Fitted inliers are not the evaluation grid.

| Analysis | Inliers | Overlap | Fitted median, analysis px | Grid median, original px | Grid p95, original px |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1296 × 972 | 287 | 96.61% | 0.0152 | 0.0385 | 0.0863 |
| 2592 × 1944 | 323 | 96.61% | 0.0263 | 0.0151 | 0.0184 |

This is a favourable synthetic pair. Both grids met the one-pixel target. These tests exclude lens distortion, rolling shutter, colour processing and long sequences. They do not predict accuracy in real OM-1 exposures.

## 2.17 Composition recovery

* **IMPLEMENTED AND TESTED** — [Android 15 evidence](https://github.com/remtoec/TimeLapse/actions/runs/49751071015/artifacts/16976542500) includes interrupted group replay, changed-file refusal, group assignments and exclusions. Both process recovery tests passed. FFprobe decoded 60 frames in each of four two-second 360 × 480 AVC movies at 30 fps.

* **IMPLEMENTED AND TESTED** — Local assembly, 17 JVM tests and instrumentation compilation passed. Debug lint reported 0 errors and 167 warnings. [Downloaded package verification](docs/video-export.md#verified-build-f29c795c).
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Resume grouping restores a saved list after cancellation or interruption. Check repeated cancellations on a large folder, removed USB storage, low storage and process death on One UI.

## 2.16 Video restart

* **IMPLEMENTED AND TESTED** — Android 15 emulator tests passed after an intentional force-stop during video work and fresh 60-frame export. The scan recovery check also passed.

* **IMPLEMENTED AND TESTED** — 17 JVM tests, local assembly, Android test compilation and [download checks](docs/video-export.md#verified-build-3f3acf71) passed. Debug lint reported 0 errors and 167 warnings.
* **PARTIALLY IMPLEMENTED** — A private snapshot supports restarting an interrupted export at frame zero. Recovery validates headers and space and can recognize an already published output. Matching dimensions do not establish byte identity. An in-progress encoder is still Activity-owned.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check foreground timeouts, removal of external storage and free space under One UI. Verify pending MediaStore behavior if interrupted while copying a large movie.

## 2.15 Meteor layer and landscape

* **IMPLEMENTED AND TESTED** — [Android 15 integration and ARM64 package checks](docs/video-export.md#verified-build-d577c0e3) passed, including a transparent PNG read back from MediaStore and a separate foreground in a linear-light composite.

* **IMPLEMENTED AND TESTED** — Native tests checked the linear blend, transparent boundaries and exact RGB agreement with black residual output. All 17 JVM tests and local ARM64 and Android test builds passed. Debug lint reported 0 errors and 163 warnings.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check the independent foreground, dark edges in third-party PNG viewers, original-size memory and color on real photos. [Status of the complete requested scope](docs/FEATURES.md).
* **PARTIALLY IMPLEMENTED** — The linear option assumes sRGB, subtracts a local offset and rolls off highlights. Storage and interpolation remain 8-bit. Custom foreground applies only to stills and clean backgrounds. There is no automatic seam correction.
* **BLOCKED** — Ordinary hosted keys change between builds. Protect any private projects before replacing an installation.

## 2.14 Bulk import and phone benchmarks

* **IMPLEMENTED AND TESTED** — Android 15 synthetic tests passed for skipped files, duplicate identity and preference, resolution and time gaps. The cycled decode test inspected the published JSON for expected metrics and checked for private filenames and paths.

* **IMPLEMENTED AND TESTED** — 17 JVM tests, local ARM64 build, Android test compilation and [package checks](docs/video-export.md#verified-build-02ae6efc) passed. Debug lint reported 0 errors and 163 warnings.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Benchmark the 445-photo OM-1 selection, compare USB with internal storage and test the exclusion dialog at large font sizes. Benchmarks disclose cycling and exclude image bytes, path names and GPS.
* **PARTIALLY IMPLEMENTED** — Check files compares whole-file hashes and headers. It cannot detect every damaged pixel stream. Time gaps are suggestions. Photos with edited metadata will generally have different hashes.

## 2.13 Meteor Animation

* **IMPLEMENTED AND TESTED** — Android 15 emulator tests passed including a real process force-stop during matching, recovery under a different PID and decoding the synthetic streak through its rise and fall. [Animation controls](docs/screens/animation.png).

* **IMPLEMENTED AND TESTED** — 17 JVM tests passed including simultaneous arrivals, compressed gaps, capacity checks and fade timing. Local ARM64 assembly and instrumentation compilation passed. Debug lint reported 0 errors and 162 warnings. [APK record](docs/video-export.md#verified-build-76126a07).
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Verify sustained 4K playback, thermal load and overlap on the S25 Ultra. A cap can shift neighboring display times. The hold freezes the last image. An event at the movie boundary can be cut short. A physical capture time is never used to invent a flight path.
* **PARTIALLY IMPLEMENTED** — Unchanged animation frames reuse the rendered image. The single-source cache avoids retaining an entire sequence, but overlapping exposures can cause more JPEG reads.

## 2.12 Background scans, review and faint streaks

* **IMPLEMENTED AND TESTED** — [Android 15 evidence](docs/video-export.md#verified-build-0a6a736f) covers invalid input rejection, replacing the screen mid-scan, stale cancellation, Compare, Undo and Redo. All four movies decoded correctly. Local assembly, Android test compilation and 14 JVM tests passed. Debug lint reported 0 errors and 161 warnings.

* **IMPLEMENTED AND TESTED** — The native tripod test now requires correct registration of all eight pairs, one meteor and zero extras at JPEG qualities 100, 98, 95, 90, 85 and 80. All passed. The previous detector missed 90, 85 and 80. The separate JPEG sequence still had 2/2 recall and 2/6 raw precision including moving tracks. Median of registration medians was 0.48745 pixels. The original marked photograph was not used as a test fixture.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check background duration, screen-off thermal throttling, USB, notification permission, camera JPEG variation and comparison readability on the S25 Ultra. The storage estimate covers scan records. Opening every JPEG header adds provider I/O.
* **PARTIALLY IMPLEMENTED** — Application-level ownership covers meteor scans. Other long operations remain Activity-owned. Manual recovery covers interrupted meteor scans within the same detector schema. Import can still skip corrupt files before scan checks. A header check cannot guarantee a complete decode.
* **BLOCKED** — A persistent signing key for cross-run updates remains unavailable.

## 2.11 Interrupted meteor scans

* **IMPLEMENTED AND TESTED** — 2774d96e builds locally for ARM64. All 14 JVM tests passed. Debug lint reported 0 errors and 154 warnings. The native host suite passed, including 0/8 false branch frames and 1/1 injected meteor on the uncompressed tripod fixture. The separate JPEG sequence still has 2/6 raw precision. No detector changes in this build.
* **IMPLEMENTED AND TESTED** — [Android 15 emulator and ARM64 verification](docs/video-export.md#verified-build-2774d96e) passed. Two simulated interruptions, reuse of both measurement types, changed-source rejection, previous-scan retention and equivalent resumed results passed. All four test movies decoded to 60 frames each.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — [Resume scan](docs/studio.md#resume-a-meteor-scan) and [繼續掃描](docs/studio-hk.md#繼續篩選流星) use a private snapshot independent of the last completed analysis, manual save and portable backup. Test USB reconnection, Samsung process termination, wall time and temporary storage on the 445-photo folder. A resumed scan reads completed JPEGs again to check their contents.
* **PARTIALLY IMPLEMENTED** — Saved work survives worker interruption on disk. Foreground progress is still tied to the Activity. See [handover](docs/HANDOVER.md#interrupted-meteor-scans-in-211) for the next worker lifecycle and device tests.
* **NOT IMPLEMENTED** — Partial grouping and interrupted movie encoding cannot resume.
* **BLOCKED** — In-place upgrade across disposable development keys requires the original signer. Protect older installations and back up projects on 2.10 or later.

## 2.10 Portable projects and upgrade checks

* **IMPLEMENTED AND TESTED** — 8949735b adds content-based JPEG relinking, project JSON export and restore, editor settings and bilingual guidance. All 14 JVM tests passed. Debug lint reported 0 errors and 154 warnings. The [downloaded APK](docs/video-export.md#verified-build-8949735b) passed signature, checksum and 16 KiB verification.
* **IMPLEMENTED AND TESTED** — The Android 15 emulator retained a private file across a same-key debug update. Backup and relink tests restored a reviewed meteor and rejected missing inputs and invalid references. All four exported movies decoded to 60 frames each.
* **IMPLEMENTED AND TESTED** — Native synthetic tests passed. The tripod branch triggered in 0/8 comparisons. The faint line survived JPEG quality 95–100 and was missed at 80–90. A separate 12-frame test had a 0.48745 pixel median of registration medians, recall 2/2 and raw precision 2/6. Detector code is unchanged. These figures describe the fixtures only.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Exercise Android 17 document pickers, USB reconnection, cancellation and full-size 445-photo backups on the Galaxy. Record elapsed time and verify exclusions and kept streaks before discarding any data.
* **BLOCKED** — Ordinary 2.9 and 2.10 downloads have incompatible signing identities. No persistent key was available. A local throwaway-key test of the private job accepted the expected certificate and rejected a mismatch and a missing fingerprint. Protected signing and two consecutive physical updates still need verification.
* **NOT IMPLEMENTED** — Resuming a partially completed scan after process death. See [handover](docs/HANDOVER.md#portable-projects-in-210) for the checkpoint design.

## 2.9 Workflow and timeline

* **IMPLEMENTED AND TESTED** — [Handover](docs/HANDOVER.md) and task-based README landed first in ef4409e. The follow-up cf5bb4ed centralizes the bottom actions. Empty, excluded, unscanned, missing-base, manual trace, review, merge and export routes have JVM coverage. Direct analysis also asks before replacing existing decisions.
* **IMPLEMENTED AND TESTED** — All 14 local JVM tests passed. Debug lint finished with 0 errors and 152 warnings. Preview requests reject stale callbacks on an A → B → A sequence. The native host suite passed with the same synthetic tripod rejection and 2/6 JPEG line precision as 2.8. No detector thresholds changed.
* **IMPLEMENTED AND TESTED** — [Android 15 and artifact verification](docs/video-export.md#verified-build-cf5bb4ed) passed. The test checked the new action labels, cache reuse, scan recovery and all output modes. The downloaded development APK uses a different signing certificate from 2.8.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Verify thumb reach, the language layout with large fonts, peak memory and rapid back-and-forth scrubbing over the full OM-1 sequence. LRU thumbnail reuse does not remove full preview decoding or guarantee a particular playback rate.
* **PARTIALLY IMPLEMENTED** — Action gating covers the common selection and meteor prerequisites. Mixed resolutions, missing content grants and insufficient space can still reach worker checks. The next work is persistent signing, project portability, and job ownership across interruption. See the handover for tests.

## 2.8 Tilted sky, recovery and cleanup

* **IMPLEMENTED AND TESTED** — [One ARM64 download](docs/video-export.md#verified-build-3a6e7f02). The local build, Android test compilation and 11 JVM tests passed. Debug lint reported 0 errors and 154 warnings. Cleanup tests verify protection of active movies, unrelated files and both private saves.
* **IMPLEMENTED AND TESTED** — Host OpenCV tests passed, including both slope directions, streak detection, source and destination masking, denoising and trail rendering. The synthetic tripod case yielded zero branch detections across eight comparisons and recovered the injected streak. The 12-frame JPEG fixture recovered two meteors out of six line proposals with median frame residual 0.48745 analysis pixels. JPEG recompression at 90 or below still lost the faint example. These are synthetic host checks.
* **IMPLEMENTED AND TESTED** — The Android 15 emulator verified automatic group storage, [direct manipulation](docs/screens/sky.png), [scan recovery](docs/screens/meteor-finder.png), preserving the manual project and photo and video exports.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Verify finger placement on a zoomed OM-1 photo, reopening after USB reconnection, preview cleanup after leaving the classic editor and a full 435-frame export on Android 17.
* **PARTIALLY IMPLEMENTED** — One last completed scan and one manual project are available. No mid-scan continuation or automatic save of subsequent review edits. Updates still need a compatible certificate.

## 2.7 Unified Astro

* **IMPLEMENTED AND TESTED** — [One Astro package](docs/video-export.md#verified-build-6543a9f0) with six modes. The Android 15 test checks the installed name and package before export. The legacy Studio package is retired.
* **BLOCKED** — Existing private projects cannot cross package boundaries automatically. Updates from differently signed builds require the original key.

## 2.6 Studio help and sky preview

* **IMPLEMENTED AND TESTED** — 90 explanations in [English](docs/controls.md) and [Hong Kong Traditional Chinese](docs/controls-hk.md). All nine local JVM tests passed, including coverage of mode and field keys, nonempty English and Chinese text and translated topic titles. Debug lint completed with 0 errors and 152 warnings. The local Studio package and Android test sources built successfully.
* **IMPLEMENTED AND TESTED** — [Both ARM64 APKs](docs/video-export.md#verified-build-69375109) passed checksum, signing, package and native alignment checks. The [2.6 development certificate](docs/legacy-builds.md#studio-26-installation-compatibility) differs from 2.5.
* **IMPLEMENTED AND TESTED** — The Android 15 emulator displayed the [sky preview](docs/screens/sky.png) and [current guide](docs/screens/help.png), dismissed the guide and completed the scan, review and merge. The regression test covered both photo modes and four video outputs. All four MP4 files decoded to the expected 60 frames each.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Tap the help icon, tap a parameter label, or hold a Studio button. Menus explain modes and merge options. Review dialogs label the score, radius, opacity and classification. The pre-scan line follows the sky fraction in the viewer. Controls for decay, trail length, noise filtering and streak time depend on the selected effect.
* **PARTIALLY IMPLEMENTED** — The new copy covers Studio. Some technical errors and the separate classic editor still use their original wording. The Android 17 physical phone, larger fonts, TalkBack, manual tracing, the Hong Kong layout and the 445-photo batch still need device checks. Verify that the line follows a zoomed photo, the help opens without starting work, and the sky limit matches the scan. A private, persistent signing configuration is still needed for future in-place updates.

## 2.5 Fixed-tripod meteor screening

* **IMPLEMENTED AND TESTED** — The [Android emulator run](docs/video-export.md#verified-build-26ec1746) found the blue streak, excluded the stationary branch from the shortlist and verified the merged pixels. It also passed the existing grouping and video checks.
* **IMPLEMENTED AND TESTED** — In a synthetic 960 × 1280 tripod sequence, a stationary branch extended above the 75% sky limit. With the 2.4 detector and known motion it appeared in eight of eight comparisons and the faint blue streak was missed. With the revised detector, the branch appeared in zero of eight comparisons and the single injected streak was detected. A separate crossing-line test preserved both directions.
* **IMPLEMENTED AND TESTED** — Repeat filtering uses original camera coordinates and distinct exposures. JVM tests include intermittent repeats, reversed endpoints, a different meteor on a flagged frame, a short train, a moving track, different angles and duplicate proposals on one frame. The full JVM suite passed seven tests. Local debug lint reported 0 errors and 158 warnings.
* **PARTIALLY IMPLEMENTED** — Sensitivity to faint, narrow streaks depends on input quality. In the JPEG round trip below, the single blue streak survived at high quality only. In a separate 12-frame sequence the detector recovered both injected meteors and proposed four segments of a moving satellite-like track. Moving objects still need review. No calibrated probability of meteor identity is available.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check the original unmarked OM-1 JPEG and nearby frames on the S25 Ultra. The annotated example informed the synthetic geometry. No user photos were used as executable test fixtures or committed. Compare the number of shortlisted photos, recovered streaks, and fixed-position repeats before and after a fresh scan.

Run `bash tests/run.sh` with the documented OpenCV dependencies. The synthetic JPEG test encodes nine exposures, re-estimates star transforms and checks the eight non-reference frames. Every frame aligned at each tested quality. The JPEG settings refer to this encoder and scene only.

| JPEG quality | Blue streak detections | Additional lines |
| --- | --- | --- |
| 100, 98, 95 | 1 of 1 at each setting | 0 |
| 90, 85 | 0 of 1 at each setting | 0 |
| 80 | 0 of 1 | 1 |

[Tripod controls](docs/studio.md#tripod-sequences-and-faint-streaks) · [香港繁體中文](docs/studio-hk.md) · [Detector details](docs/video-export.md#tripod-detection-in-25)

## 2.4 Composition grouping / 按構圖分組

In Frames, run Group by framing after bulk import. Pick a representative image to restrict the timeline to that view. Show all restores the original sequence with existing manual exclusions. [English guide](docs/studio.md#group-a-mixed-folder-by-framing) · [香港繁體中文](docs/studio-hk.md#先按構圖分組)

* **IMPLEMENTED AND TESTED** — The [Android 15 emulator test](docs/video-export.md#verified-build-b937ac84) grouped six JPEGs into two repeated views and one single image, selected one group, retained a manual exclusion through save and reopen, and returned to the full sequence. The existing meteor and movie export checks passed. Five local JVM tests passed.
* **IMPLEMENTED AND TESTED** — The host OpenCV framing test compared 20 synthetic variants of the same view with moving stars, brightness changes and noise, plus 20 shifted views. Minimum same-view score was 0.90503 and maximum shifted-view score was 0.111317. Flat fields and an unbroken horizontal band produced no usable signature.
* **IMPLEMENTED AND TESTED** — The first detector rejected the shallow mountain profile on all 12 synthetic night JPEGs. Measuring changes in edge height across the image now groups 11 of 12 with the reference, including the two injected meteors. The heavy-cloud frame fell outside the group. Reproduce with `bash tests/run.sh`. Accuracy at other locations remains unmeasured.
* **IMPLEMENTED AND TESTED** — JVM tests cover nonadjacent matches, image size and orientation boundaries, ambiguous ties, empty fingerprints and 3,000 assignments using compact synthetic signatures. Timing 3,000 JPEG decodes remains a separate benchmark.
* **IMPLEMENTED AND TESTED** — With `FULL_FRAMING=1 bash tests/run.sh`, 11 of 12 synthetic 5184 × 3888 JPEGs matched the reference, including both meteor frames. This host check uses OpenCV reduced grayscale JPEG decode and area resizing to 324 × 243. The minimum matching score was 0.964757. The clouded image scored 0.476947. Android uses BitmapFactory and its exact sampling may differ.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Try a mixed OM-1 folder including repeated compositions and different nights. Check representative thumbnails, missed and incorrect matches, processing time, memory pressure, USB access and thermal behavior on the S25 Ultra. Similar framing can recur on different nights. Grouping does not measure sharpness or separate shooting sessions.
* **Limitations** — One framing at a time or all photos. There is no manual group join or split. Project selection and review state persist. Switching views resets transient undo history. Group labels follow initial encounter order, while the chooser lists the largest sets first.

## 2.3 Meteor Finder / 流星篩選

Choose **Meteor Finder → Scan** to screen a sequence before deciding on output. [English](docs/studio.md#screen-for-meteors-before-merging) and [香港繁體中文](docs/studio-hk.md) instructions cover review and export. [Implementation notes](docs/video-export.md#meteor-finder-in-23) cover the project format and reference check.

* **IMPLEMENTED AND TESTED** — On the Android 15 emulator, the automatic scan isolated the middle JPEG of three, Keep and Skip updated the review, and a JSON round trip preserved the accepted state. The test selected Add through the actual dialog and checked the streak in the decoded export. [Build and test record](docs/video-export.md#verified-build-7afc9630). Local Android lint reported zero errors and 151 warnings.
* **IMPLEMENTED AND TESTED** — The JVM grouping test covers multiple streaks per photo, excluded frames, deterministic ties, persistent tracks, empty results and shared acceptance state. The duration and sequence tests also passed.
* **IMPLEMENTED AND TESTED** — The host OpenCV run of `bash tests/run.sh` on 12 synthetic 1296 × 972 JPEGs reported a median of frame medians of 0.48745 px. Both injected meteors were found. Two of six raw proposals were meteors, with four proposals on a persistent track. This measures the raw detector before review on one controlled scene.
* **IMPLEMENTED BUT DEVICE TESTING REQUIRED** — Check a real OM-1 sequence for faint streaks, very wide lens distortion, failed registrations, frost, background choice and false positives. Physical Android 17 performance and timing remain unmeasured.
* **PARTIALLY IMPLEMENTED** — The automatic background check is bounded. An object on the final reference is part of the background. Choose a clean reference and rescan if needed. An unaligned photo has no automatic streak result. Use manual alignment and tracing.

## 2.2 Full HD+ editing

Studio now uses a stacked portrait workspace and a two-pane landscape workspace, an expandable picture, previous and next controls, a highlighted five-image strip, contextual field labels and a playback estimate above export. Capture-time statistics are recalculated when the selection or order changes. [English](docs/studio.md) and [香港繁體中文](docs/studio-hk.md) guides describe the controls.

| Check | Status | Evidence or next test |
| --- | --- | --- |
| Playback estimates | IMPLEMENTED AND TESTED | OutputPlanTest covers 435 inputs, stride, hold, fade, meteor duration, no selection and still output. |
| ARM64 build | IMPLEMENTED AND TESTED | Studio v10 targets API 37. Two local JVM tests passed. Debug lint reported 0 errors and 152 warnings. APK signature, checksum and 16 KB alignment checked. |
| Full HD+ layout and export | IMPLEMENTED AND TESTED | Android 15 emulator at 440 dpi, portrait and landscape. Four H.264 videos and two photos decoded. |
| Samsung display and controls | IMPLEMENTED BUT DEVICE TESTING REQUIRED | Check One UI display zoom, enlarged fonts, keyboard, cutout, gesture navigation and 3-button navigation on Android 17. |
| Updating Studio from CI build 71be0582 | BLOCKED | The signing key changed. See [installation compatibility](docs/legacy-builds.md#studio-22-installation-compatibility). |

The first portrait check failed on 0240ed48. The screenshot showed a launcher error and code inspection found a horizontal LinearLayout default with vertical sizing. e4b01396 initializes the portrait layout explicitly and lets the emulator settle after changing display density. Use the [test record](docs/video-export.md) to reproduce the checks.

## 2.1 export and navigation

The 2.0 controls were inside a long, partially visible scroll panel. Its initial output was a still and the same completion message appeared for both import and export. The new [Studio guide](docs/studio.md) describes the persistent mode selector, contextual Settings tab and output actions. [Video export](docs/video-export.md) explains the EGL submission path, MP4 validation and emulator coverage. The Studio variant can coexist with an older Astro install. See [installation](BUILDING.md).

## Build and import

The original checkout (660f239) used SDK 30, AGP 7.1.3, Gradle 7.2 and bundled native libraries. The cloud machine initially had a JRE and no SDK. The untouched wrapper failed to download Gradle. The new build uses JDK 21, Gradle 8.11.1, AGP 8.10.1, SDK 36 for compilation, target 37, NDK r28c, CMake 3.22.1 and OpenCV 4.12 from Maven Central. The old opencv folder is unused. No GPU processing backend has been benchmarked.

Use Folder for direct children of a document tree, or JPEG + for a new selection. Grant read access again if a provider revokes it. Sort, scrub or tap a thumbnail. Mark start and move to the other endpoint to exclude or restore a range. Inspect loads one original. Save project replaces one private project file. Classic editor preserves the older filter and video workflow.

Import drops duplicate URIs and unreadable headers. It cannot detect identical bytes behind different URIs. A truncated file may pass header validation. EXIF sorting uses camera local time to milliseconds and falls back to modified time, natural name and URI. Export requires common oriented dimensions.

## Hokkaido workflow

Choose Geminids Meteor Shower and Apply. Set Sky % from the top of the frame. Keep this value below the lowest part of the visible sky in the image if you intend to trace an irregular horizon. Analysis uses the entire rectangle above that line. For a long run try a smaller contiguous batch first. Pick a clear reference free of streaks. Auto ranks star count and contrast against mean brightness. It does not explicitly model frost or clouds. Maximum quality raises the analysis edge cap from 2048 to 4096. A 5184 pixel wide JPEG normally analyzes at 1296 or 2592 respectively.

1. Analyze. The reference itself does not produce candidates. Each other frame is matched directly to the reference using compact local maxima, weighted centroids, triangle votes, RANSAC and geometric rematching. Tap Aligned for a half-opacity overlay. Tap Original to return. Residuals use analysis pixels. If a match fails, choose Manual alignment and tap four widely spaced stars in the same order on the two images. A four-point fit has no independent validation. Verify the overlay.
2. Horizon accepts one left-to-right stroke. Export restores the reference below the curve. The cyan lines are preview guides. The percentage is a hard lower limit. A new analysis replaces the previous mask and review. Save project first.
3. Review the line proposals. No candidate starts accepted. Scores measure line coverage, contrast and length, and do not estimate meteor probability. Adjacent collinear streaks get a persistence warning. Check Crop and Bright crop. Class and acceptance are separate. Reject a bad segment and use Trace on the source frame to draw a replacement. Adjust the extraction radius and opacity. Save project includes the review and alignment. Metadata exports filenames, settings and analysis to Downloads/TimeLapse. Benchmark reports omit names, photographs and GPS.
4. Preview and export. Add and Screen use positive per-channel differences inside the feathered streak corridor. Residual on black isolates signal. The reference can retain transient objects. Optional noise reduction averages up to eight nearby aligned samples in 128-row strips, ignoring deviations over 18 levels in any channel. This is an 8-bit clipped average, not a median or statistical sigma clip. Ground averaging uses stationary samples below the horizontal cutoff. Hand-drawn protection restores reference pixels. Save background omits added meteors. JPEG and PNG go to Pictures/TimeLapse. A result with layers is a composite.
5. Choose the top mode selector for trails, timelapse or meteor animation. Settings shows the applicable style selector. Use stride 1 for animation. Trail modes never align stars. The first included image anchors the landscape. Set the sky cutoff separately before export. Progressive accumulates all frames. Comet decays excess above the anchor. Fixed window merges the current half-window and the preceding half-window, so history ranges from approximately half to the full requested length. Build and fade adds a two-second return. Use Reverse then Sort to reverse a trail sequence.
6. Meteor animation uses accepted lines and the original reference, additive blend and EXIF time when complete. Otherwise it spaces by sorted frame index. Visibility controls the chronological and fade styles. Accumulation adds each event once. Duration excludes final hold. Timelapse uses one output per retained JPEG, no interpolation. Optional median-based channel smoothing limits corrections to 0.8–1.25.
7. Movies go to Movies/TimeLapse after muxing and sample count validation. The selected dimensions are a bounding box with no automatic upscale. For a 4:3 source, 4K normally gives 2880 × 2160. A codec can round down to alignment. HEVC permits AVC fallback. 8K is capability gated and untested. Temporary space can reach approximately twice the encoded file size.

## Validation

- The initial checkout was master. The separate codex/android-cloud branch held the earlier build infrastructure. Its isolated signing workflow and native dependency verification were adapted for this branch. See BUILDING.md. Standard OpenCV MergeMertens replaces the old custom incremental fusion binding, so legacy HDR performance and appearance may differ.
- Host native tests require C++17, OpenCV core, imgproc and calib3d development packages and Python with NumPy and cv2. Run bash tests/run.sh. Tested with host OpenCV 4.10, Python OpenCV 5.1 and seed 731. The clean field produced 331 inliers with 0.0212 px median error. All 11 non-reference JPEGs registered. The median of per-frame medians was 0.48745 px at 1296 × 972. Raw line proposals contained 2 of 2 injected meteors and four satellite segments, giving 33% raw meteor precision. No blinking track or cloud proposal remained. This tiny test cannot establish real-world precision or full-resolution residuals. The generator rounds star centres between exposures.
- Synthetic assertions cover blank field rejection, both streaks, untouched lower foreground, channel ordering, comet decay and sky-only averaging. JVM tests cover filename magnitude and case. Android builds verify signatures, packaged ABI, required library dependencies, JNI symbols and 16 KB alignment.
- Compile tests/bench.cpp with the same flags as tests/run.sh. A two-worker x86 cloud run with 100 in-memory 5184 × 3888 RGBA frames, 75% sky and exponential decay took 30.9597 s, 3.23 fps, peak process RSS 243156 KiB. No file I/O or video encoding was included. No Galaxy performance measurement is available.
- Generate individual benchmark sets with python3 tests/sequence.py OUTPUT --count N --full for N in 100, 500, 1000, 3000. Run Benchmark JPEG in Studio to measure decode and orientation. It samples heap use after each decode. Large JPEG runs, memory growth over long sessions and device thermals remain unmeasured.

## Remaining work and next validation

Install the debug APK on ARM64 Android 17. Start with the 12 generated JPEGs and then a short real OM-1 subset. Verify SAF persistence, EXIF orientation, manual trace, overlay and the exported full-size foreground. Check Surface input, codec choice, frame count, playback, colors, pause, cancellation, screen-off service limits and USB removal. Repeat with increasing dataset sizes before running a full shower. Profile CPU vs GPU on the actual phone before adding compute shaders.

The Studio worker runs while the Activity remains alive. The foreground service holds a timed wake lock and handles cancellation and platform timeout. Process death can interrupt work and leave cache or pending MediaStore items until cleanup. Save and reopen a single project manually. There is no automatic export checkpoint or recent-project list. The importer handles direct folder children only. A damaged or disconnected source can abort a job. Performance profiles bound OpenCV thread counts. Memory pressure stops jobs at frame boundaries. There is no full dynamic memory budget.

Outstanding features include calibrated lens and spherical registration, full-resolution refinement and global keyframes, automatic sky segmentation and brush/polygon editing, full background statistics, faint and blinking track modeling, linear high-bit-depth and transparent output, trail gap interpolation and object removal, independently selectable static foreground, advanced animation timing, GPU benchmarks, stabilization in Studio, full Hong Kong localization and accessibility testing. The classic editor retains its own legacy path. The original 2.0 evaluation was host-only. See the 2.1 export test record for newer results.

Debug lint completed with 0 errors and 140 warnings, including deprecated APIs, view accessibility and localization. The debug and benchmark APKs use development certificates. The protected manual signing job requires the workflow on master and configured secrets. No private signing was requested or used.

## Build e817b285

[Actions run 49453038234](https://github.com/remtoec/TimeLapse/actions/runs/49453038234) verified and uploaded [debug](https://github.com/remtoec/TimeLapse/actions/runs/49453038234/artifacts/16838333912) and [benchmark](https://github.com/remtoec/TimeLapse/actions/runs/49453038234/artifacts/16839745701) ZIPs. The debug APK inside the CI ZIP has SHA-256 `cd94abb181b66264ccf63807d9d7f2991e5580e1a57cf72400ccec0d073ba25d`. The local APK has a different development signer.

Additional x86 host stress test with Python OpenCV 5.1 and one OpenCV thread. Each process repeatedly decoded the 12 JPEGs from tests/sequence.py in sorted order with cv2.imread in color, released each image before opening the next, and sampled Linux process peak RSS via getrusage. A separate build shared this host. The measurements include file reads and JPEG decoding. They exclude Android, SAF, alignment and encoding.

| JPEG size | Cumulative decodes | Seconds | Frames/s | Peak RSS KiB |
| --- | ---: | ---: | ---: | ---: |
| 1296 × 972 | 100 | 2.69 | 37.18 | 56376 |
| 1296 × 972 | 500 | 13.60 | 36.76 | 56376 |
| 1296 × 972 | 1000 | 25.40 | 39.37 | 56376 |
| 1296 × 972 | 3000 | 76.61 | 39.16 | 56376 |
| 5184 × 3888 | 100 | 46.42 | 2.15 | 169112 |

No test has yet loaded thousands of distinct originals. The application benchmark should be used to collect phone measurements.

The local unsigned release build completed R8 and resource shrinking. The release APK passed 16 KB ZIP and ELF checks. No release was published. Debug, benchmark and release share the original application ID. Astro and Studio each use independent IDs. Use the same development certificate for updates.

## Studio build 71be0582 verification

The first hosted build encountered Maven Central rate limiting. CI now uses a Google-hosted Central mirror first. An initial emulator launch failed to find the AVD. The script now specifies its directory and checks for the AVD before starting. [The final run](https://github.com/remtoec/TimeLapse/actions/runs/49457175058) succeeded. Studio's visible export action produced two stills and four verified MP4s from synthetic portrait inputs on Android 15. Each movie decoded to 60 frames at 30 fps. Local debug lint finished with 0 errors and 138 warnings. See [verified APK, test artifacts and limitations](docs/video-export.md#verified-build-71be0582). The next verification step is a real S25 Ultra portrait export and playback in Gallery.
