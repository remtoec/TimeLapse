# TimeLapse Astro engineering handover

## Start with the photograph

The owner imports a mixed DCIM folder, picks one fixed tripod view, reviews faint potential meteors and exports a still or movie offline. A typical project has 445 portrait JPEGs, 435 usable, each 3888 × 5184. One ARGB image takes about 77 MiB before rotation, OpenCV buffers or encoder surfaces. Reviewing 435 images in sequence would mean 33 GiB of decoded pixels if retained together. Retain the selection, a small preview working set and compact measurements. Give the user a way back to every original.

The most costly mistakes are losing a night of review, looking at an old preview under a new filename, excluding the real meteor because a tree was flagged in the same exposure, and discovering an invalid export only after waiting. Prioritize preventing those mistakes. Preserve one Astro launcher, one APK, both languages and the offline classic editor. Keep the existing View hierarchy while improving its state and data boundaries.

## Starting point at 2.8

The last documented milestone is b458c45 on codex/astro-arm64. Read [the workflow](../.github/workflows/android-build.yml), [build notes](../BUILDING.md), [progress](../PROGRESS.md) and [export evidence](video-export.md). Android package com.dan.timelapse.astro and Kotlin namespace com.dan.timelapse differ intentionally. Studio is the internal launcher class. Keep JNI names, saved mode ordinals and legacy JSON defaults stable.

| Responsibility | Starting files | Finding |
| --- | --- | --- |
| Timeline and SAF | Studio.kt, Sequence.kt, Compositions.kt | Every show call clears all five thumbnails and schedules a source decode plus five thumbnail decodes. Neighbouring windows overlap. Frame identity alone cannot distinguish A → B → A requests. |
| Workflow | Workspace.kt, StudioLayout.kt, MeteorFinder.kt | Empty timelines still show Export. Scan looks secondary to an unavailable merge. An unreviewed clip can reach renderer validation late. |
| Processing | Astro.kt, Review.kt, Movie.kt, sky.hpp | Sky alignment and stationary trails use different coordinates. Preserve the split. A streak score measures line evidence. It is not a probability of meteor identity. |
| Storage | LocalStorage.kt, Compositions.kt, Export.kt | Last scan and manual project each occupy a single private slot. Originals depend on URI access. Reinstalling can lose both slots. |
| Runtime | Studio.work, ProcessingService.kt, VideoEncoder | Work and state belong to an Activity. The foreground service supports long work, but process death still interrupts it. |
| Delivery | app/build.gradle, android-build.yml | Development certificates vary by runner. Permanent protected signing and a tested upgrade are still required. |

## Implementation starting at cf5bb4ed

The first pass adds `Workflow.kt` for action selection and `Timeline.kt` for preview ownership and thumbnail caching. `Workspace.refresh` binds labels, icons, actions and guide keys from the same plan. `Studio.show` issues a request ticket. `displayResult` supersedes timeline reads when a crop or render reaches the screen. Replacement imports and project loads evict cached content. The cache budget is one sixty-fourth of managed heap capacity, clamped from 512 KiB through 4 MiB. Only the sampled 256-pixel-edge thumbnails are cached. Cache hits still require a larger preview decode for inspection.

See [workflow tests](../app/src/test/java/com/dan/timelapse/WorkflowTest.kt) and [emulator tests](../app/src/androidTest/java/com/dan/timelapse/StudioExportTest.kt). Confirmed cache reuse alone does not establish a frame rate or latency improvement on the phone. The next performance experiment should record the number of actual source opens and the time from touch to the correct sharp preview for a fixed forward and reverse scrub.

### Acceptance criteria for the first pass

1. Derive the bottom actions from selection and review state in a JVM-testable function. Offer import on an empty timeline. Give Scan primary emphasis before review, show the count left to review, and promote merge when a streak is kept. Explain blocked actions in English and Hong Kong Chinese. Retain a route to inspect missed frames. Keep the export estimate visible once ready.
2. Give each preview request a generation. Reject stale bitmap, thumbnail and error callbacks, including repeat visits to one frame. Keep only a byte-limited cache of sampled thumbnails. Invalidate on new imports and memory pressure. Never recycle a bitmap still owned by the UI. Keep full-size inspection out of the cache.
3. Test the transition from empty to import, select, scan, review, merge and export. Exercise rapid scrubbing and cache reuse. Run the existing native and Android tests. Use synthetic images in public evidence.

