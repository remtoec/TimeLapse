package com.dan.timelapse

import android.graphics.*
import org.json.*
import kotlin.math.*

object Astro {
    external fun feather(dst:Bitmap,base:Bitmap,horizon:Double,tilt:Double,path:FloatArray,width:Double,mode:Int)
    external fun sampleRows(src:Bitmap,buffer:java.nio.ByteBuffer,y:Int,rows:Int,h:DoubleArray,horizon:Double,tilt:Double,ground:Boolean)
    external fun mergeRows(dst:Bitmap,buffer:java.nio.ByteBuffer,y:Int,rows:Int,count:Int,clip:Boolean)
    external fun framing(src:Bitmap):LongArray
    external fun stack(dst:Bitmap,base:Bitmap,src:Bitmap,counts:java.nio.ByteBuffer,h:DoubleArray,horizon:Double,ground:Boolean,tilt:Double)
    external fun trail(dst:Bitmap,base:Bitmap,src:Bitmap,horizon:Double,decay:Double,noise:Int,opacity:Double,kind:Int,tilt:Double,mask:DoubleArray?)
    external fun measure(src:Bitmap,ref:Bitmap?,horizon:Double,threshold:Double,tilt:Double):DoubleArray
    external fun blend(output:Bitmap,ref:Bitmap,src:Bitmap,values:DoubleArray,mode:Int)
}
data class Streak(val frame:Int,val line:DoubleArray,val score:Double,
                  var label:String="Uncertain",var accepted:Boolean=false,var opacity:Double=1.0,var radius:Double=6.0,var reviewed:Boolean=accepted)
