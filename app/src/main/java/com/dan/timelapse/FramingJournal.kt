package com.dan.timelapse

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Store only compact edge signatures, never a decoded preview. Replay in original order. */
internal class FramingJournal(private val dir:File){
    private val file=File(dir,"plan.json")
    val pending get()=file.isFile
    fun discard(){
        check(!pending || file.delete())
        check(!dir.exists() || dir.deleteRecursively())
    }
    fun start(plan:JSONObject){
        discard()
        check(dir.mkdirs())
        WorkingFiles.write(file,plan.put("groupVersion",1))
    }
    fun load()=JSONObject(file.readText()).also { require(it.getInt("groupVersion")==1) }

    fun group(plan:JSONObject,reader:SequenceReader,changed:String,progress:(Int,Int)->Unit):IntArray{
        val rows=plan.getJSONArray("sequence")
        val index=FramingIndex()
        val result=IntArray(rows.length())
        var read=0
        for(i in result.indices){
            progress(i,result.size)
            val frame=Frame(rows.getJSONArray(i))
            val record=File(dir,"$i.json")
            val signature=if(record.isFile){
                val row=JSONObject(record.readText())
                check(reader.fingerprint(frame)==row.getString("digest")){ "$changed · ${frame.name}" }
                val words=row.getJSONArray("edges")
                LongArray(words.length()){ words.getString(it).toLong() }
            }else{
                var digest=""
                val bitmap=try { reader.bitmap(frame,384){ digest=it } }
                    catch(_:Exception){
                        // A missing unprocessed file remains accessible as a singleton.
                        result[i]=index.assign(frame.width,frame.height,longArrayOf())
                        continue
                    }
                val words=try { Astro.framing(bitmap) }finally { bitmap.recycle() }
                // Decimal strings preserve all 64 bits on Android JSON readers.
                WorkingFiles.write(record,JSONObject().put("digest",digest)
                    .put("edges",JSONArray(words.map { it.toString() })))
                words
            }
            read++
            result[i]=index.assign(frame.width,frame.height,signature)
        }
        check(read>0){ "Cannot read photos" }
        progress(result.size,result.size)
        result.forEachIndexed { i,id->rows.getJSONArray(i).put(8,id) }
        return result
    }
    companion object { val lock=Any() }
}
