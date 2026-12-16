package com.dan.timelapse

import android.app.Dialog
import android.graphics.*
import android.view.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

/** Coordinates follow the oriented reference. Radius is a fraction of its shorter edge. */
internal data class Patch(val tool:Int,val radius:Float,val points:List<PointF>){
    fun shape(w:Int,h:Int):Path {
        val first=points.first()
        val line=Path().apply {
            moveTo(first.x*w,first.y*h)
            for(i in 1 until points.size)lineTo(points[i].x*w,points[i].y*h)
        }
        if(tool==2)return line.apply { close() }
        val r=radius*min(w,h)
        if(points.size==1)return Path().apply { addCircle(first.x*w,first.y*h,r,Path.Direction.CW) }
        val pen=Paint().apply {
            style=Paint.Style.STROKE
            strokeCap=Paint.Cap.ROUND
            strokeJoin=Paint.Join.ROUND
            strokeWidth=r*2
        }
        return Path().also { pen.getFillPath(line,it) }
    }
}

internal class Protection(val patches:List<Patch> = emptyList(),val inverted:Boolean=false){
    private var cache:Triple<Int,Int,Path>?=null
    fun path(w:Int,h:Int):Path {
        cache?.let { if(it.first==w && it.second==h)return it.third }
        val area=Path()
        patches.forEach {
            check(area.op(it.shape(w,h),if(it.tool==1)Path.Op.DIFFERENCE else Path.Op.UNION))
        }
        if(inverted){
            val full=Path().apply { addRect(0f,0f,w.toFloat(),h.toFloat(),Path.Direction.CW) }
            check(area.op(full,Path.Op.REVERSE_DIFFERENCE))
        }
        cache=Triple(w,h,area)
        return area
    }
    fun json()=JSONObject().put("invert",inverted).put("patches",JSONArray(patches.map { patch->
        JSONArray().put(patch.tool).put(patch.radius.toDouble()).put(JSONArray().apply {
            patch.points.forEach { put(it.x.toDouble());put(it.y.toDouble()) }
        })
    }))
    companion object {
        const val MAX=128
        const val POINTS=512
        fun restore(data:JSONObject?):Protection {
            if(data==null)return Protection()
            val rows=data.getJSONArray("patches")
            require(rows.length()<=MAX)
            return Protection(List(rows.length()){ i->
                val row=rows.getJSONArray(i)
                val tool=row.getInt(0)
                val radius=row.getDouble(1).toFloat()
                val xy=row.getJSONArray(2)
                require(tool in 0..2 && radius in .001f..0.1f && xy.length() in 2..2*POINTS && xy.length()%2==0)
                require(tool!=2 || xy.length()>=6)
                fun coordinate(j:Int)=xy.getDouble(j).also { require(it in 0.0..1.0) }.toFloat()
                Patch(tool,radius,List(xy.length()/2){ PointF(coordinate(2*it),coordinate(2*it+1)) })
            },data.getBoolean("invert"))
        }
    }
}

internal fun Review.editProtection(){
    val session=sky ?: return
    s.work {
        val preview=s.reader.bitmap(session.ref,2048)
        s.runOnUiThread {
            if(s.isDestroyed || s.isFinishing || sky!==session)preview.recycle()
            else MaskDialog(s,session,preview).show()
        }
    }
}

