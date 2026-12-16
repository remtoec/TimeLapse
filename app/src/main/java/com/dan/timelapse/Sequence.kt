package com.dan.timelapse

import android.content.ContentResolver
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.provider.DocumentsContract as Docs
import java.text.SimpleDateFormat
import java.util.Locale
import org.json.JSONArray

data class Frame(val uri:Uri, val name:String, val time:Long, val modified:Long,
                 val width:Int, val height:Int, val orientation:Int, var excluded:Boolean=false) {
    var group=0
    fun json() = JSONArray(listOf(uri.toString(),name,time,modified,width,height,orientation,excluded,group))
    constructor(a:JSONArray):this(Uri.parse(a.getString(0)),a.getString(1),a.getLong(2),a.getLong(3),
        a.getInt(4),a.getInt(5),a.getInt(6),a.getBoolean(7)){ group=a.optInt(8) }
}

private val digits = Regex("[0-9]+")
fun natural(name:String) = digits.replace(name.lowercase(Locale.ROOT)) { it.value.trimStart('0').padStart(24,'0') }

fun List<Frame>.ordered(sort:Int, reverse:Boolean):List<Frame> {
    val names = compareBy<Frame>({ natural(it.name) },{ it.name },{ it.uri.toString() })
    val result = sortedWith(when(sort) {
        0 -> compareBy<Frame>{ if(it.time>0) it.time else it.modified }.then(names)
        2 -> compareBy<Frame>{ it.modified }.then(names)
        else -> names
    })
    return if(reverse) result.reversed() else result
}

class SequenceReader(internal val resolver:ContentResolver,internal val cache:java.io.File) {
    private val date = SimpleDateFormat("yyyy:MM:dd HH:mm:ss",Locale.US).apply { isLenient=false }
    fun scan(uris:List<Uri>, tree:Boolean, progress:(Int,Int)->Unit, skipped:(String)->Unit={}):List<Frame> {
        val items = linkedMapOf<Uri,Pair<String,Long>>()
        val columns = arrayOf("document_id","_display_name","last_modified")
        for(uri in uris.distinct()){
            runCatching { resolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            if(tree) {
                val children = Docs.buildChildDocumentsUriUsingTree(uri,Docs.getTreeDocumentId(uri))
                resolver.query(children,columns,null,null,null)?.use { c ->
                    while(c.moveToNext()){
                        val name=c.getString(1) ?: continue
                        if(name.substringAfterLast('.').lowercase() in listOf("jpg","jpeg"))
                            items[Docs.buildDocumentUriUsingTree(uri,c.getString(0))]=name to c.getLong(2)
                    }
                }
            } else {
                items[uri]=runCatching {
                    resolver.query(uri,null,null,null,null)?.use { c ->
                        check(c.moveToFirst())
                        val i=c.getColumnIndex("last_modified")
                        c.getString(c.getColumnIndexOrThrow("_display_name")) to if(i>=0)c.getLong(i) else 0L
                    }
                }.getOrNull() ?: (uri.lastPathSegment.orEmpty() to 0L)
            }
        }
        return items.entries.mapIndexedNotNull { i,(uri,info) ->
            progress(i,items.size)
            try {
                val opt=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opt) }
                require(opt.outMimeType=="image/jpeg" && opt.outWidth>0 && opt.outHeight>0)
                val exif=runCatching { resolver.openInputStream(uri)?.use { ExifInterface(it) } }.getOrNull()
                val o=exif?.getAttributeInt("Orientation",1) ?: 1
                val sub=exif?.getAttribute("SubSecTimeOriginal").orEmpty().take(3).padEnd(3,'0').toLongOrNull() ?: 0
                val t=runCatching { date.parse(exif?.getAttribute("DateTimeOriginal").orEmpty())!!.time+sub }.getOrDefault(0L)
                Frame(uri,info.first,t,info.second,if(o in 5..8)opt.outHeight else opt.outWidth,
                    if(o in 5..8)opt.outWidth else opt.outHeight,o)
            } catch(_:Exception){ skipped(info.first);null }
        }
    }

    fun fingerprint(f:Frame):String{
        val hash=java.security.MessageDigest.getInstance("SHA-256")
        checkNotNull(resolver.openInputStream(f.uri)).use { input ->
            java.security.DigestInputStream(input,hash).copyTo(sink,128*1024)
        }
        return android.util.Base64.encodeToString(hash.digest(),android.util.Base64.NO_WRAP)
    }
    private val sink=object:java.io.OutputStream(){
        override fun write(b:Int){}
        override fun write(b:ByteArray,off:Int,len:Int){}
    }

    fun bitmap(f:Frame,edge:Int,onHash:((String)->Unit)?=null):Bitmap {
        var sample=1
        while(maxOf(f.width,f.height)/sample>edge && sample<32768) sample*=2
        val b=resolver.openInputStream(f.uri)?.use {
            val options=BitmapFactory.Options().apply { inSampleSize=sample }
            if(onHash==null)BitmapFactory.decodeStream(it,null,options)
            else {
                // Make skips consume the bytes as well. Hash trailing EXIF or padding after EOI.
                val hash=java.security.MessageDigest.getInstance("SHA-256")
                val stream=object:java.security.DigestInputStream(it,hash){
                    override fun skip(n:Long)=0L
                }
                val decoded=BitmapFactory.decodeStream(stream,null,options)
                try {
                    stream.copyTo(sink)
                    onHash(android.util.Base64.encodeToString(hash.digest(),android.util.Base64.NO_WRAP))
                    decoded
                }catch(e:Throwable){ decoded?.recycle();throw e }
            }
        } ?: error("JPEG unavailable • ${f.name}")
        val m=Matrix()
        when(f.orientation){
            2->m.setScale(-1f,1f)
            3->m.setRotate(180f)
            4->m.setScale(1f,-1f)
            5,7->{ m.setRotate(if(f.orientation==5)90f else -90f); m.postScale(-1f,1f) }
            6->m.setRotate(90f)
            8->m.setRotate(-90f)
            else->return b
        }
        return Bitmap.createBitmap(b,0,0,b.width,b.height,m,true).also { if(it!==b)b.recycle() }
    }
}
