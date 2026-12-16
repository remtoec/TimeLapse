package com.dan.timelapse

import android.graphics.Bitmap
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer

/** Decode each neighbour once. Spool in tile order so reduction reads adjacent bytes. */
internal fun Sky.robustBackground(
    reader:SequenceReader, dst:Bitmap, samples:List<Int>, limit:Int,
    clip:Boolean, ground:Boolean, progress:(Int,Int)->Unit
){
    val count=samples.size
    require(count in 2..8) { "Need at least two aligned photos besides the reference · 除參考相片外，最少要兩張已對齊的相片" }
    val cache=reader.cache
    val stride=dst.width*4
    val bytes=stride.toLong()*dst.height*count
    require(cache.usableSpace>=bytes+128L*1024*1024) { "Free space required · 所需可用空間 ${bytes/1048576+129} MiB" }
    val height=(8*1024*1024/(stride*count)).coerceIn(1,128)
    val buffer=ByteBuffer.allocateDirect(stride*height*count)
    val tiles=(dst.height+height-1)/height
    val total=tiles*(count+1)
    val tmp=File.createTempFile("sky",".rgba",cache)
    try {
        RandomAccessFile(tmp,"rw").use { file->
            // Linux keeps this descriptor valid and releases storage even on process death.
            check(tmp.delete())
            val channel=file.channel
            samples.forEachIndexed { k,i->
                progress(k*tiles,total)
                val src=reader.bitmap(frames[i],limit)
                try {
                    require(src.width==dst.width && src.height==dst.height)
                    val h=transform(i,dst.width)
                    for(y in 0 until dst.height step height){
                        progress(k*tiles+y/height,total)
                        val rows=minOf(height,dst.height-y)
                        buffer.clear()
                        buffer.limit(stride*rows)
                        Astro.sampleRows(src,buffer,y,rows,h,horizon,tilt,ground)
                        channel.position((y.toLong()*count+k*rows)*stride)
                        while(buffer.hasRemaining())check(channel.write(buffer)>0)
                    }
                } finally { src.recycle() }
            }
            channel.position(0)
            for(y in 0 until dst.height step height){
                progress(count*tiles+y/height,total)
                val rows=minOf(height,dst.height-y)
                buffer.clear()
                buffer.limit(rows*stride*count)
                while(buffer.hasRemaining())check(channel.read(buffer)>0)
                Astro.mergeRows(dst,buffer,y,rows,count,clip)
            }
        }
    } finally { tmp.delete() }
}
