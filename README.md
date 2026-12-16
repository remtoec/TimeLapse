# TimeLapse Astro 2.10

[**Download TimeLapse Astro / 下載安裝檔**](https://github.com/remtoec/TimeLapse/actions/runs/49681802413/artifacts/16947370237) · [Installation and signature compatibility](BUILDING.md)

**2.9 users** — This development build has a different signature. Keep 2.9 installed if you need its private projects. The backup feature starts in 2.10.

**2.9 用戶** · 此版本的簽署憑證與 2.9 不同。若仍需要舊專案，請保留 2.9。專案備份功能由 2.10 起提供。

Extract **app-astro.apk**. All six modes and the classic editor are in this one app. Keep any older installation that holds projects you need. Android blocks updates signed with a different key.

解壓縮後開啟 **app-astro.apk**。六種模式及傳統編輯器已整合在同一個程式。若舊版仍有重要專案，請勿解除安裝。簽署憑證不同時，Android 會阻止覆蓋安裝。

[English guide](docs/studio.md) · [香港繁體中文操作指南](docs/studio-hk.md) · [Video implementation and tests](docs/video-export.md) · [Control reference](docs/controls.md) · [操作速查表](docs/controls-hk.md)

The bottom buttons follow your progress. Start with **Folder**, then use **Scan** in Meteor Finder. **Choose merge** appears after you keep a streak. Photo and video modes show the appropriate export when ready.

底部按鈕會隨進度改變。先按「選擇資料夾」，進入「流星篩選」後按「掃描」。保留光跡後便可「選擇合成方式」，再匯出相片或影片。

## Start with your photos

| Goal | Steps |
| --- | --- |
| Find meteors in a mixed folder | **Frames → Folder → Group by framing**. Choose the tripod view. Keep the ordinary sky frames for comparison. |
| Make a meteor photo | Choose **Meteor Finder**, adjust the sky line and **Scan**. Check each streak with **Bright crop**. **Keep** the real ones, then **Choose merge → Meteor Composite · Add → Preview → Export photo**. |
| Make star trails | Choose **Star Trails** for a still or **Star Trails Video** for a movie. Pick Progressive or Comet and check the preview. |
| Make a timelapse | Import, sort and exclude unwanted photos. Choose **Timelapse → Settings → Export MP4**. At 30 fps, 435 photos produce 14.5 seconds with every photo included. |

**北海道流星相片** · 在「相片」選擇資料夾，按構圖分組後選取同一機位。保留沒有流星的相片作比較。選「流星篩選」，調整分界線並掃描。逐條檢閱後按「保留」，再選「選擇合成方式 → 流星合成 · 相加」，預覽後匯出相片。

## Move a project between phones

Choose **Frames → Back up project**. Keep the **Astro-project** JSON in **Download/TimeLapse** and all the original JPEGs, including excluded frames. **Restore backup** asks you to pick the JSON and then the JPEGs. It matches the contents of each file. [Backup instructions](docs/studio.md#back-up-a-night-of-work)

按「相片 → 備份專案」。請保留 Download/TimeLapse 內的 **Astro-project** JSON 檔案及全部原相片，包括已剔除的相片。「從備份還原」會要求先選 JSON，再選原相片並核對檔案內容。[備份及還原步驟](docs/studio-hk.md#備份整晚的拍攝專案)

## If a scan stops in 2.10

**Last scan** only opens completed work. Keep your JPEG folder connected and use **Save project** before a long scan. If Android stops the app, reopen the project and scan again. Interrupted scan recovery is the next milestone.

「上次掃描」只會開啟已完成的結果。長時間掃描前請按「儲存專案」，並保持原相片資料夾連線。如程式中途停止，請重開專案再掃描。

## Working safely

**Sky boundary** · On the photo, drag the solid centre dot up or down. Drag an outer ring to tilt the line. **Frames → Last scan** reopens the latest completed grouping or meteor analysis. Save later decisions with **Save project**. **Temporary files** shows the amount of removable working data.

**天空分界線** · 在相片上拖動中間實心點可上下移動，拖動兩端的圓環可旋轉。「相片 → 上次掃描」可重開最近完成的構圖分組或流星分析。檢閱後請按「儲存專案」。按「暫存檔案」可查看能夠清除的容量。

**Help** · Tap **?** for the current screen, tap a setting label for a worked example or hold an action to see what it does. In Meteor Finder, move the sky line above the trees before the first scan. [See the guide](docs/screens/help.png) · [Preview the sky boundary](docs/screens/sky.png)

**操作提示** · 按模式旁的 **？** 查看操作指南，按設定名稱查看例子，或長按按鈕了解用途。

**Group by framing / 按構圖分組** sorts a mixed folder into sets based on fixed features like mountains and trees. After **Frames → Folder**, tap **Group by framing** and choose a thumbnail. Only that group enters the timeline and export. **Show all** restores the full batch with your exclusions intact. [View the group chooser](docs/screens/framing.png).

**Meteor Finder / 流星篩選** screens a folder before you decide how to combine the photos. From your selected timeline, choose **Meteor Finder → Scan**. Review the yellow boxes, **Keep** or **Skip** each streak, then tap **Choose merge** for three photo blends or three animation styles. The candidate list is a starting point for human review.

For fixed-tripod sequences, Astro compares both the aligned stars and the stationary landscape. **Show repeats / 顯示重複光跡** lets you recover recurring detections hidden from the main list. Use a fresh scan to run the updated detector. [Tripod tips](docs/studio.md#tripod-sequences-and-faint-streaks).

[See the Meteor Finder screen](docs/screens/meteor-finder.png)

For your first timelapse, choose **Frames → Folder**, then **Settings** and **Export MP4**. Videos appear in **Movies/TimeLapse**. Play or share the result from the completion dialog.

[Development progress](PROGRESS.md) · [Verification](docs/video-export.md#verified-build-8949735b)

## Full HD+ workspace

<img src="docs/screens/start.png" width="245" alt="Astro import"> <img src="docs/screens/timelapse.png" width="245" alt="Frame review"> <img src="docs/screens/trail-video.png" width="245" alt="Video settings">

Choose a mode beside **Astro** at the top. With 435 photos selected, the default 30 fps timelapse runs for 14.5 seconds. The estimate above **Export MP4** changes with your settings. Turn the phone sideways to keep the preview on the left and controls on the right. [See the landscape layout](docs/screens/landscape.png).

## Development

Read the [engineering handover](docs/HANDOVER.md) for the code map, current risks, UI priorities and acceptance checks. [Build instructions](BUILDING.md) cover signing and verification. [Progress](PROGRESS.md) distinguishes emulator results from outstanding phone tests.

## Classic editor

The original controls below are available under **Classic editor**.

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
