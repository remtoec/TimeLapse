# TimeLapse Astro 2.26

[香港繁體中文操作指南](studio-hk.md) · [Build and installation](../BUILDING.md) · [Engineering record](../PROGRESS.md) · [Control reference](controls.md)

## Give the photo more room

After importing, drag the short bar below the timeline **down** to inspect the photo or **up** to expose more controls. A tap cycles through three positions. Tap the expand icon on the picture to hide controls, then tap it again to return. Landscape uses a split view. The lower mint action stays in reach as you scroll the controls.

| Task | Where to look |
| --- | --- |
| Review a batch | **Frames** pins five neighbouring photos. Tap a thumbnail or scrub above the tabs. Expand **Sequence order**, **Range** or **Source photos** as needed. |
| Find a faint meteor | **Settings** in Meteor Finder. Slide **Strictness** or tap the number to enter an exact value. Use 2 for a more sensitive scan. |
| Review streaks | Use the arrows beside Skip and Keep to move between streaks. The arrows beside the scrubber move between photos. Curved arrows undo or redo a decision. Expand **Inspect streak** for crop and full-frame views. |
| Change export quality | **Settings → Video output** opens resolution, FPS, codec and bitrate. The collapsed row summarizes the requested settings. The export result reports actual dimensions and encoder. |
| Fine-tune an effect | Open **Trail adjustments** or **Animation timing**. Drag a slider to explore a value or tap its number. Press Preview to render changes. |
| Manage projects | **Frames → Project tools** holds backup, restore, temporary files and the classic editor. **Last scan** and recovery actions remain separate. |
| Manage battery and heat | **Presets → Performance**. Red night mode has a dedicated switch. |

## Follow the bottom buttons

The mint button changes as you work. You can always use the mode menu and the Frames, Settings and Presets tabs.

| What you see | What to do |
| --- | --- |
| Folder or Pick photos | Import a folder or select individual JPEGs. Use Reopen or Last scan if you already started. |
| Frames | Select at least two photos for meteor analysis. Restore a photo if everything is excluded. |
| Scan | Adjust the line, then scan your selected photos. Rescan asks before replacing existing decisions. |
| Photo list | Open a candidate. Check its location and crop before keeping it. The lower count shows visible streaks still to review. |
| Trace | No visible lines are available. Inspect the timeline or choose a registered source and draw the streak yourself. Check hidden repeats and unaligned frames separately. |
| Show base | The reference was excluded. Open it and tap Restore to reuse the analysis. |
| Choose merge | At least one streak is kept. Review any remaining lines first if needed. Choose a still or animation. |
| Export photo or Export MP4 | Check the format or duration, preview, then export. For a background alone, use Save background in Meteor Composite. |

## Get help while editing

Tap **?** beside the mode selector to see what the current screen can do. Tap a setting label with **?** for just that setting. Press and hold an Astro action like **Scan** or **Export MP4** to read about it without running it. Scroll a long explanation, then tap **Got it** to return.

<img src="screens/sky.png" width="300" alt="Sky handles and the live boundary above a synthetic foreground"> <img src="screens/help.png" width="300" alt="Control guide for Meteor Finder">

| What you see | What to try |
| --- | --- |
| A tree reaches into the scan | Drag the solid dot above the tree and tilt the line with an outer ring. With a level line at 75%, the bottom quarter is outside the search. Lowering it can also hide real meteors near the horizon. |
| A faint meteor is missing | Choose a clear **Base photo** without the meteor. Try **Strictness** 2. Start at 3 or try 4 for fewer false alarms. Save your work before rescanning, as it replaces the current review. |
| A line scores 90% | Inspect the crop before keeping it. The score measures the strength of the line. A plane or satellite can score highly. |
| You want a shorter timelapse | Set **Every Nth photo** to 5. Astro takes photos 1, 6, 11 and so on from the selection. Check the duration near the export button. |
| You need a smaller movie | Try a lower **Bitrate (Mbps)**. At 40 Mbps a ten-second video takes roughly 50 MB. A lower value can lose texture in the night sky. |
| A setting disappears | Only Comet and Fixed window use **Tail (photos)**. Accumulation keeps meteors visible to the end, so there is no individual streak timer. |

These screenshots come from the Android export test. The red square in the synthetic picture checks portrait orientation.

