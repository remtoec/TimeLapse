package com.dan.timelapse

import android.graphics.*
import android.view.MotionEvent
import kotlin.math.*

/** All values are fractions of the oriented picture, independent of preview zoom. */
data class SkyLine(val centre:Double=.75,val tilt:Double=0.0){
    fun height(x:Double)=centre+(x-.5)*tilt
    fun move(dy:Double):SkyLine {
        val margin=abs(tilt)/2
        return copy(centre=(centre+dy).coerceIn(.05+margin,1-margin))
    }
    fun rotate(x:Double,dy:Double):SkyLine {
        val limit=2*min(centre-.05,1-centre).coerceAtLeast(0.0)
        return copy(tilt=(tilt+dy/(x-.5)).coerceIn(-limit,limit))
    }
    fun clip(w:Int,h:Int)=Path().apply {
        moveTo(0f,0f);lineTo(w.toFloat(),0f)
        lineTo(w.toFloat(),(height(1.0)*h).toFloat())
        lineTo(0f,(height(0.0)*h).toFloat());close()
    }
}

class SkyEditor(private val s:Studio){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var start:SkyLine?=null
    private var anchor=.5
    private var downY=0f
    private val handles=doubleArrayOf(.09,.5,.91)
    fun draw(canvas:Canvas,r:RectF,saved:SkyLine?=null){
        val line=saved ?: s.review.line
        fun y(x:Double)=r.top+(r.height()*line.height(x)).toFloat()
        paint.color=Ink.mint
        paint.strokeWidth=s.dp(2).toFloat()
        canvas.drawLine(r.left,y(0.0),r.right,y(1.0),paint)
        if(saved!=null)return
        for(t in handles){
            val x=r.left+(r.width()*t).toFloat()
            paint.color=Ink.dark
            canvas.drawCircle(x,y(t),s.dp(9).toFloat(),paint)
            paint.color=Ink.mint
            canvas.drawCircle(x,y(t),s.dp(7).toFloat(),paint)
            if(t!=.5){
                paint.color=Ink.dark
                canvas.drawCircle(x,y(t),s.dp(4).toFloat(),paint)
            }
        }
    }
    fun drag(e:MotionEvent,r:RectF):Boolean {
        if(e.actionMasked==MotionEvent.ACTION_DOWN){
            start=null
            if(r.isEmpty || e.x !in r.left..r.right)return false
            val x=((e.x-r.left)/r.width()).toDouble()
            val line=s.review.line
            if(abs(e.y-r.top-r.height()*line.height(x))>s.dp(23))return false
            anchor=when { x<.26->handles[0];x>.74->handles[2];else->.5 }
            start=line;downY=e.y
        }
        val initial=start ?: return false
        when(e.actionMasked){
            MotionEvent.ACTION_MOVE -> if(e.pointerCount==1 && r.height()>0){
                val dy=((e.y-downY)/r.height()).toDouble()
                s.review.updateLine(if(anchor==.5)initial.move(dy) else initial.rotate(anchor,dy))
            }
            MotionEvent.ACTION_CANCEL -> { s.review.updateLine(initial);start=null }
            MotionEvent.ACTION_UP -> start=null
        }
        return true
    }
}
