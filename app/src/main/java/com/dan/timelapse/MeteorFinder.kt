package com.dan.timelapse

import android.app.AlertDialog
import android.view.Gravity
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** A view of the analysis, never a destructive change to the user's input selection. */
data class Hit(val frame:Int,val lines:List<Streak>)

fun shortlist(lines:List<Streak>,included:(Int)->Boolean):List<Hit> {
    fun priority(c:Streak)=when(c.label){
        "Possible meteor","Meteor","Manual" -> 0
        "Uncertain" -> 1
        else -> 2
    }
    val rank=compareBy<Streak>{priority(it)}.thenByDescending { it.score }
    return lines.filter { included(it.frame) }.groupBy { it.frame }
        .map { Hit(it.key,it.value.sortedWith(rank)) }
        .sortedWith(compareBy<Hit,Streak>(rank){it.lines.first()}.thenBy { it.frame })
}

class MeteorFinder(private val s:Studio){
    private val review get()=s.review
    val enabled get()=s.movie.mode.selectedItemPosition==OutputMode.FINDER.ordinal
    private val caption=s.label().apply { gravity=Gravity.CENTER;setTextColor(Ink.mint) }
    private var hits=emptyList<Hit>()
    private var lines=emptyList<Streak>()
    private var skipped=emptyList<Int>()
    private var showRepeats=false
    private var repeats=0
    private val repeatButton=s.button("Show repeats"){
        showRepeats=!showRepeats
        rebuild()
        if(!showRepeats && review.selected?.visibleInReview(false)==false){
            review.selected=null
            s.show(s.index)
        }
    }
    fun resetFilter(){ showRepeats=false }
    fun visible(c:Streak)=c.visibleInReview(showRepeats)
    val visibleCount get()=lines.size
    val remaining get()=lines.count { !it.reviewed && !it.accepted }
    val accepted get()=lines.count { it.accepted }

    fun rebuild(){
        val sky=review.sky
        repeats=sky?.candidates?.count { it.label==FIXED_REPEAT && !sky.frames[it.frame].excluded } ?: 0
        s.explain(repeatButton,if(showRepeats)"Hide repeats" else "Show repeats")
        repeatButton.text=s.local(if(showRepeats)"Hide repeats" else "Show repeats")+" ($repeats)"
        hits=if(sky==null)emptyList() else shortlist(sky.candidates.filter(::visible)){ !sky.frames[it].excluded }
        lines=hits.flatMap { it.lines }
        skipped=sky?.frames?.indices?.filter { i->
            !sky.frames[i].excluded && i!=sky.reference && (sky.measurements[i]?.size ?: 0)<15
        }.orEmpty()
        val count=sky?.frames?.count { !it.excluded } ?: 0
        caption.text=if(sky==null)s.local("Scan the sky, review streaks, then choose a merge.")
            else "${hits.size} / $count "+s.local("candidate photos")+"  ·  "+s.streakCount(lines.size)+
                "\n"+s.local("Background")+" · "+sky.ref.name+"  ·  ${skipped.size} "+s.local("unaligned")
        if(enabled)s.workspace.updateMode(false)
        else {
            s.movie.updateGroups(OutputMode.entries[s.movie.mode.selectedItemPosition])
            s.workspace.refresh()
        }
    }

    fun controls()=with(s){
        movie.group({it==OutputMode.FINDER}){
            panel.addView(caption)
        }
        movie.group({it==OutputMode.FINDER && lines.isNotEmpty()}){
            panel.addView(finderDetails)
            val actions=android.widget.LinearLayout(s).apply { gravity=Gravity.CENTER_VERTICAL }
            actions.addView(symbol(R.drawable.studio_left,"‹ Streak"){ if(!busy)step(-1) },dp(48),dp(48))
            fun decision(title:String,accept:Boolean){
                val action=button(title){ decide(accept) }
                decorate(action,if(accept)R.drawable.studio_check else R.drawable.studio_cross,
                    if(accept)Ink.mint else Ink.rose,if(accept)0xff153632.toInt() else 0xff35232c.toInt())
                actions.addView(action,android.widget.LinearLayout.LayoutParams(0,-2,1f).apply {
                    leftMargin=dp(3);rightMargin=dp(3)
                })
            }
            decision("Skip",false)
            decision("Keep",true)
            actions.addView(symbol(R.drawable.studio_right,"Streak ›"){ if(!busy)step(1) },dp(48),dp(48))
            panel.addView(actions)
            row(button("Compare"){ review.crop(true,true) },
                symbol(R.drawable.studio_undo,"Undo"){ if(!busy)review.history(review.undo,review.redo) },
                symbol(R.drawable.studio_redo,"Redo"){ if(!busy)review.history(review.redo,review.undo) })
            disclosure("Inspect streak",R.drawable.studio_expand){
                row(button("Crop"){ review.crop(false) },button("Bright crop"){ review.crop(true) },
                    button("Full frame"){ review.selected?.let { review.select(it) } ?: photos() })
            }
        }
        movie.group({it==OutputMode.FINDER && review.sky!=null}){
            row(button("Photo list"){ photos() },button("Unaligned"){ failures() })
        }
        movie.group({it.sky && repeats>0}){ row(repeatButton) }
    }
    private val finderDetails:TextView=s.label().apply { gravity=Gravity.CENTER }
    fun describe(c:Streak?){
        val i=lines.indexOfFirst { it===c }
        finderDetails.text=if(i<0 || c==null)"" else {
            val state=when { c.accepted->"Kept"; c.reviewed->"Skipped"; else->"Unreviewed" }
            "${i+1} / ${lines.size}  ·  ${s.local(c.label)}  ·  ${s.local(state)}\n"+
                s.local("Line score")+" ${(100*c.score).toInt()}%  ·  "+review.sky!!.frames[c.frame].name
        }
    }

