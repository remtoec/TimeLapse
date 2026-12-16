# TimeLapse Astro 2.26 feature status

The [test record](video-export.md) separates host measurements, Android 15 x86_64 emulator output and static ARM64 APK checks. No physical S25 Ultra, Samsung Gallery, production signing certificate, or original Hokkaido sequence was available for this run. Tested means the specific check described here passed. Real-world accuracy and sustained phone performance remain open.

## Minimum workflow

| Requested outcome | Status | Evidence and remaining checks |
| --- | --- | --- |
| 1. Import hundreds of OM-1 JPEGs from a folder | IMPLEMENTED BUT DEVICE TESTING REQUIRED | SAF direct children and multi-select, retained grants when available. Test the actual DCIM and USB providers, 445 pictures, reconnection and ordering. |
| 2. Preview and exclude poor frames | IMPLEMENTED AND TESTED | Synthetic thumbnails, preview cache, group selection and exclusions. Check files optionally compares exact JPEG bytes. |
| 3. Detect and align stars | IMPLEMENTED AND TESTED | Host rotation tests and Android scan. Median of frame medians 0.48745 px on the 1296 × 972 fixture. An ideal synthetic 20 MP JPEG pair achieved [0.039 and 0.015 original-pixel grid medians](../PROGRESS.md#independent-full-resolution-registration-check). Field accuracy is unknown. |
| 4. Find meteor candidates | IMPLEMENTED AND TESTED | Synthetic tripod sequence passed six JPEG settings. Another sequence returned two injected meteors and four moving-track proposals. Review is essential. |
| 5. Select and correct meteor streaks | IMPLEMENTED BUT DEVICE TESTING REQUIRED | Automated checks cover keep, skip, undo, redo, comparison and restoration. Test hand tracing precision, mask editing and manual registration on the phone. |
| 6. Composite stationary stars and ground | IMPLEMENTED AND TESTED | Native source-to-base warp, sky cutoff and residual blending. Android test checks a blue streak after merge. Check seams on real trees. |
| 7. Export original dimensions | IMPLEMENTED BUT DEVICE TESTING REQUIRED | Test images retain their dimensions. Measure peak memory on rotated 20 MP sources, a large candidate set and PNG export. |
| 8. Progressive trails movie | IMPLEMENTED AND TESTED | Small synthetic AVC export, orientation, duration and frame count. |
| 9. Comet movie | IMPLEMENTED AND TESTED | Synthetic movie and native excess-light decay check. |
| 10. Hardware MP4 | IMPLEMENTED BUT DEVICE TESTING REQUIRED | EGL input surface, MediaCodec, MediaMuxer and MediaExtractor verification. Hardware preferred. Emulator playback is no proof of Samsung hardware encoding. |
| 11. Cancel without changing originals | IMPLEMENTED BUT DEVICE TESTING REQUIRED | Read-only sources, pending output cleanup and tested scan recovery after a process kill. Verify notification cancellation while exporting to nearly full storage. |
| 12. Download and install | IMPLEMENTED BUT DEVICE TESTING REQUIRED | [APK link](../README.md) and signature checks. Test a fresh compatible installation. Back up projects first. |
| In-place update between temporary CI signers | BLOCKED | Android requires a compatible signing identity. A protected signing path exists. No prior private key is recoverable from a signed APK. |

## Extended scope

| Area | Status | Current boundary |
| --- | --- | --- |
| One application, six modes, classic editor | IMPLEMENTED AND TESTED | One launcher, one development artifact. English and Hong Kong Chinese control references. [Adjustable viewer, pinned filmstrip and grouped controls](editor-layout.md) verified at Full HD+ on emulator. |
| Project and scan recovery | IMPLEMENTED AND TESTED | Private manual save, completed scan and separate interrupted meteor scan. Portable JSON relinks exact JPEGs. Scan settings compare input order, selection, reference, threshold, sky, size and detector revision. Reviewed edits need explicit save. |
| File checking and grouping | IMPLEMENTED AND TESTED | Explicit review before excluding duplicate copies. Composition grouping uses sampled landscape features. It cannot reliably distinguish all dark or featureless views. |
| Timing and presets | IMPLEMENTED AND TESTED | Seven starting recipes. Animation tests cover arrivals, ties, compact spacing, overlap and brightness envelopes. |
| Foreground jobs and resource controls | PARTIALLY IMPLEMENTED | Meteor scans, grouping and movie exports can attach to replacement screens. Thermal throttling, profile controls and progress. Preview and still exports remain Activity-owned. Grouping verifies completed JPEGs and replays saved measurements. A saved video request restores the timeline for a new encode from frame zero. |
| Performance and diagnostics | IMPLEMENTED BUT DEVICE TESTING REQUIRED | Optional full-size decode tests for 100, 500, 1,000 and 3,000 frames disclose repeated inputs. Sampled memory can miss transient peaks. |
| Sky mask | PARTIALLY IMPLEMENTED | Move and rotate a straight line and draw a protected boundary. Adjustable sky-side feather on stills. Post-scan brush, eraser, polygons and inversion persist with projects. Patch edge feathering, pre-scan masking and video feathering remain open. |
| Wide-angle registration | PARTIALLY IMPLEMENTED | Robust star correspondences and direct homographies. Calibration, explicit spherical rotation, keyframes, lens profiles and field measurements remain open. |
| Clean background | PARTIALLY IMPLEMENTED | Reference and bounded denoising on nearby aligned images. Separate fixed landscape for meteor stills. Tiled per-channel median and robust sigma-clipped mean for up to eight neighbours plus reference. Optional fixed-camera ground median. Exposure normalization, larger samples and animation integration remain open. |
| Detection and review | PARTIALLY IMPLEMENTED | Local noise limits, partial fixed-camera repeats, individual review filters, aligned residuals, line evidence, adjacent tracks and three-exposure motion hints. Moving tracks remain reviewable. No calibrated meteor probabilities or comprehensive aircraft, flare, cloud or frost model. |
| Meteor still formats | PARTIALLY IMPLEMENTED | JPEG, PNG, isolated black residual, transparent layer and separate background. Linear-light option assumes sRGB. Source and output remain 8-bit. |
| Trails | PARTIALLY IMPLEMENTED | Lighten, intensity and noise-aware accumulation, progressive, comet, fixed-window and build/fade. Fixed window uses two partial accumulators. Terrestrial stabilization, timed or angular windows, motion-based gap filling and automatic transient classification remain open. Optional removal covers explicitly marked aircraft and satellites in later source frames. |
| Timelapse | PARTIALLY IMPLEMENTED | FPS, stride, natural or EXIF sort, optional median-based exposure and white balance smoothing. Astro lacks adjustable crop, stabilization and temporal noise reduction. |
| GPU compute backend | NOT IMPLEMENTED | EGL submits video frames. OpenCV and native CPU code handle image processing. Validate Vulkan or GLES compute quality and speed on the device before adoption. |
| High-bit-depth intermediate files | NOT IMPLEMENTED | An 8-bit JPEG cannot recover clipped source detail. Higher precision accumulation and file encoding need separate validation. |
| Named recent project library | NOT IMPLEMENTED | Multiple portable backups can be opened through the system picker. |
| Physical Android 17 validation | BLOCKED | Target API 37 and 16 KiB checks cover packaging only. The development computer has no attached Galaxy. |

See [engineering handover](HANDOVER.md) for continuation and [installation guidance](../BUILDING.md) for signing and backups.
