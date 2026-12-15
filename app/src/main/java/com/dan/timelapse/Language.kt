package com.dan.timelapse

import android.content.Context

private val hk=mapOf(
    "Mode" to "模式","Frames" to "相片","Settings" to "設定","Presets" to "預設","Export MP4" to "匯出 MP4",
    "Star Trails" to "星軌合成","Star Trails Video" to "星軌影片","Meteor Animation" to "流星動畫","Meteor Composite" to "流星合成","Timelapse" to "縮時攝影",
    "Imported • choose a mode or export" to "已匯入 • 請選擇模式或匯出","Preview finished • no file saved" to "預覽完畢 • 尚未儲存檔案",
    "Export complete" to "匯出完成","Play" to "播放","Open" to "開啟","Share" to "分享","Resume" to "繼續","Failed" to "處理失敗",
    "Select JPEGs first" to "請先選擇相片","Analyze first" to "請先分析相片","Sky % from top" to "天空比例 %（由上方計算）",
    "Resolution   /   FPS   /   Codec" to "解像度   /   每秒幀數   /   編碼","Photo format" to "相片格式","Gain %" to "增益 %",
    "Frame stride" to "取樣間距","Mbps   /   Frame stride" to "位元率 Mbps   /   取樣間距","Mbps   /   Final hold (s)" to "位元率 Mbps   /   結尾停留（秒）",
    "Crop" to "局部檢視","Bright crop" to "增亮檢視","Metadata" to "匯出資料","Save background" to "儲存背景",
    "Reference background" to "參考背景","Denoise sky" to "天空降噪","Denoise sky + ground" to "天空及前景降噪",
    "Folder" to "選擇資料夾","JPEG +" to "選擇相片","Classic editor" to "傳統編輯器",
    "Filename" to "檔案名稱","Modified" to "修改時間","Sort" to "排序","Reverse" to "倒序",
    "Exclude ±" to "剔除／還原","Mark start" to "標記起點","Exclude range" to "剔除範圍","Restore range" to "還原範圍",
    "Save project" to "儲存專案","Reopen" to "重新開啟","Inspect" to "檢視原圖",
    "Battery saver" to "省電","Balanced" to "平衡","Maximum performance" to "最高效能","Maximum quality" to "最高畫質",
    "Pause if hot" to "過熱暫停","Pause / Resume" to "暫停／繼續","Cancel" to "取消",
    "Apply" to "套用","Save preset" to "儲存預設","Defaults" to "重設","Red night mode" to "夜間紅光模式",
    "Auto best" to "自動選擇","First" to "第一張","Last" to "最後一張","Middle" to "中間","Current" to "目前相片",
    "Analyze" to "分析","Review" to "檢閱","Trace" to "描繪流星","Horizon" to "繪畫地平線",
    "Aligned" to "對齊預覽","Original" to "原圖","Accept" to "接受","Reject" to "拒絕",
    "Class / width" to "分類／寬度","Undo" to "復原","Redo" to "重做","Bulk ≥" to "批量接受",
    "Preview" to "預覽","Export" to "匯出","Export photo" to "匯出相片","Add" to "相加","Screen" to "濾色",
    "Residual on black" to "黑底流星","Progressive" to "漸進星軌","Comet" to "彗星","Fixed window" to "固定長度",
    "Build and fade" to "累積及淡出","Chronological" to "時間順序","Accumulation" to "累積","Fade" to "淡出",
    "Noise aware" to "抑制雜訊","Lighten" to "變亮","Intensity" to "最大亮度","Linear decay" to "線性衰減",
    "Deflicker" to "消除閃爍","Smooth WB" to "平滑白平衡","Meteor" to "流星","Satellite" to "衛星",
    "Aircraft" to "飛機","Uncertain" to "未確定","Working…" to "處理中…","Done" to "完成","Cancelled" to "已取消",
    "Reference   /   Sky %   /   Noise threshold" to "參考相片   /   天空比例 %   /   雜訊閾值",
    "Mbps   /   Final hold (s)   /   Frame stride" to "位元率 Mbps   /   結尾停留（秒）   /   取樣間距",
    "Trail length (frames)   /   Opacity %   /   Noise" to "星軌長度（張）   /   不透明度 %   /   雜訊",
    "Meteor movie (s)   /   Visibility (ms)" to "流星影片（秒）   /   顯示時間（毫秒）",
    "Gain %   /   Blend   /   Photo type" to "增益 %   /   混合模式   /   相片格式",
    "Geminids Meteor Shower" to "雙子座流星雨","Meteor Shower Animation" to "流星雨動畫",
    "Classic Star Trails" to "經典星軌","Progressive Star Trails" to "漸進星軌","Comet Star Trails" to "彗星星軌",
    "Quick Timelapse" to "快速縮時攝影","Maximum Quality Timelapse" to "最高畫質縮時攝影"
)
fun Context.local(text:String)=if(resources.configuration.locales[0].language=="zh")hk[text] ?: text else text
