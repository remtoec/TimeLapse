package com.dan.timelapse

import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.text.TextUtils
import android.view.*
import android.widget.*

object Ink {
    val page=Color.rgb(12,16,23)
    val surface=Color.rgb(25,33,44)
    val border=Color.rgb(48,61,76)
    val mint=Color.rgb(111,231,203)
    val text=Color.rgb(234,241,249)
    val muted=Color.rgb(161,178,197)
    val dark=Color.rgb(8,37,35)
    val rose=Color.rgb(255,155,145)
}

fun Studio.shape(fill:Int,radius:Int=12,stroke:Int?=null)=GradientDrawable().apply {
    setColor(fill)
    cornerRadius=dp(radius).toFloat()
    if(stroke!=null)setStroke(dp(1),stroke)
}

fun Studio.icon(id:Int,color:Int,size:Int=18)=checkNotNull(getDrawable(id)).mutate().apply {
    setTint(color)
    setBounds(0,0,dp(size),dp(size))
}

fun Studio.decorate(b:Button,drawable:Int=0,fg:Int=Ink.text,bg:Int=Ink.surface) {
    b.apply {
        stateListAnimator=null
        background=RippleDrawable(ColorStateList.valueOf(0x337cdbd2),shape(bg),shape(Color.WHITE))
        minHeight=dp(48);minimumHeight=dp(48);minWidth=0;minimumWidth=0
        isAllCaps=false
        textSize=14f
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setTextColor(fg)
        setPadding(dp(6),dp(6),dp(6),dp(6))
        if(drawable!=0){
            compoundDrawablePadding=dp(6)
            setCompoundDrawables(icon(drawable,fg),null,null,null)
        }
    }
}

fun Studio.symbol(id:Int,title:String,click:()->Unit)=ImageButton(this).apply {
    contentDescription=local(title)
    setImageDrawable(icon(id,Ink.text,22))
    background=RippleDrawable(ColorStateList.valueOf(0x447cdbd2),null,shape(Color.WHITE))
    minimumWidth=dp(48);minimumHeight=dp(48)
    setOnClickListener { click() }
}

fun Studio.dropdown(items:Array<out String>):Spinner {
    val list=items.map { local(it) }
    val notes=items.map { optionNote(it) }
    return Spinner(this,Spinner.MODE_DROPDOWN).apply {
        minimumHeight=dp(48)
        background=shape(Ink.surface)
        if(notes.any { it!=null })dropDownWidth=minOf(resources.displayMetrics.widthPixels-dp(32),dp(350))
        setPopupBackgroundDrawable(shape(Ink.surface,12,Ink.border))
        adapter=object:ArrayAdapter<String>(this@dropdown,android.R.layout.simple_spinner_item,list){
            private fun item(position:Int,menu:Boolean)=TextView(context).apply {
                gravity=Gravity.CENTER_VERTICAL
                minimumHeight=dp(48)
                setPadding(dp(12),dp(3),dp(8),dp(3))
                text=list[position]
                textSize=if(menu)15f else 14f
                setTextColor(Ink.text)
                if(!menu){
                    setSingleLine()
                    ellipsize=TextUtils.TruncateAt.END
                    compoundDrawablePadding=dp(3)
                    setCompoundDrawables(null,null,icon(R.drawable.studio_down,Ink.muted,16),null)
                }
            }
            override fun getView(i:Int,v:View?,p:ViewGroup)=item(i,false)
            override fun getDropDownView(i:Int,v:View?,p:ViewGroup):View {
                val note=notes[i] ?: return item(i,true)
                return describedChoice(list[i],note)
            }
        }
    }
}

fun Studio.describedChoice(title:String,note:String)=LinearLayout(this).apply {
    orientation=LinearLayout.VERTICAL
    setPadding(dp(16),dp(10),dp(16),dp(8))
    addView(label().apply { text=title;textSize=15f;setTextColor(Ink.text);setPadding(0,0,0,0) })
    addView(label().apply { text=note })
}

fun Studio.field(title:String,control:View):LinearLayout {
    control.contentDescription=local(title)
    return LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL
        addView(label().apply {
            text=local(title)
            textSize=12f
            gravity=Gravity.CENTER_VERTICAL
            minimumHeight=dp(36)
            setPadding(dp(3),0,dp(3),0)
            if(title in tips){
                setCompoundDrawables(null,null,icon(R.drawable.studio_help,Ink.mint,15),null)
                contentDescription=local(title)+" · "+local("Control guide")
                explain(this,title,true)
            }
        },-1,-2)
        addView(control,-1,-2)
    }
}

fun Studio.heading(title:String){
    panel.addView(label().apply {
        text=local(title)
        setTextColor(Ink.text)
        textSize=15f
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setPadding(0,dp(12),0,dp(2))
    })
}

// Decorative artwork is confined to the empty state and never enters a photo.
class EmptySky(private val s:Studio):View(s){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val stars=java.util.Random(71).let { rng -> List(90){PointF(rng.nextFloat(),rng.nextFloat()*.75f)} }
    override fun onDraw(c:Canvas){
        val w=width.toFloat();val h=height.toFloat()
        p.shader=LinearGradient(0f,0f,0f,h, intArrayOf(0xff0c172c.toInt(),0xff21374b.toInt(),0xff427876.toInt()),null,Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,p)
        p.shader=null
        stars.forEachIndexed { i,a->
            p.color=if(i%7==0)Ink.mint else 0x91eaf6ff.toInt()
            c.drawCircle(a.x*w,a.y*h,s.dp(1)*(if(i%7==0)1.2f else .58f),p)
        }
        p.shader=LinearGradient(w*.43f,h*.35f,w*.72f,h*.1f,Ink.mint,Color.TRANSPARENT,Shader.TileMode.CLAMP)
        p.strokeWidth=s.dp(1).toFloat()
        c.drawLine(.43f*w,.35f*h,.72f*w,.1f*h,p)
        p.shader=null
        fun ridge(color:Int,vararg heights:Float){
            p.color=color
            val path=Path()
            path.moveTo(0f,h)
            heights.forEachIndexed { i,a->path.lineTo(i*w/(heights.size-1),h*a) }
            path.lineTo(w,h);path.close()
            c.drawPath(path,p)
        }
        ridge(0xff1d3445.toInt(),.55f,.65f,.58f,.73f,.76f,.65f,.7f,.51f,.63f)
        ridge(0xff122432.toInt(),.65f,.76f,.73f,.82f,.72f,.8f,.69f,.72f,.58f)
        ridge(0xff0c1824.toInt(),.75f,.74f,.87f,.9f,.88f,.78f,.75f)
    }
}