<img src="screens/timelapse.png" alt="Timelapse · 縮時攝影" width="300"> <img src="screens/trail-video.png" alt="Star Trails Video · 星軌影片" width="300">

## Move the sky boundary on the photo

Open **Settings** in Meteor Finder, Meteor Composite, Meteor Animation, Star Trails or Star Trails Video. Drag the solid centre dot up or down to move the line parallel to itself. Drag either hollow ring vertically to tilt around the centre. Both ends stay between 5% and 100% of image height. **Level line** removes the tilt. The number measures the centre from the top. The left and right readings show how much of each side is sky. Zoom away from the handles to check the treetops.

For a snow slope, put each end just above the skyline. A higher line excludes more branches and can hide low meteors. After meteor analysis, tap **Adjust sky** to edit, then scan again. Tap **Back to review** to return to the saved line. Existing analysis keeps its original boundary until replaced. Trail rendering uses the live setting. The freehand **Horizon** mask can further protect an uneven foreground.

## Protect trees and rooftops

After scanning, open **Settings → Protect areas** in a meteor mode. Work on the fixed background. Choose **Brush** and use the size slider for branches, **Eraser** to remove paint or **Polygon** to tap at least three corners and **Close shape**. **Undo** removes the latest unfinished corner or completed edit. **Invert** swaps the painted and unpainted regions within the original sky. Under inversion, adding paint opens a hole in the protection. **Clear mask** resets the patches and inversion. Cancel discards this editing session.

The red overlay marks the parts of the sky that stay fixed. **Apply** updates the project in memory. Use **Frames → Save project** to keep it. The same scan supplies the protection to meteor exports and trail outputs. The separate horizon and sky cutoff still apply. Patches have hard edges, so inspect fine branches at output size. The mask changes output only. Scan measurements and candidate counts stay unchanged. Rescanning replaces the mask. Finish any interrupted 2.25 scan before upgrading or start a new scan on 2.26.

<img src="screens/protect.png" width="255" alt="Painting protection on the reference photo"> <img src="screens/queue.png" width="255" alt="Individual streak review filters">

## Leave a plane or satellite out of star trails

1. Scan the same tripod group in **Meteor Finder**. Inspect a streak and open **Edit streak**. Set its classification to **Aircraft** or **Satellite**. If it was previously kept, skip it. Mark each exposure of the unwanted track. Marking a whole photo for exclusion would also remove the other stars in that exposure.
2. Save the project. Switch to **Star Trails** or **Star Trails Video** without changing the group. Enable **Hide marked tracks**. The option starts off. A steady-motion hint, a rejected unknown or a fixed-position repeat does not activate this filter.
3. Preview the result. The first included photo supplies the stationary base. If it contains a marked streak, exclude it or change the order. If no marked photos are in the selected range and stride, turn the option off or check the selection.
4. A skipped strip contributes no new light for that exposure. Previously accumulated stars still decay normally in Comet mode. A kept streak or a line labelled Meteor takes priority at an intersection. An unmarked star can lose a short section. Use the smallest radius that covers the unwanted glow. No missing stars are painted in.

## Decide whether to scan again

After a meteor scan, open **Scan settings** beside **Adjust sky**. The first section describes the saved scan. The arrows show sky height on the left and right. The pixel limit is the maximum analysis edge. Android may decode smaller previews. An older project may lack a saved threshold or reference method.

The second section explains what would change in a new scan. For example, excluding a cloudy exposure removes it from output immediately. Rescan only if you want the detector to reconsider the remaining photos and their neighbours. Changing the threshold from 3 to 2 can find fainter streaks and more false alarms. A new tilt, reference choice, maximum quality setting or photo order can also change detection. With **Current** selected, the next reference follows the displayed photo.

Changing gain, stacking, feathering or output format needs no new scan. The comparison checks the timeline and settings, not the bytes of every original. Use **Check files** to investigate inaccessible photos. Before confirming a replacement, save your project. A successful new analysis replaces the active review decisions and drawn protection mask. Cancelled and failed scans leave the previous completed scan in place.

## Return to a running job

Open Astro or tap the processing notification. An active scan, composition grouping or MP4 export can reconnect to the new editor, including pause and cancel controls. If the job completed while the screen was closed, check **Last scan** for grouping or analysis and **Movies/TimeLapse** for movies.

