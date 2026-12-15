package com.dan.timelapse

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.*

// IDs 0..3 also index presets saved by the first Astro build.
enum class OutputMode(val title:String, val video:Boolean, val sky:Boolean=false) {
    TRAILS("Star Trails",false), TRAIL_VIDEO("Star Trails Video",true),
    METEORS("Meteor Animation",true,true), TIMELAPSE("Timelapse",true),
    COMPOSITE("Meteor Composite",false,true)
}

class Workspace(private val s:Studio) {
    private val scroll=ScrollView(s).apply { isVerticalScrollBarEnabled=true; isScrollbarFadingEnabled=false }
    private val pages=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
    private val tabs=LinearLayout(s)
    private val actions=LinearLayout(s)
    private val progress=LinearLayout(s)
    private val sections=mutableListOf<LinearLayout>()
    private val preview=s.button("Preview"){ start(true) }
    val export=s.button("Export MP4"){ start(false) }
    private val mode get()=OutputMode.entries[s.movie.mode.selectedItemPosition]
    private val modeLabel=s.label().apply { text=s.local("Mode");setTextColor(0xff89dacd.toInt()) }
    private var first=true

    fun header(root:LinearLayout){
        val header=LinearLayout(s).apply {
            gravity=android.view.Gravity.CENTER_VERTICAL
            addView(modeLabel)
            addView(s.movie.mode,LinearLayout.LayoutParams(0,s.dp(48),1f))
        }
        root.addView(header)
    }

    fun section(title:String,content:()->Unit) {
        val id=sections.size
        val page=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
        sections.add(page)
        pages.addView(page)
        tabs.addView(s.button(title){ select(id) },LinearLayout.LayoutParams(0,-2,1f))
        s.panel=page
        content()
    }

    fun select(id:Int){
        sections.forEachIndexed { i,v ->
            v.visibility=if(i==id) View.VISIBLE else View.GONE
            tabs.getChildAt(i).alpha=if(i==id)1f else .65f
        }
        scroll.scrollTo(0,0)
    }

    fun mount(root:LinearLayout) {
        root.addView(tabs)
        scroll.addView(pages)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(s.status)
        fun LinearLayout.item(v:View){ addView(v,LinearLayout.LayoutParams(0,-2,1f)) }
        export.setBackgroundColor(0xff73dfc7.toInt())
        export.setTextColor(Color.BLACK)
        actions.item(preview); actions.item(export)
        progress.item(s.button("Pause / Resume"){}.apply {
            setOnClickListener { s.paused=!s.paused; text=s.local(if(s.paused)"Resume" else "Pause / Resume") }
        })
        progress.item(s.button("Cancel"){}.apply { setOnClickListener { s.cancelled=true } })
        root.addView(actions);root.addView(progress)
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
        export.text=s.local(if(m.video)"Export MP4" else "Export photo")
        s.movie.updateGroups(m)
        if(open)select(1)
    }

    fun busy(active:Boolean){
        actions.visibility=if(active)View.GONE else View.VISIBLE
        progress.visibility=if(active)View.VISIBLE else View.GONE
        (progress.getChildAt(0) as Button).text=s.local("Pause / Resume")
        s.movie.mode.isEnabled=!active
        s.seek.isEnabled=!active
    }

    private fun start(preview:Boolean) {
        if(s.active.isEmpty()){ select(0);s.message(s.local("Select JPEGs first"));return }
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
