package com.dan.timelapse

import android.app.AlertDialog
import android.view.*
import android.widget.*
import java.util.concurrent.*
import org.json.JSONArray
import org.json.JSONObject

/** The timeline is a view of the import. Exclusion flags remain on the original frames. */
class Compositions(private val s:Studio) {
    private var source=emptyList<Frame>()
    private var chosen=0
    private val otherSkies=mutableMapOf<Int,Sky>()
    val groupButton=s.button("Group by framing"){ browse() }
    internal val journal=FramingJournal(java.io.File(s.filesDir,"framing-progress"))
    private val resume=s.button("Resume grouping"){ resumeDialog(false) }
    fun recoveryControls(){
        s.row(resume)
        refreshRecovery()
    }
    fun refreshRecovery(){
        (resume.parent as View).visibility=if(journal.pending)View.VISIBLE else View.GONE
    }
    private val allButton=s.button("Show all"){ choose(0) }

    internal fun protectedPhotos():Set<android.net.Uri>{
        val result=mutableSetOf<android.net.Uri>()
        for(sky in otherSkies.values+listOfNotNull(s.review.sky)){
            result.add(sky.ref.uri)
            sky.frames.getOrNull(sky.foreground)?.let { result.add(it.uri) }
            for(c in sky.candidates)if(c.accepted || c.reviewed)result.add(sky.frames[c.frame].uri)
        }
        return result
    }
    fun controls(){
        s.row(groupButton,allButton)
        updateLabel()
    }

    private fun updateLabel(){
        allButton.visibility=if(chosen==0)View.GONE else View.VISIBLE
        groupButton.text=when {
            chosen!=0 -> s.local("Group")+" $chosen · ${s.frames.size}"
            source.isEmpty() -> s.local("Group by framing")
            else -> s.local("Choose framing")
        }
        s.decorate(groupButton,R.drawable.studio_frames,Ink.mint)
    }

    fun replace(frames:List<Frame>,sky:Sky?=null,group:Int=0,others:Map<Int,Sky> = emptyMap()){
        s.timeline.reset()
        source=if(frames.all { it.group>0 })frames else emptyList()
        chosen=if(source.any { it.group==group })group else 0
        otherSkies.clear()
        otherSkies.putAll(others)
        display(frames,sky)
    }

    private fun display(frames:List<Frame>,sky:Sky?){
        s.frames=if(chosen==0)frames else frames.filter { it.group==chosen }
        s.mark=0
        s.review.reset(sky)
        updateLabel()
        s.show(0)
    }

    fun sort(){
        val ordered=source.ifEmpty { s.frames }.ordered(s.sort.selectedItemPosition,s.reverse.isChecked)
        if(source.isNotEmpty())source=ordered
        s.frames=if(chosen==0)ordered else ordered.filter { it.group==chosen }
        s.mark=0
        s.show(0)
    }

    private fun choose(id:Int){
        if(id==chosen)return
        s.review.sky?.let { otherSkies[chosen]=it }
        chosen=id
        display(source,otherSkies.remove(id))
        s.message(if(id==0)s.local("All photos") else s.local("Group")+" $id · ${s.frames.size} / ${source.size}")
    }

    private fun browse(){
        if(source.isNotEmpty()){ picker();return }
        if(s.frames.isEmpty())return
        if(journal.pending)resumeDialog(true) else group(false)
    }
    private fun resumeDialog(replace:Boolean){
        val dialog=AlertDialog.Builder(s).setTitle(s.local("Resume grouping"))
            .setMessage(s.explanation("Resume grouping"))
            .setPositiveButton(s.local("Resume grouping")){_,_->group(true)}
            .setNegativeButton(s.local("Cancel"),null)
        if(replace)dialog.setNeutralButton(s.say("Start new","重新分組")){_,_->group(false)}
        else dialog.setNeutralButton(s.say("Discard","捨棄")){_,_->
            AlertDialog.Builder(s).setMessage(s.say("Delete only unfinished grouping progress?","只刪除未完成的分組進度？"))
                .setPositiveButton(s.say("Discard","捨棄")){_,_->s.work { synchronized(FramingJournal.lock){ journal.discard() } }}
                .setNegativeButton(s.local("Cancel"),null).show()
        }
        dialog.show()
    }
    internal fun group(recover:Boolean){
        val frames=s.frames
        val request=if(recover)null else project().put("options",s.projectOptions())
        s.work(true,"Grouping complete"){
            synchronized(FramingJournal.lock){
                check(!s.cancelled)
                val plan=request?.also { journal.start(it) } ?: journal.load()
                val assignments=journal.group(plan,s.reader,s.say("JPEG changed. Start new grouping","相片已更改，請重新分組"),s::progress)
                check(!s.cancelled)
                WorkingFiles.write(s.latestScan,plan)
                journal.discard()
                if(recover)restore(plan)
                s.runOnUiThread {
                    if(s.isDestroyed || s.isFinishing || s.cancelled)return@runOnUiThread
                    if(!recover){
                        frames.forEachIndexed { i,f->f.group=assignments[i] }
                        source=frames
                        updateLabel()
                    }
                    picker()
                }
            }
        }
    }

