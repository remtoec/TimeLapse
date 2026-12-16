# TimeLapse Astro control reference

[Workflow guide](studio.md) · [香港繁體中文](controls-hk.md)

**Video output**

Open to set resolution, frame rate, encoder and bitrate. The summary follows your selection.

**Project tools**

Back up or restore projects, check temporary files, or open the classic editor.

**Source photos**

Check your current sequence or replace it with a new import. Save your review first.

**Trail adjustments**

Change brightness, blending, decay and marked track removal.

**Animation timing**

Set how many streaks appear together and adjust fading.

**Inspect streak**

Compare a normal crop with a brighter crop, or return to the whole frame.

## Getting started

**Frames**

Choose a folder or a batch of JPEGs. Swipe the slider to inspect photos. A coral frame is excluded.

**Settings**

Tap a label with a question mark for an example. Press and hold an action to see what it does.

**Presets**

Pick a starting point, then tap Apply. You can change any setting before export.

**Timelapse**

Play your photos in sequence. At 30 fps, 300 photos make a 10-second clip.

**Meteor Finder**

Scan first. Check the yellow boxes and keep individual streaks before choosing a photo or movie.

**Meteor Composite**

Combine kept streaks on one fixed sky. Start in Meteor Finder if you haven't reviewed the photos.

**Meteor Animation**

Show the meteors you kept against a still sky. Use Meteor Finder first.

**Star Trails**

Build one photo from moving stars. The first selected photo supplies the landscape.

**Star Trails Video**

Watch trails grow or fade. The first selected photo supplies the landscape.

**Check files**

Read each selected JPEG to find identical copies, changed dimensions and unusually long capture gaps. Only exact duplicates are preselected. Review before excluding. References and reviewed streaks stay protected. Originals are never deleted.

## Choosing photos

**Folder**

Load JPEGs directly inside one folder. A new import replaces the timeline. Save the current project first.

**Pick photos**

Select individual JPEGs for a new timeline. This replaces the current selection.

**Group by framing / Choose framing**

Match mountains, buildings and other fixed details. Tap a thumbnail to work on just that group. Similar views from different nights may be grouped together.

**Show all**

Return to the full import. Your manual exclusions stay in place.

**Exclude**

Leave this photo out of scans and exports. The original stays on your device.

**Restore**

Include this photo in future scans and exports again.

**Inspect**

Load this original at full size. Pinch to check for blur or frost. Large photos need more memory.

**Sort**

Choose capture time, file name or last edit time, then tap Sort. Capture time falls back to file time when missing.

**Reverse**

Turn on and tap Sort to reverse the sequence.

**Mark start**

Mark one end of a range. Move to the other end and choose Exclude range or Restore range. Both ends are included.

**Exclude range**

Skip all photos between your marked start and this photo. The start defaults to the first photo.

**Restore range**

Include all photos from the marked start through this photo again.

**Save project**

Replace the single project saved inside this app, including groups and review choices. Keep originals in their folders. Uninstalling removes the project.

**Back up project**

Read every JPEG, including excluded photos, and save a portable JSON in Download/TimeLapse. It includes filenames, timestamps, groups and reviews. Keep this file private and keep your original JPEGs.

**Restore backup**

Choose your Astro-project JSON, then the folder or all original JPEGs. Astro checks file contents and replaces the timeline only after every match. Save current changes first. Your manual save and last scan stay separate.

**Reopen**

Replace the timeline with your last saved project. Unsaved changes will be lost.

**Classic editor**

Open the original editor for video input and filters. It has a separate selection.

## Video and trails

**Resolution**

1080p is a good first test. 4K retains more detail. The image keeps its shape and is never enlarged. The encoder may reduce the size.

**Frame rate**

Photos shown per second. 30 is a good starting point. At 60, the same timelapse plays twice as fast.

**Codec**

AVC (H.264) plays on more devices. HEVC (H.265) can give similar quality at a lower bitrate. Check playback before sharing.

**Bitrate (Mbps)**

Video bitrate, 1–500 Mbps. Higher values can retain detail and increase file size. At 40 Mbps, 10 seconds is about 50 MB. Device limits apply.

**Every Nth photo**

Use 1 for every photo. Use 5 to keep photos 1, 6, 11 and so on after exclusions. Larger steps shorten the clip but can leave gaps in trails. Range 1–1000.

**End hold (s)**

Keep the last frame on screen for 0–60 extra seconds. In Build and fade, this comes before the fade.

**Smooth exposure**

Smooth sudden brightness jumps between photos. Leave off if you want to preserve deliberate exposure changes.

**Smooth colour**

Smooth shifts in colour and brightness together. Try this if the sky changes between orange and blue.

**Hide marked tracks**

