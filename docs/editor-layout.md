# Designing the Astro editor

A person checking 445 photos needs to know which exposure is visible, what a tap will change, and what survives a rescan. A person judging a faint meteor also needs darkness around the picture. Those tasks determine the layout.

The design takes cues from gallery filmstrips, the collapsible adjustment panels in Lightroom Mobile, and the separation of timeline and transport controls in video editors. Astro uses its own Android Views, dark palette and bilingual labels. There are no external editing services or new network dependencies.

## Reviewing a streak

| Previous review | Current review | More space for video controls |
| --- | --- | --- |
| <img src="screens/previous-finder.png" width="242" alt="Previous review with three rows of buttons"> | <img src="screens/meteor-finder.png" width="242" alt="Streak details, Skip and Keep with navigation arrows"> | <img src="screens/video-output.png" width="242" alt="Smaller picture and expanded output settings"> |

The previous layout repeated Photo list and left the score below the initial view. The new layout places the score and filename beside the decision area. The list remains accessible at the bottom. The score describes the line detection and is not a calibrated probability of a meteor.

In these 1080 × 2340 emulator captures the 3:4 synthetic picture fills 877 vertical pixels at the default split and 505 with the divider set for more controls. Black side margins keep the entire frame visible. A wider photograph may occupy less height.

[See the landscape split](screens/landscape.png)

## Allocate space by task

| Situation | Space and behaviour |
| --- | --- |
| Before import | The illustrated viewer occupies about 47% of usable portrait height. Folder and Pick photos stay in the bottom action row. Reopen, Last scan and project tools share the space above it. |
| Portrait after import | Start with 56% of usable height for the **viewer**, including the header, metadata and scrubber. The **picture itself** gets the remaining height inside that area. Drag the divider or tap it to cycle between more photo, more tools and the initial split. The upper limit reserves room for controls. |
| Landscape on a phone | Put the viewer on the left and the scrollable editor on the right. The width weights are 1.25 to 1, roughly 56% and 44% after spacing. The horizontal split starts at 600 dp when width exceeds height. |
| Full-screen inspection | Expand removes the header, metadata, scrubber and editor until the user restores them. Pinch and double-tap zoom still work. |
| Entering numbers | In portrait the keyboard can hide the viewer while typing. Dismiss it to return to the same picture. The layout also works without a keyboard through sliders. |
| Long operations | Progress, pause and cancellation take the place of output actions. Status text can be tapped to read a long error. |

The divider changes layout only. It never crops a JPEG, changes the sky mask or scales exported output. The starting split is per editor session. The source and export orientation are independent of the phone orientation.

## Choose a control for the decision

| User intention | Representation | Why |
| --- | --- | --- |
| Where does the sky end? | Drag the line and its handles on the photograph | A number alone cannot describe a sloping snowfield. |
| Which exposure am I viewing? | Current thumbnail outline, index, filename and scrubber | Keep position visible while scrolling the frame tools. |
| How much feathering, brightness or strictness? | Slider plus exact number | Explore the range quickly and return to a repeatable setting. Tap the labelled question mark for guidance. |
| Is an effect on? | Labelled switch | The value stays visible even when idle. Long-press for context. |
| Which format or style? | List of mutually exclusive choices | Avoid a separate action for every FPS or style. Descriptions help distinguish similar styles. |
| Do I need advanced options? | Expand the named row | Video output exposes a compact summary even when closed. The active mode governs which controls are available. |
| Did I see a meteor? | Separate Skip and Keep actions between previous and next arrows | Preserve text as well as colour. Undo and redo use familiar curved arrows. A score never accepts a streak by itself. |
| Where can I manage files? | Source photos and Project tools disclosures | Separate the current selection from backup, cleanup and legacy editing. |
| What happens next? | Persistent, labelled bottom action | Import, analysis and export are deliberate actions. The primary action follows the sequence and review state. |

## Maintenance and checks

Keep new numeric controls connected to one model value. Preset restoration and direct entry must update the slider, and dragging must update serialization. A disclosure should change visibility only. Avoid rebuilding fields on every tab switch. Keep recovery actions accessible even when the timeline is empty.

The synthetic instrumentation suite uses 1080 × 2340 and 2340 × 1080. It checks the primary action stays on screen, visits all modes, and exercises the filmstrip, output disclosure, divider and export workflow. Manual checks still needed on the Galaxy include large text, keyboard and gesture navigation, display cutouts, TalkBack, Cantonese readability and night-mode contrast. The [English guide](studio.md) and [香港繁體中文操作指南](studio-hk.md) cover everyday use.
