# TimeLapse Studio 2.6

[香港繁體中文操作指南](studio-hk.md) · [Build and installation](../BUILDING.md) · [Engineering record](../PROGRESS.md) · [Control reference](controls.md)

## Get help while editing

Tap **?** beside the mode selector to see what the current screen can do. Tap a setting label with **?** for just that setting. Press and hold a Studio action like **Scan** or **Export MP4** to read about it without running it. Scroll a long explanation, then tap **Got it** to return.

<img src="screens/sky.png" width="300" alt="Sky slider and the live boundary above a synthetic foreground"> <img src="screens/help.png" width="300" alt="Control guide for Meteor Finder">

| What you see | What to try |
| --- | --- |
| A tree reaches into the scan | Before the first scan, drag the **Sky area %** slider left until the line is above the branches. At 75 the bottom quarter is outside the search. Lowering it can also hide real meteors near the horizon. |
| A faint meteor is missing | Choose a clear **Base photo** without the meteor. Try **Strictness** 2. Start at 3 or try 4 for fewer false alarms. Save your work before rescanning, as it replaces the current review. |
| A line scores 90% | Inspect the crop before keeping it. The score measures the strength of the line. A plane or satellite can score highly. |
| You want a shorter timelapse | Set **Every Nth photo** to 5. Studio takes photos 1, 6, 11 and so on from the selection. Check the duration near the export button. |
| You need a smaller movie | Try a lower **Bitrate (Mbps)**. At 40 Mbps a ten-second video takes roughly 50 MB. A lower value can lose texture in the night sky. |
| A setting disappears | Only Comet and Fixed window use **Tail (photos)**. Accumulation keeps meteors visible to the end, so there is no individual streak timer. |

These screenshots come from the Android export test. The red square in the synthetic picture checks portrait orientation.

<img src="screens/timelapse.png" alt="Timelapse · 縮時攝影" width="300"> <img src="screens/trail-video.png" alt="Star Trails Video · 星軌影片" width="300">

## Group a mixed folder by framing

<img src="screens/framing.png" width="305" alt="Two camera positions and one single photo">

1. In **Frames**, use **Folder** or **Pick photos** to import the whole batch. Sort first if you prefer capture order. Tap **Group by framing** under the import buttons. This optional scan runs offline and can be paused or cancelled.
2. Look for your tripod position by thumbnail. The largest groups appear first. Each row shows the total photo count, endpoint filenames and resolution. The endpoints describe the first and last files in the current order. Matching photos can be interleaved with other shots.
3. Tap one row. The timeline, range tools, Meteor Finder, previews and exports now use only that group. The selected count above the actions reflects manual exclusions. You can still exclude a bad frame without losing the group.
4. Tap the group button again to switch views. **Show all** restores the full timeline and retains your exclusions. **Choose framing** reopens cached results. **Save project** stores the full import, grouping, current view and each view's meteor analysis. Reopening needs the original files. Importing a new selection starts over.

Studio compares the position and direction of landscape edges in small, orientation-corrected previews. This works best with distinctive stationary features such as mountain ridges, buildings and trees. It ignores timestamps for matching, so two visits to the same viewpoint can appear together. Check the first and last times before making a timelapse. Different pixel dimensions are kept separate. Very dark or sky-only photos, heavy clouds, frost, unreadable previews and uncertain matches can appear as single photos. A single photo remains available in **Show all**. No originals are moved, duplicated or deleted.

## Screen for meteors before merging

<img src="screens/meteor-finder.png" width="305" alt="Meteor Finder showing one synthetic streak in three JPEGs">