If Android ended the process, use **Resume grouping**, **Resume scan** or **Interrupted video** in **Frames**. A movie restarts from frame zero. Keep USB connected. Previews and still exports remain tied to their original screen.

## Check a moving streak

Sort by capture time, select one tripod group and scan. **Steady motion across 3+ photos** means the line appears to travel at a similar speed in the same direction over at least three consecutive analysed photos. A plane or satellite can do this. A long meteor event is also possible. Inspect the preceding and following exposures before tapping **Keep**. The app retains these candidates and leaves them out of bulk acceptance.

A stationary branch can instead appear under **Show repeats**. Check this list for persistent trains. A different meteor in the same photo remains eligible for ordinary review. Missing times assume equal spacing. A missing detection or the reference photo breaks a track. To apply the new labels to an older project, save your existing review before rescanning. Reopening alone preserves old decisions.

## Soften a visible horizon seam

In **Meteor Composite**, set **Sky feather %** to 1 and preview the trees at high zoom. It softens the sky above the higher of the tilted line and the drawn horizon. The ground below stays untouched. The value is a percentage of the oriented photo height, so a 5184-pixel-tall photo uses about 52 rows at 1%. Set 0 for a sharp boundary. The maximum is 10%. Use the smallest effective value to avoid dimming low streaks.

The transition uses the reference or your chosen foreground. It fades to black or transparency for isolated layers. Save the project to keep the setting. This control affects stills only.

## Remove short-lived objects from a still background

In **Meteor Composite**, scan the tripod sequence and open **Background**. Keep ordinary photos selected. Review the alignment near bright stars and the tree line. Exclude cloudy, shifted or badly exposed frames. The following options use the reference plus two to eight nearby aligned photos in sequence order.

| Background | When to use it |
| --- | --- |
| Median sky | Remove a brief aircraft trail or other object present in fewer than half the samples. Each colour takes its middle value. |
| Sigma clip sky | Reduce grain in similar exposures. Average each channel after rejecting large deviations from its median. |
| Median sky + ground | Also combine the ground at fixed camera positions. Wind and moving people may leave artifacts. A chosen foreground overrides the ground stack. |

**Preview** first. Check fine stars and the boundary at high zoom. **Save background** omits added streaks. **Export photo** also blends your kept streaks. An accepted streak that is already in the reference may disappear from a stack because extraction needs a separate source. Choose a clear reference before scanning. Isolated layers and animations do not use this stack.

At 5184 × 3888, eight neighbours need about 615 MiB of temporary storage plus 128 MiB spare. The app checks free space and releases scratch storage when the operation stops. The final export needs its own space. At edges with fewer than three valid samples the reference remains. Large exposure changes, lens distortion, persistent lights or poor registration can leave visible traces.

## Continue grouping

After cancellation or interruption, reconnect the storage and choose **Frames → Resume grouping**. Save other work first. Completion restores the original list including exclusions, replaces **Last scan**, and opens the group picker. Previously processed photos are read again to verify their bytes. The app reuses saved edge measurements and computes missing ones. A changed or missing processed file stops recovery. Restore the original or start a new grouping. An unreadable new image may appear alone.

Only one pending group job is kept locally. **Resume grouping → Discard** removes that progress after confirmation. Clearing temporary files leaves it intact. Project backups exclude unfinished progress. No photos are moved.

## Restart an interrupted movie

After the file checks, Astro keeps one private export request before encoding begins. If the process stops during a timelapse, meteor movie or trail movie, reconnect storage and save any new edits before reopening the request.

1. Open **Frames → Interrupted video → Reopen**. This button appears only when a request is present. Astro checks access, JPEG dimensions and estimated free space. Keep the same unedited originals. A same-size replacement can pass these checks.
2. Check the restored timeline, exclusions, mode and settings. If a finished movie is already linked to the request, Astro can open it directly. Check Movies/TimeLapse before exporting another copy.
3. Tap **Export MP4** and confirm replacement of the saved request. The encoder restarts at frame zero, with fresh codec capability checks. It cannot append to a partial MP4. A complete export clears the request.
4. **Discard** forgets the request. **Temporary files** can remove abandoned cache movies. Neither action removes the source photos, manual project or finished movies. The in-app Cancel button clears an active encode request. An Android notification stop, an error or an interruption may leave it available.

