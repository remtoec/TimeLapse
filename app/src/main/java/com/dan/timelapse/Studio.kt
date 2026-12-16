package com.dan.timelapse

import android.app.*
import android.os.*
import android.graphics.*
import android.view.*
import android.widget.*
import android.content.Intent
import org.json.*
import java.io.File
import java.util.concurrent.*

class Studio:Activity() {
    lateinit var layout:StudioLayout
    lateinit var inclusion:Button
    lateinit var resumeScan:Button
    internal val videoRestart by lazy { VideoRestart(this) }
    @Volatile internal var explicitCancel=false
    val compositions by lazy { Compositions(this) }
    val movie by lazy { MovieControls(this) }
    val finder by lazy { MeteorFinder(this) }
    val review by lazy { Review(this) }
    val workspace by lazy { Workspace(this) }
    var output:SavedMedia?=null
    val publisher by lazy { Export(contentResolver,{ check(!cancelled){ "Cancelled" } }){ output=it } }
    fun message(text:String){ status.text=local(text) }
    fun number(title:String,n:Int)=EditText(this).apply {
        hint=local(title);contentDescription=hint;inputType=2;setText(n.toString());textSize=15f
        setTextColor(Ink.text);setPadding(dp(12),0,dp(12),0)
        minimumHeight=dp(48);setSelectAllOnFocus(true)
        background=shape(Ink.surface)
        setOnFocusChangeListener { v,on-> v.background=shape(Ink.surface,12,if(on)Ink.mint else null) }
    }
    val reader by lazy { SequenceReader(contentResolver,cacheDir) }
    val pool=Executors.newSingleThreadExecutor()
    internal val timeline=Timeline()
    private val previews=ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,ArrayBlockingQueue(1),ThreadPoolExecutor.DiscardOldestPolicy())
    private val transfer by lazy { ProjectTransfer(this) }
    val project by lazy { File(filesDir,"sequence.json") }
    private var selectionChanged=true
    var frames=listOf<Frame>()
        set(value){ field=value;selectionChanged=true }
    private var sourcePreview=java.lang.ref.WeakReference<Bitmap>(null)
    var index=0
    var mark=0
    val current get()=frames.getOrNull(index)
    val active get()=frames.filterNot { it.excluded }
    lateinit var panel:LinearLayout
    val thumbnails by lazy { List(5){ ImageView(this) } }
    lateinit var summary:TextView
    lateinit var info:TextView
    lateinit var status:TextView
    lateinit var seek:SeekBar
    lateinit var image:TouchImageView
    lateinit var sort:Spinner
    lateinit var reverse:Switch
    lateinit var profile:Spinner
    lateinit var cool:Switch
    var performance=1
    var autoPause=true
    var busy=false
    @Volatile var cancelled=false
    @Volatile var paused=false
    var start=0L
    private fun thermalLabel()=when(power.currentThermalStatus){
        PowerManager.THERMAL_STATUS_NONE -> say("Normal","溫度正常")
        PowerManager.THERMAL_STATUS_LIGHT -> say("Warm","稍熱")
        PowerManager.THERMAL_STATUS_MODERATE -> say("Hot","偏熱")
        else -> say("Very hot","過熱")
    }
    val power by lazy { getSystemService(PowerManager::class.java) }
    fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    fun row(vararg views:View){
        val gap=dp(4)
        panel.addView(LinearLayout(this).apply {
            gravity=Gravity.CENTER_VERTICAL
            setPadding(0,gap,0,gap)
            views.forEachIndexed { i,v->
                if(v is CheckBox){
                    v.textSize=14f;v.minimumHeight=dp(48);v.setTextColor(Ink.text)
                    v.buttonTintList=android.content.res.ColorStateList(
                        arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(Ink.mint,Ink.muted))
                }
                addView(v,LinearLayout.LayoutParams(0,-2,1f).apply {
                    if(i>0)leftMargin=gap
                    if(i<views.lastIndex)rightMargin=gap
                })
            }
        })
    }
    fun button(name:String, action:()->Unit)=Button(this).apply {
        text=local(name);decorate(this)
        explain(this,name)
        setOnClickListener { if(!busy) action() }
    }
    fun choices(vararg items:String)=dropdown(items)
    fun label()=TextView(this).apply {
        textSize=13f;setTextColor(Ink.muted);setPadding(0,dp(5),0,dp(5))
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        System.loadLibrary("opencv_java4")
        System.loadLibrary("timelapse")
        if(Build.VERSION.SDK_INT>=30)window.setDecorFitsSystemWindows(false)
        layout=StudioLayout(this)
        image=object:TouchImageView(this@Studio){
            private val editor=SkyEditor(this@Studio)
            override fun onDraw(canvas:Canvas){
                if(getBitmap()==null){ canvas.drawColor(Color.BLACK);return }
                super.onDraw(canvas)
                val bitmap=getBitmap() ?: return
                if(workspace.guidingSky)editor.draw(canvas,viewRect)
                else if(workspace.viewingSky && sourcePreview.get()===bitmap){
                    review.sky?.let { editor.draw(canvas,viewRect,SkyLine(it.horizon,it.tilt)) }
                }
            }
            override fun onTouchEvent(event:MotionEvent):Boolean {
                if(getBitmap()!=null && workspace.guidingSky && editor.drag(event,viewRect))return true
                return super.onTouchEvent(event)
            }
        }
        info=label()
        seek=SeekBar(this)
        layout.compose()
        seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(s:SeekBar){}
            override fun onStopTrackingTouch(s:SeekBar){}
            override fun onProgressChanged(s:SeekBar,i:Int,user:Boolean){ if(user && !busy)show(i) }
        })
        workspace.section("Frames"){
            panel.addView(workspace.hint)
            val sequenceStart=panel.childCount
            inclusion=button("Exclude"){ current?.let { it.excluded=!it.excluded;selectionChanged=true;show(index) } }
            row(inclusion,button("Inspect"){ show(index,Int.MAX_VALUE) }.also { decorate(it,R.drawable.studio_expand) })
            compositions.controls()
            disclosure("Sequence order",R.drawable.studio_clock){
                sort=choices("EXIF","Filename","Modified")
                reverse=toggle("Reverse")
                row(sort,button("Sort"){ compositions.sort() })
                row(reverse)
            }
            disclosure("Range",R.drawable.studio_frames){
                row(button("Mark start"){ mark=index;status.text=local("Mark start")+" #${mark+1}" },
                    button("Exclude range"){ range(true) },button("Restore range"){ range(false) })
            }
            disclosure("Source photos",R.drawable.studio_photo){
                summary=label()
                panel.addView(summary)
                row(button("Folder"){ pick(true) },button("JPEG +"){ pick(false) })
                row(destination("Check files",R.drawable.studio_check){ checkFiles() })
            }
            for(i in sequenceStart until panel.childCount)workspace.sequenceTools.add(panel.getChildAt(i))
            resumeScan=button("Resume scan"){ resumeDialog() }
            row(resumeScan)
            (resumeScan.parent as View).visibility=if(journal.pending)View.VISIBLE else View.GONE
            compositions.recoveryControls()
            videoRestart.controls()
            val saveButton=button("Save project"){ save() }.also { decorate(it,R.drawable.studio_save) }
            workspace.sequenceTools.add(saveButton)
            row(saveButton,destination("Reopen",R.drawable.studio_folder){ open() })
            row(destination("Last scan",R.drawable.studio_clock){ scanDialog() })
            disclosure("Project tools",R.drawable.studio_presets){
                val backup=button("Back up project"){ transfer.export() }
                workspace.sequenceTools.add(backup)
                row(backup,button("Restore backup"){ transfer.pick() })
                row(destination("Temporary files",R.drawable.studio_frames){ cleanupDialog() })
                row(destination("Classic editor",R.drawable.studio_film){ startActivity(Intent(this,MainActivity::class.java)) })
            }
        }
        workspace.section("Settings"){ movie.controls() }
        workspace.section("Presets"){
            profile=choices("Battery saver","Balanced","Maximum performance","Maximum quality")
            profile.setSelection(1)
            cool=toggle("Pause if hot",true)
            heading("Saved recipes")
            presets(movie)
            night(layout)
            disclosure("Performance",R.drawable.studio_settings){
                row(field("Performance",profile))
                row(cool)
                row(button("Benchmark JPEG → Downloads JSON"){ benchmark() })
            }
        }
        status=label().apply { setTextColor(0xff8bdaca.toInt()) }
        workspace.mount(layout.editor)
        setContentView(layout)
        ScanJob.attach(this)
    }
    var pendingTree=false
    var asked=false
    override fun onRequestPermissionsResult(code:Int,p:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(code,p,grants)
        if(code==42){ asked=true;pick(pendingTree) }
    }
    fun pick(tree:Boolean){
        if(!asked && Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),42).also { pendingTree=tree;return }
        startActivityForResult(Intent(if(tree)Intent.ACTION_OPEN_DOCUMENT_TREE else Intent.ACTION_OPEN_DOCUMENT).apply {
            if(!tree){ type="image/jpeg";putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);addCategory(Intent.CATEGORY_OPENABLE) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        },if(tree)1 else 2)
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(result!=RESULT_OK || data==null)return
        if(transfer.handle(code,data))return
        if(code!=1 && code!=2)return
        val list=data.clipData?.let { c->List(c.itemCount){ c.getItemAt(it).uri } } ?: listOfNotNull(data.data)
        val order=sort.selectedItemPosition
        val rev=reverse.isChecked
        work(true,local("Imported • choose a mode or export")) {
            val skipped=mutableListOf<String>()
            val scanned=reader.scan(list,code==1,::progress){ skipped.add(it) }.ordered(order,rev)
            check(!cancelled)
            require(scanned.isNotEmpty()){ say("No readable JPEG","沒有可讀取的 JPEG")+" · "+skipped.take(3).joinToString() }
            runOnUiThread {
                if(isDestroyed || isFinishing || cancelled)return@runOnUiThread
                compositions.replace(scanned)
                if(skipped.isNotEmpty()){
                    AlertDialog.Builder(this).setTitle(say("${scanned.size} imported · ${skipped.size} skipped",
                        "已匯入 ${scanned.size} 張 · 已略過 ${skipped.size} 張"))
                        .setMessage(say("These files could not be read as JPEGs. Check storage and permissions.",
                            "以下檔案無法以 JPEG 讀取，請檢查儲存裝置及權限。")+"\n\n"+skipped.take(20).joinToString("\n")+
                            if(skipped.size>20)"\n… +${skipped.size-20}" else "")
                        .setPositiveButton(android.R.string.ok,null).show()
                }
            }
        }
    }
    internal fun excludeChecked(remove:List<Frame>){
        remove.forEach { it.excluded=true }
        selectionChanged=true
        show(index)
    }
    fun range(value:Boolean){
        if(frames.isEmpty())return
        for(i in minOf(mark,index)..maxOf(mark,index)) frames[i].excluded=value
        selectionChanged=true
        show(index)
    }
    fun displayResult(bitmap:Bitmap){
        timeline.next()
        image.setBitmap(bitmap)
    }
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)timeline.trim()
    }
    fun show(i:Int,edge:Int=2048){
        if(frames.isEmpty())return
        image.setOnTouchListener(null)
        index=i.coerceIn(frames.indices)
        val f=current!!
        val ticket=timeline.next()
        // Never leave a previous exposure under the new filename.
        image.setBitmap(timeline.thumbnail(f))
        review.sky?.let {
            if(review.selected?.frame!=it.frames.indexOf(f))review.selected=null
            if(review.selected==null)review.details.text=it.describe(it.frames.indexOf(f),chinese)+" • "+streakCount(it.candidates.size)
        }
        if(finder.enabled)finder.describe(review.selected)
        seek.max=frames.lastIndex;seek.progress=index
        layout.update()
        info.text="${f.name}    ·    ${f.width} × ${f.height}"
        explain(inclusion,if(f.excluded)"Restore" else "Exclude")
        inclusion.text=local(if(f.excluded)"Restore" else "Exclude")
        decorate(inclusion,if(f.excluded)R.drawable.studio_check else R.drawable.studio_cross,
            if(f.excluded)Ink.mint else Ink.rose)
        if(selectionChanged){
            selectionChanged=false
            finder.rebuild()
            workspace.sequenceChanged()
            val selected=active
            val times=selected.map { it.time }.filter { it>0 }.sorted()
            val span=(times.lastOrNull() ?: 0)-(times.firstOrNull() ?: 0)
            val interval=times.zipWithNext { a,b -> b-a }.sorted().let { it.getOrNull(it.size/2) }
            summary.text=if(selected.isEmpty())"" else "${selected.first().name} → ${selected.lastOrNull()?.name}   •   ${span/1000}s   Δ ${interval ?: "?"} ms"
        }
        val first=(index-2).coerceIn(0,maxOf(0,frames.size-thumbnails.size))
        val around=thumbnails.indices.map { frames.getOrNull(first+it) }
        thumbnails.forEachIndexed { j,v ->
            v.setImageBitmap(around[j]?.let { timeline.thumbnail(it) })
            val selectedFrame=first+j==index
            v.alpha=if(selectedFrame)1f else if(around[j]?.excluded==true).28f else .78f
            v.foreground=if(selectedFrame)shape(Color.TRANSPARENT,9).apply {
                setStroke(dp(2),if(f.excluded)Ink.rose else Ink.mint)
            } else null
            v.contentDescription=around[j]?.name
            v.isSelected=selectedFrame
            v.setOnClickListener { if(!busy && around[j]!=null)show(first+j) }
        }
        previews.execute {
            if(!timeline.owns(ticket))return@execute
            try {
                val decoded=reader.bitmap(f,edge)
                if(!timeline.owns(ticket)){ decoded.recycle();return@execute }
                val b=review.overlay(f,decoded)
                runOnUiThread {
                    if(timeline.owns(ticket) && !isDestroyed){
                        sourcePreview=java.lang.ref.WeakReference(b)
                        image.setBitmap(b)
                    } else b.recycle()
                }
            }catch(e:Exception){
                runOnUiThread {
                    if(timeline.owns(ticket) && !isDestroyed){ status.text=e.message;image.setBitmap(null) }
                }
            }
            around.forEachIndexed { j,item ->
                if(!timeline.owns(ticket))return@execute
                if(item==null || timeline.thumbnail(item)!=null)return@forEachIndexed
                val thumb=try { reader.bitmap(item,256) }catch(_:Exception){ return@forEachIndexed }
                timeline.remember(ticket,item,thumb)
                runOnUiThread {
                    if(timeline.owns(ticket) && !isDestroyed)thumbnails[j].setImageBitmap(thumb)
                }
            }
        }
    }
    fun work(foreground:Boolean=false,success:String="Done", task:()->Unit){
        if(busy)return
        val ticket=if(foreground)try {
            ProcessingService.begin(this){ cancelled=true }
        }catch(e:Exception){ status.text=e.message;return } else null
        performance=profile.selectedItemPosition
        autoPause=cool.isChecked
        output=null;workspace.busy(true)
        explicitCancel=false;busy=true;cancelled=false;paused=false;start=SystemClock.elapsedRealtime()
        status.text=local("Working…")
        pool.execute {
            val failure=try { task(); null }catch(e:Throwable){ e }
            runOnUiThread {
                if(ticket!=null)ProcessingService.end(this,ticket)
                if(isDestroyed)return@runOnUiThread
                busy=false;workspace.busy(false);seek.progress=index
                compositions.refreshRecovery()
                videoRestart.refresh()
                (resumeScan.parent as View).visibility=if(journal.pending)View.VISIBLE else View.GONE
                val saved=output
                if(failure!=null){
                    status.text=if(cancelled)local("Cancelled") else local("Failed")+" • "+(failure.message ?: failure.javaClass.simpleName)
                }else if(saved!=null){
                    status.text=saved.path
                    if(!isFinishing && !isDestroyed)showOutput(saved)
                }else status.text=local(success)
            }
        }
    }
    fun progress(i:Int,n:Int)=reportProgress(i,n,"")
    fun reportProgress(i:Int,n:Int,phase:String){
        while((paused || (autoPause && power.currentThermalStatus>=PowerManager.THERMAL_STATUS_SEVERE)) && !cancelled){
            runOnUiThread { status.text=say("Paused","已暫停")+" • "+thermalLabel() }
            Thread.sleep(500)
        }
        val memory=ActivityManager.MemoryInfo()
        getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        check(!memory.lowMemory){ "Low memory • retry after closing other apps" }
        val maxThreads=if(power.currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE)1
            else listOf(1,3,6,4)[performance]
        org.opencv.core.Core.setNumThreads(minOf(maxThreads,Runtime.getRuntime().availableProcessors()))
        check(!cancelled){ "Cancelled" }
        val eta=if(i>0)(SystemClock.elapsedRealtime()-start)*(n-i)/i/1000 else 0
        val message="$phase$i / $n   ~${eta}s   •   ${filesDir.usableSpace/1048576} MB "+say("free","可用")+" • "+thermalLabel()
        runOnUiThread { status.text=message;workspace.progress(i,n) }
    }
    fun save(){
        val options=projectOptions()
        work {
            require(frames.isNotEmpty()){ local("Select JPEGs first") }
            WorkingFiles.write(project,compositions.project().put("options",options))
        }
    }
    fun open(file:File=project)=work {
        check(file.isFile){ say("No saved project yet.","尚未儲存專案。") }
        compositions.restore(JSONObject(file.readText()))
    }
    override fun onDestroy(){
        ScanJob.detach(this)
        timeline.reset()
        cancelled=true;pool.shutdown();previews.shutdownNow();super.onDestroy()
    }
}
