package com.dan.timelapse

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.view.Gravity
import android.graphics.Typeface
import androidx.core.widget.doAfterTextChanged
import android.widget.*

// IDs 0..3 also index presets saved by the first Astro build.
enum class OutputMode(val title:String, val video:Boolean, val sky:Boolean=false) {
    TRAILS("Star Trails",false), TRAIL_VIDEO("Star Trails Video",true),
    METEORS("Meteor Animation",true,true), TIMELAPSE("Timelapse",true),
    COMPOSITE("Meteor Composite",false,true), FINDER("Meteor Finder",false,true)
}

class Workspace(private val s:Studio) {
    private val scroll=ScrollView(s).apply { isVerticalScrollBarEnabled=true; isScrollbarFadingEnabled=true }
    private val pages=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
    private val tabs=LinearLayout(s)
    private val filmstrip=LinearLayout(s).apply {
        setPadding(0,s.dp(4),0,s.dp(6))
        for(v in s.thumbnails){
            v.scaleType=ImageView.ScaleType.CENTER_CROP
            v.background=s.shape(Ink.surface,7)
            v.clipToOutline=true
            addView(v,LinearLayout.LayoutParams(0,s.dp(54),1f).apply {
                leftMargin=s.dp(2);rightMargin=s.dp(2)
            })
        }
    }
    private fun strip(){
        filmstrip.visibility=if(selectedTab==0 && s.frames.isNotEmpty() && !s.busy)View.VISIBLE else View.GONE
    }
    private val actions=LinearLayout(s)
    private val progress=LinearLayout(s)
    val sequenceTools=mutableListOf<View>()
    private val sections=mutableListOf<LinearLayout>()
    private var plan:Actions?=null
    val secondary=s.button("JPEG +"){ plan?.let { perform(it.secondary) } }
    val primary=s.button("Folder"){ plan?.let { perform(it.primary) } }
    private val mode get()=OutputMode.entries[s.movie.mode.selectedItemPosition]
    private val estimate=s.label().apply { gravity=Gravity.CENTER;setTextColor(Ink.muted) }
    private val bar=ProgressBar(s,null,android.R.attr.progressBarStyleHorizontal).apply {
        progressTintList=android.content.res.ColorStateList.valueOf(Ink.mint)
    }
    private var retained=0
    private val tabIcons=listOf(R.drawable.studio_frames,R.drawable.studio_settings,R.drawable.studio_presets)
    private var first=true

    private var selectedTab=0
    val viewingSky get()=mode.sky
    val guidingSky get()=selectedTab==1 && !s.busy &&
        ((mode.sky && (s.review.sky==null || s.review.adjusting)) ||
            mode==OutputMode.TRAILS || mode==OutputMode.TRAIL_VIDEO)
    fun showGuide(){
        val keys=mutableListOf(mode.title,listOf("Frames","Settings","Presets")[selectedTab])
        fun collect(v:View){
            if(v.visibility!=View.VISIBLE)return
            (v.tag as? String)?.let { keys.add(it) }
            if(v is android.view.ViewGroup && v !is Spinner){
                for(i in 0 until v.childCount)collect(v.getChildAt(i))
            }
        }
        collect(actions);collect(progress);collect(sections[selectedTab])
        s.guide(keys)
    }

    fun header(root:LinearLayout){
        val header=LinearLayout(s).apply {
            gravity=android.view.Gravity.CENTER_VERTICAL
            addView(s.label().apply {
                text="Astro"
                typeface=Typeface.DEFAULT_BOLD
                textSize=18f
                setTextColor(Ink.text)
                setCompoundDrawables(s.icon(R.drawable.studio_aperture,Ink.mint,26),null,null,null)
                compoundDrawablePadding=s.dp(8)
            })
            s.movie.mode.background=s.shape(Ink.page)
            s.movie.mode.contentDescription=s.local("Mode")
            addView(s.movie.mode,LinearLayout.LayoutParams(0,s.dp(48),1f).apply { leftMargin=s.dp(10) })
            addView(s.symbol(R.drawable.studio_help,"Control guide"){ showGuide() },s.dp(48),s.dp(48))
            setPadding(0,s.dp(2),0,s.dp(4))
        }
        root.addView(header)
    }

    val hint=s.label().apply {
        text=s.say("Pick a folder for a whole shoot, or select individual JPEGs. Your originals stay untouched.",
            "選擇資料夾匯入整輯相片，或逐張選取 JPEG。原相片會保持不變。")
        setPadding(s.dp(6),s.dp(12),s.dp(6),s.dp(14))
        setLineSpacing(s.dp(3).toFloat(),1f)
        textSize=15f
    }