In Meteor Finder, label an aircraft or satellite under Edit streak and leave it unkept. This skips the marked strip in that exposure only. Use a clean first photo. A crossing star may lose a short segment.

**Trail style**

Progressive keeps earlier stars. Comet fades older light. Fixed window keeps roughly the most recent photos. Build and fade adds a two-second return to the first sky in video.

**Tail (photos)**

Set 1–5000 retained photos. A larger number gives a longer comet tail or a longer rolling window. The window length is approximate.

**Trail blend**

Noise aware ignores small changes. Lighten keeps brighter colour channels. Intensity compares the total brightness of each pixel.

**Opacity %**

Strength of the added light, 0–100%. Try 100 for full strength or 50 for a subtler result.

**Noise filter**

Minimum brightness increase for a trail, 0–100. Start at 6. Raise it to remove speckles or lower it to keep faint stars.

**Linear decay**

Fade the comet tail by a fixed amount each photo. Turn off for a fast initial fade followed by a softer tail.

**Meteor style**

Chronological follows capture order. Accumulation keeps all earlier meteors visible. Fade gradually dims each streak.

**Skip empty gaps**

Space photos with kept streaks evenly. Leave off to use the original capture times, or the timeline order when dates are missing.

**Base light %**

Adjust the base exposure for the movie from 0 to 200%. Start at 100. The extracted streak brightness has a separate control.

**Max overlap**

0 means unlimited. A limit of 2 keeps the two newest streaks. Crowded events may shift a few frames to give each streak screen time. Accumulation always keeps all streaks.

**Fade in (ms)**

In Fade mode, increase brightness over the first part of each appearance. 0 gives immediate full brightness. The fade fits inside Visible.

**Fade out (ms)**

In Fade mode, 0 fades over all remaining visibility after fade-in. Set 200 to fade over the final 0.2 seconds. The movie end can cut a fade short.

**Duration (s)**

Fit the sequence into 1–600 seconds before the final hold. Longer movies space the events further apart.

**Each streak (ms)**

How long each streak appears, 1–60000 milliseconds. 1000 means one second. Visibility ends at the last frame.

## Sky and background

**Base photo**

Pick a sharp photo without a meteor. Its stars and landscape anchor the result. Current uses the photo on screen. The reference itself is never a candidate.

**Sky area %**

Drag the solid dot to move the sky line. Drag a ring to tilt it. The percentage measures the centre from the top. Keep trees below it. Scan again to apply changes to meteor results.

**Adjust sky**

Edit the line on the photo for a new scan. Tap again to restore the scanned line. Save your reviewed project before replacing a scan.

**Level line**

Remove the tilt and keep the centre at the same height.

**Interrupted video**

Save current edits first. Reopen checks JPEG access and space, then restores the video timeline and settings. Review them and tap Export MP4 to encode from the beginning. Discard forgets this request only.

**Resume grouping**

Reconnect all originals, including excluded photos. Resume checks saved work, restores the earlier timeline and completes grouping. Save current edits first. Starting new discards unfinished grouping.

**Resume scan**

Reconnect the original JPEGs. Astro checks completed frames and continues the interrupted meteor scan with its saved settings. Success replaces the timeline and Last scan. Save current edits first. Discard removes only unfinished progress.

**Last scan**

The last completed grouping or meteor scan is saved separately. Reopen replaces the timeline. Use Save project for later review edits. Keep the original JPEGs available.

**Temporary files**

Clear leftover video files, inactive classic previews and unfinished saves. Original photos, exports, the last scan and your saved project are kept.

**Scan settings**

Compare your last meteor scan with the next one. The arrows show left and right sky heights. Changing brightness, feathering or output format needs no rescan.

**Strictness**

Start at 3. Try 2 for faint meteors or 4 for fewer false alarms. Higher values are stricter. Range 1–10. Scan again to apply.

**Brightness %**

Brightness of all kept meteors, 0–500%. 100 keeps the extracted brightness. Start there to protect highlights.

**Choose foreground**

Move the timeline to the landscape you prefer, then tap its filename here. It stays fixed below the sky line and inside your protected area. Reset returns to the background setting. Applies to meteor stills only.

**Transparent PNG**

Export only kept streaks with transparent surroundings at full size. This always saves PNG, independent of the photo format. The layer uses the reference sky coordinates.

**Blend**

Add gives natural light trails. Screen softens bright highlights. Residual on black isolates just the streaks for further editing.

**Sky feather %**

Soften a visible seam above the sky line or your drawn horizon in a still. Try 1% of image height. Higher values fade more of a low meteor. Use 0 to turn off. Range 0–10%.

**Background**

Denoise averages similar pixels. Median removes brief streaks. Sigma clip averages values close to the median. These last two need at least two aligned neighbours and up to 620 MiB of temporary space at 20 MP. Pick + ground to combine the landscape without moving it.

