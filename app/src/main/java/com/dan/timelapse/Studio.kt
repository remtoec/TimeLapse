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
    val movie by lazy { MovieControls(this) }
    val review by lazy { Review(this) }
    val workspace by lazy { Workspace(this) }
    var output:SavedMedia?=null
    val publisher by lazy { Export(contentResolver,{ check(!cancelled){ "Cancelled" } }){ output=it } }
    fun message(text:String){ status.text=text }
    fun number(title:String,n:Int)=EditText(this).apply {
        hint=title;contentDescription=title;inputType=2;setText(n.toString());textSize=15f
    }
    val reader by lazy { SequenceReader(contentResolver) }
    val pool=Executors.newSingleThreadExecutor()
    val previews=ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,ArrayBlockingQueue(1),ThreadPoolExecutor.DiscardOldestPolicy())
    val project by lazy { File(filesDir,"sequence.json") }
    var frames=listOf<Frame>()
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
    lateinit var reverse:CheckBox
    lateinit var profile:Spinner
    lateinit var cool:CheckBox
    var performance=1
    var autoPause=true
    var busy=false
    @Volatile var cancelled=false
    @Volatile var paused=false
    var start=0L
    val power by lazy { getSystemService(PowerManager::class.java) }
    fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    fun row(vararg views:View){
        panel.addView(LinearLayout(this).apply {
            views.forEach { addView(it,LinearLayout.LayoutParams(0,-2,1f)) }
        })
    }
    fun button(name:String, action:()->Unit)=Button(this).apply {
        text=local(name);isAllCaps=false;textSize=14f
        setOnClickListener { if(!busy) action() }
    }
    fun choices(vararg items:String)=Spinner(this).apply {
        adapter=ArrayAdapter(this@Studio,android.R.layout.simple_spinner_dropdown_item,items.map { local(it) })
    }
    fun label()=TextView(this).apply { textSize=15f;setPadding(dp(6),dp(5),0,dp(5)) }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        System.loadLibrary("opencv_java4")
        System.loadLibrary("timelapse")
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(0xff10151c.toInt())
            setOnApplyWindowInsetsListener { v,i ->
                v.setPadding(dp(8),i.systemWindowInsetTop,dp(8),i.systemWindowInsetBottom);i
            }
        }
        workspace.header(root)
        image=TouchImageView(this)
        root.addView(image,LinearLayout.LayoutParams(-1,0,1f))
        info=label().apply { text=local("TimeLapse   /   JPEG • Offline") }
        root.addView(info)
        seek=SeekBar(this)
        root.addView(seek,-1,dp(40))
        seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(s:SeekBar){}
            override fun onStopTrackingTouch(s:SeekBar){}
            override fun onProgressChanged(s:SeekBar,i:Int,user:Boolean){ if(user && !busy)show(i) }
        })
        workspace.section("Frames"){
            row(*thumbnails.toTypedArray())
            thumbnails.forEach { it.layoutParams.height=dp(56) }
            row(button("Folder"){ pick(true) },button("JPEG +"){ pick(false) },button("Classic editor"){
                startActivity(Intent(this,MainActivity::class.java))
            })
            sort=choices("EXIF","Filename","Modified")
            reverse=CheckBox(this).apply { text=local("Reverse") }
            row(sort,reverse,button("Sort"){ frames=frames.ordered(sort.selectedItemPosition,reverse.isChecked);mark=0;show(0) })
            row(button("‹"){ show(index-1) },button("Exclude ±"){ current?.let { it.excluded=!it.excluded;show(index) } },button("›"){ show(index+1) })
            row(button("Mark start"){ mark=index;status.text="Start #${mark+1}" },
                button("Exclude range"){ range(true) },button("Restore range"){ range(false) })
            row(button("Save project"){ save() },button("Reopen"){ open() },button("Inspect"){ show(index,Int.MAX_VALUE) })
            summary=label()
            panel.addView(summary)
        }
        workspace.section("Settings"){ movie.controls() }
        workspace.section("Presets"){
            profile=choices("Battery saver","Balanced","Maximum performance","Maximum quality")
            profile.setSelection(1)
            cool=CheckBox(this).apply { text=local("Pause if hot");isChecked=true }
            row(profile,cool)
            presets(movie)
            night(root)
            row(button("Benchmark JPEG → Downloads JSON"){ benchmark() })
        }
        status=label().apply { setTextColor(0xff8bdaca.toInt()) }
        workspace.mount(root)
        setContentView(root)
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
        val list=data.clipData?.let { c->List(c.itemCount){ c.getItemAt(it).uri } } ?: listOfNotNull(data.data)
        val order=sort.selectedItemPosition
        val rev=reverse.isChecked
        work(true,local("Imported • choose a mode or export")) {
            val scanned=reader.scan(list,code==1,::progress).ordered(order,rev)
            require(scanned.isNotEmpty()){ "No readable JPEG" }
            runOnUiThread { review.reset(null);frames=scanned;mark=0;show(0) }
        }
    }
    fun range(value:Boolean){
        if(frames.isEmpty())return
        for(i in minOf(mark,index)..maxOf(mark,index)) frames[i].excluded=value
        show(index)
    }
    fun show(i:Int,edge:Int=2048){
        if(frames.isEmpty())return
        image.setOnTouchListener(null)
        index=i.coerceIn(frames.indices)
        val f=current!!
        review.sky?.let {
            if(review.selected?.frame!=it.frames.indexOf(f))review.selected=null
            if(review.selected==null)review.details.text=it.describe(it.frames.indexOf(f))+" • ${it.candidates.size} candidates"
        }
        seek.max=frames.lastIndex;seek.progress=index
        info.text="${index+1}/${frames.size}  ${if(f.excluded)"×" else "✓"} ${f.name}   ${f.width} × ${f.height}   •   ${active.size} selected"
        val selected=active
        val times=selected.map { it.time }.filter { it>0 }.sorted()
        val span=(times.lastOrNull() ?: 0)-(times.firstOrNull() ?: 0)
        val interval=times.zipWithNext { a,b -> b-a }.sorted().let { it.getOrNull(it.size/2) }
        summary.text="${selected.firstOrNull()?.name} → ${selected.lastOrNull()?.name}   •   ${span/1000}s   Δ ${interval ?: "?"} ms"
        val around=thumbnails.indices.map { frames.getOrNull(index+it-2) }
        thumbnails.forEachIndexed { j,v ->
            v.setImageBitmap(null)
            v.alpha=if(around[j]?.excluded==true)0.25f else if(j==2)1f else 0.65f
            v.setOnClickListener { if(!busy && around[j]!=null)show(index+j-2) }
        }
        previews.execute {
            try {
                val b=review.overlay(f,reader.bitmap(f,edge))
                runOnUiThread { if(current===f && !isDestroyed) image.setBitmap(b) else b.recycle() }
                around.forEachIndexed { j,item ->
                    if(current===f && item!=null){
                        val thumb=runCatching { reader.bitmap(item,256) }.getOrNull()
                        runOnUiThread { if(current===f)thumbnails[j].setImageBitmap(thumb) }
                    }
                }
            }catch(e:Throwable){ runOnUiThread { if(current===f){status.text=e.message;image.setBitmap(null)} } }
        }
    }
    fun work(foreground:Boolean=false,success:String="Done", task:()->Unit){
        if(busy)return
        if(foreground){
            try {
                ProcessingService.cancel={ cancelled=true }
                startForegroundService(Intent(this,ProcessingService::class.java))
            } catch(e:Exception){ ProcessingService.cancel=null;status.text=e.message;return }
        }
        performance=profile.selectedItemPosition
        autoPause=cool.isChecked
        output=null;workspace.busy(true)
        busy=true;cancelled=false;paused=false;start=SystemClock.elapsedRealtime()
        status.text=local("Working…")
        pool.execute {
            val failure=try { task(); null }catch(e:Throwable){ e }
            runOnUiThread {
                if(foreground){ stopService(Intent(this,ProcessingService::class.java));ProcessingService.cancel=null }
                busy=false;workspace.busy(false);seek.progress=index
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
    fun progress(i:Int,n:Int){
        while((paused || (autoPause && power.currentThermalStatus>=PowerManager.THERMAL_STATUS_SEVERE)) && !cancelled){
            runOnUiThread { status.text="Paused   •   Thermal ${power.currentThermalStatus}" }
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
        val message="$i / $n   ~${eta}s   •   ${filesDir.usableSpace/1048576} MB   •   Thermal ${power.currentThermalStatus}"
        runOnUiThread { status.text=message }
    }
    fun save()=work {
        val temp=File(filesDir,"sequence.tmp")
        temp.writeText(JSONObject().put("sequence",JSONArray(frames.map { it.json() })).put("sky",review.sky?.json()).toString())
        check(temp.renameTo(project))
    }
    fun open()=work {
        val data=JSONObject(project.readText())
        val a=data.getJSONArray("sequence")
        val restored=List(a.length()){ Frame(a.getJSONArray(it)) }
        val sky=data.optJSONObject("sky")?.let { Sky.restore(it,restored) }
        runOnUiThread { review.reset(sky);frames=restored;mark=0;show(0) }
    }
    override fun onDestroy(){
        cancelled=true;pool.shutdown();previews.shutdownNow();super.onDestroy()
    }
}
