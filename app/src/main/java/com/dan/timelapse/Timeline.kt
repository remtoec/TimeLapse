package com.dan.timelapse

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import java.util.concurrent.atomic.AtomicLong

/** A request owns its callbacks only until the next scrub, crop or rendered result. */
internal class PreviewRequests {
    private val current=AtomicLong()
    fun next()=current.incrementAndGet()
    fun owns(ticket:Long)=current.get()==ticket
}

/** Only sampled, oriented thumbnails enter this cache. ImageViews can outlive eviction. */
internal class Timeline {
    private val requests=PreviewRequests()
    private val bytes=(Runtime.getRuntime().maxMemory()/64).coerceIn(512L*1024,4L*1024*1024).toInt()
    private val cache=object:LruCache<Uri,Bitmap>(bytes){
        override fun sizeOf(key:Uri,value:Bitmap)=value.allocationByteCount
    }
    fun thumbnail(frame:Frame)=cache.get(frame.uri)
    fun next()=requests.next()
    fun owns(id:Long)=requests.owns(id)
    fun trim()=cache.evictAll()
    @Synchronized fun reset(){
        next()
        cache.evictAll()
    }
    @Synchronized fun remember(id:Long,frame:Frame,thumb:Bitmap){
        if(owns(id))cache.put(frame.uri,thumb)
    }
}