**Format**

JPEG is smaller and easy to share. PNG avoids extra compression loss and usually needs more space.

## Finding and reviewing meteors

**Scan / Rescan / Analyze**

Compare at least two same-size photos of one view. A new scan replaces the current alignment, traces and decisions.

**Choose merge**

Keep at least one streak. Choose a still photo or an animation, then preview and export separately.

**Photo list**

Filter individual streaks by review status, revisit repeats or open aligned photos with no detections. The score measures line clarity.

**Unaligned**

Photos with too few matching stars may still contain meteors. Select one and match four stars manually.

**Show repeats / Hide repeats**

Inspect lines that recur at the same camera position. Tree branches are common. Keep any real meteor train you find.

**‹ Streak**

Go back one candidate, including other lines in the same photo.

**Streak ›**

Inspect the next candidate without changing this decision.

**Keep**

Include just the highlighted streak in the merge and advance to an unreviewed line.

**Skip**

Leave this streak out. Other streaks on the same photo are still available.

**Compare**

Compare the candidate with the same sky area in the aligned base. Both previews are 3× brighter. Black edges can be outside the overlap. Keep or skip the streak, or undo a decision.

**Crop**

Inspect the area around the streak. This only affects the preview.

**Bright crop**

Triple the brightness of the detail preview to check faint lines. Export brightness stays unchanged.

**Full frame**

Return from the detail view to the entire photo with the streak marked.

**Trace**

Choose an aligned photo other than the background and drag along the real streak. A manual trace is kept immediately.

**Classification**

Steady motion means a similar speed and direction over three or more photos. It may be a satellite, aircraft or meteor train. Inspect the frames and choose Keep to include it.

**Edit streak**

Change the label, strength and width of one streak. Use Keep or Accept separately to include it.

**Save details**

Save analysis settings, file names, positions and decisions as JSON in Download/TimeLapse. Check file names before sharing.

**Protect areas**

Paint branches or tap polygon corners on the base photo. Red areas stay fixed in the result. The eraser removes paint. Invert swaps the protected and open sky. Save the project after applying. Scan results stay unchanged.

**Horizon**

Draw left to right along the skyline. The area below the curve is protected in the result. The sky percentage still limits detection.

**Aligned**

Overlay this sky on the background at half strength. Double stars suggest a poor match.

**Original**

Return to the source photo and clear the selected streak. Review decisions stay saved in this session.

**Manual alignment • match 4 stars**

Tap four widely spaced stars here, then the same four on the background in the same order. Check the overlay before exporting.

**Review**

Select a line, inspect the crop, then accept or reject it. A high line score can also indicate an aircraft.

**Accept**

Add the selected line to the merge.

**Reject**

Remove this line from the merge without removing the photo.

**Undo**

Reverse the last streak edit in this review session.

**Redo**

Reapply the last streak edit you undid.

**Keep by score**

Keep unreviewed possible meteors at or above a line score you choose. This can include false positives.

**Radius (pixels)**

Distance from the line to each edge of the mask, 1–80 analysis pixels. A wider mask includes more glow and nearby stars.

**Minimum score %**

Only unreviewed possible meteors at this score or higher will be kept. Check bright aircraft tracks afterwards.

**Save background**

Save the selected background without adding kept streaks. Objects already in the reference remain.

## Preview and export

**Preview**

Check a smaller version in the app. No file is saved.

**Export MP4**

Save a video in Movies/TimeLapse. Check the length above this button before exporting.

**Export photo**

Save one full-size photo in Pictures/TimeLapse. The original JPEGs stay untouched.

**Pause / Resume**

Pause at the next processing step. Tap again to continue. Heat protection can keep processing paused.

**Cancel**

Stop this task at the next processing check. Your source files are safe.

## Presets and performance

**Preset**

Choose a starting setup. Selecting a name alone does not change your current settings.

**Apply**

Load the selected preset and its sorting order. Check the new mode and settings before export.

**Save preset**

Store the current settings under the selected preset name. Photo selections are saved separately with Save project.

**Defaults**

Apply the built-in settings for this preset. Your saved version remains available with Apply.

**Performance**

Balanced suits most runs. Battery saver limits CPU work. Maximum performance allows more workers. Maximum quality scans larger previews for faint lines and uses more memory.

**Pause if hot**

Pause processing automatically when the phone reports severe heat. Processing continues after cooling.

**Red night mode**

Dim the screen and tint the editor red to protect night vision. Saved colours stay unchanged.

**Test JPEG speed**

Decode each selected photo once or choose a test length. Longer tests repeat the selection and can heat the phone. The JSON report omits photos, filenames and GPS.

**Show base**

Open the excluded base photo in Frames. Tap Restore to use the analysis again.