## Portable projects in 2.10

Start at 8949735b. ProjectTransfer.kt owns the two picker stages and MediaStore publication. PortableProject.kt replaces URI references with sequence indices and streaming SHA-256 fingerprints. It limits the JSON to 8 MiB and the sequence to 20,000 entries. Validate before changing the timeline. Preserve the original manual and scan slots until an explicit save or new scan. ProjectOptions.kt snapshots the editing controls on the UI thread. The [user guide](studio.md#back-up-a-night-of-work) explains duplicate files, privacy and USB access.

The private signing job checks an independently configured certificate fingerprint. Ordinary development runs still sign with temporary keys. Never infer upgrade compatibility from matching package names or a successful emulator fixture. See [build instructions](../BUILDING.md).

**Next code change** — Move the scan request and progress out of Studio.work. Snapshot ordered source identities, exclusion flags, reference, horizon and analysis settings. Write a separate versioned checkpoint after each completed frame. Reject a resume when inputs differ. Promote to scan.json only after completion. Recreate the Activity and kill the process at different frame boundaries in tests. Keep portable backup, manual save and last completed scan independent.

## Recovery contract for the next build

A cancelled scan must be distinguishable from a completed one. Store a single private request with its own ordered selection and settings. Record quality and matching separately. Recompute candidate labels in sequence order, including across the interruption. Check for changed JPEG content before reusing measurements. Resume must require an explicit choice before replacing a working timeline. Keep the last completed scan accessible if a resume fails. Provide a way to discard progress without deleting a project.

Test early and late interruption, a changed source at the same URI, and a resumed scan against a continuous run. Document the cost of checking the source files. A checkpoint does not guarantee that Android keeps a running process alive.

## Following milestones in order

| Priority | Change | Acceptance check |
| --- | --- | --- |
| P0 | Provision a protected signer and verify two real ARM64 updates plus portable restore over USB. Never upload a signing key or publish a release as part of routine work. | Install two signed builds in order on a disposable device. Recover review decisions after an app restart and after reconnecting USB. |
| P0 | Split immutable job settings, source selection and progress from the Activity. Store interruption state and resumable per-frame analysis records. Restart interrupted encoding from a validated plan. | Background, cancel, rotate and kill the process during a scan. Verify no phantom completion, stale review or visible partial MP4. |
| P1 | Add import diagnostics and a preflight summary for unreadable files, mixed dimensions, excluded reference and space. Version the scan settings and show which changes need a rescan. | An invalid batch explains which frames to inspect before expensive work. A failed rescan preserves the earlier results. |
| P1 | Separate the review workspace from setup. Use a zoomable crop with the aligned comparison, one-handed decisions and immediate undo. Preserve multiple streaks per photo, hidden repeats and manual tracing. | A tester can recover a missed streak, skip a branch, undo and export without rescanning. Test zh-HK at large text sizes. |
| P2 | Profile decoding, orientation, masks, thermal load, memory peaks and MediaCodec on the actual S25 Ultra. Evaluate reduced-copy resizing or GPU only with matched output and measured wins. | Compare cold and warm 100, 500, 1000 and 3000 JPEG runs. Record median/p95 preview latency, peak managed/native memory, storage and thermal state. No host-to-phone extrapolation. |

## Verification and continuation

Run the Gradle tasks in BUILDING.md, then bash tests/run.sh with host OpenCV installed. The emulator script expects a disposable Linux KVM runner. Check screenshots at 1080 × 2340 and 2340 × 1080. Decode the four output movies and check orientation, duration and frame counts. Verify the downloaded APK signature, checksum and 16 KB alignment. Keep private paths, coordinates and photographs out of logs and commits. Record results in PROGRESS.md and link the verified artifact from the README.

For the physical acceptance run, load the OM-1 folder, scrub back and forth through adjacent photos and repeat the same frame after zooming. Test grouping, a tilted tree line, a no-hit scan, two streaks on one exposure, a rejected reference and a cancelled export. Verify the 435-photo timelapse at 30 fps lasts 14.5 seconds with step 1. Check the result in Samsung Gallery.