    fun sequenceChanged(){
        strip()
        hint.visibility=if(s.frames.isEmpty())View.VISIBLE else View.GONE
        retained=s.frames.count { !it.excluded }
        sequenceTools.forEach { it.visibility=if(s.frames.isNotEmpty())View.VISIBLE else View.GONE }
        refresh()
    }

    fun refresh(){
        val m=mode
        val movie=s.movie
        val fps=movie.fps.selectedItem.toString().toIntOrNull() ?: 30
        val frames=plannedFrames(m,retained,movie.skip.value(1,1,1000),fps,
            movie.duration.value(10,1,600),movie.hold.value(2,0,60),movie.trails.selectedItemPosition)
        val output=movie.outputPanel
        val videoSummary="${movie.size.selectedItem}  ·  $fps fps  ·  ${movie.codec.selectedItem}"
        output.text=s.local("Video output")+"    "+videoSummary
        val selection="$retained "+s.local("selected")
        val session=s.review.sky
        val kept=s.finder.accepted
        val count=s.finder.visibleCount
        val next=actionsFor(m,s.frames.size,retained,session!=null,session?.ref?.excluded==true,
            kept,count,s.review.adjusting)
        if(plan!=next){
            plan=next
            fun bind(b:Button,action:Action,primary:Boolean){
                b.text=s.local(action.label)
                s.explain(b,action.label)
                if(primary){
                    s.decorate(b,action.icon,Ink.dark,Ink.mint)
                    b.typeface=Typeface.DEFAULT_BOLD
                }else s.decorate(b,action.icon)
            }
            bind(secondary,next.secondary,false)
            bind(primary,next.primary,true)
        }
        estimate.text=when {
            s.frames.isEmpty()->s.local("Import JPEGs to begin")
            next.primary==Action.BASE->s.say("Open the base photo and tap Restore","請查看底圖並按「還原」")
            retained==0->s.say("Restore a photo to continue","請還原相片以繼續")
            next.primary==Action.FRAMES->s.local("Select at least two JPEGs")
            m.sky && session==null->selection+" · "+s.say("Set the sky line before scanning","掃描前請調整天空分界")
            next.primary==Action.TRACE->s.say("No visible streaks · inspect an aligned photo","未見光跡 · 請查看已對齊的相片")
            next.primary==Action.FINDER->s.local("Keep a streak first")
            m==OutputMode.FINDER->{
                val left=s.finder.remaining
                s.say("$kept kept · $left left to review","已保留 $kept 條 · 尚餘 $left 條待檢閱")
            }
            !m.video->"$selection   ·   ${s.review.format.selectedItem}   ·   "+s.local("Full resolution")
            else->"$selection   ·   $fps fps   ·   %.2f s".format(frames.toDouble()/fps)
        }
    }

    fun progress(index:Int,total:Int){
        bar.isIndeterminate=false
        bar.max=maxOf(total,1);bar.progress=index
    }

    fun section(title:String,content:()->Unit) {
        val id=sections.size
        val page=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
        sections.add(page)
        pages.addView(page)
        tabs.addView(s.button(title){ select(id) }.apply { textSize=13f },
            LinearLayout.LayoutParams(0,-2,1f))
        s.panel=page
        content()
    }

    fun select(id:Int){
        selectedTab=id
        strip()
        s.image.invalidate()
        sections.forEachIndexed { i,v ->
            v.visibility=if(i==id) View.VISIBLE else View.GONE
            val tab=tabs.getChildAt(i) as Button
            tab.isSelected=i==id
            val tint=if(i==id)Ink.mint else Ink.muted
            s.decorate(tab,tabIcons[i],tint,Ink.page)
            val rule=android.graphics.drawable.ColorDrawable(if(i==id)Ink.mint else Ink.border)
            rule.setBounds(0,0,s.dp(76),s.dp(if(i==id)2 else 1))
            tab.setCompoundDrawables(s.icon(tabIcons[i],tint,17),null,null,rule)
            tab.compoundDrawablePadding=s.dp(4)
            tab.textSize=13f
        }
        scroll.scrollTo(0,0)
    }

