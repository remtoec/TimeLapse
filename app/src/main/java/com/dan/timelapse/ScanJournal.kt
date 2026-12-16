package com.dan.timelapse

import android.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One immutable plan and one atomic record per source. Only the worker accesses records. */
class ScanJournal(private val dir:File) {
    private val plan=File(dir,"plan.json")
    val pending get()=plan.isFile
    private val records=mutableMapOf<Int,JSONObject>()
    private fun file(index:Int)=File(dir,"$index.json")
    private fun record(index:Int)=records.getOrPut(index){ JSONObject() }
    fun discard(){
        // Invalidate the plan first. Process death during cleanup cannot expose partial records.
        check(!pending || plan.delete())
        check(!dir.exists() || dir.deleteRecursively())
        records.clear()
    }
    fun start(request:JSONObject){
        discard()
        check(dir.mkdirs())
        WorkingFiles.write(plan,request)
    }
    fun load()=JSONObject(plan.readText()).also { require(it.getInt("schema")==2) }

    fun verify(reader:SequenceReader,frames:List<Frame>,changed:String,progress:(Int,Int)->Unit){
        records.clear()
        val saved=frames.indices.filter { file(it).isFile }
        saved.forEachIndexed { step,i->
            progress(step,saved.size)
            val data=JSONObject(file(i).readText())
            check(data.getString("hash")==reader.fingerprint(frames[i])){ "$changed • ${frames[i].name}" }
            records[i]=data
        }
    }
    fun bitmap(reader:SequenceReader,frames:List<Frame>,edge:Int,i:Int)=
        if(record(i).has("hash"))reader.bitmap(frames[i],edge)
        else reader.bitmap(frames[i],edge){ hash-> record(i).put("hash",hash) }

    fun quality(i:Int,compute:()->Double):Double{
        val row=record(i)
        if(!row.has("quality"))WorkingFiles.write(file(i),row.put("quality",compute()))
        return row.getDouble("quality")
    }
    fun base(i:Int){
        if(!file(i).exists())WorkingFiles.write(file(i),record(i))
    }
    fun match(i:Int,ref:Int,compute:()->DoubleArray):DoubleArray{
        val row=record(i)
        if(row.optInt("ref",-1)==ref){
            val values=row.getJSONArray("values")
            return DoubleArray(values.length()){ values.getDouble(it) }
        }
        val result=compute()
        WorkingFiles.write(file(i),row.put("ref",ref).put("values",JSONArray(result.toList())))
        return result
    }
    companion object {
        // An old Activity can still be unwinding when a new instance is launched.
        val lock=Any()
    }
}

internal val Studio.journal get()=ScanJournal(File(filesDir,"meteor-progress"))

internal fun Studio.resumeDialog(){
    if(!journal.pending)return message(say("No interrupted scan","沒有未完成的掃描"))
    AlertDialog.Builder(this).setTitle(local("Resume scan"))
        .setMessage(explanation("Resume scan"))
        .setPositiveButton(local("Resume scan")){_,_->review.process(null)}
        .setNeutralButton(say("Discard","捨棄")){_,_->
            AlertDialog.Builder(this).setMessage(say("Delete unfinished progress only?","只刪除未完成的掃描進度？"))
                .setPositiveButton(say("Delete","刪除")){_,_->work { synchronized(ScanJournal.lock){ journal.discard() } }}
                .setNegativeButton(local("Cancel"),null).show()
        }.setNegativeButton(local("Cancel"),null).show()
}
