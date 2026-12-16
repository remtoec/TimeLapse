package com.dan.timelapse

import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.os.*
import android.view.View
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** The request and worker outlive the screen. Only main-thread callbacks see the current viewer. */
internal class ScanJob private constructor(
    private val app:Context, private val request:JSONObject?,
    private val profile:Int, private val cool:Boolean, private val grouping:Boolean, private val video:MovieOptions?
){
    companion object {
        private val main=Handler(Looper.getMainLooper())
        private val executor=Executors.newSingleThreadExecutor()
        private var current:ScanJob?=null
        fun start(s:Studio,request:JSONObject?,grouping:Boolean=false,video:MovieOptions?=null){
            if(s.busy || current!=null)return
            val job=ScanJob(s.applicationContext,request,s.profile.selectedItemPosition,s.cool.isChecked,grouping,video)
            val token=try { ProcessingService.begin(job.app){job.cancelled=true} }
                catch(e:Exception){ s.message(e.message ?: "Failed");return }
            current=job
            attach(s)
            executor.execute {
                val outcome=runCatching {
                    when {
                        video!=null->job.encode(checkNotNull(request),video)
                        grouping->LoadedProject(job.group())
                        else->LoadedProject(job.run())
                    }
                }
                main.post {
                    ProcessingService.end(job.app,token)
                    if(current===job){
                        current=null
                        job.viewer?.let { job.finish(it,outcome) }
                        job.viewer=null
                    }
                }
            }
        }
        fun attach(s:Studio){
            val job=current ?: return
            if(job.viewer!=null && job.viewer!==s)job.reattached=true
            job.viewer=s
            if(job.video!=null)s.output=null
            s.cancelled=false
            s.explicitCancel=false
            s.busy=true
            s.paused=job.paused
            s.workspace.busy(true)
            s.status.text=job.message
        }
        fun detach(s:Studio){
            val job=current ?: return
            if(job.viewer===s){ job.viewer=null; job.reattached=true }
        }
        fun pause(s:Studio,value:Boolean){ if(current?.viewer===s)current?.paused=value }
        fun cancel(s:Studio){
            val job=current ?: return
            if(job.viewer===s){ job.discardVideo=true;job.cancelled=true }
        }
    }
    private var viewer:Studio?=null
    private var reattached=false
    private var saved:SavedMedia?=null
    @Volatile private var discardVideo=false
    private var message=app.local("Working…")
    @Volatile private var paused=false
    @Volatile private var cancelled=false
    private val power=app.getSystemService(PowerManager::class.java)
    private val memory=ActivityManager.MemoryInfo()
    private var lastUpdate=0L
    private var started=0L
    private var phase=""
    private fun display(text:String,i:Int,n:Int){
        main.post {
            message=text
            viewer?.let { s->s.status.text=text;s.workspace.progress(i,n) }
        }
    }
    private fun progress(i:Int,n:Int){
        while(!cancelled && (paused || cool && power.currentThermalStatus>=PowerManager.THERMAL_STATUS_SEVERE)){
            display(if(paused)app.say("Paused","已暫停") else app.say("Cooling down","等候降溫"),i,n)
            Thread.sleep(350)
        }
        check(!cancelled)
        val now=SystemClock.elapsedRealtime()
        if(i>0 && now-lastUpdate<150)return
        if(i==0)started=now
        lastUpdate=now
        app.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        check(!memory.lowMemory){ app.say("Low memory. Close other apps and retry.","記憶體不足，請關閉其他程式再試。") }
        val hot=power.currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE
        val threads=if(hot)1 else listOf(1,3,6,4)[profile]
        org.opencv.core.Core.setNumThreads(minOf(threads,Runtime.getRuntime().availableProcessors()))
        val eta=if(i>0)" ~${(now-started)*(n-i)/i/1000}s" else ""
        val heat=if(hot)app.say("Warm","偏熱") else app.say("Normal","正常")
        display("$phase $i / $n$eta · ${app.filesDir.usableSpace/1048576} MB · $heat",i,n)
    }

    private class InvalidBatch(text:String):Exception(text)
    private fun preflight(reader:SequenceReader,frames:List<Frame>,base:Frame){
        phase=app.say("Checking photos","檢查相片")
        val issues=mutableListOf<String>()
        frames.forEachIndexed { i,f->
            progress(i,frames.size)
            val dimensions=reader.header(f)
            val (w,h)=dimensions ?: (0 to 0)
            val reason=when {
                dimensions==null->app.say("Cannot read JPEG","無法讀取 JPEG")
                w!=f.width || h!=f.height->app.say("Dimensions changed","尺寸已更改")
                w!=base.width || h!=base.height->"$w × $h"
                else->null
            }
            if(reason!=null)issues.add("${i+1} · ${f.name} · $reason")
        }
        if(issues.isNotEmpty()){
            val size="${base.width} × ${base.height}"
            throw InvalidBatch(app.say("${issues.size} photos need attention. Reconnect storage or exclude incompatible photos. Expected $size.",
                "請檢查 ${issues.size} 張相片。請重新連接儲存裝置或剔除不符尺寸的相片。所需尺寸為 $size。")+"\n\n"+issues.take(20).joinToString("\n")+
                if(issues.size>20)"\n… +${issues.size-20}" else "")
        }
        val mb=2+(frames.size*8192L shr 20)
        if(app.filesDir.usableSpace<mb*1048576L)throw InvalidBatch(app.say(
            "Free at least $mb MB for scan records and retry.","請預留至少 $mb MB 儲存掃描記錄後再試。"))
    }

    private fun encode(plan:JSONObject,options:MovieOptions):LoadedProject{
        val loaded=LoadedProject(plan)
        val group=plan.getInt("group")
        val input=loaded.frames.filter { !it.excluded && (group==0 || it.group==group) }
            .filterIndexed { i,_-> i%options.skip==0 }
        val publisher=Export(app.contentResolver,{check(!cancelled)}){saved=it}
        val host=RenderHost(app,SequenceReader(app.contentResolver,app.cacheDir),publisher,::progress,{cancelled})
        phase=app.local("Export MP4")
        encodeVideo(Renderer(host,input,options,loaded.sky),plan){discardVideo}
        return loaded
    }

    private fun group():JSONObject=synchronized(FramingJournal.lock){
        val journal=FramingJournal(File(app.filesDir,"framing-progress"))
        val reader=SequenceReader(app.contentResolver,app.cacheDir)
        check(!cancelled)
        val plan=request?.also { journal.start(it) } ?: journal.load()
        phase=app.local("Group by framing")
        journal.group(plan,reader,app.say("JPEG changed. Start new grouping","相片已更改，請重新分組"),::progress)
        check(!cancelled)
        WorkingFiles.write(File(app.filesDir,"scan.json"),plan)
        journal.discard()
        plan
    }

    private fun run():JSONObject=synchronized(ScanJournal.lock){
        val store=ScanJournal(File(app.filesDir,"meteor-progress"))
        val reader=SequenceReader(app.contentResolver,app.cacheDir)
        val plan=request ?: store.load()
        require(plan.optInt("detector",1)==DETECTOR_VERSION){
            app.say("Detector changed. Start a new scan.","偵測演算法已更新，請重新掃描。")
        }
        val group=plan.getInt("group")
        val rows=plan.getJSONArray("sequence")
        val frames=List(rows.length()){ Frame(rows.getJSONArray(it)) }
            .filter { !it.excluded && (group==0 || it.group==group) }
        require(frames.size>=2)
        val choice=plan.getInt("choice")
        val manual=frames.getOrNull(plan.getInt("manual"))
        val base=when(choice){
            0->frames.groupBy { it.width to it.height }.maxBy { it.value.size }.value.first()
            2->frames[frames.size/2]
            3->frames.last()
            4->requireNotNull(manual)
            else->frames.first()
        }
        preflight(reader,frames,base)
        check(!cancelled)
        if(request!=null)store.start(plan)
        else {
            phase=app.say("Checking JPEGs","核對相片")
            store.verify(reader,frames,app.say("JPEG changed. Start a new scan","相片已更改，請重新掃描"),::progress)
        }
        val sky=Sky(frames,plan.getDouble("centre"),plan.getInt("edge"),plan.getDouble("tilt"))
        phase=app.say("Scanning","掃描中")
        sky.analyze(reader,choice,manual,plan.getDouble("threshold"),store,::progress)
        check(!cancelled)
        plan.put("sky",sky.json())
        check(!cancelled)
        WorkingFiles.write(File(app.filesDir,"scan.json"),plan)
        store.discard()
        plan
    }

    private fun finish(s:Studio,outcome:Result<LoadedProject>){
        if(s.isDestroyed || s.isFinishing)return
        s.busy=false
        s.paused=false
        s.workspace.busy(false)
        (s.resumeScan.parent as View).visibility=if(s.journal.pending)View.VISIBLE else View.GONE
        s.compositions.refreshRecovery()
        s.videoRestart.refresh()
        outcome.fold({ result->
            s.cancelled=false
            if(video!=null){
                if(reattached)s.compositions.restore(result)
                val output=checkNotNull(saved)
                s.output=output
                s.status.text=output.path
                s.showOutput(output)
            }else if(grouping){
                s.compositions.finishGrouping(result)
                s.message("Grouping complete")
            }else{
                s.compositions.restore(result)
                s.message("Scan complete")
            }
        },{ e->
            if(cancelled)s.message("Cancelled")
            else if(e is InvalidBatch){
                s.message(app.say("Check selected photos and storage","請檢查所選相片及儲存空間"))
                AlertDialog.Builder(s).setTitle(s.status.text).setMessage(e.message)
                    .setPositiveButton(s.local("Frames")){_,_->s.workspace.select(0)}
                    .setNegativeButton(android.R.string.cancel,null).show()
            }else s.status.text=s.local("Failed")+" · "+(e.message ?: e.javaClass.simpleName)
        })
    }
}
