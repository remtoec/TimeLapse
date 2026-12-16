package com.dan.timelapse

import android.content.res.ColorStateList
import android.graphics.*
import android.view.*
import android.widget.*
import androidx.core.widget.doAfterTextChanged

/** A disclosure keeps its children mounted so hiding it never resets edits or the active mode. */
internal fun Studio.disclosure(name:String,iconId:Int,expanded:Boolean=false,body:()->Unit):Button {
    val owner=panel
    val group=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    val content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    val title=button(name){}.apply {
        decorate(this,iconId,Ink.text,Ink.page)
        gravity=Gravity.CENTER_VERTICAL or Gravity.START
        compoundDrawablePadding=dp(12)
        setPadding(dp(4),dp(6),dp(8),dp(6))
    }
    fun open(visible:Boolean){
        content.visibility=if(visible)View.VISIBLE else View.GONE
        title.setCompoundDrawables(icon(iconId,Ink.mint,20),null,
            icon(if(visible)R.drawable.studio_down else R.drawable.studio_right,Ink.muted),null)
        title.contentDescription=local(name)+" · "+if(visible)say("Collapse","收起") else say("Expand","展開")
    }
    title.setOnClickListener { if(!busy)open(content.visibility!=View.VISIBLE) }
    group.addView(View(this).apply { setBackgroundColor(Ink.border) },-1,dp(1))
    group.addView(title,-1,-2)
    group.addView(content,-1,-2)
    owner.addView(group,-1,-2)
    panel=content
    try { body() }finally { panel=owner }
    open(expanded)
    return title
}

/** Low-emphasis navigation row, with a trailing chevron only for a new screen or dialog. */
internal fun Studio.destination(name:String,id:Int,action:()->Unit)=button(name,action).apply {
    decorate(this,id,Ink.text,Ink.page)
    gravity=Gravity.START or Gravity.CENTER_VERTICAL
    compoundDrawablePadding=dp(12)
    setCompoundDrawables(icon(id,Ink.muted,20),null,icon(R.drawable.studio_right,Ink.muted,16),null)
}

internal fun Studio.toggle(name:String,initial:Boolean=false)=Switch(this).apply {
    text=local(name)
    isChecked=initial
    textSize=14f
    minimumHeight=dp(48)
    switchPadding=dp(12)
    setPadding(dp(5),0,dp(6),0)
    setTextColor(Ink.text)
    val states=arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf())
    thumbTintList=ColorStateList(states,intArrayOf(Ink.mint,Ink.muted))
    trackTintList=ColorStateList(states,intArrayOf(0xff226256.toInt(),Ink.border))
    explain(this,name)
}

/** Share a single value with existing project/preset serialization and exact numeric entry. */
internal fun Studio.adjustment(name:String,value:EditText,low:Int,high:Int):LinearLayout {
    val line=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
    val title=label().apply {
        text=local(name)
        setTextColor(Ink.text)
        minimumHeight=dp(48)
        gravity=Gravity.CENTER_VERTICAL
        compoundDrawablePadding=dp(6)
        setCompoundDrawables(null,null,icon(R.drawable.studio_help,Ink.muted,15),null)
        explain(this,name,true)
    }
    val slider=SeekBar(this).apply {
        min=low;max=high
        progress=value.value(low,low,high)
        progressTintList=ColorStateList.valueOf(Ink.mint)
        thumbTintList=progressTintList
        contentDescription=local(name)
        setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(v:SeekBar){}
            override fun onStopTrackingTouch(v:SeekBar){}
            override fun onProgressChanged(v:SeekBar,p:Int,user:Boolean){
                if(user && !busy)value.setText(p.toString())
            }
        })
    }
    value.doAfterTextChanged { raw->raw?.toString()?.toIntOrNull()?.let { slider.progress=it.coerceIn(low,high) } }
    value.gravity=Gravity.CENTER
    value.setSelectAllOnFocus(true)
    line.addView(title,LinearLayout.LayoutParams(0,-2,.88f))
    line.addView(slider,LinearLayout.LayoutParams(0,dp(48),1.2f))
    line.addView(value,dp(68),-2)
    return line
}
