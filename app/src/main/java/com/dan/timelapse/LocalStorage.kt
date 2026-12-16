package com.dan.timelapse

import android.app.AlertDialog
import android.content.Context
import android.text.format.Formatter
import android.widget.Toast
import java.io.File
import java.io.IOException
import java.util.Date
import org.json.JSONObject

// One process owns the editors. Keep track of live work across Activity recreation.
object WorkingFiles {
    private val active=mutableSetOf<File>()
    private val movieName=Regex("movie[0-9]+[.]mp4")
    var classicEditors=0 // Accessed on the main thread only.

    @Synchronized fun startMovie(cache:File)=File.createTempFile("movie",".mp4",cache).also { active.add(it) }
    @Synchronized fun finishMovie(file:File){ active.remove(file);file.delete() }

    private val writes=Any()
    fun write(target:File,data:JSONObject)=synchronized(writes){
        val tmp=File(target.parentFile,target.nameWithoutExtension+".tmp")
        synchronized(this){ active.add(tmp) }
        try {
            tmp.outputStream().use { stream->
                stream.write(data.toString().toByteArray())
                stream.fd.sync()
            }
            if(!tmp.renameTo(target))throw IOException("Cannot save project")
        }finally{
            synchronized(this){ active.remove(tmp);tmp.delete() }
        }
    }
    @Synchronized fun candidates(cache:File,files:File):List<File>{
        val movies=cache.listFiles().orEmpty().filter {
            movieName.matches(it.name) || (classicEditors==0 && it.name=="tmp_video.mp4")
        }
        return (movies+File(files,"sequence.tmp")+File(files,"scan.tmp")+File(files,"video-restart.tmp")).filter { it.isFile && it !in active }
    }
    @Synchronized fun clean(cache:File,files:File,confirmed:List<File>):Int{
        val allowed=candidates(cache,files)
        return confirmed.count { it in allowed && it.delete() }
    }
}

val Studio.latestScan get()=File(filesDir,"scan.json")

// Called on the processing worker after a complete scan, before returning control.
fun Studio.saveScan(session:Sky?,groups:IntArray?=null){
    if(cancelled)return
    try {
        val data=compositions.project(session,groups)
        if(!cancelled)WorkingFiles.write(latestScan,data)
    }catch(e:Exception){
        runOnUiThread {
            Toast.makeText(this,say("Automatic save failed. Use Save project.","自動儲存失敗，請按「儲存專案」。"),Toast.LENGTH_LONG).show()
        }
    }
}

fun Studio.scanDialog(){
    val file=latestScan
    if(!file.isFile)return message(say("No completed scan saved yet.","尚未有已儲存的掃描。"))
    AlertDialog.Builder(this).setTitle(local("Last scan"))
        .setMessage(java.text.DateFormat.getDateTimeInstance().format(Date(file.lastModified()))+
            " · "+Formatter.formatFileSize(this,file.length())+"\n\n"+explanation("Last scan"))
        .setPositiveButton(local("Reopen")){_,_->open(file)}
        .setNegativeButton(local("Cancel"),null)
        .setNeutralButton(say("Delete scan","刪除掃描")){_,_->
            AlertDialog.Builder(this).setMessage(say("Delete the automatic scan save? Your manual project and photos stay in place.",
                "刪除自動儲存的掃描？手動儲存的專案及相片會保留。"))
                .setNegativeButton(local("Cancel"),null)
                .setPositiveButton(say("Delete","刪除")){_,_->message(if(file.delete())"Done" else "Failed")}.show()
        }.show()
}

fun Studio.cleanupDialog(){
    val items=WorkingFiles.candidates(cacheDir,filesDir)
    val size=Formatter.formatFileSize(this,items.sumOf { it.length() })
    val dialog=AlertDialog.Builder(this).setTitle(local("Temporary files"))
        .setMessage(say("${items.size} files · $size","${items.size} 個檔案 · $size")+"\n\n"+explanation("Temporary files"))
        .setNegativeButton(local("Cancel"),null)
    if(items.isNotEmpty())dialog.setPositiveButton(say("Clear $size","清除 $size")){_,_->
        val count=WorkingFiles.clean(cacheDir,filesDir,items)
        message(say("Removed $count of ${items.size} temporary files","已清除 $count / ${items.size} 個暫存檔案"))
    }
    dialog.show()
}
