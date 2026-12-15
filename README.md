# TimeLapse Studio 2.5

[English guide](docs/studio.md) · [香港繁體中文操作指南](docs/studio-hk.md) · [Video implementation and tests](docs/video-export.md)

**Group by framing / 按構圖分組** sorts a mixed folder into sets based on fixed features like mountains and trees. After **Frames → Folder**, tap **Group by framing** and choose a thumbnail. Only that group enters the timeline and export. **Show all** restores the full batch with your exclusions intact. [View the group chooser](docs/screens/framing.png).

**Meteor Finder / 流星篩選** screens a folder before you decide how to combine the photos. From your selected timeline, choose **Meteor Finder → Scan**. Review the yellow boxes, **Keep** or **Skip** each streak, then tap **Choose merge** for three photo blends or three animation styles. The candidate list is a starting point for human review.

For fixed-tripod sequences, 2.5 compares both the aligned stars and the stationary landscape. **Show repeats / 顯示重複光跡** lets you recover recurring detections hidden from the main list. Use a fresh scan to run the updated detector. [Tripod tips](docs/studio.md#tripod-sequences-and-faint-streaks).

[See the Meteor Finder screen](docs/screens/meteor-finder.png)

If you have an earlier Studio and no existing Astro installation, use the [Astro 2.5 ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16859549342) to keep Studio installed. The builds have separate projects and permissions. [Check installation compatibility](BUILDING.md#studio-25-installation-compatibility) before installing.

For an existing Astro installation, download **TimeLapse-Studio** and install **app-studio.apk** alongside it. The top picker selects the mode. Use **Frames → Folder**, then **Settings** and **Export MP4**. Timelapse is selected initially. MP4s appear in **Movies/TimeLapse** and can be played or shared from the completion dialog.

[Offline astrophotography studio and test results](PROGRESS.md) • [Build and APK downloads](BUILDING.md)

[Verified Studio APK ZIP](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16860126885) · [Synthetic test videos and screenshots](https://github.com/remtoec/TimeLapse/actions/runs/49501343742/artifacts/16860650911) · [Test results and retention](docs/video-export.md#verified-build-26ec1746)

## Full HD+ workspace

<img src="docs/screens/start.png" width="245" alt="Studio import"> <img src="docs/screens/timelapse.png" width="245" alt="Frame review"> <img src="docs/screens/trail-video.png" width="245" alt="Video settings">

Choose a mode beside **Studio** at the top. With 435 photos selected, the default 30 fps timelapse runs for 14.5 seconds. The estimate above **Export MP4** changes with your settings. Turn the phone sideways to keep the preview on the left and controls on the right. [See the landscape layout](docs/screens/landscape.png).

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