class Sky(val frames:List<Frame>,val horizon:Double,var edge:Int,val tilt:Double=0.0){
    internal var settings:ScanSettings?=null
    var reference=0
    var foreground=-1
    var width=0
    var boundary=mutableListOf<PointF>()
    internal var protection=Protection()
    fun protect(dst:Bitmap,base:Bitmap,black:Boolean=false){
        if(protection.patches.isNotEmpty() || protection.inverted){
            Canvas(dst).apply {
                clipPath(SkyLine(horizon,tilt).clip(dst.width,dst.height))
                clipPath(protection.path(dst.width,dst.height))
                if(!black)drawBitmap(base,0f,0f,null)
                else if(dst.hasAlpha())drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR)
                else drawColor(Color.BLACK)
            }
        }
        if(boundary.size<2)return
        val path=Path().apply {
            moveTo(0f,dst.height.toFloat())
            boundary.forEach { lineTo(it.x*dst.width,it.y*dst.height) }
            lineTo(dst.width.toFloat(),dst.height.toFloat());close()
        }
        Canvas(dst).apply { clipPath(path)
            if(!black)drawBitmap(base,0f,0f,null)
            else if(dst.hasAlpha())drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR)
            else drawColor(Color.BLACK) }
    }
    val measurements=mutableMapOf<Int,DoubleArray>()
    val candidates=mutableListOf<Streak>()
    val ref get()=frames[reference]
    fun analyze(reader:SequenceReader,choice:Int,manual:Frame?,threshold:Double,journal:ScanJournal,progress:(Int,Int)->Unit){
        require(frames.isNotEmpty())
        require(frames.all { it.width==frames.first().width && it.height==frames.first().height }){ "Exclude mismatched sizes" }
        val n=frames.size
        val total=if(choice==0)2*n else n
        reference=when(choice){
            1->0
            2->n/2
            3->n-1
            4->frames.indexOf(manual).also { require(it>=0) }
            else->frames.indices.maxBy { i ->
                progress(i,total)
                journal.quality(i){
                    val b=journal.bitmap(reader,frames,edge,i)
                    try { Astro.measure(b,null,horizon,threshold,tilt)[0] }finally { b.recycle() }
                }
            }
        }
        // A bright streak can inflate the quality score. Compare in both directions
        // before fixing the automatic background so that streak can be reviewed.
        if(choice==0 && n>1){
            val original=reader.bitmap(ref,edge)
            try {
                val neighbors=frames.indices.filter { it!=reference }.sortedBy { abs(it-reference) }
                for(i in neighbors.take(4)){
                    progress(n,total)
                    val alt=reader.bitmap(frames[i],edge)
                    try {
                        val forward=Astro.measure(original,alt,horizon,threshold,tilt)
                        if(forward.size<15)continue
                        if(forward.size==15)break
                        if(Astro.measure(alt,original,horizon,threshold,tilt).size==15){
                            reference=i
                            break
                        }
                    }finally { alt.recycle() }
                }
            }finally { original.recycle() }
        }
        val base=journal.bitmap(reader,frames,edge,reference)
        width=base.width
        try {
            journal.base(reference)
            for(i in frames.indices){
                progress(total-n+i,total)
                if(i==reference)continue
                val m=journal.match(i,reference){
                    val b=journal.bitmap(reader,frames,edge,i)
                    try { Astro.measure(b,base,horizon,threshold,tilt) }finally { b.recycle() }
                }
                measurements[i]=m
                for(k in 15 until m.size step 5){
                    val c=Streak(i,m.copyOfRange(k,k+4),m[k+4])
                    if(c.score>=.8)c.label="Possible meteor"
                    for(other in candidates.asReversed()){
                        if(other.frame<i-1)break
                        if(other.frame==i)continue
                        val a=c.line;val d=other.line
                        val dir=atan2(a[3]-a[1],a[2]-a[0])
                        if(abs(sin(dir-atan2(d[3]-d[1],d[2]-d[0])))<.12 &&
                            abs((a[0]-d[0])*sin(dir)-(a[1]-d[1])*cos(dir))<12 &&
                            hypot(a[0]-d[0],a[1]-d[1])<width*.28){
                            c.label="Persistent • satellite / train?"
                            other.label=c.label
                        }
                    }
                    candidates.add(c)
                }
            }
        }finally{base.recycle()}
        settings=ScanSettings(DETECTOR_VERSION,choice,threshold.toInt())
        flagTripodRepeats(candidates,width)
        flagMovingTracks(candidates,width){ frames[it].time }
    }
    fun describe(i:Int,zh:Boolean=false):String{
        if(zh){
            if(i==reference)return "底圖 • 固定星空"
            val m=measurements[i] ?: return "未分析此相片"
            if(m.size<15)return "${m[1].toInt()} 顆星 • 對齊不可靠"
            if(m[2]==4.0)return "手動對齊 • 請檢查預覽"
            return "配對 %d 顆星 • %.0f%% 吻合 • 誤差 %.2f 像素（圖寬 %d） • 重疊 %.0f%%".format(
                m[2].toInt(),100*m[3],m[4],width,100*m[5])
        }
        if(i==reference)return "Reference • fixed sky"
        val m=measurements[i] ?: return "Outside analysis"
        if(m.size<15)return "${m[1].toInt()} stars • unreliable alignment"
        if(m[2]==4.0)return "Manual alignment • check overlay"
        return "%d matches • %.0f%% inliers • %.2f px at %d wide • %.0f%% overlap".format(
            m[2].toInt(),100*m[3],m[4],width,100*m[5])
    }
    fun transform(i:Int,w:Int):DoubleArray{
        val scale=w.toDouble()/width
        val h=measurements.getValue(i).copyOfRange(6,15)
        h[2]*=scale;h[5]*=scale;h[6]/=scale;h[7]/=scale
        return h
    }
    fun applyDecoded(src:Bitmap,dst:Bitmap,base:Bitmap,c:Streak,gain:Double,mode:Int){
        val scale=dst.width.toDouble()/width
        val h=transform(c.frame,dst.width)
        Astro.blend(dst,base,src,h+c.line.map { it*scale }.toDoubleArray()+
            doubleArrayOf(c.radius*scale,gain*c.opacity,horizon,tilt),mode)
    }
    fun apply(reader:SequenceReader,dst:Bitmap,base:Bitmap,c:Streak,gain:Double,mode:Int){
        val b=reader.bitmap(frames[c.frame],if(dst.width==ref.width)Int.MAX_VALUE else maxOf(dst.width,dst.height)*2-1)
        try{
            val src=if(b.width==dst.width && b.height==dst.height)b else
                Bitmap.createScaledBitmap(b,dst.width,dst.height,true)
            try {
                applyDecoded(src,dst,base,c,gain,mode)
            }finally{ if(src!==b)src.recycle() }
        }finally{ b.recycle() }
    }
    fun photo(reader:SequenceReader,selected:List<Frame>,limit:Int,gain:Double,mode:Int,stack:Int,clean:Boolean,feather:Int=0,progress:(Int,Int)->Unit):Bitmap{
        require(ref in selected){ "Reference excluded" }
        val isolated=mode==2 || mode==4
        val ground=if(isolated)null else frames.getOrNull(foreground)
        require(ground==null || ground in selected){ "Foreground excluded" }
        val base=reader.bitmap(ref,limit)
        try {
            val dst=if(isolated) Bitmap.createBitmap(base.width,base.height,Bitmap.Config.ARGB_8888).apply {
                setHasAlpha(mode==4)
                eraseColor(if(mode==4)Color.TRANSPARENT else Color.BLACK)
            }else base.copy(Bitmap.Config.ARGB_8888,true)
            try {
                val layers=candidates.filter { !clean && it.accepted && frames[it.frame] in selected }
                if(stack>0 && !isolated){
                    val samples=measurements.keys.filter { measurements.getValue(it).size>=15 && frames[it] in selected }
                        .sortedBy { abs(it-reference) }.take(8)
                    if(stack>=3){
                        robustBackground(reader,dst,samples,limit,stack==4,stack==5 && ground==null,progress)
                    }else{
                        val counts=java.nio.ByteBuffer.allocateDirect(base.width*base.height)
                        require(samples.isNotEmpty()){ "No aligned samples" }
                        samples.forEachIndexed { j,i->
                            progress(j,samples.size)
                            val b=reader.bitmap(frames[i],limit)
                            try { Astro.stack(dst,base,b,counts,transform(i,dst.width),horizon,stack==2 && ground==null,tilt) }
                            finally { b.recycle() }
                        }
                    }
                }
                layers.forEachIndexed { i,c->progress(i,layers.size);apply(reader,dst,base,c,gain,mode) }
                fun soften(background:Bitmap){
                    if(feather<=0)return
                    val path=FloatArray(boundary.size*2){ i-> if(i%2==0)boundary[i/2].x else boundary[i/2].y }
                    Astro.feather(dst,background,horizon,tilt,path,feather.coerceAtMost(10)/100.0,mode)
                }
                if(ground==null){
                    protect(dst,base,isolated)
                    soften(base)
                }
                else {
                    progress(0,1)
                    val fixed=reader.bitmap(ground,limit)
                    try {
                        require(fixed.width==dst.width && fixed.height==dst.height)
                        Canvas(dst).apply {
                            clipOutPath(SkyLine(horizon,tilt).clip(dst.width,dst.height))
                            drawBitmap(fixed,0f,0f,null)
                        }
                        protect(dst,fixed)
                        soften(fixed)
                    }finally { fixed.recycle() }
                }
                return dst
            }catch(error:Throwable){
                dst.recycle()
                throw error
            }
        }finally { base.recycle() }
    }
    fun json()=JSONObject().apply {
        settings?.let { put("detector",it.version).put("referenceMode",it.choice).put("strictness",it.threshold) }
    }.put("foreground",foreground).put("edge",edge).put("reference",reference).put("horizon",horizon).put("tilt",tilt).put("width",width)
        .put("protection",protection.json())
        .put("boundary",JSONArray(boundary.map { JSONArray(listOf(it.x,it.y)) }))
        .put("frames",JSONArray(frames.map { it.uri.toString() }))
        .put("matches",JSONObject().apply { measurements.forEach { (i,m)->put(i.toString(),JSONArray(m.toList())) } })
        .put("candidates",JSONArray(candidates.map { c-> JSONArray(listOf(c.frame,JSONArray(c.line.toList()),c.score,c.label,c.accepted,c.opacity,c.radius,c.reviewed)) }))
    companion object {
        fun restore(a:JSONObject,frames:List<Frame>):Sky{
            val lookup=frames.associateBy { it.uri.toString() }
            val ids=a.getJSONArray("frames")
            val sky=Sky(List(ids.length()){ lookup.getValue(ids.getString(it)) },a.getDouble("horizon"),a.optInt("edge",2048),a.optDouble("tilt",0.0))
            if(a.has("detector")){
                val data=ScanSettings(a.getInt("detector"),a.getInt("referenceMode"),a.getInt("strictness"))
                require(data.version>=1 && data.choice in 0..4 && data.threshold in 1..10)
                sky.settings=data
            }
            sky.protection=Protection.restore(a.optJSONObject("protection"))
            sky.foreground=a.optInt("foreground",-1)
            sky.reference=a.getInt("reference");sky.width=a.getInt("width")
            a.optJSONArray("boundary")?.let { path -> repeat(path.length()){ val p=path.getJSONArray(it);sky.boundary.add(PointF(p.getDouble(0).toFloat(),p.getDouble(1).toFloat())) } }
            fun numbers(j:JSONArray)=DoubleArray(j.length()){ j.getDouble(it) }
            val m=a.getJSONObject("matches")
            m.keys().forEach { sky.measurements[it.toInt()]=numbers(m.getJSONArray(it)) }
            val c=a.getJSONArray("candidates")
            repeat(c.length()){
                val v=c.getJSONArray(it)
                sky.candidates.add(Streak(v.getInt(0),numbers(v.getJSONArray(1)),v.getDouble(2),v.getString(3),v.getBoolean(4),v.getDouble(5),v.getDouble(6),v.optBoolean(7,v.getBoolean(4))))
            }
            return sky
        }
    }
}
