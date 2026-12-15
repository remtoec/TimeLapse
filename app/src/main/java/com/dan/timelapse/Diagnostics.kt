package com.dan.timelapse

import android.os.*
import org.json.JSONObject
import java.io.FileOutputStream

fun Studio.benchmark(){
    val input=active
    if(input.isEmpty())return
    work(true){
        var managed=0L
        var native=0L
        val runtime=Runtime.getRuntime()
        input.forEachIndexed { i,f ->
            progress(i,input.size)
            val b=reader.bitmap(f,Int.MAX_VALUE)
            managed=maxOf(managed,runtime.totalMemory()-runtime.freeMemory())
            native=maxOf(native,Debug.getNativeHeapAllocatedSize())
            b.recycle()
        }
        val elapsed=SystemClock.elapsedRealtime()-start
        val report=JSONObject().put("test","JPEG decode and orientation")
            .put("device",Build.MODEL).put("sdk",Build.VERSION.SDK_INT)
            .put("profile",performance).put("frames",input.size)
            .put("width",input.first().width).put("height",input.first().height)
            .put("elapsedMs",elapsed).put("fps",input.size*1000.0/maxOf(1L,elapsed))
            .put("sampledManagedBytes",managed).put("sampledNativeBytes",native)
            .put("endThermalStatus",power.currentThermalStatus)
        Export(contentResolver){ check(!cancelled) }.publish("json"){
            FileOutputStream(it.fileDescriptor).use { stream -> stream.write(report.toString(2).toByteArray()) }
        }
        runOnUiThread { summary.text=report.toString(2) }
    }
}
