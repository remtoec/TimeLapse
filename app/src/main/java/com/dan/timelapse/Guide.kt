package com.dan.timelapse

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.view.*
import android.widget.*

internal val Context.chinese get()=resources.configuration.locales[0].language=="zh"
internal fun Context.say(en:String,hk:String)=if(chinese)hk else en

// Stable keys keep guide entries independent of translated labels and preset indices.
data class Tip(val en:String,val hk:String)
internal val tips=buildMap<String,Tip> {
    fun explain(id:String,en:String,hk:String){ put(id,Tip(en,hk)) }
    explain("Video output","Open to set resolution, frame rate, encoder and bitrate. The summary follows your selection.",
        "展開設定解像度、幀率、編碼及位元率。摘要會隨選擇更新。")
    explain("Project tools","Back up or restore projects, check temporary files, or open the classic editor.",
        "備份或還原專案、檢查暫存檔案，或開啟傳統編輯器。")
    explain("Source photos","Check your current sequence or replace it with a new import. Save your review first.",
        "檢查目前的相片清單，或重新匯入相片。更換前請先儲存檢閱記錄。")
    explain("Trail adjustments","Change brightness, blending, decay and marked track removal.",
        "調整星軌亮度、混合、衰減及隱藏已標記光跡。")
    explain("Animation timing","Set how many streaks appear together and adjust fading.",
        "調整同時出現的光跡數量及淡入淡出時間。")
    explain("Inspect streak","Compare a normal crop with a brighter crop, or return to the whole frame.",
        "比較原色及提亮的局部放大圖，或返回全圖。")
    explain("Frames","Choose a folder or a batch of JPEGs. Swipe the slider to inspect photos. A coral frame is excluded.",
        "選擇資料夾或一批 JPEG，拖動時間軸逐張查看。紅框表示已剔除。")
    explain("Settings","Tap a label with a question mark for an example. Press and hold an action to see what it does.",
        "輕按附有問號的欄目名稱查看例子。長按操作按鈕可查看用途。")
    explain("Presets","Pick a starting point, then tap Apply. You can change any setting before export.",
        "先選預設，再按「套用」。匯出前可按需要修改設定。")
    explain("Timelapse","Play your photos in sequence. At 30 fps, 300 photos make a 10-second clip.",
        "順序播放相片。每秒播放 30 張時，300 張相片可製成 10 秒影片。")
    explain("Meteor Finder","Scan first. Check the yellow boxes and keep individual streaks before choosing a photo or movie.",
        "先掃描，再逐條檢查黃框內的光跡。保留想要的光跡後，再選合成相片或影片。")
    explain("Meteor Composite","Combine kept streaks on one fixed sky. Start in Meteor Finder if you haven't reviewed the photos.",
        "將保留的流星合成到同一片星空。未檢閱相片時，建議先用「流星篩選」。")
    explain("Meteor Animation","Show the meteors you kept against a still sky. Use Meteor Finder first.",
        "在固定星空上依次顯示已保留的流星。請先用「流星篩選」。")
    explain("Star Trails","Build one photo from moving stars. The first selected photo supplies the landscape.",
        "把星星移動的軌跡合成一張相片，前景取自第一張已選相片。")
    explain("Star Trails Video","Watch trails grow or fade. The first selected photo supplies the landscape.",
        "製作星軌逐漸延長或淡出的影片，前景取自第一張已選相片。")
    explain("Check files","Read each selected JPEG to find identical copies, changed dimensions and unusually long capture gaps. Only exact duplicates are preselected. Review before excluding. References and reviewed streaks stay protected. Originals are never deleted.",
        "讀取所選 JPEG，檢查完全相同的副本、尺寸變化及較長的拍攝間隔。只有相同副本會預先勾選，請確認後才剔除。底圖及已檢閱的光跡受保護。原相片不會刪除。")
    explain("Folder","Load JPEGs directly inside one folder. A new import replaces the timeline. Save the current project first.",
        "載入這個資料夾內的 JPEG，不包括子資料夾。重新匯入會取代目前的時間軸，請先儲存專案。")
    explain("JPEG +","Select individual JPEGs for a new timeline. This replaces the current selection.",
        "選取多張 JPEG 建立新時間軸，原有選擇會被取代。")
    explain("Group by framing","Match mountains, buildings and other fixed details. Tap a thumbnail to work on just that group. Similar views from different nights may be grouped together.",
        "按山脊、建築物等固定景物分組。按縮圖只處理該組相片。不同晚上拍攝的相似構圖也可能歸入同一組。")
    explain("Show all","Return to the full import. Your manual exclusions stay in place.",
        "返回整批相片，保留手動剔除記錄。")
    explain("Exclude","Leave this photo out of scans and exports. The original stays on your device.",
        "掃描及匯出時會略過此相片，原圖會保留在裝置上。")
    explain("Restore","Include this photo in future scans and exports again.","重新加入此相片，供下次掃描及匯出使用。")
    explain("Inspect","Load this original at full size. Pinch to check for blur or frost. Large photos need more memory.",
        "以原始解像度載入此相片，雙指放大檢查是否模糊或結霜。大相片會用較多記憶體。")
    explain("Sort","Choose capture time, file name or last edit time, then tap Sort. Capture time falls back to file time when missing.",
        "選擇拍攝時間、檔名或修改時間，再按「排序」。若缺少拍攝時間，會改用檔案時間。")
    explain("Reverse","Turn on and tap Sort to reverse the sequence.","勾選後按「排序」，即可倒轉相片次序。")
    explain("Mark start","Mark one end of a range. Move to the other end and choose Exclude range or Restore range. Both ends are included.",
        "標記範圍起點，移到終點，再按「剔除範圍」或「還原範圍」。起點和終點都會計算在內。")
    explain("Exclude range","Skip all photos between your marked start and this photo. The start defaults to the first photo.",
        "略過標記起點至目前相片。若未標記，會由第一張相片開始。")
    explain("Restore range","Include all photos from the marked start through this photo again.",
        "重新加入由標記起點至目前相片的所有相片。")
    explain("Save project","Replace the single project saved inside this app, including groups and review choices. Keep originals in their folders. Uninstalling removes the project.",
        "覆寫本程式內唯一的專案，包括組別和檢閱記錄。請保留原圖位置。解除安裝會刪除專案。")
    explain("Back up project","Read every JPEG, including excluded photos, and save a portable JSON in Download/TimeLapse. It includes filenames, timestamps, groups and reviews. Keep this file private and keep your original JPEGs.",
        "讀取全部 JPEG（包括已剔除的相片），將專案 JSON 儲存至 Download/TimeLapse。備份包含檔名、時間、分組及檢閱記錄。請妥善保管備份及原相片。")
    explain("Restore backup","Choose your Astro-project JSON, then the folder or all original JPEGs. Astro checks file contents and replaces the timeline only after every match. Save current changes first. Your manual save and last scan stay separate.",
        "先選擇 Astro-project JSON，再選資料夾或全部原相片。程式會核對檔案內容，全部吻合才取代時間軸。請先儲存目前修改。手動儲存及上次掃描不受影響。")
    explain("Reopen","Replace the timeline with your last saved project. Unsaved changes will be lost.",
        "以最近儲存的專案取代目前時間軸，未儲存的更改會遺失。")
    explain("Classic editor","Open the original editor for video input and filters. It has a separate selection.",
        "開啟原有編輯器以匯入影片及套用濾鏡，需另外選取素材。")
    explain("Resolution","1080p is a good first test. 4K retains more detail. The image keeps its shape and is never enlarged. The encoder may reduce the size.",
        "試片可選 1080p。4K 保留更多細節。保持原圖比例，不會放大。實際尺寸視乎編碼器而定。")
    explain("FPS","Photos shown per second. 30 is a good starting point. At 60, the same timelapse plays twice as fast.",
        "每秒顯示的畫面數。建議先試 30。同一批縮時相片選 60，播放速度便會加倍。")
    explain("Codec","AVC (H.264) plays on more devices. HEVC (H.265) can give similar quality at a lower bitrate. Check playback before sharing.",
        "AVC（H.264）兼容較多裝置。HEVC（H.265）可用較低位元率維持相近畫質，分享前建議先試播。")
    explain("Mbps","Video bitrate, 1–500 Mbps. Higher values can retain detail and increase file size. At 40 Mbps, 10 seconds is about 50 MB. Device limits apply.",
        "影片位元率可設為 1–500 Mbps。數值較高可保留更多細節，檔案亦較大。40 Mbps 的 10 秒影片約佔 50 MB，實際上限視乎裝置。")
    explain("Frame stride","Use 1 for every photo. Use 5 to keep photos 1, 6, 11 and so on after exclusions. Larger steps shorten the clip but can leave gaps in trails. Range 1–1000.",
        "填 1 會用全部已選相片。填 5 會用第 1、6、11 張，如此類推。數值愈大，影片愈短，星軌亦較易出現空隙。可填 1–1000。")
    explain("Hold (s)","Keep the last frame on screen for 0–60 extra seconds. In Build and fade, this comes before the fade.",
        "最後一格額外停留 0–60 秒。如選「累積及淡出」，會先停留再淡出。")
    explain("Deflicker","Smooth sudden brightness jumps between photos. Leave off if you want to preserve deliberate exposure changes.",
        "減少相片之間突然的明暗變化。如想保留刻意調整的曝光，請關閉。")
    explain("Smooth WB","Smooth shifts in colour and brightness together. Try this if the sky changes between orange and blue.",
        "同時減少色溫及亮度跳動。若天空忽藍忽橙，可試用此選項。")
    explain("Hide marked tracks","In Meteor Finder, label an aircraft or satellite under Edit streak and leave it unkept. This skips the marked strip in that exposure only. Use a clean first photo. A crossing star may lose a short segment.",
        "先在流星篩選的「編輯光跡」標記飛機或衛星，不要按「保留」。只會略過該張相片的標記區域。請使用沒有光跡的首張相片。交疊的星軌可能出現小缺口。")
    explain("Trail style","Progressive keeps earlier stars. Comet fades older light. Fixed window keeps roughly the most recent photos. Build and fade adds a two-second return to the first sky in video.",
        "「漸進星軌」保留之前的星光。「彗星」讓舊星光逐漸變暗。「固定長度」只保留最近一段星軌。「累積及淡出」會在影片結尾用兩秒淡回最初的星空。")
    explain("Trail frames","Set 1–5000 retained photos. A larger number gives a longer comet tail or a longer rolling window. The window length is approximate.",
        "可填 1–5000 張，按取樣後的相片計算。數值愈大，彗尾或保留的星軌愈長。固定長度是近似值。")
    explain("Trail blend","Noise aware ignores small changes. Lighten keeps brighter colour channels. Intensity compares the total brightness of each pixel.",
        "「抑制雜訊」略過細微變化。「變亮」保留各色彩通道較亮的部分。「最大亮度」比較每個像素的總亮度。")
    explain("Opacity %","Strength of the added light, 0–100%. Try 100 for full strength or 50 for a subtler result.",
        "新增光跡的不透明度可設為 0–100%。100 保留全部亮度，50 效果較柔和。")
    explain("Noise","Minimum brightness increase for a trail, 0–100. Start at 6. Raise it to remove speckles or lower it to keep faint stars.",
        "星光需要比背景亮多少才會保留，可填 0–100。先試 6，調高可減少雜點，調低可保留暗星。")
    explain("Linear decay","Fade the comet tail by a fixed amount each photo. Turn off for a fast initial fade followed by a softer tail.",
        "每張相片減去固定亮度。關閉時會先快速變暗，再慢慢淡出。")
    explain("Meteor style","Chronological follows capture order. Accumulation keeps all earlier meteors visible. Fade gradually dims each streak.",
        "「時間順序」依次顯示流星。「累積」保留已出現的流星。「淡出」讓每條光跡逐漸消失。")
    explain("Skip empty gaps","Space photos with kept streaks evenly. Leave off to use the original capture times, or the timeline order when dates are missing.",
        "把保留了光跡的相片平均分佈在影片內。關閉時會按照原拍攝時間排列，缺少時間時則沿用時間軸次序。")
    explain("Base light %","Adjust the base exposure for the movie from 0 to 200%. Start at 100. The extracted streak brightness has a separate control.",
        "調整影片底圖亮度，範圍為 0 至 200%。建議先用 100。光跡亮度可獨立調整。")
    explain("Max overlap","0 means unlimited. A limit of 2 keeps the two newest streaks. Crowded events may shift a few frames to give each streak screen time. Accumulation always keeps all streaks.",
        "0 代表不設上限。選 2 會保留最新兩條光跡。密集出現的光跡可能會稍為調整出現時間，確保每條都能顯示。累積模式會保留所有光跡。")
    explain("Fade in (ms)","In Fade mode, increase brightness over the first part of each appearance. 0 gives immediate full brightness. The fade fits inside Visible.",
        "淡出模式中，光跡出現時逐漸變亮。0 代表立即以正常亮度顯示。淡入時間包括在顯示時間內。")
    explain("Fade out (ms)","In Fade mode, 0 fades over all remaining visibility after fade-in. Set 200 to fade over the final 0.2 seconds. The movie end can cut a fade short.",
        "淡出模式中，0 代表用淡入後餘下的顯示時間逐漸淡出。輸入 200 即在最後 0.2 秒淡出。影片結束可能會截短淡出過程。")
    explain("Duration (s)","Fit the sequence into 1–600 seconds before the final hold. Longer movies space the events further apart.",
        "將整段流星動畫安排在 1–600 秒內，另加結尾停留時間。影片愈長，流星出現的間隔愈大。")
    explain("Visible (ms)","How long each streak appears, 1–60000 milliseconds. 1000 means one second. Visibility ends at the last frame.",
        "每條流星顯示 1–60000 毫秒。1000 毫秒等於一秒，最遲於影片結尾停止。")
    explain("Reference","Pick a sharp photo without a meteor. Its stars and landscape anchor the result. Current uses the photo on screen. The reference itself is never a candidate.",
        "選一張清晰、沒有流星的相片做底圖，用來對齊星空和固定前景。「目前相片」指畫面上的相片。底圖本身不會列入候選。")
    explain("Sky %","Drag the solid dot to move the sky line. Drag a ring to tilt it. The percentage measures the centre from the top. Keep trees below it. Scan again to apply changes to meteor results.",
        "拖動實心點可上下移動天空分界線，拖動兩端圓環可旋轉。百分比由相片頂部計至線的中心。樹梢應在線下，調整後請重新掃描流星。")
    explain("Adjust sky","Edit the line on the photo for a new scan. Tap again to restore the scanned line. Save your reviewed project before replacing a scan.",
        "在相片上調整下次掃描的分界線。再按一次可還原上次掃描的線。重新掃描前請先儲存已檢閱的專案。")
    explain("Level line","Remove the tilt and keep the centre at the same height.","取消傾斜，保留中心高度。")
    explain("Interrupted video","Save current edits first. Reopen checks JPEG access and space, then restores the video timeline and settings. Review them and tap Export MP4 to encode from the beginning. Discard forgets this request only.",
        "請先儲存目前的修改。重新開啟會核對相片及儲存空間，再還原影片時間軸和設定。確認後按匯出 MP4 由頭製作。捨棄只會移除此影片設定。")
    explain("Resume grouping","Reconnect all originals, including excluded photos. Resume checks saved work, restores the earlier timeline and completes grouping. Save current edits first. Starting new discards unfinished grouping.",
        "請重新連接所有原相片，包括已剔除的相片。繼續分組會核對已完成的記錄，還原之前的時間軸並完成分組。請先儲存目前的修改。重新分組會捨棄未完成的進度。")
    explain("Resume scan","Reconnect the original JPEGs. Astro checks completed frames and continues the interrupted meteor scan with its saved settings. Success replaces the timeline and Last scan. Save current edits first. Discard removes only unfinished progress.",
        "請先重新連接原相片。程式會核對已分析的相片，沿用中斷前的設定繼續篩選流星。完成後會取代目前的時間軸及上次掃描，請先儲存現有修改。「捨棄」只會刪除未完成的進度。")
    explain("Last scan","The last completed grouping or meteor scan is saved separately. Reopen replaces the timeline. Use Save project for later review edits. Keep the original JPEGs available.",
        "程式會另外自動儲存最近一次完成的構圖分組或流星掃描。重新開啟會取代時間軸。檢閱後請按「儲存專案」保留修改。請保留原相片。")
    explain("Temporary files","Clear leftover video files, inactive classic previews and unfinished saves. Original photos, exports, the last scan and your saved project are kept.",
        "清除殘留的影片暫存檔、未使用的傳統編輯器預覽及未完成的儲存檔。原相片、匯出檔、上次掃描及已儲存專案會保留。")
    explain("Scan settings","Compare your last meteor scan with the next one. The arrows show left and right sky heights. Changing brightness, feathering or output format needs no rescan.",
        "比較上次及下次流星掃描。箭嘴表示左右兩側天空高度。更改亮度、羽化或輸出格式毋須重新掃描。")
    explain("Threshold","Start at 3. Try 2 for faint meteors or 4 for fewer false alarms. Higher values are stricter. Range 1–10. Scan again to apply.",
        "先試 3。找微弱流星可試 2，誤判太多可試 4。數值愈高愈嚴格，可填 1–10。更改後請重新掃描。")
    explain("Gain %","Brightness of all kept meteors, 0–500%. 100 keeps the extracted brightness. Start there to protect highlights.",
        "調整所有已保留流星的亮度，可填 0–500%。建議先用 100 保留擷取的亮度，避免高光過曝。")
    explain("Choose foreground","Move the timeline to the landscape you prefer, then tap its filename here. It stays fixed below the sky line and inside your protected area. Reset returns to the background setting. Applies to meteor stills only.",
        "把時間軸移至想用的前景相片，再在此按檔名。天空分界以下及手繪保護區域會沿用該相片的固定地景。按重設可跟隨背景設定。只適用於流星合成相片。")
    explain("Transparent PNG","Export only kept streaks with transparent surroundings at full size. This always saves PNG, independent of the photo format. The layer uses the reference sky coordinates.",
        "只匯出已保留的光跡，其他位置透明，並按底圖星空位置對齊。此功能會以原尺寸儲存 PNG，不受相片格式選項影響。")
    explain("Blend","Add gives natural light trails. Screen softens bright highlights. Residual on black isolates just the streaks for further editing.",
        "「相加」自然疊加光跡。「濾色」減少高光過亮。「黑底流星」將光跡放在黑底上，方便後製。")
    explain("Sky feather %","Soften a visible seam above the sky line or your drawn horizon in a still. Try 1% of image height. Higher values fade more of a low meteor. Use 0 to turn off. Range 0–10%.",
        "如合成相片的天空分界或手繪地平線有接縫，可先試相片高度的 1%。數值越高，低空流星會越淡。輸入 0 關閉，範圍為 0 至 10%。")
    explain("Background","Denoise averages similar pixels. Median removes brief streaks. Sigma clip averages values close to the median. These last two need at least two aligned neighbours and up to 620 MiB of temporary space at 20 MP. Pick + ground to combine the landscape without moving it.",
        "降噪會平均相近的像素。中位數可去除短暫光跡。剔除離群值後平均可減低雜訊。後兩種方法最少要兩張已對齊的鄰近相片，二千萬像素約需最多 620 MiB 暫存空間。選「及前景」可同時合成固定地景。")
    explain("Format","JPEG is smaller and easy to share. PNG avoids extra compression loss and usually needs more space.",
        "JPEG 檔案較小，方便分享。PNG 可避免再次壓縮引致畫質損失，通常佔用較多空間。")
    explain("Scan","Compare at least two same-size photos of one view. A new scan replaces the current alignment, traces and decisions.",
        "用至少兩張相同解像度、相同構圖的相片比較。重新掃描會取代目前的對齊、描繪及檢閱記錄。")
    explain("Choose merge","Keep at least one streak. Choose a still photo or an animation, then preview and export separately.",
        "先保留最少一條光跡，再選擇合成相片或動畫，然後預覽及匯出。")
    explain("Photo list","Filter individual streaks by review status, revisit repeats or open aligned photos with no detections. The score measures line clarity.",
        "按檢閱狀態篩選個別光跡、重看重複光跡，或開啟沒有偵測結果的已對齊相片。評分反映清晰程度。")
    explain("Unaligned","Photos with too few matching stars may still contain meteors. Select one and match four stars manually.",
        "星點配對不足的相片仍可能有流星。選取相片後可手動配對四顆星。")
    explain("Show repeats","Inspect lines that recur at the same camera position. Tree branches are common. Keep any real meteor train you find.",
        "檢查在相同位置重複出現的光跡。常見原因是樹枝。如發現真正的流星餘跡，可個別保留。")
    explain("‹ Streak","Go back one candidate, including other lines in the same photo.","返回上一條候選光跡，包括同一相片內的其他光跡。")
    explain("Streak ›","Inspect the next candidate without changing this decision.","查看下一條候選光跡，保留目前的決定。")
    explain("Keep","Include just the highlighted streak in the merge and advance to an unreviewed line.",
        "只加入黃框內的光跡，然後跳至下一條待檢閱的光跡。")
    explain("Skip","Leave this streak out. Other streaks on the same photo are still available.",
        "略過這一條光跡。同一相片內的其他光跡仍可保留。")
    explain("Compare","Compare the candidate with the same sky area in the aligned base. Both previews are 3× brighter. Black edges can be outside the overlap. Keep or skip the streak, or undo a decision.",
        "對照候選相片及已對齊底圖的相同星空位置。兩邊預覽均提亮三倍。黑邊可能超出重疊範圍。可保留或略過光跡，亦可復原決定。")
    explain("Crop","Inspect the area around the streak. This only affects the preview.",
        "放大檢查光跡附近的範圍，只影響預覽。")
    explain("Bright crop","Triple the brightness of the detail preview to check faint lines. Export brightness stays unchanged.",
        "把局部預覽亮度提高至三倍，方便查看微弱光跡。匯出亮度不變。")
    explain("Full frame","Return from the detail view to the entire photo with the streak marked.",
        "返回整張相片，黃框會標示光跡位置。")
    explain("Trace","Choose an aligned photo other than the background and drag along the real streak. A manual trace is kept immediately.",
        "選擇底圖以外已對齊的相片，沿真實光跡由起點拖到終點。手動畫出的光跡會自動保留。")
    explain("Classification","Steady motion means a similar speed and direction over three or more photos. It may be a satellite, aircraft or meteor train. Inspect the frames and choose Keep to include it.",
        "連續三張或以上的光跡以相近速度及方向移動，可能是衛星、飛機或流星餘跡。請逐張檢查，按「保留」才會加入成品。")
    explain("Class / width","Change the label, strength and width of one streak. Use Keep or Accept separately to include it.",
        "更改這條光跡的分類、強度和寬度。請另外按「保留」或「接受」才會加入合成。")
    explain("Metadata","Save analysis settings, file names, positions and decisions as JSON in Download/TimeLapse. Check file names before sharing.",
        "把分析設定、檔名、位置及檢閱記錄存為 JSON，放在 Download/TimeLapse。分享前請檢查檔名。")
    explain("Protect areas","Paint branches or tap polygon corners on the base photo. Red areas stay fixed in the result. The eraser removes paint. Invert swaps the protected and open sky. Save the project after applying. Scan results stay unchanged.",
        "在底圖塗上樹枝或點選多邊形角點。紅色範圍在成品中保持固定。橡皮擦可擦去筆跡，反轉可對調天空內的保護範圍。套用後請儲存專案。掃描結果不變。")
    explain("Horizon","Draw left to right along the skyline. The area below the curve is protected in the result. The sky percentage still limits detection.",
        "由左至右沿天際線描繪。合成時會保護線下的前景。偵測範圍仍受天空比例限制。")
    explain("Aligned","Overlay this sky on the background at half strength. Double stars suggest a poor match.",
        "以半透明方式把目前星空疊在底圖上。星星出現重影，可能代表對齊不準。")
    explain("Original","Return to the source photo and clear the selected streak. Review decisions stay saved in this session.",
        "返回原圖並取消標示目前光跡。今次檢閱的決定仍會保留。")
    explain("Manual alignment • match 4 stars","Tap four widely spaced stars here, then the same four on the background in the same order. Check the overlay before exporting.",
        "選四顆相距較遠的星，再於底圖依同一次序點選這四顆星。匯出前請檢查重疊效果。")
    explain("Review","Select a line, inspect the crop, then accept or reject it. A high line score can also indicate an aircraft.",
        "選取光跡，放大檢查後再接受或拒絕。高分的光跡也可能來自飛機。")
    explain("Accept","Add the selected line to the merge.","把目前選取的光跡加入合成。")
    explain("Reject","Remove this line from the merge without removing the photo.","合成時略過這條光跡，保留原有相片。")
    explain("Undo","Reverse the last streak edit in this review session.","復原今次檢閱中上一次光跡編輯。")
    explain("Redo","Reapply the last streak edit you undid.","重新套用剛復原的光跡編輯。")
    explain("Bulk ≥","Keep unreviewed possible meteors at or above a line score you choose. This can include false positives.",
        "批量保留達到指定光跡評分而未檢閱的疑似流星。當中可能有誤判。")
    explain("Save background","Save the selected background without adding kept streaks. Objects already in the reference remain.",
        "另存底圖，不加入已保留的光跡。底圖本身已有的物件仍會保留。")
    explain("Preview","Check a smaller version in the app. No file is saved.","在程式內查看縮小效果。預覽不會儲存檔案。")
    explain("Export MP4","Save a video in Movies/TimeLapse. Check the length above this button before exporting.",
        "把影片儲存到 Movies/TimeLapse。匯出前可在按鈕上方查看預計片長。")
    explain("Export photo","Save one full-size photo in Pictures/TimeLapse. The original JPEGs stay untouched.",
        "把一張原始解像度的相片儲存到 Pictures/TimeLapse。原圖保持不變。")
    explain("Pause / Resume","Pause at the next processing step. Tap again to continue. Heat protection can keep processing paused.",
        "在下一個處理步驟暫停，再按一次繼續。裝置過熱時可能仍需等待。")
    explain("Cancel","Stop this task at the next processing check. Your source files are safe.",
        "在下一次處理檢查時停止工作。原圖會保留。")
    explain("Recipe","Choose a starting setup. Selecting a name alone does not change your current settings.",
        "選擇一組起始設定。只選名稱不會改動現有設定，請按「套用」。")
    explain("Apply","Load the selected preset and its sorting order. Check the new mode and settings before export.",
        "載入所選預設及排序方式。匯出前請確認模式及設定。")
    explain("Save preset","Store the current settings under the selected preset name. Photo selections are saved separately with Save project.",
        "用所選預設名稱儲存目前設定。相片選擇需另外按「儲存專案」。")
    explain("Defaults","Apply the built-in settings for this preset. Your saved version remains available with Apply.",
        "套用此預設的原廠設定。再按「套用」可取回自行儲存的版本。")
    explain("Performance","Balanced suits most runs. Battery saver limits CPU work. Maximum performance allows more workers. Maximum quality scans larger previews for faint lines and uses more memory.",
        "一般建議選「平衡」。「省電」減少處理器負荷。「最高效能」容許更多工作同步進行。「最高畫質」用較大預覽掃描微弱光跡，需更多記憶體。")
    explain("Pause if hot","Pause processing automatically when the phone reports severe heat. Processing continues after cooling.",
        "手機發出嚴重過熱警告時自動暫停，降溫後繼續處理。")
    explain("Red night mode","Dim the screen and tint the editor red to protect night vision. Saved colours stay unchanged.",
        "調暗螢幕並將編輯畫面轉為紅色，方便夜間使用。匯出色彩不變。")
    explain("Benchmark JPEG → Downloads JSON","Decode each selected photo once or choose a test length. Longer tests repeat the selection and can heat the phone. The JSON report omits photos, filenames and GPS.",
        "逐張測試原圖或選擇測試長度。較長測試會循環讀取相片，手機可能會發熱。JSON 報告不含相片、檔名及 GPS 座標。")
    explain("Radius px","Distance from the line to each edge of the mask, 1–80 analysis pixels. A wider mask includes more glow and nearby stars.",
        "光跡中心線至遮罩邊緣的距離，可填 1–80 個分析影像像素。範圍愈闊，保留的光暈及附近星光愈多。")
    explain("Minimum %","Only unreviewed possible meteors at this score or higher will be kept. Check bright aircraft tracks afterwards.",
        "只保留達到此評分而未檢閱的疑似流星。完成後請檢查有沒有誤選飛機光跡。")
    explain("Show base","Open the excluded base photo in Frames. Tap Restore to use the analysis again.",
        "在「相片」開啟已剔除的底圖，按「還原」即可再次使用分析結果。")
    put("Rescan",getValue("Scan"))
    put("Analyze",getValue("Scan"))
    put("Hide repeats",getValue("Show repeats"))
    put("Choose framing",getValue("Group by framing"))
}

