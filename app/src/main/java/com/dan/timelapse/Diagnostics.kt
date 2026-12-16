package com.dan.timelapse

import android.app.AlertDialog
import android.os.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileOutputStream

fun Studio.benchmark(){
    val input=active
    if(input.isEmpty())return message(local("Select JPEGs first"))
    val sizes=listOf(100,500,1000,3000)
    val labels=listOf(say("Once per photo","每張一次")+" · ${input.size}")+sizes.map { count->
        count.toString()+if(count>input.size)say(" · repeats photos"," · 循環讀取") else ""
    }
    AlertDialog.Builder(this).setTitle(local("Benchmark JPEG → Downloads JSON"))
        .setItems(labels.toTypedArray()){_,i->benchmarkFrames(input,if(i==0)input.size else sizes[i-1])}
        .setNegativeButton(local("Cancel"),null).show()
}

internal fun Studio.benchmarkFrames(input:List<Frame>,count:Int){
    require(count>0 && input.isNotEmpty())
    work(true){
        val runtime=Runtime.getRuntime()
        var managed=0L
        var native=0L
        var peakHeat=power.currentThermalStatus
        val times=LongArray(count)
        val samples=JSONArray()
        val report=JSONObject().put("test","JPEG decode and orientation")
            .put("device",Build.MODEL).put("sdk",Build.VERSION.SDK_INT)
            .put("profile",performance).put("frames",count)
            .put("sourceCount",minOf(count,input.size)).put("cycled",count>input.size)
            .put("width",input.first().width).put("height",input.first().height)
            .put("startThermalStatus",peakHeat).put("checkpoints",samples)
        repeat(count){ i->
            progress(i,count)
            val before=SystemClock.elapsedRealtimeNanos()
            val b=reader.bitmap(input[i%input.size],Int.MAX_VALUE)
            try {
                times[i]=SystemClock.elapsedRealtimeNanos()-before
                managed=maxOf(managed,runtime.totalMemory()-runtime.freeMemory())
                native=maxOf(native,Debug.getNativeHeapAllocatedSize())
                peakHeat=maxOf(peakHeat,power.currentThermalStatus)
            }finally { b.recycle() }
            val done=i+1
            if(done==count || done==100 || done==500 || done==1000 || done==3000){
                val elapsed=SystemClock.elapsedRealtime()-start
                samples.put(JSONObject().put("frames",done).put("elapsedMs",elapsed)
                    .put("fps",done*1000.0/maxOf(1L,elapsed))
                    .put("managedBytes",runtime.totalMemory()-runtime.freeMemory())
                    .put("nativeBytes",Debug.getNativeHeapAllocatedSize())
                    .put("freeBytes",filesDir.usableSpace).put("thermalStatus",power.currentThermalStatus))
            }
        }
        val elapsed=SystemClock.elapsedRealtime()-start
        times.sort()
        val median=times[(count-1)/2]/1e6
        val p95=times[(count*95L+99).div(100).toInt()-1]/1e6
        val fps=count*1000.0/maxOf(1L,elapsed)
        report.put("elapsedMs",elapsed).put("fps",fps)
            .put("medianDecodeMs",median).put("p95DecodeMs",p95)
            .put("sampledManagedBytes",managed).put("sampledNativeBytes",native)
            .put("peakThermalStatus",peakHeat).put("endThermalStatus",power.currentThermalStatus)
        val text=say("%d frames · %.2f fps\nMedian %.1f ms · P95 %.1f ms","%d 格 · 每秒 %.2f 格\n中位數 %.1f 毫秒 · 第 95 百分位 %.1f 毫秒")
            .format(count,fps,median,p95)
        publisher.publish("json",text,"Astro-benchmark"){
            FileOutputStream(it.fileDescriptor).use { stream -> stream.write(report.toString(2).toByteArray()) }
        }
        runOnUiThread { summary.text=text }
    }
}
