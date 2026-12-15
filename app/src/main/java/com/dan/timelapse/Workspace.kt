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
    private val scroll=ScrollView(s).apply { isVerticalScrollBarEnabled=true; isScrollbarFadingEnabled=false }
    private val pages=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
    private val tabs=LinearLayout(s)
    private val actions=LinearLayout(s)
    private val progress=LinearLayout(s)
    val sequenceTools=mutableListOf<View>()
    private val sections=mutableListOf<LinearLayout>()
    val preview=s.button("Preview"){ start(true) }
    val export=s.button("Export MP4"){ start(false) }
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
                textSize=20f
                setTextColor(Ink.text)
                setCompoundDrawables(s.icon(R.drawable.studio_aperture,Ink.mint,26),null,null,null)
                compoundDrawablePadding=s.dp(8)
            })
            s.movie.mode.contentDescription=s.local("Mode")
            addView(s.movie.mode,LinearLayout.LayoutParams(0,s.dp(48),1f).apply { leftMargin=s.dp(10) })
            addView(s.symbol(R.drawable.studio_help,"Control guide"){ showGuide() },s.dp(48),s.dp(48))
            setPadding(0,s.dp(5),0,s.dp(9))
        }
        root.addView(header)
    }

    val hint=s.label().apply {
        text=s.say("Tap ? for a guide. Hold a button to see what it does.","按「？」查看操作指南。長按按鈕可查看用途。")
        gravity=Gravity.CENTER
    }

    fun sequenceChanged(){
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
        val selection="$retained "+s.local("selected")
        estimate.text=when {
            s.frames.isEmpty()->s.local("Import JPEGs to begin")
            m==OutputMode.FINDER->"$selection   ·   ${s.finder.accepted} "+s.local("kept streaks")
            !m.video->"$selection   ·   ${s.review.format.selectedItem}   ·   "+s.local("Full resolution")
            else->"$selection   ·   $fps fps   ·   %.2f s".format(frames.toDouble()/fps)
        }
        export.alpha=if(m==OutputMode.FINDER && s.finder.accepted==0).55f else 1f
        preview.alpha=if(retained==0).55f else 1f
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
        s.image.invalidate()
        sections.forEachIndexed { i,v ->
            v.visibility=if(i==id) View.VISIBLE else View.GONE
            val tab=tabs.getChildAt(i) as Button
            tab.isSelected=i==id
            s.decorate(tab,tabIcons[i],if(i==id)Ink.mint else Ink.muted,if(i==id)0xff183734.toInt() else Ink.page)
            tab.textSize=13f
        }
        scroll.scrollTo(0,0)
    }

    fun mount(root:LinearLayout) {
        root.addView(tabs)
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
            doAfterTextChanged { visibility=if(it.isNullOrBlank())View.GONE else View.VISIBLE }
            setOnClickListener {
                AlertDialog.Builder(s).setMessage(text).setPositiveButton(android.R.string.ok,null).show()
            }
        }
        root.addView(s.status)
        fun LinearLayout.item(v:View){ addView(v,LinearLayout.LayoutParams(0,-2,1f)) }
        s.decorate(preview,R.drawable.studio_play)
        s.decorate(export,R.drawable.studio_save,Ink.dark,Ink.mint)
        export.typeface=Typeface.DEFAULT_BOLD
        actions.item(preview); actions.item(export)
        progress.item(s.button("Pause / Resume"){}.apply {
            setOnClickListener { s.paused=!s.paused; text=s.local(if(s.paused)"Resume" else "Pause / Resume") }
        })
        progress.item(s.button("Cancel"){}.apply { setOnClickListener { s.cancelled=true } })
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
        listOf(s.movie.fps,s.movie.trails,s.movie.kind,s.movie.meteor,s.review.format).forEach { it.onItemSelectedListener=listener }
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
        preview.text=s.local(if(finding)"Scan" else "Preview")
        export.text=s.local(if(finding)"Choose merge" else if(m.video)"Export MP4" else "Export photo")
        s.explain(preview,if(finding)"Scan" else "Preview")
        s.explain(export,if(finding)"Choose merge" else if(m.video)"Export MP4" else "Export photo")
        s.image.invalidate()
        s.decorate(preview,if(finding)R.drawable.studio_star else R.drawable.studio_play)
        s.decorate(export,if(finding)R.drawable.studio_right else R.drawable.studio_save,Ink.dark,Ink.mint)
        export.typeface=Typeface.DEFAULT_BOLD
        if(finding)s.finder.describe(s.review.selected)
        s.movie.updateGroups(m)
        refresh()
        if(open)select(1)
    }

    fun busy(active:Boolean){
        s.image.invalidate()
        estimate.visibility=if(active)View.GONE else View.VISIBLE
        bar.isIndeterminate=active
        bar.visibility=if(active)View.VISIBLE else View.GONE
        actions.visibility=if(active)View.GONE else View.VISIBLE
        progress.visibility=if(active)View.VISIBLE else View.GONE
        (progress.getChildAt(0) as Button).text=s.local("Pause / Resume")
        s.movie.mode.isEnabled=!active
        s.seek.isEnabled=!active
    }

    private fun start(preview:Boolean) {
        if(s.active.isEmpty()){ select(0);s.message(s.local("Select JPEGs first"));return }
        if(mode==OutputMode.FINDER){ if(preview)s.finder.scan() else s.finder.merge();return }
        if(mode.sky && s.review.sky==null){
            select(1);s.message(s.local("Analyze first"));return
        }
        if(mode==OutputMode.COMPOSITE)s.review.render(!preview) else s.movie.launch(preview)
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
