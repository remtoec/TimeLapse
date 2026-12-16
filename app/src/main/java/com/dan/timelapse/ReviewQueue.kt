package com.dan.timelapse

import android.app.AlertDialog
import android.view.*
import android.widget.*
import java.text.DateFormat
import java.util.Date

internal enum class QueueFilter(val en:String,val hk:String) {
    ALL("All visible streaks","全部可見光跡"),
    NEW("Unreviewed","未檢閱"),
    KEPT("Kept","已保留"),
    SKIPPED("Skipped","已略過"),
    REPEATS("Fixed repeats","固定位置重複"),
    EMPTY("Aligned without detections","已對齊但沒有光跡")
}

internal data class ReviewItem(val frame:Int,val streak:Streak?)

internal fun reviewItems(filter:QueueFilter,visible:List<Streak>,all:List<Streak>,aligned:List<Int>):List<ReviewItem>{
    if(filter==QueueFilter.EMPTY){
        val detected=all.mapTo(hashSetOf()){it.frame}
        return aligned.filterNot { it in detected }.map { ReviewItem(it,null) }
    }
    val matches=when(filter){
        QueueFilter.NEW->visible.filter { !it.reviewed && !it.accepted }
        QueueFilter.KEPT->visible.filter { it.accepted }
        QueueFilter.SKIPPED->visible.filter { it.reviewed && !it.accepted }
        QueueFilter.REPEATS->all.filter { it.label==FIXED_REPEAT }
        else->visible
    }
    return matches.map { ReviewItem(it.frame,it) }
}

internal fun Studio.reviewQueue(sky:Sky,visible:List<Streak>,choose:(ReviewItem)->Unit):AlertDialog {
    val included=sky.candidates.filterNot { sky.frames[it.frame].excluded }
    val aligned=sky.frames.indices.filter { i->i!=sky.reference && !sky.frames[i].excluded &&
        (sky.measurements[i]?.size ?: 0)>=15 }
    val entries=QueueFilter.entries.associateWith { reviewItems(it,visible,included,aligned) }
    val date=DateFormat.getDateTimeInstance()
    val groups=included.groupBy { it.frame }
    val initial=if(visible.isNotEmpty())QueueFilter.ALL else if(entries.getValue(QueueFilter.REPEATS).isNotEmpty())
        QueueFilter.REPEATS else QueueFilter.EMPTY
    val picker=choices(*QueueFilter.entries.map { say(it.en,it.hk)+"  ·  "+entries.getValue(it).size }.toTypedArray())
    picker.setSelection(initial.ordinal)
    val list=ListView(this).apply { dividerHeight=dp(1) }
    val hint=label()
    val body=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(16),dp(8),dp(16),0)
        addView(picker,-1,-2)
        addView(hint,-1,-2)
        addView(list,-1,(resources.displayMetrics.heightPixels*.45).toInt())
    }
    val dialog=AlertDialog.Builder(this).setView(body).setNegativeButton(android.R.string.cancel,null).create()
    fun display(filter:QueueFilter){
        val rows=entries.getValue(filter)
        hint.text=when {
            rows.isEmpty()->say("No photos in this filter.","此分類沒有相片。")
            filter==QueueFilter.EMPTY->say("Open a photo and use Trace to mark a missed streak.","開啟相片，按「描繪流星」標出遺漏光跡。")
            filter==QueueFilter.REPEATS->say("Similar position across several photos. Check trees and branches.","多張相片的相近位置都有光跡，請檢查樹枝。")
            else->say("One row per streak. The score measures line clarity, not meteor probability.","每條光跡一行。分數代表清晰度，並非流星機率。")
        }
        list.adapter=object:ArrayAdapter<ReviewItem>(this,android.R.layout.simple_list_item_1,rows){
            override fun getView(position:Int,convertView:View?,parent:ViewGroup):View {
                val item=rows[position]
                val frame=sky.frames[item.frame]
                val stamp=if(frame.time>0)date.format(Date(frame.time)) else ""
                val c=item.streak
                val detail=if(c==null)stamp else {
                    val group=groups.getValue(item.frame)
                    val number=if(group.size>1)"  #${group.indexOf(c)+1}/${group.size}" else ""
                    val state=local(when { c.accepted->"Kept"; c.reviewed->"Skipped";else->"Unreviewed" })
                    "$state$number  ·  ${local(c.label)}  ·  ${(100*c.score).toInt()}%\n$stamp"
                }
                return (convertView as? TextView ?: label()).apply {
                    text="${frame.name}\n$detail"
                    textSize=15f
                    setPadding(dp(6),dp(12),dp(6),dp(12))
                    setTextColor(if(c?.accepted==true)Ink.mint else Ink.text)
                }
            }
        }
        list.setOnItemClickListener { _,_,i,_->dialog.dismiss();choose(rows[i]) }
    }
    display(initial)
    picker.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
        override fun onNothingSelected(p:AdapterView<*>){}
        override fun onItemSelected(p:AdapterView<*>,v:View?,i:Int,id:Long)=display(QueueFilter.entries[i])
    }
    dialog.show()
    return dialog
}