    fun scan(){
        if(s.active.size<2){ s.workspace.select(0);s.message(s.local("Select at least two JPEGs"));return }
        fun start(){ s.workspace.select(1); review.analyze(true) }
        if(review.sky==null)start()
        else AlertDialog.Builder(s).setTitle(s.local("Replace analysis and review decisions?"))
            .setMessage(review.scanSummary())
            .setPositiveButton(s.local("Scan")){_,_->start()}.setNegativeButton(android.R.string.cancel,null).show()
    }
    fun ready(){
        s.workspace.select(1)
        lines.firstOrNull()?.let { review.select(it) } ?: s.show(s.frames.indexOf(review.sky!!.ref))
    }
    private fun step(delta:Int){
        if(lines.isEmpty()){photos();return}
        val i=lines.indexOfFirst { it===review.selected }
        review.select(lines[if(i<0)0 else (i+delta+lines.size)%lines.size])
    }
    fun decide(keep:Boolean){
        val i=lines.indexOfFirst { it===review.selected }
        if(i<0){photos();return}
        review.snapshot()
        lines[i].apply { accepted=keep;reviewed=true }
        if(!visible(lines[i])){
            review.selected=null
            rebuild()
            ready()
            return
        }
        s.workspace.refresh()
        for(offset in 1 until lines.size){
            val c=lines[(i+offset)%lines.size]
            if(!c.reviewed && !c.accepted){review.select(c);return}
        }
        review.select(lines[i])
    }
    fun traceSource(){
        val sky=review.sky ?: return
        val eligible=sky.frames.indices.filter { !sky.frames[it].excluded && it!=sky.reference &&
            (sky.measurements[it]?.size ?: 0)>=15 }
        if(eligible.isEmpty()){
            s.message(s.say("No aligned source. Match four stars first.","沒有已對齊的來源相片，請先手動配對四顆星。"))
            failures()
            return
        }
        if(sky.frames.indexOf(s.current) in eligible){ review.trace();return }
        AlertDialog.Builder(s).setTitle(s.say("Trace on an aligned photo","選擇已對齊的相片描繪"))
            .setItems(eligible.map { sky.frames[it].name }.toTypedArray()){_,i->
                s.show(s.frames.indexOf(sky.frames[eligible[i]]))
                review.trace()
            }.show()
    }
    fun photos(){
        val sky=review.sky ?: return s.message(s.local("Scan first"))
        if(hits.isEmpty())return s.message(s.local(if(repeats>0)"Check Show repeats" else "No hits. Inspect frames or trace manually."))
        val date=DateFormat.getDateTimeInstance()
        val names=hits.map { hit->
            val f=sky.frames[hit.frame]
            val stamp=if(f.time>0)date.format(Date(f.time)) else ""
            val best=hit.lines.first()
            "${f.name}  $stamp\n${s.local(best.label)} · ${(best.score*100).toInt()}% · ✓ ${hit.lines.count { it.accepted }}/${hit.lines.size}"
        }
        AlertDialog.Builder(s).setTitle(s.local("Candidate photos by line score")).setItems(names.toTypedArray()){_,i->
            val group=hits[i].lines
            review.select(group.firstOrNull { !it.reviewed && !it.accepted } ?: group.first())
        }.show()
    }
    private fun failures(){
        val sky=review.sky ?: return s.message(s.local("Scan first"))
        if(skipped.isEmpty())return s.message("0 "+s.local("unaligned"))
        AlertDialog.Builder(s).setTitle(s.local("Unaligned")).setItems(skipped.map { sky.frames[it].name }.toTypedArray()){_,i->
            review.selected=null;s.show(s.frames.indexOf(sky.frames[skipped[i]]))
        }.show()
    }

    fun merge(){
        val sky=review.sky ?: return s.message(s.local("Scan first"))
        if(sky.ref.excluded)return s.message(s.local("Restore the background or rescan"))
        if(accepted==0)return s.message(s.local("Keep a streak first"))
        val names=listOf("Add","Screen","Residual on black","Linear light","Chronological","Accumulation","Fade")
        val options=names.mapIndexed { i,name->
            s.local(if(i<4)"Meteor Composite" else "Meteor Animation")+" · "+s.local(name)
        }
        AlertDialog.Builder(s).setTitle("$accepted "+s.local("kept · choose merge")).setAdapter(
            object:android.widget.ArrayAdapter<String>(s,android.R.layout.simple_list_item_1,options){
                override fun getView(i:Int,v:android.view.View?,p:android.view.ViewGroup)=
                    s.describedChoice(options[i],requireNotNull(s.optionNote(names[i])))
            }){_,i->
            route(i)
        }.show()
    }
    private fun route(i:Int){
        require(i in 0..6)
        if(i<4)review.blend.setSelection(i) else s.movie.meteor.setSelection(i-4)
        review.selected=null
        s.show(s.frames.indexOf(review.sky!!.ref))
        s.movie.mode.setSelection(if(i<4)OutputMode.COMPOSITE.ordinal else OutputMode.METEORS.ordinal)
        s.workspace.select(1)
        s.message(s.local("Ready to preview or export"))
    }
}
