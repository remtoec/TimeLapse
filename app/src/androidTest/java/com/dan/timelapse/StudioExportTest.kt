package com.dan.timelapse

import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Exercise the actual Studio action, codec, native trails and MediaStore on a clean emulator. */
class StudioExportTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context=instrumentation.targetContext

    private fun fixture(i:Int):Frame {
        val image=Bitmap.createBitmap(360,480,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(image)
        canvas.drawColor(Color.rgb(8,12,34))
        val paint=Paint().apply { color=Color.rgb(32,94,50) }
        canvas.drawRect(0f,380f,360f,480f,paint)
        paint.color=Color.WHITE
        repeat(24){ n-> canvas.drawCircle(15f+(n*53)%235+i*1.7f,22f+(n*37)%300,3f,paint) }
        paint.color=Color.RED
        canvas.drawRect(0f,0f,70f,56f,paint)
        val file=File(context.cacheDir,"sample-$i.jpg")
        file.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.JPEG,95,it)) }
        image.recycle()
        return Frame(Uri.fromFile(file),file.name,i*1000L,0,360,480,1)
    }

    @Test fun exportPortraitMovies(){
        val frames=List(61,::fixture).also { it[30].excluded=true }
        val modes=listOf(OutputMode.TIMELAPSE,OutputMode.TRAIL_VIDEO,OutputMode.TRAIL_VIDEO,OutputMode.METEORS,OutputMode.TRAILS,OutputMode.COMPOSITE)
        for((j,mode) in modes.withIndex()){
            val studio=instrumentation.startActivitySync(Intent(context,Studio::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
            try {
                instrumentation.waitForIdleSync()
                instrumentation.runOnMainSync {
                    assertEquals(5,studio.movie.mode.count)
                    assertEquals(OutputMode.TIMELAPSE.ordinal,studio.movie.mode.selectedItemPosition)
                    studio.frames=frames
                    studio.show(0)
                    studio.movie.mode.setSelection(mode.ordinal)
                    studio.movie.trails.setSelection(if(j==2)1 else 0)
                    studio.movie.hold.setText("0")
                    studio.movie.duration.setText("2")
                    studio.movie.rate.setText("2")
                    if(mode.sky){
                        val session=Sky(studio.active,.75,2048)
                        session.width=360
                        session.measurements[1]=doubleArrayOf(0.0,0.0,4.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,1.0)
                        session.candidates.add(Streak(1,doubleArrayOf(20.0,30.0,120.0,80.0),1.0,"Manual",true))
                        studio.review.reset(session)
                    }
                }
                instrumentation.waitForIdleSync()
                if(j==0 || j==1){
                    Thread.sleep(400)
                    val shot=instrumentation.uiAutomation.takeScreenshot()
                    if(shot!=null)File(context.filesDir,"screen-$j.png").outputStream().use {
                        shot.compress(Bitmap.CompressFormat.PNG,100,it)
                        shot.recycle()
                    }
                }
                instrumentation.runOnMainSync {
                    assertTrue(studio.workspace.export.isShown)
                    assertEquals(studio.local(if(mode.video)"Export MP4" else "Export photo"),studio.workspace.export.text.toString())
                    studio.workspace.export.performClick()
                }
                val deadline=SystemClock.elapsedRealtime()+90000
                var running=true
                while(running && SystemClock.elapsedRealtime()<deadline){
                    Thread.sleep(150)
                    instrumentation.runOnMainSync { running=studio.busy }
                }
                assertFalse("Export timed out",running)
                val result=checkNotNull(studio.output){ "$mode failed: ${studio.status.text}" }
                try {
                    if(mode.video){
                        assertEquals("video/mp4",result.mime)
                        val retriever=MediaMetadataRetriever()
                        try{
                            retriever.setDataSource(context,result.uri)
                            assertEquals("60",retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
                            val duration=checkNotNull(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                            assertTrue("Duration $duration",duration in 1960L..2040L)
                            val image=checkNotNull(retriever.frameAtTime)
                            assertEquals(360,image.width);assertEquals(480,image.height)
                            assertTrue("Upside down or missing red patch",Color.red(image.getPixel(28,28))>150)
                            image.recycle()
                        }finally{ retriever.release() }
                        context.contentResolver.openInputStream(result.uri)!!.use { source ->
                            File(context.filesDir,"movie-$j.mp4").outputStream().use { source.copyTo(it) }
                        }
                    }else{
                        val photo=context.contentResolver.openInputStream(result.uri)!!.use { BitmapFactory.decodeStream(it) }!!
                        assertEquals(480,photo.height)
                        photo.recycle()
                    }
                }finally{ context.contentResolver.delete(result.uri,null,null) }
            }finally{
                instrumentation.runOnMainSync { studio.finish() }
                instrumentation.waitForIdleSync()
            }
        }
    }
}
