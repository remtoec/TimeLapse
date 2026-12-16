package com.dan.timelapse

import android.content.*
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import java.io.FileOutputStream

data class SavedMedia(val uri:android.net.Uri,val mime:String,val path:String,val details:String)
class Export(private val resolver:ContentResolver,private val checkCancelled:()->Unit,
             private val completed:(SavedMedia)->Unit={}) {
    fun publish(extension:String,details:String="",prefix:String="TimeLapse",pending:(android.net.Uri)->Unit={},write:(ParcelFileDescriptor)->Unit){
        val video=extension=="mp4"
        val collection=when(extension){
            "mp4"->MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            "json"->MediaStore.Downloads.EXTERNAL_CONTENT_URI
            else->MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val directory=when(extension){ "mp4"->"Movies";"json"->"Download";else->"Pictures" }
        val name="${prefix}_${System.currentTimeMillis()}.$extension"
        val values=ContentValues().apply {
            put("_display_name",name)
            put("relative_path","$directory/TimeLapse")
            put("mime_type",when(extension){ "mp4"->"video/mp4";"json"->"application/json";"png"->"image/png";else->"image/jpeg" })
            put("is_pending",1)
        }
        checkCancelled()
        val uri=checkNotNull(resolver.insert(collection,values))
        try {
            pending(uri)
            checkNotNull(resolver.openFileDescriptor(uri,if(video)"rw" else "w")).use(write)
            checkCancelled()
            check(resolver.update(uri,ContentValues().apply { put("is_pending",0) },null,null)==1)
        }catch(e:Throwable){
            runCatching { resolver.delete(uri,null,null) }
            throw e
        }
        completed(SavedMedia(uri,values.getAsString("mime_type"),"$directory/TimeLapse/$name",details))
    }
    fun photo(b:Bitmap,png:Boolean)=publish(if(png)"png" else "jpg"){
        FileOutputStream(it.fileDescriptor).use { out ->
            check(b.compress(if(png)Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,98,out))
        }
    }
}
