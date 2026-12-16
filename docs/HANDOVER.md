# TimeLapse Astro engineering handover

## Current checkpoint

2.26-dev, code 34, source 951fb9ae on codex/astro-arm64. [Build and evidence](video-export.md#verified-build-951fb9ae) passed. Resume at [Reviewed trail filtering](#reviewed-trail-filtering-in-224) for the next foreground task. The starting point below is historical. Check signing before installing over any saved projects.

## Finder and protection in 2.26

Detector revision 2 estimates a threshold per 128 px tile from a clipped 256 px neighbourhood. Tripod.kt compares contained fragments with a stricter lateral tolerance. Keep old completed results readable. Never mix interrupted measurements across detector revisions. Check tests/tripod.cpp, tests/local_sky.cpp and TripodTest.kt.

Mask.kt stores normalized vector edits. Sky.protect applies them after compositing. PortableProject validates up to 128 patches of 512 points each. Keep the cached path independent of output orientation and check a transparent export as well as the fixed base. ReviewQueue.kt filters individual decisions and excludes the base, failed matches and hidden branches from the empty-photo list.

## Responsive editor in 2.25

Read the [layout guide and comparison](editor-layout.md) before adding controls. StudioLayout owns split bounds and keyboard behaviour. Workspace owns the pinned Frames filmstrip and tabs. EditorTools handles expandable rows, sliders and switches. Preserve field instances when hiding sections so presets, restoration and serialization continue to work. Movie provides the video summary. Keep MeteorFinder decisions visible before inspection tools.

The Full HD+ emulator workflow passed in both orientations. Check large fonts, soft keyboard, night mode, TalkBack and zh-HK on One UI. For the next functional milestone keep the independent static trail foreground selection described below.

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

## Interrupted meteor scans in 2.11

Start at 2774d96e. Review.runAnalysis records the sequence, group, exclusions, reference choice and index, sky geometry, threshold, analysis edge and editor options. Review.process runs the saved request on a worker. The running worker still belongs to Studio. The application never starts a background job just because a checkpoint exists.

* ScanJournal uses files/meteor-progress/plan.json (schema 1) and one atomic JSON record per active index. Plan, quality and registration use WorkingFiles.write. A process-wide lock serializes scan workers. The plan is invalidated before record cleanup. Incompatible changes to frame order, measurement layout or detector semantics require a schema change.
* SequenceReader computes a SHA-256 fingerprint during the first measured decode, including trailing bytes. Resume rereads the JPEGs with saved records. A changed or unavailable completed input stops recovery before publication. A photo with no record has no baseline fingerprint. Keep the whole folder unchanged. Disk sync and hashing have costs, especially on USB. Measure them on the phone.
* Sky.analyze replays quality and registration by index, repeats the small reference comparison, and reconstructs streak labels in order. A registration is reused only for its recorded reference. Candidate decisions belong to the completed project. Resume never reads edits from the active timeline.
* Completion publishes scan.json atomically, then discards unfinished records. A process kill between those operations can leave a complete result and a resumable request. Manual sequence.json and exported backups stay independent. Temporary file cleanup deliberately ignores recoverable progress. One scan at a time can be resumed. Grouping and movie encoding have no checkpoint.

### Physical acceptance test

Use disposable JPEG copies and a saved reference project. Start automatic Meteor Finder. Stop after several quality estimates. Reopen with Frames → Resume scan. Repeat in the matching pass. Test both cancellation and an Android force stop on the test device. Verify that Last scan remains accessible before a successful resume, the tilted line survives, the base and candidate counts match a continuous run and a previous manual save is unchanged. Disconnect USB during verification and retry after reconnecting. Test Discard separately. Check storage before and after a 445-frame run. Do not uninstall to simulate process death.

## Scan ownership and review in 2.12

ScanJob owns an application context, frozen project request, executor, thermal policy and journal. It holds the visible Studio only until detach. A replacement screen attaches to current progress. Main-thread identity checks prevent a stale screen from controlling its replacement. ProcessingService issues one random job ID per foreground request and validates notification cancellation and completion against that ID. When no screen is attached, successful results remain in Last scan. The worker cannot survive process death. Schema 2 prevents reuse of 2.11 detector records.

Preflight checks only selected files. It opens JPEG headers before replacing a pending scan, checks dimensions and estimated space, and reports the first 20 problems. Automatic mode currently compares against the first frame. EXIF is taken from the import snapshot. Header checks cannot guarantee a successful pixel decode or detect every source replacement. Checkpoint verification still hashes completed frames. A folder import can omit unreadable files before this step.

MeteorFinder now offers Compare, Undo and Redo beside Keep and Skip. Review.crop uses the inverse registration to sample the base in camera coordinates, clips the two previews separately and labels their order. Check black image borders for low overlap. In sky.hpp, the lower threshold in quiet areas is paired with a stricter two-sided ridge and a fixed-camera comparison. JPEG quality tests are synthetic. Revisit the thresholds with real positives and negatives.

## Meteor timing in 2.13

EventClock computes ordered integer video ticks. The overlap cap reserves room for later arrivals. The renderer retires the oldest visible layers first. Only the Fade style changes gain between arrivals and retirements. Accumulation adds a streak once. The renderer keeps one scaled source, a stationary base and a destination and releases them explicitly. Alternating simultaneous streaks can still trigger repeated decoding. The source is never modified. ProjectOptions and Presets append settings using backward-compatible defaults. Cover changes with EventClockTest and the decoded green-channel checks in StudioExportTest.

## Import and diagnostics in 2.14

SequenceReader.scan reports skipped names to Studio. BatchCheck.kt uses SHA-256 on demand, checks dimensions and suggests exclusions using the current selection. It leaves all originals intact. Compositions.protectedPhotos includes bases and reviewed lines from the live and cached groups. Automatic preflight now uses the most common dimensions. A missing photo or a corrupt header can be detected. Corruption beyond the header may surface only at decode time. Keep folder I/O off the main thread.

Diagnostics.kt can cycle through selected files. Reports include test size, actual source count, timing percentiles and cumulative samples for 100, 500, 1000 and 3000 frames when reached. Benchmark time includes pauses. The per-frame percentile measures decode and orientation. Thermal and heap samples are discrete. Do not present repeated runs as distinct originals.

## Meteor layers in 2.15

See the [feature matrix](FEATURES.md) before selecting further work. Keep the numeric blend choices stable. In sky.hpp, 0 is Add, 1 is Screen, 2 is black residual, 3 is the optional linear sRGB path and 4 is an isolated transparent signal. The last is a dedicated export action. The source is an 8-bit JPEG. The 16-bit transfer lookup is internal. A linear residual is encoded back to 8-bit before interpolation. This is not a high-bit-depth pipeline. For the transparent layer, the maximum RGB component supplies alpha on a premultiplied Android bitmap. Compositing the layer on black should match mode 2. Keep the transparent mask clear when clipping the foreground.

Sky.foreground is an index in the scanned list, with -1 meaning use the background setting. Apply it only to normal stills and clean backgrounds, after celestial stacking and blending. Do not transform the ground. Sky.restore and PortableProject validate the surrounding sequence. Check files protects the selected ground against bulk exclusion. Changing sky alignment creates a fresh Sky and clears this choice.

## Video restart in 2.16

MovieControls.launch captures the project and editing controls. VideoRestart validates headers, stores one private video-restart.json and runs the renderer. The snapshot records the chosen order, group, exclusions, sky measurements, stride, dimensions and estimated space. The original manual project and meteor checkpoint are independent. Each new encode validates headers again. This cannot detect same-size content changes. It runs on Studio.work and may be interrupted by Activity destruction.

Export.publish records the pending output URI before copying the validated MP4. A recovered request checks whether that MediaStore row was published before offering another encode. An orphaned pending row is hidden pending Android cleanup. A force stop before writing that URI can still leave a pending row. Old private movie cache files remain removable via Temporary files. Never append to a partial muxer stream. A successful encode or explicit in-app cancellation clears the request. A notification stop or the service timeout keeps the request recoverable.

## Group recovery in 2.17

FramingJournal writes framing-progress/plan.json plus one atomic record per sampled JPEG. Decimal strings preserve the signed 64-bit signature words. Replay verifies SHA-256 before inserting each saved descriptor in the original order. Do not sort before replay. Only publish scan.json after completing all assignments. The separate manual save remains untouched. The instrumentation fixture interrupts after three photos, changes one completed file, verifies rejection, restores it and checks groups and exclusions. A physical USB disconnect and process death during grouping still need testing.

## Stacked still backgrounds in 2.18

Background indices 3, 4 and 5 append median sky, clipped sky and median sky plus stationary ground to the old list. BackgroundStack.kt decodes once per neighbour and spools RGBA bands into an unlinked private cache file. Band offsets use actual row count including the final short band. The same direct buffer serves both passes. sky.hpp excludes warped ground and invalid borders, then uses per-channel medians or a one-pass clipped mean around the median at 2.5 × 1.4826 MAD with a floor of three code values. Fewer than three valid observations leave the reference unchanged. This is 8-bit processing. The painted protection path is applied after combining. Keep meteor residual extraction relative to the original reference.

## Feathered still masks in 2.19

Sky.photo applies the optional smooth transition after the existing protection and stationary foreground pass. featherSky uses the smaller column height of the tilted line and drawn path. The width is a percentage of oriented output height. ProjectOptions stores feather as an integer 0–10, default zero. Isolated transparent output scales premultiplied colour and alpha together. Tests cover scale, angle, ground protection, alpha, JNI and restoring a project option.

## Moving streak review in 2.20

Motion.kt labels triplets of consecutive source exposures after fixed-camera repeat handling. Direction comes from the signed displacement of segment centres along the middle line. It tolerates endpoint reversal and uses EXIF time deltas including reverse order. Without timestamps it assumes uniform sampling. Inconsistent dates and extreme interval ratios do not qualify. It does not track through a reference, skipped detection or change of viewpoint. The label is evidence for review. Bulk keep continues to select only Possible meteor. Old project labels are not rewritten.

## Scan provenance in 2.21

Sky JSON records detector revision, reference method and threshold beside existing analysis size, geometry and ordered URIs. Compare the active group against those immutable IDs when the user opens Scan settings or confirms rescan. Current reference follows the displayed image. Missing metadata is shown as legacy. Project relinking keeps the settings while substituting the reconnected URIs. The comparison does not hash files. Increase DETECTOR_VERSION for incompatible detector changes. Unversioned pending journals use revision 1.

## Live grouping and export in 2.22 and 2.23

ScanJob owns one foreground task at a time. A detached screen loses control of the token. LoadedProject builds the timeline on the worker. Grouping publishes scan.json after successful completion. For MP4, the UI captures a project snapshot and immutable MovieOptions. The worker reconstructs the selected group and stride, owns MediaCodec, and reports SavedMedia after verified publication. RenderHost.preview is reserved for previews and still trails. The restart file remains separate from live task state. Android process death still requires a fresh encoder. If no viewer remains at completion the file is accessible from Movies/TimeLapse. Test real One UI background policies and long 4K exports before promising screen-off reliability.

## Reviewed trail filtering in 2.24

MovieOptions.removeTracks defaults to false. Link candidates to input by source URI after selection and stride. Convert analysis-space endpoints and radius to rendered coordinates. Native trail() draws source exclusion strips in 128-row bands. Negative radii indicate protection strokes, drawn last. Masked pixels supply zero additional light while excess-light decay proceeds. No celestial registration or interpolation occurs. The app requires a clean first frame and at least one included marked track. The mask intentionally sacrifices some crossing light. The synthetic test checks both tile boundaries, a crossing protection stroke, unaffected neighbouring starlight and retained old signal under two decay factors.

The emulator suite saves expected-scan.json separately from Last scan before grouping. Without this fixture separation the subsequent process-recovery test incorrectly expected meteor metadata in a grouping record.

**Next implementation** — Independent selection of the stationary foreground for Star Trails and Star Trails Video. Keep chronological sky order and first-frame timing intact. Preserve the selected foreground by URI across sort, group relink, restart and portable restore. Use source-coloured terrain below the sloping line and user boundary. Validate progressive, fixed-window and comet outputs through the last hold. See [feature matrix](FEATURES.md).

## Implementation order

1. **2.26 implemented, field check pending** — Improve meteor detection under changing sky brightness and intermittent foreground repeats.
2. **2.26 implemented for output** — Extend sky masking with selective brush, erase, polygon and inversion.
3. **2.26 implemented, usability check pending** — Streamline review for hundreds of photos. Preserve individual decisions and manual recovery.
4. **Next** — Select an independent stationary foreground for trail photos and videos as specified above.
5. Improve wide-angle registration using calibrated reference data.
6. Add a named library of recent projects and their scans.
7. Profile device performance and validate optimizations.
8. Establish permanent signing and verify upgrades as soon as protected credentials are available.

## Delivery and device checks

These checks run alongside implementation. Signing remains a prerequisite for compatible updates.

| Priority | Change | Acceptance check |
| --- | --- | --- |
| P0 | Provision a protected signer and verify two real ARM64 updates plus portable restore over USB. Never upload a signing key or publish a release as part of routine work. | Install two signed builds in order on a disposable device. Recover review decisions after an app restart and after reconnecting USB. |
| P0 | Test live grouping and video reattachment, screen-off completion and recovery after a physical process kill. | Background, cancel, rotate and kill the process during a scan. Verify no phantom completion, stale review or visible partial MP4. |
| P1 | Test large USB folders and diagnostics on device. Check changed scan settings against a large restored timeline. | An invalid batch explains which frames to inspect before expensive work. A failed rescan preserves the earlier results. |
| P1 | Validate the separate setup and review controls. Check the new comparison and undo controls with long filenames and large text. Preserve multiple streaks per photo, hidden repeats and manual tracing. | A tester can recover a missed streak, skip a branch, undo and export without rescanning. Test zh-HK at large text sizes. |
| P2 | Profile decoding, orientation, masks, thermal load, memory peaks and MediaCodec on the actual S25 Ultra. Evaluate reduced-copy resizing or GPU only with matched output and measured wins. | Compare cold and warm 100, 500, 1000 and 3000 JPEG runs. Record median/p95 preview latency, peak managed/native memory, storage and thermal state. No host-to-phone extrapolation. |

## Remaining photography work

* Meteor Composite — Compare a calibrated rotation model with star homographies on wide-angle ground truth. Feather painted edges and evaluate optional exclusion during detection. Add exposure normalization to robust stacks, distinguish blinking aircraft and support high-bit-depth outputs. Current raw line detections include moving satellites.
* Star Trails — Check the fixed-window approximation against an exact rolling maximum. Extend reviewed-track filtering, add static feature registration, optional motion-based gap filling and independent foreground selection.
* Timelapse and video — Add crop and stabilization, benchmark high-resolution HEVC and AVC on the actual device and validate codec fallback under thermal load. Keep original photos read-only. Reject silent upscaling.
* Delivery — Measure the real OM-1 sequence and collect diagnostics without GPS, photos or private file paths. Validate protected signing separately. Document all remaining partial and blocked work honestly.

## Verification and continuation

Run the Gradle tasks in BUILDING.md, then bash tests/run.sh with host OpenCV installed. The emulator script expects a disposable Linux KVM runner. Check screenshots at 1080 × 2340 and 2340 × 1080. Decode the four output movies and check orientation, duration and frame counts. Verify the downloaded APK signature, checksum and 16 KB alignment. Keep private paths, coordinates and photographs out of logs and commits. Record results in PROGRESS.md and link the verified artifact from the README.

For the physical acceptance run, load the OM-1 folder, scrub back and forth through adjacent photos and repeat the same frame after zooming. Test grouping, a tilted tree line, a no-hit scan, two streaks on one exposure, a rejected reference and a cancelled export. Verify the 435-photo timelapse at 30 fps lasts 14.5 seconds with step 1. Check the result in Samsung Gallery.
