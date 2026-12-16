# TimeLapse Astro 2.26

[**Download TimeLapse Astro / 下載安裝檔**](https://github.com/remtoec/TimeLapse/actions/runs/49900320187/artifacts/17045619451) · [Installation and signature compatibility](BUILDING.md)

**Before changing builds** — Hosted builds use temporary signing keys. On 2.10 or later, back up your project and keep the original JPEGs. On 2.9 or earlier, keep the installation if it holds work you need. Those versions have no portable backup.

**更換版本前** · 測試版使用臨時簽署金鑰。使用 2.10 或以後的版本時，請先備份專案及保留全部原相片。2.9 或更早版本沒有匯出專案功能，如仍需要舊專案，請勿解除安裝。

Extract **app-astro.apk**. All six modes and the classic editor are in this one app. Keep any older installation that holds projects you need. Android blocks updates signed with a different key.

解壓縮後開啟 **app-astro.apk**。六種模式及傳統編輯器已整合在同一個程式。若舊版仍有重要專案，請勿解除安裝。簽署憑證不同時，Android 會阻止覆蓋安裝。

[English guide](docs/studio.md) · [香港繁體中文操作指南](docs/studio-hk.md) · [Video implementation and tests](docs/video-export.md) · [Control reference](docs/controls.md) · [操作速查表](docs/controls-hk.md)

The bottom buttons follow your progress. Start with **Folder**, then use **Scan** in Meteor Finder. **Choose merge** appears after you keep a streak. Photo and video modes show the appropriate export when ready.

底部按鈕會隨進度改變。先按「選擇資料夾」，進入「流星篩選」後按「掃描」。保留光跡後便可「選擇合成方式」，再匯出相片或影片。

## Find a faint meteor beside a tree

**Save the current project before rescanning.** Open Meteor Finder and run a fresh scan for local noise thresholds. Go to **Photo list → Fixed repeats** to check a branch. Use **Aligned without detections** to find a missed streak, open the photo and use **Trace**. **Protect areas** lets you paint a tree on the base photo. Red areas stay fixed in the output. Save the project again to retain edits.

**重新掃描前請先儲存專案。** 進入「流星篩選」，重新掃描才會按各區雜訊調整門檻。按「候選相片 → 固定位置重複」檢查樹枝。若有遺漏，選「已對齊但沒有光跡」，開啟相片再按「描繪流星」。按「保護範圍」在底圖塗上樹枝，紅色部分在成品保持固定。完成後請再次儲存專案。

[Mask editor](docs/screens/protect.png) · [Review filters](docs/screens/queue.png) · [Development order](docs/HANDOVER.md#implementation-order)

## A workspace for your photos

Drag the short bar under the timeline to give the photograph or controls more room. Tap it to cycle through sizes. Turn the phone sideways for a split view. **Frames** keeps the filmstrip visible as you scroll. **Settings → Video output** shows the selected resolution, frame rate and codec before you expand it. **Frames → Project tools** holds backup, restore, cleanup and the classic editor.

上下拖動時間軸下方的短橫條，調整相片和工具區的比例。輕按可切換大小。橫向使用時左右分欄。「相片」分頁會固定顯示縮圖。「設定 → 影片輸出」會顯示解像度、幀率和編碼。「相片 → 專案工具」可備份、還原、清除暫存檔及進入傳統編輯器。

[Editor layout and control map](docs/editor-layout.md)

**Interrupted while sorting a large folder?** Use **Frames → Resume grouping** with the original files attached. Save any current edits first. Recovery reopens the timeline from the start of grouping.

**分組中斷？** 接駁原本的儲存裝置，先儲存手上的修改，再按「相片 → 繼續分組」，載入開始分組時的相片清單。

**Clean sky for a meteor photo** · In Meteor Composite, try **Background → Median sky**. Preview before saving. Include at least two aligned neighbours in addition to the reference. Keep ordinary frames in your selection.

**清除天空的短暫光跡** · 在「流星合成」試用「背景 → 天空中位數」。除參考相片外，請保留至少兩張已對齊的相片，包括沒有流星的相片。先預覽再儲存。

**Review a mixed night sky** · Scan one tripod group in capture order. **Show repeats** brings back possible branch detections. **Steady motion across 3+ photos** stays visible for review. Use **Sky feather %** in Meteor Composite to soften a visible seam, starting at 1%.

**檢閱夜空相片** · 按拍攝時間排列同一機位的相片再掃描。可顯示重複光跡檢查樹枝誤判。「連續三張或以上勻速移動」的光跡仍可檢閱。如有接縫，在「流星合成」將「天空羽化 %」設為 1 試看。

**Before rescanning**, use **Scan settings** to compare the existing result with your current selection and controls. Save your review first. While a scan, grouping job or video export runs, reopen Astro to reconnect. If Android stopped the process, use the recovery controls in Frames.

**重新掃描前**，先按「掃描設定」核對上次結果與目前的選擇及設定，並儲存檢閱記錄。掃描、分組或匯出影片期間可重新開啟 Astro 接回工作。如 Android 已終止程式，請使用「相片」內的復原選項。

**Cleaner star trails** · In Meteor Finder, classify an unwanted streak as Aircraft or Satellite and leave it unkept. In Star Trails or Star Trails Video, enable **Hide marked tracks**. Check the preview for gaps where stars crossed the unwanted streak.

**減少星軌上的干擾** · 在「流星篩選」將不需要的光跡標記為飛機或衛星，不要按「保留」。切換至「星軌合成」或「星軌影片」，啟用「隱藏已標記光跡」。請預覽並檢查星軌交疊位置有沒有缺口。

## Start with your photos

| Goal | Steps |
| --- | --- |
| Find meteors in a mixed folder | **Frames → Folder → Group by framing**. Choose the tripod view. Keep the ordinary sky frames for comparison. |
| Make a meteor photo | Choose **Meteor Finder**, adjust the sky line and **Scan**. Tap **Compare** to inspect each streak against the aligned base. **Keep** the real ones, then **Choose merge → Meteor Composite · Add → Preview → Export photo**. |
| Make star trails | Choose **Star Trails** for a still or **Star Trails Video** for a movie. Pick Progressive or Comet and check the preview. |
| Make a timelapse | Import, sort and exclude unwanted photos. Choose **Timelapse → Settings → Export MP4**. At 30 fps, 435 photos produce 14.5 seconds with every photo included. |

**北海道流星相片** · 在「相片」選擇資料夾，按構圖分組後選取同一機位。保留沒有流星的相片作比較。選「流星篩選」，調整分界線並掃描。按「對照」逐條檢閱後按「保留」，再選「選擇合成方式 → 流星合成 · 相加」，預覽後匯出相片。

## Check a bulk transfer

**Frames → Source photos → Check files** reads the selected JPEGs. Exact duplicate copies are preselected for exclusion. Check the list before confirming. Missing files, different resolutions and possible time gaps are listed for inspection. No original files are deleted.

「相片 → 原相片 → 檢查檔案」會讀取已選 JPEG。完全相同的副本會預先勾選，確認前請先核對清單。遺失的檔案、不同尺寸及可能的拍攝空檔只供檢查。原檔不會刪除。

## Review a faint streak

**Meteor Finder → Compare** shows the same patch of sky in two exposures. The candidate appears first, on the left or above the divider. The second view shows the aligned base. Both are brightened for inspection. If the same stars appear in both and a streak appears in just one, check the neighboring frames for satellites or aircraft before tapping **Keep**. **Undo** returns to the previous decision. [See the comparison](docs/screens/compare.png)

「流星篩選 → 對照」顯示兩次曝光的相同星空位置。左方或上方是候選相片，另一邊是已對齊的底圖。兩邊均會提亮，方便檢閱。若只有一邊有光跡，請再檢查前後相片，排除飛機或衛星後才按「保留」。按「復原」可返回上一次決定。

## Save a still or a separate meteor layer

In **Meteor Composite**, move to the frame with the best landscape. Tap **Choose foreground** and confirm its filename. The ground stays in the camera position while the streaks follow the reference stars. Use **Preview** to check the boundary. Try **Linear light** if the brightest streaks lose color with Add. **Transparent PNG** exports just your kept streaks at full resolution to Pictures/TimeLapse. [Still export guide](docs/studio.md#choose-a-landscape-and-save-a-layer)

在「流星合成」移至地景最好的一張，按「選擇前景」並確認檔名。地景保持原位，流星會按底圖的星空對齊。先預覽分界，若「相加」令亮部失去色彩可試「線性光混合」。按「匯出透明流星 PNG」只會將已保留的光跡以原尺寸儲存至 Pictures/TimeLapse。

## Animate the meteors you kept

Choose **Meteor Animation → Fade**. For a compact highlight reel, enable **Skip empty gaps**. Try 1,000 ms visible, 200 ms fade-in and 300 ms fade-out. **Max overlap** of 0 allows all streaks. Use 2 to keep at most two on screen. Use **Accumulation** to keep every accepted streak through the end. [Timing details](docs/studio.md#meteor-animation-timing)

選「流星動畫 → 淡出」。製作精華短片時可開啟「略過空檔」。試用顯示 1,000 毫秒、淡入 200 毫秒、淡出 300 毫秒。「同時顯示上限」設為 0 代表不限，設為 2 則最多同時顯示兩條。選「累積」可保留所有已接受的光跡至片尾。

## Move a project between phones

Choose **Frames → Project tools → Back up project**. Keep the **Astro-project** JSON in **Download/TimeLapse** and all the original JPEGs, including excluded frames. **Restore backup** asks you to pick the JSON and then the JPEGs. It matches the contents of each file. [Backup instructions](docs/studio.md#back-up-a-night-of-work)

按「相片 → 專案工具 → 備份專案」。請保留 Download/TimeLapse 內的 **Astro-project** JSON 檔案及全部原相片，包括已剔除的相片。「從備份還原」會要求先選 JSON，再選原相片並核對檔案內容。[備份及還原步驟](docs/studio-hk.md#備份整晚的拍攝專案)

## Continue an interrupted meteor scan

Reconnect your JPEGs and open **Frames → Resume scan**. Astro checks the completed photos before reusing measurements. Keep the files in their original locations. Save current edits before resuming. **Last scan** still opens the last completed result. [Recovery guide](docs/studio.md#resume-a-meteor-scan)

重新連接原相片，選「相片 → 繼續掃描」。程式會先核對已分析的相片，再沿用已完成的量度結果。請保留原有檔案位置，並先儲存目前的修改。「上次掃描」仍會開啟最近一次已完成的結果。[續掃步驟](docs/studio-hk.md#繼續篩選流星)

## After an interrupted video export

Open **Frames → Interrupted video → Reopen**. Reconnect the same folder first. Check the restored settings and tap **Export MP4**. Astro encodes a new movie from the first frame. The unfinished request is separate from your manual project. [Video recovery](docs/studio.md#restart-an-interrupted-movie)

先重新連接原相片資料夾，再選「相片 → 未完成的影片 → 重新開啟」。檢查還原的設定，按「匯出 MP4」由第一格重新製作。未完成的影片設定與手動儲存的專案分開保存。

## Working safely

**Sky boundary** · On the photo, drag the solid centre dot up or down. Drag an outer ring to tilt the line. **Frames → Last scan** reopens the latest completed grouping or meteor analysis. Save later decisions with **Save project**. **Temporary files** shows the amount of removable working data.

**天空分界線** · 在相片上拖動中間實心點可上下移動，拖動兩端的圓環可旋轉。「相片 → 上次掃描」可重開最近完成的構圖分組或流星分析。檢閱後請按「儲存專案」。按「暫存檔案」可查看能夠清除的容量。

**Help** · Tap **?** for the current screen, tap a setting label for a worked example or hold an action to see what it does. In Meteor Finder, move the sky line above the trees before the first scan. [See the guide](docs/screens/help.png) · [Preview the sky boundary](docs/screens/sky.png)

**操作提示** · 按模式旁的 **？** 查看操作指南，按設定名稱查看例子，或長按按鈕了解用途。

**Group by framing / 按構圖分組** sorts a mixed folder into sets based on fixed features like mountains and trees. After **Frames → Folder**, tap **Group by framing** and choose a thumbnail. Only that group enters the timeline and export. **Show all** restores the full batch with your exclusions intact. [View the group chooser](docs/screens/framing.png).

**Meteor Finder / 流星篩選** screens a folder before you decide how to combine the photos. From your selected timeline, choose **Meteor Finder → Scan**. Review the yellow boxes, **Keep** or **Skip** each streak, then tap **Choose merge** for four photo blends or three animation styles. The candidate list is a starting point for human review.

For fixed-tripod sequences, Astro compares both the aligned stars and the stationary landscape. **Show repeats / 顯示重複光跡** lets you recover recurring detections hidden from the main list. Use a fresh scan to run the updated detector. [Tripod tips](docs/studio.md#tripod-sequences-and-faint-streaks).

[See the Meteor Finder screen](docs/screens/meteor-finder.png)

For your first timelapse, choose **Frames → Folder**, then **Settings** and **Export MP4**. Videos appear in **Movies/TimeLapse**. Play or share the result from the completion dialog.

[Feature status](docs/FEATURES.md) · [Development progress](PROGRESS.md) · [Verification](docs/video-export.md#verified-build-951fb9ae)

## Full HD+ workspace

<img src="docs/screens/start.png" width="245" alt="Astro import"> <img src="docs/screens/timelapse.png" width="245" alt="Frame review"> <img src="docs/screens/trail-video.png" width="245" alt="Video settings">

Choose a mode beside **Astro** at the top. With 435 photos selected, the default 30 fps timelapse runs for 14.5 seconds. The estimate above **Export MP4** changes with your settings. Turn the phone sideways to keep the preview on the left and controls on the right. [See the landscape layout](docs/screens/landscape.png).

## Development

Read the [engineering handover](docs/HANDOVER.md) for the code map, current risks, UI priorities and acceptance checks. [Build instructions](BUILDING.md) cover signing and verification. [Progress](PROGRESS.md) distinguishes emulator results from outstanding phone tests.

## Classic editor

Open **Frames → Project tools → Classic editor** to find the original controls below.

Create timelapse videos from another video or a series of photos (the photos will be sorted alphabetically).

* [Main screen](#main-screen)
  * [Toolbar](#toolbar)
  * [Parameters](#parameters)
  * [Media](#media)
* [Examples](#examples)
  * [Smooth](#smooth)
  * [Transition](#transition)
  * [Other](#other)

## Main screen
![](screenshots/main-screen.jpg)


### Toolbar
![](screenshots/toolbar.jpg)

In order:
* Open a video file
* Save the generated video
* ... contains
  * Open a series of images
  * Open an images folder
  * Save the last frame a image (full size)
  * Settings

### Parameters
![](screenshots/parameters.jpg)

* Speed: allow to sub-sample input frames (keep only one of "speed" frames). Example: 3x means use only one of 3 frames. 1x means use all frames.
* Align: allow to align frame (for still). If needed you can create a mask.
* Effect: You can select one from the list. Some effect have an extra parameter. For example for Average, 2x means it will output an average of 2 consecutive frames in a sliding window. Ex: 0 and 1, then 1 and 2 ... . It's better to experiment.
* Output FPS: by default it will match the input but can be changed.
* Duration: you can generate a smaller video to test it before creating the full one.
* Orientation: auto (landscape or portrait, depends on the input), landscape or portrait

### Media
![](screenshots/media.jpg)

In order:
* Play the original video (don't works if the input is a series of images)
* Play the generated video (it will generate it if needed)
* Stop the player

## Examples

### Smooth

Original on left vs smooth 10x on right.

![](examples/smooth/original_vs_smooth_10x.gif)

### Transition

Input images
1 | 2 | 3 | 4
-- | -- | -- | --
![](examples/transition/input_1.jpg) | ![](examples/transition/input_2.jpg) | ![](examples/transition/input_3.jpg) | ![](examples/transition/input_4.jpg)

Crop | No Crop
-- | --
![](examples/transition/crop.gif) | ![](examples/transition/no-crop.gif)

### Other

Normal | Endless Lightest Pixels
-- | --
![](examples/other/simple.gif) | ![](examples/other/endless-lightest-pixels.gif)