1. If you have already selected a framing, keep that timeline. Otherwise use **Frames → Folder** to load the night. Sort by capture time, remove poor frames and leave the ordinary sky photos selected. Finder needs at least two matching JPEGs, including a background.
2. Choose **Meteor Finder** beside Studio. In **Settings**, start with **Auto best**, set **Sky area %** from the top down to the horizon and try **Strictness 3**. A lower threshold such as 2 can recover faint trails and increase false positives. Tap **Scan**. You can pause or cancel. A rescan asks before replacing the review.
3. **Photo list** groups streaks by source picture. The first number counts distinct candidate photos. The larger denominator counts included images from the scan, including the background and any unaligned photos. Likely and manually marked meteors come first, then uncertain streaks and persistent tracks. Line score measures the visibility and shape of a streak. It cannot establish that the streak was a meteor.
4. Examine the yellow box. Try **Crop**, **Bright crop** and **Full frame**. **Keep** or **Skip** decides just that streak and advances to the next unreviewed one. Use the streak arrows to revisit decisions, including another line in the same JPEG. Skipping leaves the source selected. **Keep by score** accepts unreviewed possible meteors above the score cutoff. Check persistent tracks manually. Aircraft, satellites and actual meteor trains can all persist.
5. Check **Unaligned** separately. A failed alignment is inconclusive. Use **Manual alignment** and **Trace** if needed. For an undetected meteor, scrub to its aligned frame, then drag over the streak with **Trace**. A manual trace is kept immediately. The background itself is never a candidate layer. If it contains a meteor, select a clear photo, set **Reference → Current** and scan again. Save important results before replacing a scan.
6. Use **Frames → Save project** to retain the analysis and decisions. **Reopen** restores the saved session. Re-enter Finder and use Photo list to continue. Excluded photos cannot contribute kept streaks. Rescan for photos outside the saved analysis.
7. Tap **Choose merge** after keeping at least one streak. Studio reuses the alignment and review. **Preview** checks the result before **Export photo** or **Export MP4**. You can return to Finder and select a different merge without rescanning.

| Result | Merge choice |
| --- | --- |
| Photograph with the reference sky and landscape | **Add** adds the extracted light. **Screen** limits brightening near highlights. |
| Streaks on a black background | **Residual on black** isolates the kept signal. |
| Fixed-star MP4 | **Chronological** follows capture order, **Accumulation** keeps earlier streaks visible, and **Fade** lets them disappear. |

Only kept streaks are added. Any object already present in the reference remains in background-based outputs. Choosing a clean reference is important. Check the sky boundary if a streak is cut off.

### Tripod sequences and faint streaks

1. Use the original camera JPEGs. Group by framing and select a single tripod view in capture order. Avoid mixing cropped screenshots, marked-up images, or different camera positions.
2. In **Presets**, select **Maximum quality** for more analysis detail. In **Meteor Finder**, choose a clear frame from this sequence and select **Reference → Current**. The reference supplies the background and never appears in the detection list.
3. Set **Sky area %** from the top. Place the cyan line just above the tallest branches if you only need the higher sky. Anything below the line will be missed. Start at strictness 3. Try 2 if needed, checking for extra noise. Tap **Scan**. Old project results remain unchanged until a fresh scan replaces them. Preserve prior work first. Scanning replaces the current analysis, manual traces and decisions.
4. The regular list suppresses stationary foreground edges, then sets aside repeated lines seen in at least three different photos spanning at least six sequence positions. Other lines in the very same photo stay eligible. If any repeats remain, use **Show repeats** to review them and **Keep** to restore one. A kept line stays visible when repeats are hidden. Bulk acceptance excludes fixed-position repeats.
5. The repeat control can only reveal proposals that reached the review stage. If a real streak never appears, inspect the original on the timeline and use **Trace** on its aligned photo. Choose another reference if necessary. Low contrast, severe JPEG compression, poor alignment, camera motion, or a long-lasting train can still lead to misses. A line score cannot confirm a meteor.

## Full HD+ workspace

In portrait (1080 × 2340), open the picker beside **Studio** for all six modes. Below the preview, check the name, dimensions and position in the sequence. Scrub for large jumps or tap the arrows to step one picture at a time. A mint outline marks the current thumbnail. A coral outline means the current frame is excluded. Tap the upper-right preview icon to hide the controls for inspection. Tap it again to return.

In landscape (2340 × 1080), the picture and scrubber sit on the left. Scroll the controls on the right while keeping the export action in reach. Dismiss the numeric keyboard to restore preview space. Rotation leaves the export dimensions and original aspect ratio alone.

<img src="screens/landscape.png" alt="Landscape Star Trails Video controls" width="640">

The line above Preview and Export shows the selected count before stride and either an estimated movie length or a still format. The duration includes the hold and any Build and fade ending. It describes playback time. While working, Studio replaces the estimate with progress and processing controls. Tap a long status message to read it in full.