## Choose a landscape and save a layer

1. Scan and keep streaks in **Meteor Finder**, then choose **Meteor Composite**. Keep the reference photo and source frames selected.
2. Scrub to an included photo with a clear foreground in the same scan. Tap **Choose foreground** and confirm its filename. Check **Preview** for a seam, trees or changes in exposure. The custom photo supplies the area below the tilted line and any hand-protected area. It overrides ground denoising. **Reset** returns to the regular background setting. Save the project to remember your choice. This setting applies to meteor stills only.
3. Select **Add**, **Screen** or **Linear light**. The last option assumes sRGB, estimates excess light in linear space and rolls off bright colors. It still uses 8-bit JPEG data and an 8-bit output. It cannot recover clipped pixels.
4. **Export photo** uses the selected photo format. **Residual on black** produces an opaque isolated image. **Transparent PNG** immediately saves an independent full-resolution layer regardless of format. The layer keeps the sky coordinates, gain, individual opacity and clipping. It uses maximum residual per channel for overlapping streaks. Over black it looks like the black residual. For light over another photo, try additive blending in your editor. Save the base separately with **Save background**. A meteor already in the base stays there.
5. **Check files** protects a chosen foreground from bulk exclusion. If you manually exclude it, restore that frame or reset the foreground before rendering the still.

## Check files and measure speed

After import, the app reports unreadable JPEGs by name (up to 20 examples). **Frames → Source photos → Check files** checks the current selection again. Keep USB storage attached. Reading the full contents may take time. Files are compared using SHA-256. Same-looking photos, renamed files with altered metadata and different JPEG encodings may be distinct.

Only exact duplicate copies start checked. A checked row means **exclude**. Protected rows include saved analysis references and photos with reviewed or kept streaks. The **Check files** dialog prevents excluding those rows. Restore individual exclusions on the timeline, or cancel to leave everything unchanged. A gap means more than 1.8 times the typical positive EXIF interval among the selected photos. A break in shooting or an earlier exclusion can explain the gap. No frames are generated.

Under **Presets → Performance → Test JPEG speed**, choose one pass or 100, 500, 1,000 or 3,000 full-size decodes. A test shorter than the selection takes the first frames. A longer one cycles through the photos. The report in Download/TimeLapse records whether photos repeated, elapsed time including pauses, throughput, median and 95th percentile decode time, sampled Java and native heaps, free storage and thermal readings. It includes device model and Android API level. It excludes filenames, URIs, photo data and coordinates. Memory samples can miss short peaks. Decoding speed is different from alignment or export speed.

## Meteor Animation timing

Use **Choose merge** after keeping at least one streak. With **Skip empty gaps** off, the duration compresses the complete capture interval into the requested number of seconds. If any EXIF dates are missing, Astro uses timeline order and spacing. Turn it on to distribute only the exposures with kept lines evenly. Lines in the same photo appear together unless a limit requires separate display frames. The last event can be cut short at the movie boundary. The hold repeats the final frame.

* **Chronological** keeps each streak visible for the chosen time. **Accumulation** keeps every streak. **Fade** adjusts brightness within the visibility period. There is no synthesized flight path.
* **Max overlap** applies to Chronological and Fade. Zero disables it. A positive limit retires older streaks first. When several events land on one video frame, Astro can shift their timing to give each one at least one frame. Increase duration or the limit if there are more events than available slots.
* **Fade in** and **Fade out** use milliseconds. Zero fade-in starts at full brightness. Zero fade-out uses all remaining time. Fade-in takes priority if the sum exceeds visibility. Very short intervals are quantized to video frames.
* **Base light %** adjusts the background independently of meteor gain. Start at 100. A hand-drawn protected foreground retains its original exposure. Keep the background near 100 for natural color.

## Check and review a scan

**Checking photos** checks access and JPEG header dimensions for each selected file. If a problem appears, look for the filenames in the list. Reconnect the storage or exclude incompatible photos. If the first frame has an unusual size, check the base selection before excluding a large group. A header check cannot detect every damaged JPEG. The free-space check estimates space for the scan records only. Videos and stills need additional storage.