    private fun picker(){
        val rows=source.groupBy { it.group }.values.sortedByDescending { it.size }
        val singles=rows.count { it.size==1 }
        // Decode only representatives in visible rows. Bound pending work during fast scrolling.
        val loader=ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,ArrayBlockingQueue(24),ThreadPoolExecutor.DiscardOldestPolicy())
        val adapter=object:BaseAdapter(){
            override fun getCount()=rows.size
            override fun getItem(i:Int)=rows[i]
            override fun getItemId(i:Int)=rows[i].first().group.toLong()
            override fun getView(i:Int,old:View?,parent:ViewGroup):View{
                val row=old as? LinearLayout ?: LinearLayout(s).apply {
                    gravity=Gravity.CENTER_VERTICAL
                    setPadding(s.dp(14),s.dp(6),s.dp(14),s.dp(6))
                    addView(ImageView(s).apply { scaleType=ImageView.ScaleType.FIT_CENTER },s.dp(94),s.dp(74))
                    addView(s.label().apply { setPadding(s.dp(12),0,0,0);setTextColor(Ink.text) },LinearLayout.LayoutParams(0,-2,1f))
                }
                val group=rows[i]
                val first=group.first()
                val title=if(group.size==1)s.local("Single photo") else s.local("Group")+" ${first.group}  ·  ${group.size} "+s.local("photos")
                val names=if(group.size==1)first.name else first.name+" → "+group.last().name
                (row.getChildAt(1) as TextView).text=(if(chosen==first.group)"✓ " else "")+title+"\n"+names+"\n${first.width} × ${first.height}"
                val image=row.getChildAt(0) as ImageView
                image.setImageDrawable(null)
                val token=Any()
                image.tag=token
                if(!loader.isShutdown)loader.execute {
                    val thumb=try { s.reader.bitmap(first,320) }catch(_:Exception){ return@execute }
                    s.runOnUiThread {
                        if(!loader.isShutdown && image.tag===token)image.setImageBitmap(thumb) else thumb.recycle()
                    }
                }
                return row
            }
        }
        val groups=rows.size-singles
        val title="$groups "+s.local(if(groups==1)"group" else "groups")+" · $singles "+
            s.local(if(singles==1)"single" else "singles")
        AlertDialog.Builder(s).setTitle(title)
            .setAdapter(adapter){_,i->choose(rows[i].first().group)}
            .setNeutralButton(s.local("Show all")){_,_->choose(0)}
            .setNegativeButton(android.R.string.cancel,null)
            .setOnDismissListener { loader.shutdownNow() }
            .show()
    }

    fun project(analysis:Sky?=s.review.sky):JSONObject=JSONObject()
        .put("sequence",JSONArray(source.ifEmpty { s.frames }.map { it.json() }))
        .put("group",chosen)
        .put("sky",analysis?.json())
        .put("centre",analysis?.horizon ?: s.review.line.centre)
        .put("tilt",analysis?.tilt ?: s.review.line.tilt)
        .put("otherSkies",JSONObject().apply { otherSkies.forEach { (id,sky)->put(id.toString(),sky.json()) } })

    fun restore(data:JSONObject){
        val a=data.getJSONArray("sequence")
        val frames=List(a.length()){ Frame(a.getJSONArray(it)) }
        val sky=data.optJSONObject("sky")?.let { Sky.restore(it,frames) }
        val others=mutableMapOf<Int,Sky>()
        data.optJSONObject("otherSkies")?.let { saved->
            saved.keys().forEach { key->others[key.toInt()]=Sky.restore(saved.getJSONObject(key),frames) }
        }
        s.runOnUiThread {
            if(s.cancelled || s.isDestroyed)return@runOnUiThread
            replace(frames,sky,data.optInt("group"),others)
            if(sky==null)s.review.updateLine(SkyLine(data.optDouble("centre",.75),data.optDouble("tilt",0.0)))
            val options=data.optJSONObject("options")
            if(options!=null)s.projectOptions(options)
            else if(sky!=null)s.movie.mode.setSelection(OutputMode.FINDER.ordinal)
            s.workspace.updateMode(false)
            if(sky!=null && s.finder.enabled)s.finder.ready()
            else s.workspace.select(if(sky==null)0 else 1)
        }
    }
}