## Before installing

The [verified Studio 2.5 and 2.6 builds use different certificates](../BUILDING.md#studio-26-installation-compatibility). If you already use Studio, keep it installed to preserve projects. You can install Astro 2.6 separately if the Astro package is unused. It offers the same controls and requires a fresh folder grant. Save project writes app-private data that Android removes on uninstall.

## Make the first movie

1. Choose the **TimeLapse-Studio** ZIP from the [Android APK workflow](https://github.com/remtoec/TimeLapse/actions?query=branch%3Acodex%2Fastro-arm64). Extract it and open **app-studio.apk**. Start **TimeLapse Studio**. You can leave both TimeLapse and TimeLapse Astro installed. Studio has a separate project file and needs its own folder grant.
2. The **Mode** picker at the top defaults to **Timelapse**. Under **Frames**, tap **Folder** and select the directory containing the JPEG files. The file picker can open a USB drive if its provider exposes a directory. Keep it connected until export completes.
3. Check the selected count and scrub the timeline. Tap **Exclude** or **Restore** to toggle the current picture. For a range, choose the first picture, tap **Mark start**, move to the other endpoint and tap **Exclude range** or **Restore range**. Both endpoints are included. Choose **Save project** to keep a private snapshot.
4. Tap **Settings**. Start with 1080p, 30 fps, AVC, 12 Mbps and **Every Nth photo** set to 1. This preserves portrait orientation. A 3888 × 5184 JPEG fits inside the 1080p bounding box at 1080 × 1440 before codec alignment. Use 10 to try a shorter export. Setting 1 again restores every selected input.
5. Tap **Export MP4** at the bottom. **Preview** plays smaller frames inside Studio and creates no file. The import completion message only confirms that the sequence is ready.
6. After verification, use **Play** or **Share** in the completion dialog. It shows the encoder, actual dimensions, frame count, frame rate, duration and filename. Look in **My Files → Internal storage → Movies → TimeLapse** for the MP4. JPEGs and PNGs are in **Pictures/TimeLapse**. Metadata and diagnostics are in **Download/TimeLapse**.

For 445 imported photos with ten excluded, 435 selected frames at 30 fps make 14.5 seconds. With **Every Nth photo** set to 10, Studio retains 44 frames, about 1.47 seconds. The import order, exclusions and stride all affect output. Standard timelapse uses one frame per retained image regardless of EXIF capture gaps.

## Controls

The picker and action buttons stay outside the scrollable controls. **Frames** holds import, sort, range selection, project actions, thumbnails and the classic editor. **Settings** shows controls relevant to the current mode. Selecting a different mode opens Settings. **Presets** holds the performance profile, thermal pause, editable recipes, red night mode and JPEG benchmark. Scroll inside a tab for more options. Pause and cancel replace the export buttons during work.

| Mode | What to do | Output |
| --- | --- | --- |
| Timelapse | Set Every Nth photo to 1 to include the whole selection. Optionally enable Smooth exposure or Smooth colour. | MP4 |
| Star Trails | Choose a trail style, opacity, sky cutoff, noise and photo format. | JPEG or PNG |
| Star Trails Video | Choose Progressive, Comet, Fixed window or Build and fade. Set final hold in seconds. | MP4 |
| Meteor Finder | Scan and review likely meteor photos, keep individual streaks and choose a merge. | Opens Composite or Animation |
| Meteor Composite | Select a reference, analyze, inspect alignment, review and accept lines. Choose blend and background. | JPEG or PNG |
| Meteor Animation | Reuse the same analysis and accepted lines. Choose Chronological, Accumulation or Fade. | MP4 |

### Sequence and project

* **Pick photos** starts a new selection. **Folder** scans direct children only. Sort by Capture time (EXIF), natural filename or modification time and tap **Sort**. Reverse is applied during sorting.
* Tap a thumbnail or drag the scrubber. Double-tap or pinch the preview to zoom. **Inspect** loads a full-size image. Exclude mismatched dimensions, unreadable images and unsuitable frames before running a long job.
* **Save project** replaces the app's single snapshot. **Reopen** loads source references, exclusions and any saved meteor analysis. Keep the originals in place. Access may need to be granted again. Reimport replaces the current selection. An earlier Astro project's private data is inaccessible from Studio. App removal clears its private data.
* Applying a preset changes mode, sorting and controls. **Save preset** remembers edits for that recipe. **Defaults** applies the stock settings. Presets and projects are separate.

### Star trails

The first included frame anchors the landscape. Set **Sky area %** from the top of the image. A value of 70 protects the bottom 30%. A previous meteor horizon curve can also protect the foreground. No star alignment is applied. Progressive extends trails through the retained sequence. Comet decays brightness above the first frame. Fixed window uses two half-window maxima and drops groups of old frames. Build and fade appends a two-second fade after the hold for video. The corresponding still shows the accumulated result.

Trail length controls the decay or approximate window in retained frames. The linear checkbox applies to Comet. Noise aware ignores small brightness increases. Lighten uses per-channel maxima. Intensity selects by summed RGB. Stride greater than one can leave gaps. A 435-frame progressive export with a two-second hold at 30 fps contains 495 frames and lasts 16.5 seconds.

### Meteors

1. Set the sky limit before analysis. Choose a reference free of aircraft and meteors. Automatic selection estimates star count and contrast. Maximum quality increases the analysis size. The reference supplies the fixed sky and is excluded from line detection.
2. Select **Analyze**. Inspect the match count, residual and overlap for each frame. **Aligned** overlays the registered source on the reference. For an unreliable frame choose **Manual alignment**, tap four widely separated stars, then tap the corresponding four stars in the same order on the reference. Confirm and check the overlay.
3. Optionally use **Horizon** to trace a left-to-right boundary on the reference. The horizontal percentage still limits the sky. Only the curve and the reference are used for final protection. Cyan guides do not appear in the file.
4. **Review** lists line proposals. Check **Crop** and **Bright crop**. Label and acceptance are independent. Reject inaccurate lines and use **Trace** on a registered source to drag from one end of a real streak to the other. Adjust opacity and radius in **Edit streak**. Scores measure line characteristics. They cannot reliably identify a meteor. Adjacent satellite segments, trains and aircraft need review.
5. Save the project before another analysis. Reanalysis replaces the mask and decisions. Composite can save the background, combine positive residuals by Add or Screen, or export signal on black. Use **Save details** for a JSON file with source filenames and settings. This may contain sensitive filenames. The separate benchmark report excludes filenames.
6. For animation choose **Meteor Animation** and keep the reference and at least one accepted source included. Set duration in seconds and visibility in milliseconds. EXIF times set timing when complete, with sorted frame positions as fallback. Accumulation keeps accepted layers on screen. Fade reduces them over the visibility interval. Animation uses the original reference, additive blending and global gain. Hold extends the end of the movie.

## Export behavior and troubleshooting

* 1080p, 1440p, 4K and 8K are bounding boxes. Studio preserves aspect ratio before rounding down for codec alignment. It never increases the requested output beyond source dimensions. Hardware encoders are preferred and HEVC allows AVC fallback. A requested mode can be unsupported, especially high-rate portrait 4K or 8K. Retry 1080p AVC at 30 fps.
* The app works one sequence at a time. It checks memory and thermal status at frame boundaries. A severe thermal reading can pause work automatically. The job uses Android foreground processing. Keep Studio open during the first test. Background limits, process death, storage removal and low memory can interrupt it. A project snapshot does not resume a partial MP4.
* Reserve room for both the temporary MP4 and the published copy. A rough size in MB is seconds × Mbps ÷ 8 per copy. Pause and cancel can take effect after a frame, decoder or encoder finishes. Failed or cancelled jobs should leave originals unchanged. No cloud account or network is required for processing.
* If export fails, report the exact status message, mode, resolution, codec, fps, bitrate, selected count, image dimensions, stride and available storage. If the export succeeded but the player cannot open it, include the completion dialog with its codec name and the file size. Avoid sharing personal photos or an unfiltered system log.
* On the previous Astro 2.0 build the modes are below the import controls. Swipe up **inside the lower panel** to reach the Trails / Motion selector. The top image handles zoom gestures independently. The old lower Export action defaults to a still until a video mode is selected.