A running meteor scan can reconnect to a new Astro screen while the process is alive. Tap the processing notification to return. Pause and cancel apply at processing boundaries. If the scan finishes while no screen is open, use **Frames → Last scan**. If Android kills the process, use **Resume scan**. Finish any 2.11 scan before upgrading because the detector changed.

In Meteor Finder, tap **Compare** near **Keep** and **Skip**. The candidate and registered base are both shown at 3× brightness. The mint divider separates the two views. Use pinch zoom to inspect the line and surrounding stars. A black edge can mean the sky was outside the base photo. **Full frame** returns to the yellow outline. Undo and redo change the decision immediately without opening another list. The comparison changes only the preview. [Example](screens/compare.png)

## Resume a meteor scan

If a meteor scan or analysis stops, reconnect the same storage and open **Frames → Resume scan**. The button appears only while an unfinished scan is saved. Save current edits first. Successful recovery replaces your working timeline and Last scan with the recovered project. Your manual save stays intact.

During **Checking JPEGs**, Astro rereads each previously measured JPEG. A large folder on USB may take time. Then the analysis counter starts again and advances through saved results. The reference check and candidate classification run again. The scan uses its original selection, order, sky line, strictness and analysis resolution. If a completed JPEG changed, restore the exact original at the same location or start a new scan. Avoid changing any photos during a scan.

One interrupted meteor scan is kept on this device. **Resume scan → Discard** removes only unfinished progress. A new scan also asks before replacing it. Clearing temporary files leaves progress intact. Portable backups exclude incomplete scans. Grouping and movie requests have separate recovery controls.

## Back up a night of work

Use **Frames → Project tools → Back up project** while the right project is open. The app reads every original JPEG once, including excluded photos and other framing groups. Keep USB storage connected. Progress, pause and cancellation are available. Look for **Astro-project_…json** under **My Files → Internal storage → Download → TimeLapse**. Each backup has a separate name. Keep the JSON and the original JPEGs together when moving to another phone. The JSON alone cannot reproduce your photos.

**To restore**, tap **Frames → Project tools → Restore backup** and pick the project JSON. Then choose the JPEG folder or select all original JPEGs. Scanning a folder reads its direct children. For a large mixed folder, selecting only the relevant originals can save time. The app reads the JPEG contents again and matches exact copies even if files moved or changed names. Matching requires the original bytes. Editing, recompressing or stripping EXIF changes a file. For identical duplicates, keep their original filenames. If a match is missing or ambiguous, the current project stays open.

After a successful restore, check the selected count, sky line and kept streaks. Tap **Save project** to update your private manual save. Restore replaces your working timeline, leaving the private manual and automatic files untouched. Save current changes before starting. A backup preserves the order, groups, exclusions, reviewed lines, alignments, boundaries and editing controls. It excludes image bytes, storage URIs, undo history, device performance policy and private preset slots. The JSON includes filenames, timestamps and file fingerprints. Treat it as private.

**Before changing installations**, test a restore while you still have your working project. Only 2.10 and later can create portable files. Installing a new build cannot extract private data from an older differently signed installation. Metadata exports and diagnostic JSON files are separate formats.

## Recover scans and manage storage

Under **Frames**, scroll down to **Project**.

| Action | What it does |
| --- | --- |
| Last scan | Shows the time and size of the last automatic save. Each successful framing pass or meteor analysis replaces this slot. Reopen returns to grouped photos or the meteor review. You can delete this slot separately with confirmation. |
| Save project | Saves the current project in a separate manual slot, including grouping, exclusions, alignment, tracing and review decisions. Use it after reviewing and before starting over. |
| Reopen | Loads the manual save, replacing the current timeline. Both saves refer to the original files. Keep them available and reconnect USB storage as needed. |
| Temporary files | Reports the count and total size of removable files. Confirm to remove unused video previews, interrupted internal MP4s and unfinished project writes. Close the classic editor first to release its preview. |

The automatic save is a snapshot at scan completion. Later edits require a manual save. Resume scan uses a separate private folder. Partial movies cannot resume. Clearing temporary files leaves both saves, original photos and finished exports intact. Uninstalling the app or clearing its data erases its private saves.

## Group a mixed folder by framing

