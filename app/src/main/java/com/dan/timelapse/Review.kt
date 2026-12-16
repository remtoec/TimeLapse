package com.dan.timelapse

import android.app.AlertDialog
import android.graphics.*
import android.view.MotionEvent
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import java.text.DateFormat
import java.util.Date

class Review(val s:Studio){
    var sky:Sky?=null
    var selected:Streak?=null
    val reference=s.choices("Auto best","First","Middle","Last","Current")
    val horizon=s.number("Sky %",75)
    var line=SkyLine()
        private set
    var adjusting=false
    private var syncing=false
    private var showLine:()->Unit={}
    fun updateLine(value:SkyLine){
        line=value
        syncing=true
        try {
            val pct=Math.round(value.centre*100).toString()
            if(horizon.text.toString()!=pct)horizon.setText(pct)
        }finally { syncing=false }
        showLine()
    }
    val noise=s.number("Threshold",3)
    val feather=s.number("Sky feather %",0)
    val gain=s.number("Gain %",100)
    val blend=s.choices("Add","Screen","Residual on black","Linear light")
    val stack=s.choices("Reference background","Denoise sky","Denoise sky + ground","Median sky","Sigma clip sky","Median sky + ground")
    val format=s.choices("JPEG","PNG")
    val details=s.label()
    val undo=mutableListOf<List<Streak>>()
    val redo=mutableListOf<List<Streak>>()
    fun reset(value:Sky?){
        sky=value;adjusting=false
        if(value!=null)updateLine(SkyLine(value.horizon,value.tilt))
        selected=null;undo.clear();redo.clear()
        s.finder.resetFilter()
        s.finder.rebuild()
        details.text=value?.let { s.local("Reference")+" · "+it.ref.name+" • "+s.streakCount(it.candidates.size) } ?: ""
    }
    fun controls()=with(s){
        finder.controls()
        val refField=field("Reference",reference)
        val noiseField=adjustment("Threshold",noise,1,10)
        fun setup(mode:OutputMode)=mode!=OutputMode.FINDER || sky==null || adjusting
        movie.group({ it!=OutputMode.TIMELAPSE && setup(it) }){ row(refField,field("Sky %",horizon)) }
        movie.group({ it.sky && setup(it) }){ row(noiseField) }
        movie.group({it.sky && sky!=null}){
            val adjust=button("Adjust sky"){
                adjusting=!adjusting
                sky?.let { updateLine(SkyLine(it.horizon,it.tilt)) }
                workspace.updateMode()
                show(index)
            }
            row(button("Scan settings"){ showScanSettings() },adjust)
            movie.trackView(adjust){
                adjust.text=if(adjusting)say("Back to review","返回檢閱") else local("Adjust sky")
                it.sky && sky!=null
            }
        }
        movie.group({(it.sky && (sky==null || adjusting)) || it==OutputMode.TRAILS || it==OutputMode.TRAIL_VIDEO}){
            val caption=label().apply { setTextColor(Ink.mint) }
            val slider=SeekBar(s).apply {
                min=5;max=100;minimumHeight=dp(40)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onStopTrackingTouch(v:SeekBar){}
                    override fun onProgressChanged(v:SeekBar,n:Int,user:Boolean){
                        if(user)updateLine(line.move(n/100.0-line.centre))
                    }
                })
            }
            showLine={
                val a=Math.round(line.height(0.0)*100)
                val b=Math.round(line.height(1.0)*100)
                slider.progress=Math.round(line.centre*100).toInt()
                caption.text=say("Left $a% · Right $b%   Drag centre to move, ends to tilt.",
                    "左 $a% · 右 $b%　拖動中間可移動，兩端可旋轉。")+
                    if(adjusting)say(" Scan again to apply."," 請重新掃描以套用。") else ""
                image.invalidate()
            }
            horizon.doAfterTextChanged {
                if(!syncing){
                    val centre=horizon.value(75,5,100)/100.0
                    line=SkyLine(centre,line.tilt).rotate(1.0,0.0)
                    showLine()
                }
            }
            showLine()
            row(slider,button("Level line"){ updateLine(line.copy(tilt=0.0)) })
            panel.addView(caption)
        }
        movie.trackView(refField){it.sky && setup(it)}
        movie.trackView(noiseField){it.sky && setup(it)}
        movie.group({ it.sky && it!=OutputMode.FINDER }){
            row(button("Analyze"){ analyze(false) },button("Review"){ gallery() },button("Trace"){ trace() })
        }
        movie.group({ it==OutputMode.FINDER && sky!=null && !adjusting }){
            row(button("Trace"){ trace() },button("Class / width"){ adjust() },button("Metadata"){ metadata() })
        }
        panel.addView(details)
        val analyzeStart=panel.childCount
        movie.trackView(details){it.sky && sky!=null && !adjusting}
        row(button("Protect areas"){ editProtection() })
        row(button("Horizon"){ boundary() },button("Aligned"){ alignment() },button("Original"){ selected=null;show(index) })
        row(button("Manual alignment • match 4 stars"){ matchManually() })
        movie.track(analyzeStart){ it.sky && sky!=null && !adjusting }
        val normalStart=panel.childCount
        row(button("Crop"){ crop(false) },button("Bright crop"){ crop(true) },button("Metadata"){ metadata() })
        row(button("Accept"){ edit { accepted=true;reviewed=true } },button("Reject"){ edit { accepted=false;reviewed=true } },
            button("Class / width"){ adjust() })
        movie.track(normalStart){ it.sky && it!=OutputMode.FINDER && sky!=null }
        val historyStart=panel.childCount
        row(button("Undo"){ history(undo,redo) },button("Redo"){ history(redo,undo) })
        movie.track(historyStart){ it.sky && it!=OutputMode.FINDER && sky!=null }
        movie.group({ it.sky && sky!=null && !adjusting }){ row(button("Bulk ≥"){ bulk() }) }
        movie.group({ it==OutputMode.COMPOSITE }){
            row(field("Background",stack))
            row(adjustment("Sky feather %",feather,0,10))
            row(button("Choose foreground"){ chooseGround() },button("Save background"){ render(true,true) })
            row(button("Transparent PNG"){ render(true,layer=true) })
        }
        movie.group({ it.sky && it!=OutputMode.FINDER }){ row(adjustment("Gain %",gain,0,500)) }
        val method=field("Blend",blend)
        val type=field("Format",format)
        movie.group({ it==OutputMode.COMPOSITE || it==OutputMode.TRAILS }){ row(method,type) }
        movie.trackView(method){it==OutputMode.COMPOSITE}
        movie.trackView(type){!it.video}
    }
    fun analyze(finding:Boolean)=with(s){
        if(active.size<2){
            workspace.select(0)
            message(local("Select at least two JPEGs"))
            return@with
        }
        if(!finding && sky!=null){
            AlertDialog.Builder(s).setTitle(local("Replace analysis and review decisions?"))
                .setMessage(scanSummary())
                .setPositiveButton(local("Analyze")){_,_->runAnalysis(false)}
                .setNegativeButton(android.R.string.cancel,null).show()
        }else runAnalysis(finding)
    }
    private fun runAnalysis(finding:Boolean)=with(s){
        val settings=nextSettings()
        val choice=settings.choice
        if(choice==4 && current !in active)return@with message(say("Restore the base photo first","請先還原底圖"))
        val plan=compositions.project(null).put("options",projectOptions())
            .put("schema",2).put("edge",nextEdge())
            .put("choice",choice).put("manual",active.indexOf(current))
            .put("threshold",settings.threshold).put("detector",settings.version).put("finding",finding)
        if(journal.pending){
            AlertDialog.Builder(s).setTitle(local("Resume scan"))
                .setMessage(say("A new scan will discard unfinished progress. Resume uses the previous selection and settings. Save current edits first.",
                    "重新掃描會捨棄未完成的進度。繼續掃描會沿用之前選取的相片及設定。請先儲存目前的修改。"))
                .setPositiveButton(local("Resume scan")){_,_->process(null)}
                .setNeutralButton(say("Start new","重新掃描")){_,_->process(plan)}
                .setNegativeButton(local("Cancel"),null).show()
        }else process(plan)
    }
    internal fun process(request:org.json.JSONObject?)=ScanJob.start(s,request)
    private fun chooseGround()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val frame=current
        val index=session.frames.indexOf(frame)
        val chosen=session.frames.getOrNull(session.foreground)?.name ?: local("Background")
        val dialog=AlertDialog.Builder(s).setTitle(local("Choose foreground"))
            .setMessage(chosen+"\n\n"+explanation("Choose foreground"))
            .setNegativeButton(local("Cancel"),null)
            .setNeutralButton(say("Reset","重設")){_,_->session.foreground=-1;message("Done")}
        if(frame!=null && index>=0 && !frame.excluded){
            dialog.setPositiveButton(frame.name){_,_->session.foreground=index;message(frame.name)}
        }
        dialog.show()
    }
    fun render(export:Boolean,clean:Boolean=false,layer:Boolean=false)=with(s){
        val session=sky ?: return@with message("Analyze first")
        val mode=if(layer)4 else if(clean)0 else blend.selectedItemPosition
        if(layer && session.candidates.none { it.accepted && !session.frames[it.frame].excluded })
            return@with message(local("Keep a streak first"))
        if(mode!=2 && mode!=4 && session.frames.getOrNull(session.foreground)?.excluded==true)
            return@with message(say("Restore the foreground or reset it","請還原前景相片或重設前景"))
        val background=stack.selectedItemPosition
        val softness=feather.text.toString().toIntOrNull()
        if(softness==null || softness !in 0..10)
            return@with message(say("Enter a sky feather from 0 to 10%","天空羽化請輸入 0 至 10%"))
        val png=layer || format.selectedItemPosition==1
        val brightness=gain.value(100,0,500)/100.0
        val input=active
        selected=null
        work(export){
            if(export)check(filesDir.usableSpace>session.ref.width.toLong()*session.ref.height*5)
            val result=session.photo(reader,input,if(export)Int.MAX_VALUE else 2048,brightness,mode,background,clean,softness,::progress)
            if(export)try { publisher.photo(result,png) }finally { result.recycle() }
            else runOnUiThread { displayResult(result);info.text=local("Meteor Composite")+" • "+session.ref.name }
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
        val previous=from.removeAt(from.lastIndex)
        val changed=previous.indices.firstOrNull { previous[it]!=all.getOrNull(it) }
        all.clear();all.addAll(previous)
        selected=null;s.finder.rebuild()
        if(s.finder.enabled){
            val target=changed?.let { all[it] }
            if(target!=null && s.finder.visible(target) && !sky!!.frames[target.frame].excluded)select(target)
            else s.finder.ready()
        }else { s.show(s.index);gallery() }
    }
    fun edit(change:Streak.()->Unit){
        val c=selected ?: return gallery()
        snapshot();c.change();s.finder.rebuild();select(c)
    }
    fun select(c:Streak){
        selected=c
        s.show(s.frames.indexOf(sky!!.frames[c.frame]))
        val state=if(c.accepted)"Kept" else if(c.reviewed)"Skipped" else "Unreviewed"
        details.text=s.local(c.label)+" • "+s.local("Line score")+" ${(c.score*100).toInt()}% • "+s.local(state)
    }
    fun boundary()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val f=session.ref
        work {
            val b=reader.bitmap(f,2048).copy(Bitmap.Config.ARGB_8888,true)
            runOnUiThread {
                displayResult(b);info.text=s.say("Draw horizon left to right • sky % remains the lower limit","由左至右畫出地平線，天空比例仍會限制範圍")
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
        if(m==null || m.size<15)return@with message(session.describe(i,s.chinese))
        work {
            val src=reader.bitmap(session.frames[i],session.edge)
            val ref=reader.bitmap(session.ref,session.edge)
            val dst=ref.copy(Bitmap.Config.ARGB_8888,true)
            val matrix=Matrix().apply { setValues(FloatArray(9){ m[6+it].toFloat() }) }
            Canvas(dst).apply {
                clipPath(SkyLine(session.horizon,session.tilt).clip(src.width,src.height))
                drawBitmap(src,matrix,Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha=128 })
            }
            session.protect(dst,ref)
            src.recycle();ref.recycle()
            runOnUiThread { displayResult(dst);info.text=s.say("50% aligned overlay • ","半透明對齊預覽 • ")+session.describe(i,s.chinese) }
        }
    }
    fun crop(boost:Boolean,compare:Boolean=false)=with(s){
        val session=sky ?: return@with message("Analyze first")
        val c=selected ?: return@with gallery()
        work {
            val b=reader.bitmap(session.frames[c.frame],session.edge)
            try {
                val v=c.line.map { (it*b.width/session.width).toInt() }
                val r=Rect(minOf(v[0],v[2])-36,minOf(v[1],v[3])-36,maxOf(v[0],v[2])+36,maxOf(v[1],v[3])+36)
                check(r.intersect(0,0,b.width,b.height))
                val vertical=r.width()>=r.height()
                val dx=if(compare && !vertical)r.width()+3 else 0
                val dy=if(compare && vertical)r.height()+3 else 0
                val detail=Bitmap.createBitmap(r.width()+dx,r.height()+dy,Bitmap.Config.ARGB_8888)
                val paint=Paint(Paint.FILTER_BITMAP_FLAG)
                if(boost)paint.colorFilter=ColorMatrixColorFilter(ColorMatrix().apply { setScale(3f,3f,3f,1f) })
                val canvas=Canvas(detail)
                canvas.drawColor(Ink.mint)
                canvas.save()
                canvas.clipRect(0,0,r.width(),r.height())
                canvas.drawBitmap(b,-r.left.toFloat(),-r.top.toFloat(),paint)
                canvas.restore()
                if(compare){
                    val forward=Matrix().apply { setValues(session.transform(c.frame,b.width).map { it.toFloat() }.toFloatArray()) }
                    val inverse=Matrix()
                    check(forward.invert(inverse))
                    val ref=reader.bitmap(session.ref,session.edge)
                    try {
                        canvas.translate(dx.toFloat(),dy.toFloat())
                        canvas.clipRect(0,0,r.width(),r.height())
                        canvas.drawColor(Color.BLACK)
                        canvas.translate(-r.left.toFloat(),-r.top.toFloat())
                        canvas.drawBitmap(ref,inverse,paint)
                    }finally { ref.recycle() }
                }
                runOnUiThread {
                    if(!isDestroyed && !cancelled){
                        displayResult(detail)
                        info.text=when {
                            !compare->session.frames[c.frame].name
                            vertical->say("Top · candidate   /   Bottom · aligned base","上方 · 候選相片   /   下方 · 已對齊底圖")
                            else->say("Left · candidate   /   Right · aligned base","左方 · 候選相片   /   右方 · 已對齊底圖")
                        }
                    }else detail.recycle()
                }
            }finally { b.recycle() }
        }
    }
    fun metadata()=with(s){
        val session=sky ?: return@with message("Analyze first")
        val settings=org.json.JSONObject().put("type","Meteor Composite").put("gainPercent",gain.value(100,0,500))
            .put("featherPercent",feather.value(0,0,10)).put("background",stack.selectedItem.toString()).put("blend",blend.selectedItem.toString())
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
        if(i<0 || i==session.reference)return@with message(s.say("Choose a non-reference image","請選擇底圖以外的相片"))
        val source=FloatArray(8)
        val target=FloatArray(8)
        fun collect(ref:Boolean){
            val f=if(ref)session.ref else session.frames[i]
            work {
                val b=reader.bitmap(f,session.edge)
                runOnUiThread {
                    val points=if(ref)target else source
                    var n=0
                    val title=if(ref)s.say("Reference • same order","底圖 • 按相同次序") else s.say("Source • widely spaced stars","原圖 • 選相距較遠的星")
                    displayResult(b)
                    info.text=s.say("$title • tap star 1 of 4","$title • 點選第 1 / 4 顆星")
                    image.setOnTouchListener { _,event ->
                        val r=image.viewRect
                        if(event.action==MotionEvent.ACTION_UP && r.contains(event.x,event.y)){
                            points[n++]=(event.x-r.left)*session.width/r.width()
                            points[n++]=(event.y-r.top)*session.width/r.width()
                            if(n<8)info.text=s.say("$title • tap star ${n/2+1} of 4","$title • 點選第 ${n/2+1} / 4 顆星")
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
                                    if(!ok || area !in .55..1.8)message(s.say("Unreliable geometry • try again","星點配對不可靠，請再試"))
                                    else AlertDialog.Builder(this@with).setTitle(s.say("Replace alignment?","取代對齊結果？"))
                                        .setMessage(s.say("Four manual points. Verify the overlay before tracing or exporting.","已手動配對四顆星。描繪或匯出前請先檢查對齊預覽。"))
                                        .setPositiveButton(local("Apply")){_,_->
                                            val values=FloatArray(9)
                                            transform.getValues(values)
                                            session.measurements[i]=doubleArrayOf(0.0,0.0,4.0,0.0,0.0,0.0)+DoubleArray(9){ values[it].toDouble() }
                                            finder.rebuild()
                                            alignment()
                                        }.setNegativeButton(local("Cancel"),null).show()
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
        AlertDialog.Builder(s).setTitle(s.local("Review")+" • "+s.local("Line score")).setItems(list.toTypedArray()){_,i->select(visible[i])}.show()
    }
    private fun editor(help:String,vararg fields:android.view.View)=ScrollView(s).apply {
        addView(LinearLayout(s).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(s.dp(20),0,s.dp(20),s.dp(12))
            addView(s.label().apply { text=s.explanation(help) })
            fields.forEach { addView(it,-1,-2) }
        })
    }
    fun bulk(){
        if(sky==null)return s.message("Analyze first")
        val t=s.number("Minimum %",90)
        AlertDialog.Builder(s).setTitle(s.local("Bulk ≥")).setView(editor("Bulk ≥",s.field("Minimum %",t))).setPositiveButton(s.local("Apply")){_,_->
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
        val panel=editor("Class / width",s.field("Classification",type),s.field("Opacity %",opacity),s.field("Radius px",radius))
        AlertDialog.Builder(s).setTitle(s.local("Class / width")).setView(panel).setPositiveButton(s.local("Apply")){_,_->
            edit { label=labels[type.selectedItemPosition];this.opacity=opacity.value(100,0,100)/100.0;this.radius=radius.value(6,1,80).toDouble() }
        }.show()
    }
    fun trace(){
        val session=sky ?: return s.message("Analyze first")
        val i=session.frames.indexOf(s.current)
        if((session.measurements[i]?.size ?: 0)<15)return s.message(s.say("Select a reliably aligned non-reference frame","請選擇已成功對齊的相片，底圖除外"))
        selected=null
        val f=s.current!!
        s.work {
            val b=s.reader.bitmap(f,session.edge)
            s.runOnUiThread {
                s.displayResult(b)
                details.text=s.say("Drag from start to end of the meteor","由流星起點拖至終點")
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
