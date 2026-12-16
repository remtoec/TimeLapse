package com.dan.timelapse

import android.app.AlertDialog
import kotlin.math.abs

// Bump only for changes to matching, detection or automatic classification.
internal const val DETECTOR_VERSION=1
internal data class ScanSettings(val version:Int,val choice:Int,val threshold:Int)
internal enum class ScanChange(val en:String,val hk:String){
    LEGACY("Earlier scan without full settings","舊掃描沒有完整設定"),
    REVISION("Detection algorithm","偵測演算法"),
    SELECTION("Included photos","選取的相片"),
    ORDER("Photo order","相片次序"),
    LINE("Sky position or tilt","天空位置或斜度"),
    SIZE("Analysis size","分析尺寸"),
    THRESHOLD("Detection threshold","偵測門檻"),
    REFERENCE("Reference selection","底圖選擇")
}

internal fun scanChanges(saved:ScanSettings?,next:ScanSettings,original:List<String>,active:List<String>,
    prior:SkyLine,line:SkyLine,edge:Int,nextEdge:Int,manualChanged:Boolean):List<ScanChange> = buildList {
    if(saved==null)add(ScanChange.LEGACY)
    else {
        if(saved.version!=next.version)add(ScanChange.REVISION)
        if(saved.threshold!=next.threshold)add(ScanChange.THRESHOLD)
        if(saved.choice!=next.choice || (next.choice==4 && manualChanged))add(ScanChange.REFERENCE)
    }
    if(original!=active){
        val before=original.toHashSet()
        val after=active.toHashSet()
        if(before!=after || original.size!=active.size)add(ScanChange.SELECTION)
        if(original.filter { it in after }!=active.filter { it in before })add(ScanChange.ORDER)
    }
    if(abs(prior.centre-line.centre)>1e-6 || abs(prior.tilt-line.tilt)>1e-6)add(ScanChange.LINE)
    if(edge!=nextEdge)add(ScanChange.SIZE)
}

internal fun Review.nextSettings()=ScanSettings(DETECTOR_VERSION,reference.selectedItemPosition,noise.value(3,1,10))
internal fun Review.nextEdge()=if(s.profile.selectedItemPosition==3)4096 else 2048

internal fun Review.scanSummary():String{
    val old=sky ?: return ""
    val settings=old.settings
    val selected=s.active
    val next=nextSettings()
    val changed=scanChanges(settings,next,old.frames.map { it.uri.toString() },selected.map { it.uri.toString() },
        SkyLine(old.horizon,old.tilt),line,old.edge,nextEdge(),s.current?.uri!=old.ref.uri)
    fun bounds(l:SkyLine)=listOf(0.0,1.0).joinToString(" → "){ "${Math.round(l.height(it)*100)}%" }
    val source=listOf("Auto best","First","Middle","Last","Current")
    return buildString {
        append(s.say("Saved scan","已儲存掃描")).append(" · ").append(old.frames.size).append(" ").append(s.local("photos"))
        append("\n").append(s.local("Reference")).append(" · ").append(old.ref.name)
        settings?.let { append(" (").append(s.local(source[it.choice])).append(")") }
        append("\n").append(s.local("Threshold")).append(" · ").append(settings?.threshold ?: "—")
        append("  ·  ").append(old.edge).append(" px  ·  ").append(bounds(SkyLine(old.horizon,old.tilt)))
        append("\n\n")
        if(changed.isEmpty())append(s.say("Selection and scan settings match.","選取的相片和掃描設定相同。"))
        else {
            append(s.say("Rescan to update","重新掃描才會更新"))
            for(reason in changed)append("\n• ").append(s.say(reason.en,reason.hk))
            append("\n\n").append(s.say("Next scan","下次掃描")).append(" · ").append(selected.size)
            append(" · ").append(s.local(source[next.choice]))
            if(next.choice==4)append(" · ").append(s.current?.name ?: "—")
            append("\n").append(s.local("Threshold")).append(" · ").append(next.threshold)
            append("  ·  ").append(nextEdge()).append(" px  ·  ").append(bounds(line))
        }
        append("\n\n").append(s.say("Save your review first. A successful new scan replaces decisions and masks.",
            "請先儲存檢閱記錄。新掃描成功後會取代原有決定及遮罩。"))
    }
}

internal fun Review.showScanSettings(){
    AlertDialog.Builder(s).setTitle(s.local("Scan settings")).setMessage(scanSummary())
        .setPositiveButton(android.R.string.ok,null).show()
}
