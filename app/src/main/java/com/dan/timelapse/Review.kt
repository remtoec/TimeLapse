package com.dan.timelapse

import android.app.AlertDialog
import android.graphics.*
import android.view.MotionEvent
import android.widget.*
import java.text.DateFormat
import java.util.Date

class Review(val s:Studio){
    var sky:Sky?=null
    var selected:Streak?=null
    val reference=s.choices("Auto best","First","Middle","Last","Current")
    val horizon=s.number("Sky %",75)
    val noise=s.number("Threshold",3)
    val gain=s.number("Gain %",100)
    val blend=s.choices("Add","Screen","Residual on black")
    val stack=s.choices("Reference background","Denoise sky","Denoise sky + ground")
    val format=s.choices("JPEG","PNG")
    val details=s.label()
    val undo=mutableListOf<List<Streak>>()
    val redo=mutableListOf<List<Streak>>()
    fun reset(value:Sky?){
        sky=value;selected=null;undo.clear();redo.clear()
        s.finder.resetFilter()
        s.finder.rebuild()
        details.text=value?.let { "Reference ${it.ref.name} • ${it.candidates.size} candidates" } ?: ""
    }
    fun controls()=with(s){
        finder.controls()
        val refField=field("Reference",reference)
        val noiseField=field("Threshold",noise)
        movie.group({ it!=OutputMode.TIMELAPSE }){ row(refField,field("Sky %",horizon),noiseField) }
        movie.trackView(refField){it.sky}
        movie.trackView(noiseField){it.sky}
        movie.group({ it.sky && it!=OutputMode.FINDER }){
            row(button("Analyze"){ analyze(false) },button("Review"){ gallery() },button("Trace"){ trace() })
        }
        movie.group({ it==OutputMode.FINDER && sky!=null }){
            row(button("Trace"){ trace() },button("Class / width"){ adjust() },button("Metadata"){ metadata() })
        }
        panel.addView(details)
        val analyzeStart=panel.childCount
        movie.trackView(details){it.sky && (it!=OutputMode.FINDER || sky!=null)}
        row(button("Horizon"){ boundary() },button("Aligned"){ alignment() },button("Original"){ selected=null;show(index) })
        row(button("Manual alignment • match 4 stars"){ matchManually() })
        movie.track(analyzeStart){ it.sky && (it!=OutputMode.FINDER || sky!=null) }
        val normalStart=panel.childCount
        row(button("Crop"){ crop(false) },button("Bright crop"){ crop(true) },button("Metadata"){ metadata() })
        row(button("Accept"){ edit { accepted=true;reviewed=true } },button("Reject"){ edit { accepted=false;reviewed=true } },
            button("Class / width"){ adjust() })
        movie.track(normalStart){ it.sky && it!=OutputMode.FINDER }
        val historyStart=panel.childCount
        row(button("Undo"){ history(undo,redo) },button("Redo"){ history(redo,undo) },
            button("Bulk ≥"){ bulk() })
        movie.track(historyStart){ it.sky && (it!=OutputMode.FINDER || sky!=null) }
        movie.group({ it==OutputMode.COMPOSITE }){
            row(stack)
            row(button("Save background"){ render(true,true) })
        }
        val brightness=field("Gain %",gain)
        val method=field("Blend",blend)
        val type=field("Format",format)
        movie.group({ (it.sky && it!=OutputMode.FINDER) || it==OutputMode.TRAILS }){ row(brightness,method,type) }
        movie.trackView(brightness){it.sky}
        movie.trackView(method){it==OutputMode.COMPOSITE}
        movie.trackView(type){!it.video}
    }
    fun analyze(finding:Boolean)=with(s){
        val session=Sky(active,horizon.value(75,5,100)/100.0,if(profile.selectedItemPosition==3)4096 else 2048)
        val choice=reference.selectedItemPosition
        val frame=current
        val threshold=noise.value(3,1,10).toDouble()
        work(true,if(finding)"Scan complete" else "Done"){
            session.analyze(reader,choice,frame,threshold,::progress)
            runOnUiThread {
                reset(session)
                if(finding)finder.ready() else show(frames.indexOf(session.ref))
            }
        }
    }
    fun render(export:Boolean,clean:Boolean=false)=with(s){
        val session=sky ?: return@with message("Analyze first")
        val mode=if(clean)0 else blend.selectedItemPosition
        val background=stack.selectedItemPosition
        val png=format.selectedItemPosition==1
        val brightness=gain.value(100,0,500)/100.0
        val input=active
        selected=null
        work(export){
            if(export)check(filesDir.usableSpace>session.ref.width.toLong()*session.ref.height*5)
            val result=session.photo(reader,input,if(export)Int.MAX_VALUE else 2048,brightness,mode,background,clean,::progress)
            if(export)try { publisher.photo(result,png) }finally { result.recycle() }
            else runOnUiThread { image.setBitmap(result);info.text="Meteor Composite • ${session.ref.name}" }
        }
    }
    fun snapshot(){
        undo.add(sky!!.candidates.map { it.copy() })
        if(undo.size>15)undo.removeAt(0)
        redo.clear()
    }
    fun history(from:MutableList<List<Streak>>,to:MutableList<List<Streak>>){
        if(from.isEmpty())return
        val all=sky!!.candidates
        to.add(all.map { it.copy() })
        all.clear();all.addAll(from.removeAt(from.lastIndex))
        selected=null;s.finder.rebuild();s.show(s.index);gallery()
    }
    fun edit(change:Streak.()->Unit){
        val c=selected ?: return gallery()
        snapshot();c.change();s.finder.rebuild();select(c)
    }
    fun select(c:Streak){
        selected=c
        s.show(s.frames.indexOf(sky!!.frames[c.frame]))
        details.text="${s.local(c.label)} • ${(c.score*100).toInt()}% line score • ${if(c.accepted)"Accepted" else "Excluded"}"
    }
    fun boundary()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val f=session.ref
        work {
            val b=reader.bitmap(f,2048).copy(Bitmap.Config.ARGB_8888,true)
            runOnUiThread {
                image.setBitmap(b);info.text="Draw horizon left to right • sky % remains the lower limit"
                val points=mutableListOf<PointF>()
                val canvas=Canvas(b)
                val paint=Paint().apply { color=Color.CYAN;strokeWidth=3f }
                image.setOnTouchListener { _,event ->
                    val r=image.viewRect
                    val p=PointF(((event.x-r.left)/r.width()).coerceIn(0f,1f),((event.y-r.top)/r.height()).coerceIn(0f,1f))
                    points.lastOrNull()?.let { q->canvas.drawLine(q.x*b.width,q.y*b.height,p.x*b.width,p.y*b.height,paint) }
                    points.add(p);image.invalidate()
                    if(event.action==MotionEvent.ACTION_UP){
                        image.setOnTouchListener(null)
                        if(points.size>2){
                            points.sortBy { it.x }
                            points.add(0,PointF(0f,points.first().y));points.add(PointF(1f,points.last().y))
                            session.boundary=points
                        }
                        show(frames.indexOf(f))
                    }
                    true
                }
            }
        }
    }
    fun alignment()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val i=session.frames.indexOf(current)
        val m=session.measurements[i]
        if(m==null || m.size<15)return@with message(session.describe(i))
        work {
            val src=reader.bitmap(session.frames[i],session.edge)
            val ref=reader.bitmap(session.ref,session.edge)
            val dst=ref.copy(Bitmap.Config.ARGB_8888,true)
            val matrix=Matrix().apply { setValues(FloatArray(9){ m[6+it].toFloat() }) }
            Canvas(dst).apply {
                clipRect(0,0,src.width,(src.height*session.horizon).toInt())
                drawBitmap(src,matrix,Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha=128 })
            }
            session.protect(dst,ref)
            src.recycle();ref.recycle()
            runOnUiThread { image.setBitmap(dst);info.text="50% aligned overlay • "+session.describe(i) }
        }
    }
    fun crop(boost:Boolean)=with(s){
        val session=sky ?: return@with message("Analyze first")
        val c=selected ?: return@with gallery()
        work {
            val b=reader.bitmap(session.frames[c.frame],session.edge)
            try {
                val v=c.line.map { (it*b.width/session.width).toInt() }
                val r=Rect(minOf(v[0],v[2])-36,minOf(v[1],v[3])-36,maxOf(v[0],v[2])+36,maxOf(v[1],v[3])+36)
                check(r.intersect(0,0,b.width,b.height))
                val detail=Bitmap.createBitmap(r.width(),r.height(),Bitmap.Config.ARGB_8888)
                val paint=Paint()
                if(boost)paint.colorFilter=ColorMatrixColorFilter(ColorMatrix().apply { setScale(3f,3f,3f,1f) })
                Canvas(detail).drawBitmap(b,-r.left.toFloat(),-r.top.toFloat(),paint)
                runOnUiThread { image.setBitmap(detail) }
            }finally { b.recycle() }
        }
    }
    fun metadata()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val settings=org.json.JSONObject().put("type","Meteor Composite").put("gainPercent",gain.value(100,0,500))
            .put("background",stack.selectedItem.toString()).put("blend",blend.selectedItem.toString())
        work {
            val data=session.json()
            data.put("frames",org.json.JSONArray(session.frames.map { it.name }))
            data.put("excluded",org.json.JSONArray(session.frames.map { it.excluded }))
            data.put("settings",settings)
            publisher.publish("json"){
                java.io.FileOutputStream(it.fileDescriptor).use { out ->out.write(data.toString().toByteArray()) }
            }
        }
    }
    fun matchManually()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val i=session.frames.indexOf(current)
        if(i<0 || i==session.reference)return@with message("Choose a non-reference image")
        val source=FloatArray(8)
        val target=FloatArray(8)
        fun collect(ref:Boolean){
            val f=if(ref)session.ref else session.frames[i]
            work {
                val b=reader.bitmap(f,session.edge)
                runOnUiThread {
                    val points=if(ref)target else source
                    var n=0
                    val title=if(ref)"Reference • same order" else "Source • widely spaced stars"
                    image.setBitmap(b)
                    info.text="$title • tap star 1 of 4"
                    image.setOnTouchListener { _,event ->
                        val r=image.viewRect
                        if(event.action==MotionEvent.ACTION_UP && r.contains(event.x,event.y)){
                            points[n++]=(event.x-r.left)*session.width/r.width()
                            points[n++]=(event.y-r.top)*session.width/r.width()
                            if(n<8)info.text="$title • tap star ${n/2+1} of 4"
                            else {
                                image.setOnTouchListener(null)
                                if(!ref)collect(true)
                                else {
                                    val transform=Matrix()
                                    val corners=floatArrayOf(0f,0f,b.width.toFloat(),0f,b.width.toFloat(),b.height.toFloat(),0f,b.height.toFloat())
                                    val ok=transform.setPolyToPoly(source,0,target,0,4)
                                    transform.mapPoints(corners)
                                    val area=(0..3).sumOf { k->
                                        val j=(k+1)%4
                                        (corners[2*k]*corners[2*j+1]-corners[2*k+1]*corners[2*j]).toDouble()
                                    }/(2.0*b.width*b.height)
                                    show(frames.indexOf(session.frames[i]))
                                    if(!ok || area !in .55..1.8)message("Unreliable geometry • try again")
                                    else AlertDialog.Builder(this@with).setTitle("Replace alignment?")
                                        .setMessage("Four manual points. Verify the overlay before tracing or exporting.")
                                        .setPositiveButton("Apply"){_,_->
                                            val values=FloatArray(9)
                                            transform.getValues(values)
                                            session.measurements[i]=doubleArrayOf(0.0,0.0,4.0,0.0,0.0,0.0)+DoubleArray(9){ values[it].toDouble() }
                                            finder.rebuild()
                                            alignment()
                                        }.setNegativeButton("Cancel",null).show()
                                }
                            }
                        }
                        true
                    }
                }
            }
        }
        collect(false)
    }
    fun gallery(){
        if(s.finder.enabled)return s.finder.photos()
        val session=sky ?: return s.message("Analyze first")
        val visible=session.candidates.filter(s.finder::visible)
        if(visible.isEmpty())return s.message(s.local(if(session.candidates.isEmpty())"No hits. Inspect frames or trace manually." else "Check Show repeats"))
        val list=visible.map { c ->
            val f=session.frames[c.frame]
            val stamp=if(f.time==0L)"" else DateFormat.getDateTimeInstance().format(Date(f.time))
            "${if(c.accepted)"✓" else "○"} ${f.name} $stamp\n${s.local(c.label)} • ${(100*c.score).toInt()}%"
        }
        AlertDialog.Builder(s).setTitle("Review • line score").setItems(list.toTypedArray()){_,i->select(visible[i])}.show()
    }
    fun bulk(){
        if(sky==null)return s.message("Analyze first")
        val t=s.number("Minimum %",90)
        AlertDialog.Builder(s).setTitle("Accept possible meteors").setView(t).setPositiveButton("Apply"){_,_->
            snapshot()
            sky!!.candidates.filter { !it.reviewed && it.label=="Possible meteor" && it.score*100>=t.value(90,0,100) }.forEach { it.accepted=true;it.reviewed=true }
            s.finder.rebuild()
            gallery()
        }.show()
    }
    fun adjust(){
        val c=selected ?: return gallery()
        val opacity=s.number("Opacity %",(c.opacity*100).toInt())
        val radius=s.number("Radius px",c.radius.toInt())
        val labels=arrayOf(c.label,"Meteor","Satellite","Aircraft","Uncertain")
        val type=s.choices(*labels)
        val panel=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL;addView(type);addView(opacity);addView(radius) }
        AlertDialog.Builder(s).setTitle("Class • opacity % • radius px").setView(panel).setPositiveButton("Apply"){_,_->
            edit { label=labels[type.selectedItemPosition];this.opacity=opacity.value(100,0,100)/100.0;this.radius=radius.value(6,1,80).toDouble() }
        }.show()
    }
    fun trace(){
        val session=sky ?: return s.message("Analyze first")
        val i=session.frames.indexOf(s.current)
        if((session.measurements[i]?.size ?: 0)<15)return s.message("Select a reliably aligned non-reference frame")
        selected=null
        val f=s.current!!
        s.work {
            val b=s.reader.bitmap(f,session.edge)
            s.runOnUiThread {
                s.image.setBitmap(b)
                details.text="Drag from start to end of the meteor"
                var x=0.0;var y=0.0
                s.image.setOnTouchListener { _,event ->
                    val r=s.image.viewRect
                    val u=((event.x-r.left)*b.width/r.width()).toDouble().coerceIn(0.0,b.width-1.0)
                    val v=((event.y-r.top)*b.height/r.height()).toDouble().coerceIn(0.0,b.height-1.0)
                    if(event.action==MotionEvent.ACTION_DOWN){ x=u;y=v }
                    if(event.action==MotionEvent.ACTION_UP){
                        s.image.setOnTouchListener(null)
                        if(kotlin.math.hypot(x-u,y-v)>2){
                            snapshot()
                            val c=Streak(i,doubleArrayOf(x,y,u,v),1.0,"Manual",true)
                            session.candidates.add(c);s.finder.rebuild();select(c)
                        }
                    }
                    true
                }
            }
        }
    }
    fun overlay(f:Frame,b:Bitmap):Bitmap{
        val session=sky ?: return b
        val c=selected
        val i=session.frames.indexOf(f)
        val out=b.copy(Bitmap.Config.ARGB_8888,true)
        b.recycle()
        val p=Paint().apply { color=Color.CYAN;strokeWidth=2f;style=Paint.Style.STROKE }
        val canvas=Canvas(out)
        val y=(session.horizon*out.height).toFloat()
        canvas.drawLine(0f,y,out.width.toFloat(),y,p)
        session.boundary.zipWithNext { a,b->canvas.drawLine(a.x*out.width,a.y*out.height,b.x*out.width,b.y*out.height,p) }
        if(c!=null && c.frame==i){
            val v=c.line.map { (it*out.width/session.width).toFloat() }
            p.color=Color.YELLOW
            canvas.drawRect(minOf(v[0],v[2])-10,minOf(v[1],v[3])-10,maxOf(v[0],v[2])+10,maxOf(v[1],v[3])+10,p)
        }
        return out
    }
}
fun EditText.value(default:Int,min:Int,max:Int)=(text.toString().toIntOrNull() ?: default).coerceIn(min,max)