internal class MaskDialog(val s:Studio,val sky:Sky,val photo:Bitmap):Dialog(s){
    private val edits=sky.protection.patches.toMutableList()
    private var inverted=sky.protection.inverted
    private var mask=sky.protection
    private val pending=mutableListOf<PointF>()
    private val tip=s.label()
    private val radius=SeekBar(s).apply { min=1;max=20;progress=4 }
    private val tools=s.choices("Brush","Eraser","Polygon")
    private val bounds=RectF()
    private val maskPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0x99ed546e.toInt() }
    val preview:View=object:View(s){
        override fun onDraw(c:Canvas){
            val w=photo.width
            val h=photo.height
            val scale=min(width.toFloat()/w,height.toFloat()/h)
            if(scale<=0)return
            val x=(width-w*scale)/2
            val y=(height-h*scale)/2
            bounds.set(x,y,x+w*scale,y+h*scale)
            c.drawBitmap(photo,null,bounds,null)
            c.save()
            c.translate(x,y);c.scale(scale,scale)
            c.clipPath(SkyLine(sky.horizon,sky.tilt).clip(w,h))
            c.drawPath(mask.path(w,h),maskPaint)
            if(pending.isNotEmpty()){
                val tool=tools.selectedItemPosition
                val draft=Patch(tool,radius.progress/200f,pending).shape(w,h)
                val ink=Paint(maskPaint).apply { color=0x9900ffe1.toInt() }
                c.drawPath(draft,ink)
                if(tool==2)pending.forEach { c.drawCircle(it.x*w,it.y*h,s.dp(4)/scale,ink) }
            }
            c.restore()
        }
        override fun onTouchEvent(e:MotionEvent):Boolean {
            val tool=tools.selectedItemPosition
            if(e.actionMasked==MotionEvent.ACTION_CANCEL){
                if(tool!=2)pending.clear()
                invalidate()
                return true
            }
            if(e.actionMasked==MotionEvent.ACTION_DOWN && !bounds.contains(e.x,e.y))return false
            if(e.pointerCount!=1 || bounds.isEmpty)return true
            if(tool!=2 || e.actionMasked==MotionEvent.ACTION_DOWN){
                val p=PointF(((e.x-bounds.left)/bounds.width()).coerceIn(0f,1f),
                    ((e.y-bounds.top)/bounds.height()).coerceIn(0f,1f))
                val last=pending.lastOrNull()
                if(pending.size<Protection.POINTS && (last==null || hypot(p.x-last.x,p.y-last.y)>.002f))pending.add(p)
                invalidate()
            }
            if(tool!=2 && e.actionMasked==MotionEvent.ACTION_UP)finishStroke()
            return true
        }
    }
    private fun refresh(){
        mask=Protection(edits.toList(),inverted)
        tip.text=s.say("Red stays fixed. Tap 3+ corners then Close shape for a polygon. Invert swaps red and clear inside the sky.",
            "紅色範圍保持固定。多邊形請點選至少三個角，再按「閉合」。反轉會對調天空內的紅色和透明範圍。")
        preview.invalidate()
    }
    private fun finishStroke(){
        val tool=tools.selectedItemPosition
        if(pending.isEmpty() || tool==2 && pending.size<3)return
        if(edits.size>=Protection.MAX){
            tip.text=s.say("Mask full. Undo a stroke first.","遮罩已滿，請先復原一筆。")
            pending.clear();preview.invalidate();return
        }
        edits.add(Patch(tool,radius.progress/200f,pending.toList()))
        pending.clear();refresh()
    }
    override fun onStart(){
        super.onStart()
        window?.setLayout(-1,-1)
    }
    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root=LinearLayout(s).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(Ink.page)
            setPadding(s.dp(10),s.dp(8),s.dp(10),s.dp(8))
        }
        val controls=LinearLayout(s).apply { orientation=LinearLayout.VERTICAL }
        fun strip(vararg views:View)=LinearLayout(s).apply {
            gravity=Gravity.CENTER_VERTICAL
            views.forEach { addView(it,LinearLayout.LayoutParams(0,-2,1f)) }
        }
        val close=s.button("Close shape"){ finishStroke() }
        tools.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(p:AdapterView<*>){}
            override fun onItemSelected(p:AdapterView<*>,v:View?,i:Int,id:Long){
                pending.clear();preview.invalidate()
                close.visibility=if(i==2)View.VISIBLE else View.GONE
                radius.visibility=if(i==2)View.GONE else View.VISIBLE
            }
        }
        radius.contentDescription=s.say("Brush size","筆刷大小")
        controls.addView(strip(tools,radius,close))
        controls.addView(strip(s.button("Undo"){
            if(pending.isNotEmpty())pending.removeAt(pending.lastIndex)
            else if(edits.isNotEmpty())edits.removeAt(edits.lastIndex)
            refresh()
        },s.button("Invert"){ inverted=!inverted;refresh() },
            s.button("Clear mask"){ pending.clear();edits.clear();inverted=false;refresh() }))
        controls.addView(tip)
        root.addView(preview,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(ScrollView(s).apply { addView(controls) },-1,min(s.dp(186),s.resources.displayMetrics.heightPixels/3))
        root.addView(strip(s.button("Cancel"){ dismiss() },s.button("Apply"){
            if(pending.isNotEmpty()){
                if(pending.size<3){ tip.text=s.say("Add another corner or undo.","請增加角點或復原。");return@button }
                finishStroke()
            }
            sky.protection=mask
            s.message(s.say("Mask applied. Save project to keep it.","已套用遮罩。請儲存專案以保留設定。"))
            dismiss()
        }))
        setContentView(root)
        setOnDismissListener { photo.recycle() }
        refresh()
    }
}
