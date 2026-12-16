package com.dan.timelapse

import android.graphics.*
import android.widget.*
import android.view.View

fun Studio.presets(movie:MovieControls){
    val names=arrayOf("Geminids Meteor Shower","Meteor Shower Animation","Classic Star Trails",
        "Progressive Star Trails","Comet Star Trails","Quick Timelapse","Maximum Quality Timelapse")
    val list=choices(*names)
    val prefs=getSharedPreferences("presets",android.content.Context.MODE_PRIVATE)
    val spinners=listOf(sort,profile,review.reference,review.blend,review.format,movie.mode,movie.trails,
        movie.meteor,movie.size,movie.fps,movie.codec,movie.kind)
    val fields=listOf(review.horizon,review.noise,review.gain,movie.rate,movie.hold,movie.length,
        movie.skip,movie.opacity,movie.threshold,movie.duration,movie.visible,movie.fadeIn,movie.fadeOut,movie.overlap,movie.brightness)
    val checks=listOf(movie.linear,movie.smooth,movie.balance,movie.compact)
    fun applyPreset(custom:Boolean){
        val i=list.selectedItemPosition
        val values=listOf(if(i==5)1 else 0,if(i==6)3 else 1,0,0,0,
            listOf(4,2,0,1,1,3,3)[i],if(i==4)1 else 0,0,if(i==5)0 else 2,2,if(i==5)1 else 0,0)
        spinners.forEachIndexed { k,v->v.setSelection(if(custom)prefs.getInt("$i.s$k",values[k]) else values[k]) }
        val defaults=listOf(75,if(i==0)2 else 3,100,when(i){5->12;6->100;else->45},if(i==3)2 else 0,30,1,100,6,10,700,0,0,0,100)
        fields.forEachIndexed { k,v->v.setText((if(custom)prefs.getInt("$i.v$k",defaults[k]) else defaults[k]).toString()) }
        val tilt=if(custom)prefs.getFloat("$i.skyTilt",0f).toDouble() else 0.0
        review.updateLine(SkyLine(review.line.centre,tilt).rotate(1.0,0.0))
        checks.forEachIndexed { k,v->v.isChecked=custom && prefs.getBoolean("$i.c$k",false) }
        compositions.sort()
        workspace.updateMode()
        message(if(i==0)"Meteor Composite • Analyze, review, export photo" else movie.mode.selectedItem.toString())
    }
    row(field("Recipe",list))
    row(button("Apply"){ applyPreset(true) },button("Save preset"){
        val i=list.selectedItemPosition
        prefs.edit().apply {
            spinners.forEachIndexed { k,v->putInt("$i.s$k",v.selectedItemPosition) }
            fields.forEachIndexed { k,v->putInt("$i.v$k",v.value(1,0,60000)) }
            putFloat("$i.skyTilt",review.line.tilt.toFloat())
            checks.forEachIndexed { k,v->putBoolean("$i.c$k",v.isChecked) }
        }.apply()
        message(names[i])
    },button("Defaults"){ applyPreset(false) })
}

fun Studio.night(root:View){
    val night=CheckBox(this).apply { text=local("Red night mode");explain(this,"Red night mode") }
    night.setOnCheckedChangeListener { _,on->
        val paint=Paint().apply {
            colorFilter=ColorMatrixColorFilter(floatArrayOf(
                .18f,.34f,.08f,0f,0f, 0f,0f,0f,0f,0f, 0f,0f,0f,0f,0f, 0f,0f,0f,1f,0f))
        }
        root.setLayerType(if(on)View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE,if(on)paint else null)
        window.attributes=window.attributes.apply { screenBrightness=if(on).04f else -1f }
    }
    row(night)
}