<img src="screens/framing.png" width="305" alt="Two camera positions and one single photo">

1. In **Frames**, use **Folder** or **Pick photos** to import the whole batch. Sort first if you prefer capture order. Tap **Group by framing** under the import buttons. This optional scan runs offline and can be paused or cancelled.
2. Look for your tripod position by thumbnail. The largest groups appear first. Each row shows the total photo count, endpoint filenames and resolution. The endpoints describe the first and last files in the current order. Matching photos can be interleaved with other shots.
3. Tap one row. The timeline, range tools, Meteor Finder, previews and exports now use only that group. The selected count above the actions reflects manual exclusions. You can still exclude a bad frame without losing the group.
4. Tap the group button again to switch views. **Show all** restores the full timeline and retains your exclusions. **Choose framing** reopens cached results. **Save project** stores the full import, grouping, current view and each view's meteor analysis. Reopening needs the original files. Importing a new selection starts over.

Astro compares the position and direction of landscape edges in small, orientation-corrected previews. This works best with distinctive stationary features such as mountain ridges, buildings and trees. It ignores timestamps for matching, so two visits to the same viewpoint can appear together. Check the first and last times before making a timelapse. Different pixel dimensions are kept separate. Very dark or sky-only photos, heavy clouds, frost, unreadable previews and uncertain matches can appear as single photos. A single photo remains available in **Show all**. No originals are moved, duplicated or deleted.

## Screen for meteors before merging

<img src="screens/meteor-finder.png" width="305" alt="Meteor Finder showing one synthetic streak in three JPEGs">

1. If you have already selected a framing, keep that timeline. Otherwise use **Frames → Folder** to load the night. Sort by capture time, remove poor frames and leave the ordinary sky photos selected. Finder needs at least two matching JPEGs, including a background.
2. Choose **Meteor Finder** beside Astro. In **Settings**, start with **Auto best**, set **Sky area %** from the top down to the horizon and try **Strictness 3**. A lower threshold such as 2 can recover faint trails and increase false positives. Tap **Scan**. You can pause or cancel. A rescan asks before replacing the review.
3. **Photo list** has a row per streak. Filter by Unreviewed, Kept, Skipped or Fixed repeats. Select a repeat to reveal it in review. Aligned without detections lists included, aligned photos with zero proposals. Photos with hidden repeats belong in Fixed repeats. Use Trace on those frames. In the main review, the first number counts distinct candidate photos. The larger denominator counts included images from the scan, including the background and any unaligned photos. Likely and manually marked meteors come first, then uncertain streaks and persistent tracks. Line score measures the visibility and shape of a streak. It cannot establish that the streak was a meteor.
4. Examine the yellow box. Try **Crop**, **Bright crop** and **Full frame**. **Keep** or **Skip** decides just that streak and advances to the next unreviewed one. Use the streak arrows to revisit decisions, including another line in the same JPEG. Skipping leaves the source selected. **Keep by score** accepts unreviewed possible meteors above the score cutoff. Check persistent tracks manually. Aircraft, satellites and actual meteor trains can all persist.
5. Check **Unaligned** separately. A failed alignment is inconclusive. Use **Manual alignment** and **Trace** if needed. For an undetected meteor, scrub to its aligned frame, then drag over the streak with **Trace**. A manual trace is kept immediately. The background itself is never a candidate layer. If it contains a meteor, select a clear photo, set **Reference → Current** and scan again. Save important results before replacing a scan.
6. Use **Frames → Save project** to retain the analysis and decisions. **Reopen** restores the saved session. Re-enter Finder and use Photo list to continue. Excluded photos cannot contribute kept streaks. Rescan for photos outside the saved analysis.
7. Tap **Choose merge** after keeping at least one streak. Astro reuses the alignment and review. **Preview** checks the result before **Export photo** or **Export MP4**. You can return to Finder and select a different merge without rescanning.

| Result | Merge choice |
| --- | --- |
| Photograph with the reference sky and landscape | **Add** adds the extracted light. **Screen** limits brightening near highlights. |
| Streaks on a black background | **Residual on black** isolates the kept signal. |
| Fixed-star MP4 | **Chronological** follows capture order, **Accumulation** keeps earlier streaks visible, and **Fade** lets them disappear. |

