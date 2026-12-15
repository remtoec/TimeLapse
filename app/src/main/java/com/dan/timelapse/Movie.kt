package com.dan.timelapse

import android.graphics.*
import android.widget.*
import com.dan.timelapse.video.VideoEncoder
import java.io.*
import kotlin.math.*

data class MovieOptions(val mode:Int,val style:Int,val fps:Int,val edge:Int,val bitrate:Int,val hevc:Boolean,
    val hold:Int,val length:Int,val skip:Int,val horizon:Double,val opacity:Double,val threshold:Int,
    val kind:Int,val linear:Boolean,val duration:Int,val visibility:Int,val gain:Double,val preview:Boolean,val deflicker:Boolean,val wb:Boolean)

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
    val linear=CheckBox(s).apply { text=s.local("Linear decay") }
    val duration=s.number("Seconds",10)
    val visible=s.number("Visible ms",700)
    val smooth=CheckBox(s).apply { text=s.local("Deflicker") }
    val balance=CheckBox(s).apply { text=s.local("Smooth WB") }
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
    fun controls()=with(s){
        fun caption(title:String){ panel.addView(label().apply { text=local(title) }) }
        group({it.video}){
            caption("Resolution   /   FPS   /   Codec")
            row(size,fps,codec)
        }
        group({it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){ row(trails) }
        group({it==OutputMode.METEORS}){
            row(meteor)
            caption("Meteor movie (s)   /   Visibility (ms)")
            row(duration,visible)
        }
        group({it==OutputMode.TIMELAPSE}){ row(smooth,balance) }
        group({it==OutputMode.TIMELAPSE}){ caption("Mbps   /   Frame stride") }
        group({it==OutputMode.TRAIL_VIDEO}){ caption("Mbps   /   Final hold (s)   /   Frame stride") }
        group({it==OutputMode.METEORS}){ caption("Mbps   /   Final hold (s)") }
        group({it==OutputMode.TRAILS}){ caption("Frame stride") }
        row(rate,hold,skip)
        groups.add(rate to { it.video })
        groups.add(hold to { it==OutputMode.TRAIL_VIDEO || it==OutputMode.METEORS })
        groups.add(skip to { it!=OutputMode.METEORS && it!=OutputMode.COMPOSITE })
        groups.add(panel.getChildAt(panel.childCount-1) to { it!=OutputMode.COMPOSITE })
        group({it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){
            caption("Trail length (frames)   /   Opacity %   /   Noise")
            row(length,opacity,threshold)
            row(kind,linear)
        }
        group({it.sky}){ caption("Reference   /   Sky %   /   Noise threshold") }
        group({it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){ caption("Sky % from top") }
        review.controls()
    }
    fun launch(preview:Boolean){
        val m=mode.selectedItemPosition
        val options=MovieOptions(m,if(m==2)meteor.selectedItemPosition else trails.selectedItemPosition,
            fps.selectedItem.toString().toInt(),listOf(1920,2560,3840,7680)[size.selectedItemPosition],
            rate.value(45,1,500)*1000000,codec.selectedItemPosition==0,hold.value(2,0,60),length.value(30,1,5000),
            if(m==2)1 else skip.value(1,1,1000),s.review.horizon.value(75,5,100)/100.0,opacity.value(100,0,100)/100.0,
            if(kind.selectedItemPosition==0) threshold.value(6,0,100) else 0,kind.selectedItemPosition,
            linear.isChecked,duration.value(10,1,600),visible.value(700,1,60000),s.review.gain.value(100,0,500)/100.0,preview,smooth.isChecked,balance.isChecked)
        val frames=s.active.filterIndexed { i,_-> i%options.skip==0 }
        val png=s.review.format.selectedItemPosition==1
        s.work(true,if(preview)"Preview finished • no file saved" else "Done"){ Renderer(s,frames,options).run(png) }
    }
}

class Renderer(val s:Studio,val input:List<Frame>,val o:MovieOptions){
    val first=input.firstOrNull() ?: error("Import JPEGs first")
    val sky=s.review.sky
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
            val ready=java.util.concurrent.CountDownLatch(1)
            s.runOnUiThread { s.image.setBitmap(copy);ready.countDown() }
            ready.await()
            Thread.sleep(1000L/o.fps)
        }else encoder!!.submit(b)
    }
    fun run(png:Boolean){
        require(input.all { it.width==first.width && it.height==first.height }){ "Exclude mismatched frames" }
        if(o.mode==0 || o.preview){ render(png);return }
        val file=File.createTempFile("movie",".mp4",s.cacheDir)
        try {
            val seconds=if(o.mode==2)o.duration else input.size/o.fps+1
            check(s.filesDir.usableSpace>(seconds+o.hold+3L)*o.bitrate/4){ "Insufficient space" }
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
            s.publisher.publish("mp4",details){ fd ->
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
        }finally { file.delete() }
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
                    try { Astro.trail(acc,base,src,o.horizon,decay,o.threshold,o.opacity,if(o.kind==2)1 else 0) }
                    finally { src.recycle() }
                }
                if(o.mode==1 || i==input.lastIndex){
                    val out=if(previous==null)acc else acc.copy(Bitmap.Config.ARGB_8888,true).apply {
                        Astro.trail(this,base,previous!!,o.horizon,1.0,0,1.0,0)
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
        val order=input.sortedBy { it.time.takeIf { t->t>0 } ?: it.modified }
        val layers=session.candidates.filter { it.accepted && session.frames[it.frame] in order }
        require(layers.isNotEmpty()){ "No accepted meteors" }
        val ticks=o.duration*o.fps
        val dated=order.all { it.time>0 } && order.last().time>order.first().time
        val events=layers.map { layer ->
            val f=session.frames[layer.frame]
            val t=if(dated)(f.time-order.first().time).toDouble()/(order.last().time-order.first().time)
                else order.indexOf(f).toDouble()/max(1,order.lastIndex)
            (t*(ticks-1)).roundToInt() to layer
        }.sortedBy { it.first }
        val base=read(session.ref)
        val dst=base.copy(Bitmap.Config.ARGB_8888,true)
        val canvas=Canvas(dst)
        val span=max(1,o.visibility*o.fps/1000)
        try{
            repeat(ticks){ i->
                s.progress(i,ticks)
                if(o.style!=1)canvas.drawBitmap(base,0f,0f,null)
                for((t,c) in events){
                    val age=i-t
                    if(age<0)break
                    if(if(o.style==1)age==0 else age<span){
                        val strength=if(o.style==2)1.0-age.toDouble()/span else 1.0
                        session.apply(s.reader,dst,base,c,strength*o.gain,0)
                    }
                }
                session.protect(dst,base)
                emit(dst)
            }
            repeat(hold){emit(dst)}
        }finally { dst.recycle();base.recycle() }
    }
}