    fun mount(root:LinearLayout) {
        root.addView(tabs)
        root.addView(filmstrip,-1,-2)
        scroll.setPadding(0,s.dp(4),0,0)
        scroll.isFillViewport=true
        scroll.addView(pages)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(estimate)
        root.addView(bar,-1,s.dp(6))
        s.status.apply {
            maxLines=2
            textSize=13f
            gravity=Gravity.CENTER
            visibility=View.GONE
            doAfterTextChanged {
                visibility=if(it.isNullOrBlank() || it.toString()==s.local("Done"))View.GONE else View.VISIBLE
            }
            setOnClickListener {
                AlertDialog.Builder(s).setMessage(text).setPositiveButton(android.R.string.ok,null).show()
            }
        }
        root.addView(s.status)
        fun LinearLayout.item(v:View){ addView(v,LinearLayout.LayoutParams(0,-2,1f)) }
        actions.item(secondary); actions.item(primary)
        progress.item(s.button("Pause / Resume"){}.apply {
            setOnClickListener { s.paused=!s.paused; ScanJob.pause(s,s.paused); text=s.local(if(s.paused)"Resume" else "Pause / Resume") }
        })
        progress.item(s.button("Cancel"){}.apply { setOnClickListener { s.explicitCancel=true;s.cancelled=true; ScanJob.cancel(s) } })
        listOf(actions,progress).forEach { strip->
            strip.setPadding(0,s.dp(5),0,0)
            (strip.getChildAt(0).layoutParams as LinearLayout.LayoutParams).rightMargin=s.dp(8)
            (strip.getChildAt(1).layoutParams as LinearLayout.LayoutParams).weight=1.3f
            root.addView(strip)
        }
        val listener=object:AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:AdapterView<*>){}
            override fun onItemSelected(parent:AdapterView<*>,view:View?,i:Int,id:Long){ s.movie.updateGroups(mode);refresh() }
        }
        listOf(s.movie.size,s.movie.codec,s.movie.fps,s.movie.trails,s.movie.kind,s.movie.meteor,s.review.format).forEach { it.onItemSelectedListener=listener }
        listOf(s.movie.skip,s.movie.hold,s.movie.duration).forEach { it.doAfterTextChanged { refresh() } }
        select(0)
        sequenceChanged()
        busy(false)
        updateMode(false)
        s.movie.mode.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:AdapterView<*>){}
            override fun onItemSelected(parent:AdapterView<*>,view:View?,i:Int,id:Long){
                updateMode(!first)
                first=false
            }
        }
    }

    fun updateMode(open:Boolean=true){
        val m=mode
        val finding=m==OutputMode.FINDER
        s.image.invalidate()
        if(finding)s.finder.describe(s.review.selected)
        s.movie.updateGroups(m)
        refresh()
        if(open)select(1)
    }

    fun busy(active:Boolean){
        strip()
        s.image.invalidate()
        estimate.visibility=if(active)View.GONE else View.VISIBLE
        bar.isIndeterminate=active
        bar.visibility=if(active)View.VISIBLE else View.GONE
        actions.visibility=if(active)View.GONE else View.VISIBLE
        progress.visibility=if(active)View.VISIBLE else View.GONE
        (progress.getChildAt(0) as Button).text=s.local(if(active && s.paused)"Resume" else "Pause / Resume")
        s.movie.mode.isEnabled=!active
        s.seek.isEnabled=!active
    }

    private fun perform(action:Action){
        when(action){
            Action.PHOTOS,Action.FOLDER -> s.pick(action==Action.FOLDER)
            Action.FRAMES -> select(0)
            Action.SETTINGS -> select(1)
            Action.SCAN,Action.RESCAN -> s.finder.scan()
            Action.MERGE -> s.finder.merge()
            Action.REVIEW -> { select(1);s.finder.photos() }
            Action.TRACE -> { select(1);s.finder.traceSource() }
            Action.BASE -> {
                val index=s.frames.indexOf(s.review.sky?.ref)
                select(0)
                if(index>=0)s.show(index)
            }
            Action.ANALYZE -> { select(1);s.review.analyze(false) }
            Action.FINDER -> {
                s.movie.mode.setSelection(OutputMode.FINDER.ordinal)
                updateMode()
                if(s.review.sky!=null)s.finder.ready()
            }
            Action.PREVIEW,Action.VIDEO,Action.PHOTO -> {
                val preview=action==Action.PREVIEW
                if(mode==OutputMode.COMPOSITE)s.review.render(!preview) else s.movie.launch(preview)
            }
        }
    }
}

fun Studio.showOutput(result:SavedMedia){
    val open=Intent(Intent.ACTION_VIEW).setDataAndType(result.uri,result.mime)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val share=Intent(Intent.ACTION_SEND).setType(result.mime)
        .putExtra(Intent.EXTRA_STREAM,result.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    AlertDialog.Builder(this).setTitle(local("Export complete"))
        .setMessage(result.path+"\n"+result.details)
        .setPositiveButton(local(if(result.mime=="video/mp4")"Play" else "Open")){_,_->
            try { startActivity(open) }catch(_:android.content.ActivityNotFoundException){ message(result.path) }
        }.setNeutralButton(local("Share")){_,_-> startActivity(Intent.createChooser(share,null)) }
        .setNegativeButton(android.R.string.ok,null).show()
}
