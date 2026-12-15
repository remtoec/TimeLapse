package com.dan.timelapse

import android.graphics.*
import android.view.*
import android.widget.*
import android.text.TextUtils
import android.os.Build

/** The same controls survive resize and rotation, including an active export. */
class StudioLayout(private val s:Studio):LinearLayout(s){
    val viewer=LinearLayout(s).apply { orientation=VERTICAL }
    val editor=LinearLayout(s).apply { orientation=VERTICAL }
    private val stage=FrameLayout(s)
    private val empty=FrameLayout(s)
    private val scrub=LinearLayout(s)
    private val metadata=LinearLayout(s)
    private val count=s.label()
    private val expand=s.symbol(R.drawable.studio_expand,"Expand preview"){ focus(!expanded) }
    private var expanded=false
    private var keyboard=false
    private var wide=false
    private var imported=false
    private var compact=false
    private fun focus(value:Boolean){
        expanded=value
        expand.setImageDrawable(s.icon(if(value)R.drawable.studio_collapse else R.drawable.studio_expand,Ink.text))
        expand.contentDescription=s.local(if(value)"Restore controls" else "Expand preview")
        arrange()
    }
    fun restore(){ if(expanded)focus(false) }

    init {
        orientation=VERTICAL
        setBackgroundColor(Ink.page)
        setOnApplyWindowInsetsListener { v,i ->
            val edges=if(Build.VERSION.SDK_INT>=30)i.getInsets(WindowInsets.Type.systemBars() or
                WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()) else i.systemWindowInsets
            keyboard=Build.VERSION.SDK_INT>=30 && i.isVisible(WindowInsets.Type.ime())
            v.setPadding(edges.left+s.dp(14),edges.top,edges.right+s.dp(14),edges.bottom+s.dp(8))
            arrange()
            i
        }
        addView(viewer,LayoutParams(-1,0,1f))
        addView(editor,LayoutParams(-1,0,1f))
    }

    fun compose(){
        with(s){
            workspace.header(viewer)
            stage.background=shape(Color.BLACK,16)
            stage.clipToOutline=true
            stage.addView(image,FrameLayout.LayoutParams(-1,-1))
            empty.addView(EmptySky(s),FrameLayout.LayoutParams(-1,-1))
            empty.addView(label().apply {
                text=local("Choose a sequence")
                gravity=Gravity.CENTER
                setTextColor(Ink.text)
                textSize=19f
                typeface=Typeface.DEFAULT_BOLD
            },FrameLayout.LayoutParams(-1,-2,Gravity.CENTER))
            stage.addView(empty,FrameLayout.LayoutParams(-1,-1))
            expand.background=shape(0x99101925.toInt(),24)
            stage.addView(expand,FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP or Gravity.END).apply {
                topMargin=dp(8);rightMargin=dp(8)
            })
            viewer.addView(stage,LayoutParams(-1,0,1f))
            info.apply {
                setTextColor(Ink.text)
                setSingleLine()
                ellipsize=TextUtils.TruncateAt.MIDDLE
                setPadding(0,dp(7),0,0)
            }
            count.apply {
                setPadding(dp(8),dp(7),0,0)
                setTextColor(Ink.mint)
                typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            }
            metadata.addView(info,LayoutParams(0,-2,1f))
            metadata.addView(count)
            viewer.addView(metadata)
            scrub.gravity=Gravity.CENTER_VERTICAL
            scrub.addView(symbol(R.drawable.studio_left,"Previous frame"){ if(!busy)show(index-1) },dp(48),dp(48))
            seek.progressTintList=android.content.res.ColorStateList.valueOf(Ink.mint)
            seek.thumbTintList=seek.progressTintList
            seek.contentDescription=local("Frames")
            scrub.addView(seek,LayoutParams(0,dp(48),1f))
            scrub.addView(symbol(R.drawable.studio_right,"Next frame"){ if(!busy)show(index+1) },dp(48),dp(48))
            viewer.addView(scrub)
        }
        arrange()
    }

    fun update(){
        if(!imported){ imported=true;arrange() }
        count.text="${s.index+1} / ${s.frames.size}"
        count.setTextColor(if(s.current?.excluded==true)Ink.rose else Ink.mint)
    }

    private fun arrange(){
        if(viewer.childCount==0)return
        editor.visibility=if(expanded)GONE else VISIBLE
        viewer.visibility=if(!expanded && (compact || keyboard && !wide))GONE else VISIBLE
        viewer.getChildAt(0).visibility=if(expanded)GONE else VISIBLE
        metadata.visibility=if(imported && !expanded)VISIBLE else GONE
        scrub.visibility=metadata.visibility
        empty.visibility=if(imported)GONE else VISIBLE
        expand.visibility=if(imported)VISIBLE else GONE
        (viewer.layoutParams as LayoutParams).apply {
            width=if(wide)0 else -1; height=if(wide)-1 else 0
            weight=if(!imported && !wide).78f else 1.16f
            rightMargin=if(wide && !expanded)s.dp(18) else 0
        }
        (editor.layoutParams as LayoutParams).apply {
            width=if(wide)0 else -1; height=if(wide)-1 else 0
            topMargin=if(wide || !imported)s.dp(8) else 0
        }
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){
        val w=MeasureSpec.getSize(widthMeasureSpec)
        val h=MeasureSpec.getSize(heightMeasureSpec)
        val split=w>=s.dp(600) && w>h
        val small=!split && h-paddingTop-paddingBottom<s.dp(390)
        if(split!=wide || small!=compact){
            wide=split; compact=small
            orientation=if(wide)HORIZONTAL else VERTICAL
            arrange()
        }
        super.onMeasure(widthMeasureSpec,heightMeasureSpec)
    }
}