internal fun Context.explanation(key:String):String {
    val tip=tips.getValue(key)
    return say(tip.en,tip.hk)
}

internal fun Studio.explain(view:View,key:String,tap:Boolean=false){
    if(key !in tips)return
    view.tag=key
    if(tap)view.setOnClickListener { guide(listOf(key)) }
    else view.setOnLongClickListener { guide(listOf(key));true }
}

internal fun Studio.guide(keys:List<String>){
    val topics=keys.distinct().filter { it in tips }
    if(topics.isEmpty())return
    val content=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(20),dp(4),dp(20),dp(8))
    }
    for(key in topics){
        content.addView(label().apply {
            text=local(key);setTextColor(Ink.mint);textSize=16f
            typeface=Typeface.DEFAULT_BOLD
            setPadding(0,dp(12),0,dp(4))
        })
        content.addView(label().apply {
            text=explanation(key);textSize=15f;setTextColor(Ink.text)
            setLineSpacing(dp(3).toFloat(),1f)
        })
    }
    AlertDialog.Builder(this).setTitle(local("Control guide"))
        .setView(ScrollView(this).apply { addView(content) })
        .setPositiveButton(local("Got it"),null).show()
}

private val choicesHelp=mapOf(
    "Add" to Tip("Add the streaks to the base photo at natural brightness.","將光跡以自然亮度疊加到底圖。"),
    "Linear light" to Tip("Estimate light differences in linear sRGB and soften highlights. Try this if Add clips bright colors.","在線性 sRGB 空間估算光度差，減少高光過曝。相加令亮部失去色彩時可試用。"),
    "Screen" to Tip("Soften the effect in bright parts of the sky.","減輕光跡在明亮天空上的增亮效果。"),
    "Residual on black" to Tip("Save streaks against black for editing elsewhere.","保留黑底光跡，方便另行後製。"),
    "Chronological" to Tip("Show meteors in capture order, then let each disappear.","按拍攝次序顯示流星，逐條消失。"),
    "Accumulation" to Tip("Each meteor stays until the end.","每條流星都保留至影片結束。"),
    "Fade" to Tip("Each meteor gradually dims.","每條流星逐漸變暗。"),
    "Progressive" to Tip("Trails grow with every photo.","逐張相片延長星軌。"),
    "Comet" to Tip("Older starlight fades into a soft tail.","較早的星光漸變成柔和的彗尾。"),
    "Fixed window" to Tip("Keep only a recent stretch of each trail.","只保留最近一段星軌。"),
    "Build and fade" to Tip("In video, return to the first sky over two seconds.","影片最後用兩秒淡回最初的星空。"),
    "AVC" to Tip("H.264 for wider playback support.","H.264，兼容較多播放裝置。"),
    "HEVC" to Tip("H.265 for more detail at a similar file size.","H.265，相近檔案大小可保留更多細節。")
)
internal fun Context.optionNote(id:String):String? {
    val tip=choicesHelp[id] ?: tips[id]?.takeIf { OutputMode.entries.any { m->m.title==id } } ?: return null
    return say(tip.en,tip.hk)
}
