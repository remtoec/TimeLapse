package com.dan.timelapse

import android.app.AlertDialog
import android.net.Uri
import android.provider.MediaStore
import android.view.View
import org.json.JSONObject
import java.io.File

/** One private request. Encoders always start from frame zero. */
internal class VideoRestart(private val s:Studio){
    private val file=File(s.filesDir,"video-restart.json")
    val pending get()=file.isFile
    private val button=s.button("Interrupted video"){ options() }
    fun controls(){
        s.row(button)
        refresh()
    }
    fun refresh(){ (button.parent as View).visibility=if(pending)View.VISIBLE else View.GONE }

    fun confirm(start:()->Unit){
        if(!pending){start();return}
        AlertDialog.Builder(s).setTitle(s.local("Interrupted video"))
            .setMessage(s.say("Replace the saved video request and encode the current timeline from the beginning? Finished movies stay in place.",
                "要取代已儲存的影片設定，由頭匯出目前的時間軸嗎？已完成的影片會保留。"))
            .setPositiveButton(s.local("Export MP4")){_,_->start()}
            .setNegativeButton(s.local("Cancel"),null).show()
    }

    private fun options(){
        AlertDialog.Builder(s).setTitle(s.local("Interrupted video"))
            .setMessage(s.explanation("Interrupted video"))
            .setPositiveButton(s.local("Reopen")){_,_->restore()}
            .setNeutralButton(s.say("Discard","捨棄")){_,_->
                AlertDialog.Builder(s).setMessage(s.say("Forget the video request? Projects and exported files stay in place.",
                    "捨棄未完成的影片設定？專案及已匯出的檔案會保留。"))
                    .setPositiveButton(s.say("Discard","捨棄")){_,_->s.work { clear() }}
                    .setNegativeButton(s.local("Cancel"),null).show()
            }.setNegativeButton(s.local("Cancel"),null).show()
    }
    private fun clear(){ check(!pending || file.delete()) }

    private fun alreadyPublished(plan:JSONObject):Boolean{
        if(!plan.has("pendingUri"))return false
        val uri=Uri.parse(plan.getString("pendingUri"))
        require(uri.scheme=="content" && uri.authority==MediaStore.AUTHORITY)
        val columns=arrayOf(MediaStore.MediaColumns.IS_PENDING)
        return checkNotNull(s.contentResolver.query(uri,columns,null,null,null)).use {
            it.moveToFirst() && it.getInt(0)==0
        }
    }
    fun restore(){
        s.work(true,s.say("Timeline restored. Check settings and tap Export MP4.","時間軸已還原。請檢查設定，再按匯出 MP4。")){
            val plan=JSONObject(file.readText())
            require(plan.getInt("videoSchema")==1)
            if(alreadyPublished(plan)){
                s.output=SavedMedia(Uri.parse(plan.getString("pendingUri")),"video/mp4","Movies/TimeLapse",
                    s.say("Movie already saved","影片已儲存"))
                clear()
                return@work
            }
            val sequence=plan.getJSONArray("sequence")
            val group=plan.getInt("group")
            val selected=List(sequence.length()){ Frame(sequence.getJSONArray(it)) }
                .filter { !it.excluded && (group==0 || it.group==group) }
                .filterIndexed { i,_-> i%plan.getInt("stride")==0 }
            require(selected.isNotEmpty())
            selected.forEachIndexed { i,f->
                s.progress(i,selected.size)
                check(s.reader.header(f)==(f.width to f.height)){
                    s.say("Reconnect the original JPEG","請重新連接原相片")+" · "+f.name
                }
            }
            check(s.filesDir.usableSpace>plan.getLong("space")){s.say("Free storage and retry","請騰出空間後再試")}
            check(!s.cancelled)
            s.compositions.restore(plan)
        }
    }
}

internal fun encodeVideo(renderer:Renderer,plan:JSONObject,discardOnCancel:()->Boolean){
    val s=renderer.s
    val file=File(s.app.filesDir,"video-restart.json")
    fun clear(){ check(!file.exists() || file.delete()) }
    val frames=renderer.input
    require(frames.all { it.width==renderer.first.width && it.height==renderer.first.height }){
        s.app.say("Exclude mismatched sizes","請剔除尺寸不符的相片")
    }
    frames.forEachIndexed { i,f->
        s.progress(i,frames.size)
        check(s.reader.header(f)==(f.width to f.height)){ s.app.local("Cannot read photos")+" · "+f.name }
    }
    val required=renderer.requiredSpace()
    check(s.app.filesDir.usableSpace>required){s.app.say("Free storage and retry","請騰出空間後再試")}
    plan.put("videoSchema",1).put("stride",renderer.o.skip).put("space",required)
        .put("outputWidth",renderer.w).put("outputHeight",renderer.h)
    check(!s.cancelled)
    WorkingFiles.write(file,plan)
    try {
        renderer.run(false){uri-> WorkingFiles.write(file,plan.put("pendingUri",uri.toString()))}
        clear()
    }finally {
        if(discardOnCancel())clear()
    }
}