Only kept streaks are added. With Reference background, any object already present in the reference remains. Choosing a clean reference is important. Check the sky boundary if a streak is cut off.

### Tripod sequences and faint streaks

1. Use the original camera JPEGs. Group by framing and select a single tripod view in capture order. Avoid mixing cropped screenshots, marked-up images, or different camera positions.
2. In **Presets**, select **Maximum quality** for more analysis detail. In **Meteor Finder**, choose a clear frame from this sequence and select **Reference → Current**. The reference supplies the background and never appears in the detection list.
3. Set **Sky area %** from the top. Place the cyan line just above the tallest branches if you only need the higher sky. Anything below the line will be missed. Start at strictness 3. Try 2 if needed, checking for extra noise. Tap **Scan**. Old project results remain unchanged until a fresh scan replaces them. Preserve prior work first. Scanning replaces the current analysis, manual traces and decisions.
4. The regular list suppresses stationary foreground edges, then sets aside repeated lines seen in at least three different photos spanning at least six sequence positions. Other lines in the very same photo stay eligible. If any repeats remain, use **Show repeats** to review them and **Keep** to restore one. A kept line stays visible when repeats are hidden. Bulk acceptance excludes fixed-position repeats.
5. The repeat control can only reveal proposals that reached the review stage. If a real streak never appears, inspect the original on the timeline and use **Trace** on its aligned photo. Choose another reference if necessary. Low contrast, severe JPEG compression, poor alignment, camera motion, or a long-lasting train can still lead to misses. A line score cannot confirm a meteor.

## Full HD+ workspace

In portrait (1080 × 2340), open the picker beside **Astro** for all six modes. Below the preview, check the name, dimensions and position in the sequence. Scrub for large jumps or tap the arrows to step one picture at a time. A mint outline marks the current thumbnail. A coral outline means the current frame is excluded. Tap the upper-right preview icon to hide the controls for inspection. Tap it again to return.

In landscape (2340 × 1080), the picture and scrubber sit on the left. Scroll the controls on the right while keeping the export action in reach. Dismiss the numeric keyboard to restore preview space. Rotation leaves the export dimensions and original aspect ratio alone.

<img src="screens/landscape.png" alt="Landscape Star Trails Video controls" width="640">

The line above Preview and Export shows the selected count before stride and either an estimated movie length or a still format. The duration includes the hold and any Build and fade ending. It describes playback time. While working, Astro replaces the estimate with progress and processing controls. Tap a long status message to read it in full.

## Before installing

