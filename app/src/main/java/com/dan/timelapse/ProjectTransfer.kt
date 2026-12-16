package com.dan.timelapse

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import java.io.FileOutputStream
import java.io.IOException

class ProjectTransfer(private val s:Studio){
    private val document=61
    private val folder=62
    private val photos=63
    private var backup:Uri?=null

    private fun codec()=PortableProject(
        { s.contentResolver.openInputStream(it) ?: throw IOException(s.local("Cannot read photos")) },
        s::progress,{ s.cancelled }
    )

    fun export(){
        AlertDialog.Builder(s).setTitle(s.local("Back up project"))
            .setMessage(s.explanation("Back up project"))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(s.local("Back up project")){_,_->
                val options=s.projectOptions()
                s.work(true){
                    val bytes=codec().encode(s.compositions.project().put("options",options))
                    s.publisher.publish("json",s.say("Project backup · Keep the original JPEGs.","專案備份 · 請保留原相片。"),"Astro-project"){ fd->
                        FileOutputStream(fd.fileDescriptor).use { it.write(bytes) }
                    }
                }
            }.show()
    }
    fun pick(){
        backup=null
        s.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type="*/*";addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },document)
    }
    private fun choose(tree:Boolean){
        s.startActivityForResult(Intent(if(tree)Intent.ACTION_OPEN_DOCUMENT_TREE else Intent.ACTION_OPEN_DOCUMENT).apply {
            if(!tree){
                type="image/jpeg";putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        },if(tree)folder else photos)
    }
    fun handle(code:Int,data:Intent):Boolean{
        if(code==document){
            backup=data.data?.takeIf { it.scheme=="content" }
            if(backup==null){s.message(s.local("Invalid backup"));return true}
            AlertDialog.Builder(s).setTitle(s.say("Locate original JPEGs","選取原相片"))
                .setMessage(s.explanation("Restore backup"))
                .setPositiveButton(s.local("Folder")){_,_->choose(true)}
                .setNeutralButton(s.local("JPEG +")){_,_->choose(false)}
                .setNegativeButton(android.R.string.cancel,null).show()
            return true
        }
        if(code!=folder && code!=photos)return false
        val input=backup
        backup=null
        if(input==null){s.message(s.local("Invalid backup"));return true}
        val selected=data.clipData?.let { clip->List(clip.itemCount){ clip.getItemAt(it).uri } }
            ?: listOfNotNull(data.data)
        s.work(true,s.say("Backup opened · Save project to keep this copy","已開啟備份 · 請按「儲存專案」保留這份記錄")){
            val json=try {
                checkNotNull(s.contentResolver.openInputStream(input)).use { PortableProject.read(it) }
            }catch(e:Exception){ throw IOException(s.local("Invalid backup"),e) }
            val frames=s.reader.scan(selected.filter { it.scheme=="content" },code==folder,s::progress)
            try {
                val linked=codec().relink(json,frames)
                check(!s.cancelled)
                s.compositions.restore(linked)
            }catch(e:PortableProject.MissingPhotos){
                throw IOException(s.say("${e.count} missing or ambiguous photos. Select all originals, including excluded photos.",
                    "有 ${e.count} 張相片找不到或無法辨認。請選取全部原相片，包括已剔除的相片。"),e)
            }catch(e:IOException){throw e}
            catch(e:Exception){throw IOException(s.local("Invalid backup"),e)}
        }
        return true
    }
}
