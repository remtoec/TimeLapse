package com.dan.timelapse

import android.graphics.*
import android.widget.*
import com.dan.timelapse.video.VideoEncoder
import java.io.*
import kotlin.math.*

data class MovieOptions(val mode:Int,val style:Int,val fps:Int,val edge:Int,val bitrate:Int,val hevc:Boolean,
    val hold:Int,val length:Int,val skip:Int,val horizon:Double,val tilt:Double,val opacity:Double,val threshold:Int,
    val kind:Int,val linear:Boolean,val duration:Int,val visibility:Int,val gain:Double,val preview:Boolean,val deflicker:Boolean,val wb:Boolean,
    val compact:Boolean,val overlap:Int,val fadeIn:Int,val fadeOut:Int,val background:Int,val removeTracks:Boolean)

class MovieControls(val s:Studio){
    val mode=s.choices(*OutputMode.entries.map { it.title }.toTypedArray()).apply {
        setSelection(OutputMode.TIMELAPSE.ordinal)
    }
    val trails=s.choices("Progressive","Comet","Fixed window","Build and fade")
    val meteor=s.choices("Chronological","Accumulation","Fade")
    val fps=s.choices("24","25","30","50","60").apply { setSelection(2) }
    val size=s.choices("1080p","1440p","4K","8K")
    val codec=s.choices("HEVC","AVC").apply { setSelection(1) }
    val rate=s.number("Mbps",12)
    val hold=s.number("Hold",2)
    val length=s.number("Length",30)
    val skip=s.number("Stride",1)
    val opacity=s.number("Opacity",100)
    val threshold=s.number("Noise",6)
    val kind=s.choices("Noise aware","Lighten","Intensity")
    val linear=s.toggle("Linear decay")
    val duration=s.number("Seconds",10)
    val visible=s.number("Visible ms",700)
    val compact=s.toggle("Skip empty gaps")
    val overlap=s.number("Max overlap",0)
    val fadeIn=s.number("Fade in (ms)",0)
    val fadeOut=s.number("Fade out (ms)",0)
    val brightness=s.number("Base light %",100)
    val removeTracks=s.toggle("Hide marked tracks")
    val smooth=s.toggle("Deflicker")
    val balance=s.toggle("Smooth WB")
    private val groups=mutableListOf<Pair<android.view.View,(OutputMode)->Boolean>>()
    fun group(visible:(OutputMode)->Boolean, build:()->Unit) {
        val start=s.panel.childCount
        build()
        track(start,visible)
    }
    fun trackView(view:android.view.View,visible:(OutputMode)->Boolean){ groups.add(view to visible) }
    fun track(start:Int,visible:(OutputMode)->Boolean){
        for(i in start until s.panel.childCount)groups.add(s.panel.getChildAt(i) to visible)
    }
    fun updateGroups(mode:OutputMode){
        groups.forEach { (view,visible)->view.visibility=if(visible(mode))android.view.View.VISIBLE else android.view.View.GONE }
    }
    internal lateinit var outputPanel:Button
    fun controls()=with(s){
        group({it.video}){
            disclosure("Video output",R.drawable.studio_film){
                row(field("Resolution",size),field("FPS",fps),field("Codec",codec))
                row(field("Mbps",rate))
            }.also { outputPanel=it }
        }
        group({it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){ row(field("Trail style",trails)) }
        group({it==OutputMode.METEORS}){
            row(field("Meteor style",meteor))
            val visibility=field("Visible (ms)",visible)
            row(field("Duration (s)",duration),visibility)
            trackView(visibility){meteor.selectedItemPosition!=1}
        }
        group({it==OutputMode.METEORS}){
            row(compact)
            row(adjustment("Base light %",brightness,0,200))
        }
        group({it==OutputMode.METEORS && meteor.selectedItemPosition!=1}){
            disclosure("Animation timing",R.drawable.studio_clock){
                val rise=field("Fade in (ms)",fadeIn)
                val fall=field("Fade out (ms)",fadeOut)
                row(field("Max overlap",overlap),rise,fall)
                trackView(rise){ meteor.selectedItemPosition==2 }
                trackView(fall){ meteor.selectedItemPosition==2 }
            }
        }
        group({it==OutputMode.TIMELAPSE}){
            row(smooth)
            row(balance)
        }
        val ending=field("Hold (s)",hold)
        val stride=field("Frame stride",skip)
        group({it!=OutputMode.COMPOSITE && it!=OutputMode.FINDER}){ row(ending,stride) }
        trackView(ending){it==OutputMode.TRAIL_VIDEO || it==OutputMode.METEORS}
        trackView(stride){it!=OutputMode.METEORS && it!=OutputMode.COMPOSITE}
        group({it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){
            disclosure("Trail adjustments",R.drawable.studio_settings){
                row(removeTracks)
                val tail=field("Trail frames",length)
                val filter=field("Noise",threshold)
                row(field("Trail blend",kind),linear)
                row(tail,filter)
                row(adjustment("Opacity %",opacity,0,100))
                trackView(tail){trails.selectedItemPosition in 1..2}
                trackView(linear){trails.selectedItemPosition==1}
                trackView(filter){kind.selectedItemPosition==0}
            }
        }
        review.controls()
    }
    fun launch(preview:Boolean){
        val m=mode.selectedItemPosition
        val options=MovieOptions(m,if(m==2)meteor.selectedItemPosition else trails.selectedItemPosition,
            fps.selectedItem.toString().toInt(),listOf(1920,2560,3840,7680)[size.selectedItemPosition],
            rate.value(45,1,500)*1000000,codec.selectedItemPosition==0,hold.value(2,0,60),length.value(30,1,5000),
            if(m==2)1 else skip.value(1,1,1000),s.review.line.centre,s.review.line.tilt,opacity.value(100,0,100)/100.0,
            if(kind.selectedItemPosition==0) threshold.value(6,0,100) else 0,kind.selectedItemPosition,
            linear.isChecked,duration.value(10,1,600),visible.value(700,1,60000),s.review.gain.value(100,0,500)/100.0,preview,smooth.isChecked,balance.isChecked,
            compact.isChecked,overlap.value(0,0,1000),fadeIn.value(0,0,60000),fadeOut.value(0,0,60000),
            brightness.value(100,0,200),removeTracks.isChecked)
        val frames=s.active.filterIndexed { i,_-> i%options.skip==0 }
        if(options.removeTracks && (m==OutputMode.TRAILS.ordinal || m==OutputMode.TRAIL_VIDEO.ordinal)){
            val session=s.review.sky
            val selected=frames.map { it.uri }.toHashSet()
            val marked=session?.candidates.orEmpty().filter { it.removeFromTrails() && session!!.frames[it.frame].uri in selected }
            if(marked.isEmpty())return s.message(s.say("Mark an aircraft or satellite first, or switch off Hide marked tracks.",
                "請先標記飛機或衛星，或關閉隱藏已標記光跡。"))
            if(marked.any { session!!.frames[it.frame].uri==frames.first().uri })
                return s.message(s.say("The first photo contains a marked track. Exclude it or choose a clean first photo.",
                    "第一張相片有已標記光跡，請剔除或改用沒有光跡的首張相片。"))
        }
        val png=s.review.format.selectedItemPosition==1
        if(preview || m==OutputMode.TRAILS.ordinal){
            s.work(true,if(preview)"Preview finished • no file saved" else "Done"){ Renderer(RenderHost.preview(s),frames,options,s.review.sky).run(png) }
        }else s.videoRestart.confirm {
            val plan=s.compositions.project().put("options",s.projectOptions())
            ScanJob.start(s,plan,video=options)
        }
    }
}

internal class RenderHost(
    val app:android.content.Context,val reader:SequenceReader,val publisher:Export,
    val progress:(Int,Int)->Unit,private val stopped:()->Boolean,
    val display:((Bitmap)->Unit)?=null
){
    val cancelled get()=stopped()
    companion object {
        // Only preview and the single still-trail action have screen callbacks.
        fun preview(s:Studio)=RenderHost(s.applicationContext,s.reader,s.publisher,s::progress,{s.cancelled}){ copy->
            val ready=java.util.concurrent.CountDownLatch(1)
            s.runOnUiThread {
                try {
                    if(s.isDestroyed || s.cancelled)copy.recycle() else s.displayResult(copy)
                }finally { ready.countDown() }
            }
            ready.await()
        }
    }
}

internal class Renderer(val s:RenderHost,val input:List<Frame>,val o:MovieOptions,val sky:Sky?){
    val first=input.firstOrNull() ?: error("Import JPEGs first")
    val edge=if(o.preview)960 else o.edge
    val ratio=if(o.mode==0 && !o.preview)1.0 else minOf(1.0,edge.toDouble()/max(first.width,first.height),
        edge*9.0/16/min(first.width,first.height))
    val w=if(o.mode==0 && !o.preview)first.width else (first.width*ratio).toInt()/2*2
    val h=if(o.mode==0 && !o.preview)first.height else (first.height*ratio).toInt()/2*2
    val hold=o.hold*o.fps
    var encoder:VideoEncoder?=null
    fun read(f:Frame):Bitmap{
        val b=s.reader.bitmap(f,max(w,h)*2-1)
        if(b.width==w && b.height==h)return b
        return Bitmap.createScaledBitmap(b,w,h,true).also { b.recycle() }
    }
    var emitted=0
    fun emit(b:Bitmap){
        emitted++
        check(!s.cancelled){ "Cancelled" }
        if(o.preview){
            val copy=b.copy(Bitmap.Config.ARGB_8888,false)
            checkNotNull(s.display).invoke(copy)
            Thread.sleep(1000L/o.fps)
        }else encoder!!.submit(b)
    }
    fun requiredSpace():Long{
        val outputFrames=plannedFrames(OutputMode.entries[o.mode],input.size,1,o.fps,o.duration,o.hold,o.style)
        return ((outputFrames+o.fps-1)/o.fps+3L)*o.bitrate/4
    }
    fun run(png:Boolean,pending:(android.net.Uri)->Unit={}){
        require(input.all { it.width==first.width && it.height==first.height }){ "Exclude mismatched frames" }
        if(o.mode==0 || o.preview){ render(png);return }
        val file=WorkingFiles.startMovie(s.app.cacheDir)
        try {
            check(s.app.filesDir.usableSpace>requiredSpace()){ "Insufficient space" }
            encoder=VideoEncoder.create(file.path,o.fps,w,h,o.bitrate,o.hevc)
            try { render(png) }finally { encoder!!.release() }
            val checkFile=android.media.MediaExtractor()
            try {
                checkFile.setDataSource(file.path)
                check(checkFile.trackCount==1)
                checkFile.selectTrack(0)
                var count=0
                while(checkFile.sampleTime>=0){
                    checkFile.advance();count++
                    check(!s.cancelled){ "Cancelled" }
                }
                check(count==emitted){ "Incomplete MP4 • $count / $emitted" }
            }finally{ checkFile.release() }
            val enc=checkNotNull(encoder)
            val details="${enc.width} × ${enc.height} • ${o.fps} fps • $emitted frames • %.2f s".format(emitted.toDouble()/o.fps)+"\n"+enc.name
            s.publisher.publish("mp4",details,pending=pending){ fd ->
                file.inputStream().use { source ->
                    FileOutputStream(fd.fileDescriptor).use { out ->
                        val buffer=ByteArray(256*1024)
                        while(true){
                            check(!s.cancelled){ "Cancelled" }
                            val bytes=source.read(buffer)
                            if(bytes<0)break
                            out.write(buffer,0,bytes)
                        }
                    }
                }
            }
        }finally { WorkingFiles.finishMovie(file) }
    }
    fun render(png:Boolean){
        if(o.mode==2){ animate();return }
        if(o.mode==3){
            val filter=Deflicker(o.wb)
            input.forEachIndexed { i,f->
                s.progress(i,input.size)
                val b=read(f)
                try {
                    val frame=if(o.deflicker || o.wb)filter.correct(b) else b
                    try { emit(frame) }finally { if(frame!==b)frame.recycle() }
                }finally{ b.recycle() }
            }
            return
        }
        val masks=if(o.removeTracks && sky!=null && sky.width>0){
            sky.candidates.groupBy { sky.frames[it.frame].uri }.mapValues { (_,lines)->
                trailMask(lines,w.toDouble()/sky.width)
            }
        }else emptyMap()
        val base=read(first)
        var acc=base.copy(Bitmap.Config.ARGB_8888,true)
        var previous:Bitmap?=null
        val decay=if(o.style!=1)1.0 else if(o.linear)-255.0/o.length else exp(-3.0/o.length)
        try {
            input.forEachIndexed { i,f->
                s.progress(i,input.size)
                if(i>0){
                    // Two half windows approximate a rolling maximum without retaining the source frames.
                    if(o.style==2 && i%max(1,o.length/2)==0){
                        previous?.recycle()
                        previous=acc
                        acc=base.copy(Bitmap.Config.ARGB_8888,true)
                    }
                    val src=read(f)
                    try { Astro.trail(acc,base,src,o.horizon,decay,o.threshold,o.opacity,if(o.kind==2)1 else 0,o.tilt,masks[f.uri]) }
                    finally { src.recycle() }
                }
                if(o.mode==1 || i==input.lastIndex){
                    val out=if(previous==null)acc else acc.copy(Bitmap.Config.ARGB_8888,true).apply {
                        Astro.trail(this,base,previous!!,o.horizon,1.0,0,1.0,0,o.tilt,null)
                    }
                    sky?.protect(out,base)
                    if(o.mode==0){
                        if(o.preview)emit(out) else s.publisher.photo(out,png)
                    }else {
                        emit(out)
                        if(i==input.lastIndex){
                            repeat(hold){emit(out)}
                            if(o.style==3){
                                val fade=out.copy(Bitmap.Config.ARGB_8888,true)
                                val canvas=Canvas(fade)
                                val paint=Paint()
                                repeat(o.fps*2){ j->
                                    canvas.drawBitmap(out,0f,0f,null)
                                    paint.alpha=255*(j+1)/(2*o.fps)
                                    canvas.drawBitmap(base,0f,0f,paint)
                                    emit(fade)
                                }
                                fade.recycle()
                            }
                        }
                    }
                    if(out!==acc)out.recycle()
                }
            }
        }finally { previous?.recycle();acc.recycle();base.recycle() }
    }
    fun animate(){
        val session=sky ?: error("Analyze and accept meteors first")
        require(session.ref in input)
        // Avoid mixing EXIF epoch times with missing timestamps. When dates are
        // incomplete preserve the user's sequence order.
        val dated=input.all { it.time>0 }
        val order=if(dated)input.sortedBy { it.time } else input
        val positions=order.mapIndexed { i,f-> f.uri to if(dated)f.time else i.toLong() }.toMap()
        fun position(c:Streak)=positions.getValue(session.frames[c.frame].uri)
        val layers=session.candidates.filter { it.accepted && session.frames[it.frame].uri in positions }.sortedBy(::position)
        require(layers.isNotEmpty()){ "No accepted meteors" }
        val ticks=o.duration*o.fps
        val accumulate=o.style==1
        val cap=if(accumulate)0 else o.overlap
        require(cap==0 || layers.size<=cap.toLong()*ticks){
            s.app.say("Increase duration or overlap to show every streak","請增加片長或同時顯示的光跡數目，以顯示全部光跡")
        }
        val starts=EventClock.starts(layers.map(::position),positions.getValue(order.first().uri),
            positions.getValue(order.last().uri),ticks,o.compact,cap)
        val span=max(1,o.visibility*o.fps/1000)
        val rise=if(o.style==2)o.fadeIn*o.fps/1000 else 0
        val fall=if(o.style!=2)0 else if(o.fadeOut==0)span else max(1,o.fadeOut*o.fps/1000)
        val background=Paint().apply {
            val light=o.background/100f
            if(light!=1f)colorFilter=ColorMatrixColorFilter(ColorMatrix().apply { setScale(light,light,light,1f) })
        }
        val base=read(session.ref)
        try {
            val dst=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            var source:Bitmap?=null
            var sourceIndex=-1
            try {
                val canvas=Canvas(dst)
                var left=0
                var right=0
                repeat(ticks){ i->
                    s.progress(i,ticks+hold)
                    val oldLeft=left
                    val oldRight=right
                    while(right<layers.size && starts[right]<=i)right++
                    if(!accumulate){
                        while(left<right && i-starts[left]>=span)left++
                        if(cap>0)left=maxOf(left,right-cap)
                    }
                    // Reuse a static frame while no event has changed. Accumulation
                    // extracts each layer once, including simultaneous arrivals.
                    if(i==0 || right!=oldRight || left!=oldLeft || o.style==2 && left<right){
                        if(!accumulate || i==0)canvas.drawBitmap(base,0f,0f,background)
                        for(j in (if(accumulate)oldRight else left) until right){
                            val gain=if(accumulate)1.0 else EventClock.strength(i-starts[j],span,rise,fall)
                            check(!s.cancelled)
                            val streak=layers[j]
                            if(streak.frame!=sourceIndex){
                                source?.recycle()
                                source=read(session.frames[streak.frame])
                                sourceIndex=streak.frame
                            }
                            session.applyDecoded(checkNotNull(source),dst,base,streak,gain*o.gain,0)
                        }
                        session.protect(dst,base)
                    }
                    emit(dst)
                }
                repeat(hold){ s.progress(ticks+it,ticks+hold);emit(dst) }
            }finally { source?.recycle();dst.recycle() }
        }finally { base.recycle() }
    }
}