Older Studio projects and folder grants remain private to the older app. Keep any installation holding important work. Android blocks in-place updates of Astro if the certificate has changed. See [installation compatibility](../BUILDING.md#existing-installations).

## Make the first movie

1. Download the [TimeLapse Astro ZIP](../README.md), extract **app-astro.apk** and install it. Open **TimeLapse Astro**. All modes are in this app.
2. The **Mode** picker at the top defaults to **Timelapse**. Under **Frames**, tap **Folder** and select the directory containing the JPEG files. The file picker can open a USB drive if its provider exposes a directory. Keep it connected until export completes.
3. Check the selected count and scrub the timeline. Tap **Exclude** or **Restore** to toggle the current picture. For a range, choose the first picture, tap **Mark start**, move to the other endpoint and tap **Exclude range** or **Restore range**. Both endpoints are included. Choose **Save project** to keep a private snapshot.
4. Tap **Settings → Video output**. Start with 1080p, 30 fps, AVC, 12 Mbps and **Every Nth photo** set to 1. This preserves portrait orientation. A 3888 × 5184 JPEG fits inside the 1080p bounding box at 1080 × 1440 before codec alignment. Use 10 to try a shorter export. Setting 1 again restores every selected input.
5. Tap **Export MP4** at the bottom. **Preview** plays smaller frames inside Astro and creates no file. The import completion message only confirms that the sequence is ready.
6. After verification, use **Play** or **Share** in the completion dialog. It shows the encoder, actual dimensions, frame count, frame rate, duration and filename. Look in **My Files → Internal storage → Movies → TimeLapse** for the MP4. JPEGs and PNGs are in **Pictures/TimeLapse**. Metadata and diagnostics are in **Download/TimeLapse**.

For 445 imported photos with ten excluded, 435 selected frames at 30 fps make 14.5 seconds. With **Every Nth photo** set to 10, Astro retains 44 frames, about 1.47 seconds. The import order, exclusions and stride all affect output. Standard timelapse uses one frame per retained image regardless of EXIF capture gaps.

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
* **Save project** replaces the app's single snapshot. **Reopen** loads source references, exclusions and any saved meteor analysis. Keep the originals in place. Access may need to be granted again. Reimport replaces the current selection.
* Applying a preset changes mode, sorting and controls. **Save preset** remembers edits for that recipe. **Defaults** applies the stock settings. Presets and projects are separate.

### Star trails

The first included frame anchors the landscape. Set **Sky area %** from the top of the image. A value of 70 protects the bottom 30%. A previous meteor horizon curve can also protect the foreground. No star alignment is applied. Progressive extends trails through the retained sequence. Comet decays brightness above the first frame. Fixed window uses two half-window maxima and drops groups of old frames. Build and fade appends a two-second fade after the hold for video. The corresponding still shows the accumulated result.

Trail length controls the decay or approximate window in retained frames. The linear switch applies to Comet. Noise aware ignores small brightness increases. Lighten uses per-channel maxima. Intensity selects by summed RGB. Stride greater than one can leave gaps. A 435-frame progressive export with a two-second hold at 30 fps contains 495 frames and lasts 16.5 seconds.

### Meteors

1. Set the sky limit before analysis. Choose a reference free of aircraft and meteors. Automatic selection estimates star count and contrast. Maximum quality increases the analysis size. The reference supplies the fixed sky and is excluded from line detection.
2. Select **Analyze**. Inspect the match count, residual and overlap for each frame. **Aligned** overlays the registered source on the reference. For an unreliable frame choose **Manual alignment**, tap four widely separated stars, then tap the corresponding four stars in the same order on the reference. Confirm and check the overlay.
3. Optionally use **Horizon** to trace a left-to-right boundary on the reference. The horizontal percentage still limits the sky. Only the curve and the reference are used for final protection. Cyan guides do not appear in the file.
4. **Review** lists line proposals. Check **Crop** and **Bright crop**. Label and acceptance are independent. Reject inaccurate lines and use **Trace** on a registered source to drag from one end of a real streak to the other. Adjust opacity and radius in **Edit streak**. Scores measure line characteristics. They cannot reliably identify a meteor. Adjacent satellite segments, trains and aircraft need review.
5. Save the project before another analysis. Reanalysis replaces the mask and decisions. Composite can save the background, combine positive residuals by Add or Screen, or export signal on black. Use **Save details** for a JSON file with source filenames and settings. This may contain sensitive filenames. The separate benchmark report excludes filenames.
6. For animation choose **Meteor Animation** and keep the reference and at least one accepted source included. Set duration in seconds and visibility in milliseconds. EXIF times set timing when complete, with sorted frame positions as fallback. Accumulation keeps accepted layers on screen. Fade reduces them over the visibility interval. Animation uses the original reference, additive blending and global gain. Hold extends the end of the movie.

## Export behavior and troubleshooting

* 1080p, 1440p, 4K and 8K are bounding boxes. Astro preserves aspect ratio before rounding down for codec alignment. It never increases the requested output beyond source dimensions. Hardware encoders are preferred and HEVC allows AVC fallback. A requested mode can be unsupported, especially high-rate portrait 4K or 8K. Retry 1080p AVC at 30 fps.
* The app works one sequence at a time. It checks memory and thermal status at frame boundaries. A severe thermal reading can pause work automatically. The job uses Android foreground processing. Keep Astro open during the first test. Background limits, process death, storage removal and low memory can interrupt it. A project snapshot does not resume a partial MP4.
* Reserve room for both the temporary MP4 and the published copy. A rough size in MB is seconds × Mbps ÷ 8 per copy. Pause and cancel can take effect after a frame, decoder or encoder finishes. Failed or cancelled jobs should leave originals unchanged. No cloud account or network is required for processing.
* If export fails, report the exact status message, mode, resolution, codec, fps, bitrate, selected count, image dimensions, stride and available storage. If the export succeeded but the player cannot open it, include the completion dialog with its codec name and the file size. Avoid sharing personal photos or an unfiltered system log.
