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
        if(i==1){
            paint.color=Color.rgb(215,225,255)
            paint.strokeWidth=4f
            canvas.drawLine(270f,100f,330f,220f,paint)
        }
        val file=File(context.cacheDir,"sample-$i.jpg")
        file.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.JPEG,95,it)) }
        image.recycle()
        return Frame(Uri.fromFile(file),file.name,i*1000L,0,360,480,1)
    }

    // The foreground stays fixed as stars shift. Only the middle JPEG has a blue streak.
    private fun night(i:Int):Frame {
        val b=Bitmap.createBitmap(360,480,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        canvas.drawColor(Color.rgb(12,18,29))
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        val rng=java.util.Random(532)
        repeat(180){
            val v=rng.nextInt(140)+100
            paint.color=Color.rgb(v,v,v)
            canvas.drawCircle(rng.nextFloat()*328+8+8*i,rng.nextFloat()*340+8,1.35f,paint)
        }
        paint.color=Color.rgb(68,72,79)
        paint.strokeWidth=2f
        canvas.drawLine(307f,296f,328f,390f,paint)
        canvas.drawLine(318f,345f,342f,305f,paint)
        if(i==1){
            paint.color=Color.rgb(34,58,108)
            paint.strokeWidth=1.7f
            canvas.drawLine(165f,187f,201f,267f,paint)
        }
        paint.color=Color.rgb(30+i*45,80,25)
        paint.style=Paint.Style.FILL
        canvas.drawRect(0f,440f,360f,480f,paint)
        val file=File(context.cacheDir,"night-$i.jpg")
        file.outputStream().use { assertTrue(b.compress(Bitmap.CompressFormat.JPEG,98,it)) }
        b.recycle()
        return Frame(Uri.fromFile(file),file.name,i*1000L,0,360,480,1)
    }

    private fun landscape(i:Int):Frame {
        val b=Bitmap.createBitmap(288,216,Bitmap.Config.ARGB_8888)
        val c=Canvas(b)
        c.drawColor(Color.rgb(28,45,68))
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        val rng=java.util.Random(867L+i)
        if(i!=5){
            paint.color=Color.WHITE
            repeat(90){ c.drawCircle(rng.nextFloat()*288,rng.nextFloat()*130,.8f,paint) }
            val shift=if(i%2==0)0f else 44f
            paint.color=Color.rgb(7,12,20)
            c.drawPath(Path().apply {
                moveTo(0f,170f);lineTo(50f+shift,123f);lineTo(102f+shift,169f)
                lineTo(172f+shift,138f);lineTo(235f+shift,178f);lineTo(288f,140f)
                lineTo(288f,216f);lineTo(0f,216f);close()
            },paint)
            paint.color=Color.rgb(110+i*4,120,140)
            c.drawRect(90f+shift,165f,136f+shift,193f,paint)
        }
        val file=File(context.cacheDir,"view-$i.jpg")
        file.outputStream().use { assertTrue(b.compress(Bitmap.CompressFormat.JPEG,97,it)) }
        b.recycle()
        return Frame(Uri.fromFile(file),file.name,i*1000L,0,288,216,1)
    }

    private fun groupImport(studio:Studio){
        val input=List(6,::landscape)
        input[2].excluded=true
        val dir=File(context.cacheDir,"group-check")
        val interrupted=FramingJournal(dir)
        val plan=org.json.JSONObject().put("sequence",org.json.JSONArray(input.map { it.json() }))
        interrupted.start(plan)
        val failure=runCatching {
            interrupted.group(plan,studio.reader,"changed"){ i,_-> if(i==3)error("interrupt") }
        }.exceptionOrNull()
        assertEquals("interrupt",failure?.message)
        val file=File(checkNotNull(input.first().uri.path))
        val original=file.readBytes()
        try {
            file.appendBytes(byteArrayOf(7))
            val wrong=runCatching {
                interrupted.group(interrupted.load(),studio.reader,"changed"){_,_->}
            }.exceptionOrNull()
            assertTrue(wrong?.message?.contains("changed")==true)
        }finally { file.writeBytes(original) }
        val resumed=FramingJournal(dir)
        val replay=resumed.load()
        val groups=resumed.group(replay,studio.reader,"changed"){_,_->}
        assertArrayEquals(intArrayOf(1,2,1,2,1,3),groups)
        assertTrue(replay.getJSONArray("sequence").getJSONArray(2).getBoolean(7))
        resumed.discard()
        assertFalse(resumed.pending)
        instrumentation.runOnMainSync {
            studio.compositions.replace(input)
            studio.compositions.groupButton.performClick()
        }
        waitForJob(studio)
        val auto=org.json.JSONObject(studio.latestScan.readText()).getJSONArray("sequence")
        assertEquals(listOf(1,2,1,2,1,3),List(auto.length()){auto.getJSONArray(it).getInt(8)})
        screen(studio,6)
        instrumentation.runOnMainSync {
            assertEquals(listOf(1,2,1,2,1,3),studio.frames.map { it.group })
        }
        clickOption("view-0.jpg")
        instrumentation.runOnMainSync {
            assertEquals(listOf(input[0],input[2],input[4]),studio.frames)
            assertEquals(listOf(input[0],input[4]),studio.active)
            studio.save()
        }
        waitForJob(studio)
        instrumentation.runOnMainSync { studio.compositions.replace(listOf(input[5]));studio.open() }
        waitForJob(studio)
        instrumentation.runOnMainSync {
            assertEquals(listOf("view-0.jpg","view-4.jpg"),studio.active.map { it.name })
            studio.compositions.groupButton.performClick()
        }
        clickOption("Show all")
        instrumentation.runOnMainSync {
            assertEquals(6,studio.frames.size)
            assertEquals(5,studio.active.size)
            assertTrue(studio.frames[2].excluded)
        }
        val codec=PortableProject({checkNotNull(context.contentResolver.openInputStream(it))},{_,_->},{false})
        val json=PortableProject.read(codec.encode(org.json.JSONObject(studio.project.readText())).inputStream())
        val linked=codec.relink(json,input.reversed())
        assertEquals(1,linked.getInt("group"))
        assertTrue(linked.getJSONArray("sequence").getJSONArray(2).getBoolean(7))
        assertEquals(2,linked.getJSONArray("sequence").getJSONArray(1).getInt(8))
    }

    private fun waitForJob(studio:Studio){
        val deadline=SystemClock.elapsedRealtime()+90000
        var running=true
        while(running && SystemClock.elapsedRealtime()<deadline){
            Thread.sleep(150)
            instrumentation.runOnMainSync { running=studio.busy }
        }
        assertFalse("Processing timed out",running)
    }

    private fun portable(studio:Studio,source:List<Frame>){
        val codec=PortableProject({ checkNotNull(context.contentResolver.openInputStream(it)) },{_,_->},{false})
        lateinit var snapshot:org.json.JSONObject
        instrumentation.runOnMainSync {
            studio.movie.rate.setText("41")
            snapshot=studio.compositions.project().put("options",studio.projectOptions())
            studio.movie.rate.setText("7")
        }
        val data=codec.encode(snapshot)
        assertFalse(String(data).contains(context.cacheDir.path))
        assertFalse(String(data).contains("file:"))
        val moved=source.mapIndexed { i,f->
            val copy=File(context.cacheDir,"moved-$i.jpg")
            File(checkNotNull(f.uri.path)).copyTo(copy,true)
            f.copy(uri=Uri.fromFile(copy),name=copy.name)
        }.reversed()
        fun parse()=PortableProject.read(data.inputStream())
        val incomplete=runCatching { codec.relink(parse(),moved.drop(1)) }.exceptionOrNull()
        assertTrue(incomplete is PortableProject.MissingPhotos)
        val corrupt=parse()
        corrupt.getJSONObject("sky").put("reference",999)
        assertTrue(runCatching { codec.relink(corrupt,moved) }.isFailure)
        val cancelled=PortableProject({ checkNotNull(context.contentResolver.openInputStream(it)) },{_,_->},{true})
        assertTrue(runCatching { cancelled.relink(parse(),moved) }.isFailure)
        val saved=studio.project.readText()
        val auto=studio.latestScan.readText()
        var result:SavedMedia?=null
        Export(context.contentResolver,{}){result=it}.publish("json",prefix="Astro-project"){ fd->
            java.io.FileOutputStream(fd.fileDescriptor).use { it.write(data) }
        }
        val file=checkNotNull(result)
        try {
            val backup=checkNotNull(context.contentResolver.openInputStream(file.uri)).use { PortableProject.read(it) }
            val linked=codec.relink(backup,moved)
            instrumentation.runOnMainSync { studio.compositions.replace(listOf(source.first())) }
            studio.compositions.restore(linked)
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                assertEquals(moved.reversed(),studio.frames)
                assertEquals("41",studio.movie.rate.text.toString())
                assertEquals(1,studio.finder.accepted)
                assertTrue(checkNotNull(studio.review.sky).tilt>.09)
                val session=checkNotNull(studio.review.sky)
                val settings=checkNotNull(session.settings)
                assertEquals(DETECTOR_VERSION,settings.version)
                assertEquals(0,settings.choice)
                val legacy=session.json().also { it.remove("detector") }
                assertNull(Sky.restore(legacy,session.frames).settings)
                val savedThreshold=studio.review.noise.text.toString()
                studio.review.noise.setText(if(settings.threshold==1)"2" else "1")
                assertTrue(studio.review.scanSummary().contains("Detection threshold"))
                studio.review.noise.setText(savedThreshold)
                assertEquals(1,studio.finder.accepted)
                assertEquals("Choose merge",studio.workspace.primary.text.toString())
            }
            assertEquals(saved,studio.project.readText())
            assertEquals(auto,studio.latestScan.readText())
        }finally { context.contentResolver.delete(file.uri,null,null) }
    }

    private fun recovery(studio:Studio,source:List<Frame>){
        val completed=studio.latestScan.readText()
        val plan=org.json.JSONObject(completed)
        val expected=Sky.restore(plan.getJSONObject("sky"),source)
        plan.remove("sky")
        assertEquals(0,plan.getInt("choice"))
        studio.journal.start(plan)
        fun interrupt(at:Int){
            val store=studio.journal
            store.verify(studio.reader,source,"changed"){_,_->}
            val scan=Sky(source,expected.horizon,expected.edge,expected.tilt)
            val failure=runCatching {
                scan.analyze(studio.reader,0,null,plan.getDouble("threshold"),store){ i,_->
                    if(i==at)error("interrupted")
                }
            }.exceptionOrNull()
            assertEquals("interrupted",failure?.message)
            assertTrue(studio.journal.pending)
            assertEquals(completed,studio.latestScan.readText())
        }
        interrupt(1)
        val jpeg=File(checkNotNull(source.first().uri.path))
        val bytes=jpeg.readBytes()
        try {
            jpeg.appendBytes(byteArrayOf(1))
            instrumentation.runOnMainSync { studio.review.process(null) }
            waitForJob(studio)
            assertTrue(studio.status.text.toString(),studio.status.text.contains("JPEG changed"))
            assertTrue(studio.journal.pending)
            assertEquals(completed,studio.latestScan.readText())
        }finally { jpeg.writeBytes(bytes) }
        interrupt(5)
        val reloaded=studio.journal
        reloaded.verify(studio.reader,source,"changed"){_,_->}
        reloaded.quality(0){ error("quality recomputed") }
        val cached=if(expected.reference==0)1 else 0
        reloaded.match(cached,expected.reference){ error("alignment recomputed") }
        instrumentation.runOnMainSync { studio.review.process(null) }
        waitForJob(studio)
        assertFalse(studio.status.text.toString(),studio.journal.pending)
        val actual=checkNotNull(studio.review.sky)
        assertEquals(expected.reference,actual.reference)
        assertEquals(expected.measurements.keys,actual.measurements.keys)
        for((i,m) in expected.measurements)assertArrayEquals(m,actual.measurements.getValue(i),.00001)
        assertEquals(expected.json().getJSONArray("candidates").toString(),actual.json().getJSONArray("candidates").toString())
    }

    private fun findMeteor(studio:Studio){
        val source=List(3,::night)
        instrumentation.runOnMainSync {
            studio.frames=source
            studio.show(0)
            studio.movie.mode.setSelection(OutputMode.FINDER.ordinal)
        }
        instrumentation.waitForIdleSync()
        Thread.sleep(600)
        instrumentation.runOnMainSync {
            val image=studio.image
            val rect=image.viewRect
            assertTrue(studio.workspace.guidingSky && rect.width()>0)
            fun drag(x:Float,dy:Float){
                val down=SystemClock.uptimeMillis()
                val y=rect.top+studio.review.line.height(x.toDouble()).toFloat()*rect.height()
                for(action in listOf(0,2,1)){
                    val event=android.view.MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                        rect.left+x*rect.width(),y+if(action==0)0f else dy*rect.height(),0)
                    image.dispatchTouchEvent(event)
                    event.recycle()
                }
            }
            drag(.5f,-.02f)
            assertEquals(.73,studio.review.line.centre,.001)
            drag(.91f,.04f)
            assertTrue(studio.review.line.tilt>.09)
        }
        screen(studio,7)
        instrumentation.runOnMainSync { studio.workspace.showGuide() }
        screen(studio,8)
        clickOption("Got it")
        instrumentation.runOnMainSync {
            assertEquals("Scan",studio.workspace.primary.text.toString())
            studio.workspace.primary.performClick()
        }
        waitForJob(studio)
        val manual=studio.project.readText()
        recovery(studio,source)
        instrumentation.runOnMainSync {
            assertNotNull(studio.review.sky)
            studio.review.reset(null)
            studio.open(studio.latestScan)
        }
        waitForJob(studio)
        assertEquals(manual,studio.project.readText())
        screen(studio,5)
        maskChecks(studio)
        lateinit var queue:android.app.AlertDialog
        instrumentation.runOnMainSync { queue=studio.finder.openQueue(checkNotNull(studio.review.sky)) }
        screen(studio,15)
        instrumentation.runOnMainSync { queue.dismiss() }
        instrumentation.runOnMainSync { studio.review.crop(true,true) }
        waitForJob(studio)
        assertTrue(studio.info.text.toString(),studio.info.text.contains("aligned base"))
        screen(studio,9)
        instrumentation.runOnMainSync {
            val sky=checkNotNull(studio.review.sky){ studio.status.text.toString() }
            assertEquals(setOf(1),sky.candidates.map { it.frame }.toSet())
            assertTrue(sky.candidates.all { it.line[0]<220 && it.line[2]<220 })
            assertEquals(source[1],studio.current)
            assertTrue(sky.tilt>.09)
            assertEquals(sky.tilt,studio.review.line.tilt,.0001)
            assertEquals(0,studio.finder.accepted)
            assertEquals("Photo list",studio.workspace.primary.text.toString())
            studio.finder.decide(false)
            assertEquals(0,studio.finder.accepted)
            studio.finder.decide(true)
            assertEquals(1,studio.finder.accepted)
            studio.review.history(studio.review.undo,studio.review.redo)
            assertEquals(0,studio.finder.accepted)
            assertNotNull(studio.review.selected)
            studio.review.history(studio.review.redo,studio.review.undo)
            assertEquals(1,studio.finder.accepted)
            assertEquals("Choose merge",studio.workspace.primary.text.toString())
            val saved=Sky.restore(sky.json(),source)
            assertTrue(saved.candidates.any { it.accepted && it.reviewed })
            assertTrue(source.none { it.excluded })
        }
        portable(studio,source)
        instrumentation.runOnMainSync {
            studio.workspace.primary.performClick()
        }
        instrumentation.waitForIdleSync()
        clickOption("Meteor Composite · Add")
    }

    private fun clickOption(label:String){
        val ui=instrumentation.uiAutomation
        val choice=checkNotNull((1..50).firstNotNullOfOrNull {
            Thread.sleep(100)
            val root=ui.rootInActiveWindow ?: return@firstNotNullOfOrNull null
            // Cold software-rendered AVDs sometimes show a launcher ANR above our dialog.
            // Never dismiss an Astro failure or another application's dialog.
            if(root.packageName?.toString()=="android" &&
                root.findAccessibilityNodeInfosByText("Pixel Launcher").isNotEmpty()){
                root.findAccessibilityNodeInfosByText("Wait").firstOrNull {
                    it.text?.toString()=="Wait" && it.isClickable
                }?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
                return@firstNotNullOfOrNull null
            }
            root.findAccessibilityNodeInfosByText(label).firstOrNull()
        }){ "Missing option $label" }
        var clickable:android.view.accessibility.AccessibilityNodeInfo=choice
        while(!clickable.isClickable)clickable=checkNotNull(clickable.parent)
        assertTrue(clickable.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))
        Thread.sleep(500)
        instrumentation.waitForIdleSync()
    }

    private fun maskChecks(studio:Studio){
        val sky=checkNotNull(studio.review.sky)
        val photo=studio.reader.bitmap(sky.ref,2048)
        lateinit var dialog:MaskDialog
        instrumentation.runOnMainSync {
            val area=Patch(2,.02f,listOf(PointF(.1f,.1f),PointF(.7f,.1f),PointF(.7f,.6f),PointF(.1f,.6f)))
            val hole=Patch(1,.06f,listOf(PointF(.4f,.4f)))
            val dot=Patch(0,.05f,listOf(PointF(.8f,.4f)))
            val patches=listOf(area,hole,dot)
            val base=Bitmap.createBitmap(100,100,Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            val out=base.copy(Bitmap.Config.ARGB_8888,true)
            for(invert in listOf(false,true)){
                sky.protection=Protection(patches,invert)
                val restored=Sky.restore(sky.json(),sky.frames)
                out.eraseColor(Color.BLUE)
                restored.protect(out,base)
                val fixed=if(invert)Color.BLUE else Color.RED
                assertEquals(fixed,out.getPixel(20,20))
                assertEquals(fixed,out.getPixel(80,40))
                assertNotEquals(fixed,out.getPixel(40,40))
                assertEquals(Color.BLUE,out.getPixel(45,90))
                restored.protect(out,base,true)
                assertEquals(Color.TRANSPARENT,out.getPixel(if(invert)40 else 80,40))
            }
            base.recycle();out.recycle()
            sky.protection=Protection()
            dialog=MaskDialog(studio,sky,photo)
            dialog.show()
        }
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync {
            val v=dialog.preview
            listOf(0,2,1).forEachIndexed { i,action->
                val event=android.view.MotionEvent.obtain(0,0,action,v.width*.72f,v.height*(.49f+i*.07f),0)
                v.dispatchTouchEvent(event)
                event.recycle()
            }
        }
        screen(studio,14)
        instrumentation.runOnMainSync {
            dialog.cancel()
            assertTrue(sky.protection.patches.isEmpty())
        }
    }

    private fun screen(studio:Studio,id:Int,wide:Boolean=false){
        val ui=instrumentation.uiAutomation
        assertTrue(ui.setRotation(if(wide)android.app.UiAutomation.ROTATION_FREEZE_90 else android.app.UiAutomation.ROTATION_FREEZE_0))
        Thread.sleep(1600)
        instrumentation.waitForIdleSync()
        val shot=checkNotNull(ui.takeScreenshot())
        File(context.filesDir,"screen-$id.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG,100,it) }
        assertEquals(if(wide)2340 else 1080,shot.width)
        assertEquals(if(wide)1080 else 2340,shot.height)
        shot.recycle()
        instrumentation.runOnMainSync {
            val button=studio.workspace.primary
            val rect=Rect()
            assertTrue("Export rect missing at screen $id, button ${button.width} x ${button.height}",button.getGlobalVisibleRect(rect))
            assertEquals(button.height,rect.height())
            assertEquals(button.width,rect.width())
            assertTrue(studio.movie.mode.isShown)
        }
    }

    // Invoked only on the disposable CI emulator after the ordinary export suite.
    private fun movieBoundary(studio:Studio,seed:Boolean){
        val marker=File(context.filesDir,"video-kill-ready")
        if(seed){
            val frames=List(61,::fixture).also { it[30].excluded=true }
            instrumentation.runOnMainSync {
                studio.compositions.replace(frames)
                studio.movie.rate.setText("3")
                studio.movie.hold.setText("0")
                studio.movie.launch(false)
            }
            val deadline=SystemClock.elapsedRealtime()+15000
            while(!studio.videoRestart.pending && SystemClock.elapsedRealtime()<deadline)Thread.sleep(10)
            assertTrue(studio.videoRestart.pending)
            instrumentation.runOnMainSync { ScanJob.pause(studio,true) }
            marker.writeText(android.os.Process.myPid().toString())
            Thread.sleep(45000)
            error("Emulator driver should interrupt video export")
        }
        assertNotEquals(marker.readText(),android.os.Process.myPid().toString())
        assertTrue(studio.videoRestart.pending)
        instrumentation.runOnMainSync { studio.videoRestart.restore() }
        waitForJob(studio)
        assertEquals(60,studio.active.size)
        assertTrue(studio.frames[30].excluded)
        assertEquals("3",studio.movie.rate.text.toString())
        assertEquals(OutputMode.TIMELAPSE.ordinal,studio.movie.mode.selectedItemPosition)
        instrumentation.runOnMainSync { studio.movie.launch(false) }
        instrumentation.waitForIdleSync()
        clickOption("Export MP4")
        waitForJob(studio)
        val video=checkNotNull(studio.output){studio.status.text.toString()}
        val retriever=MediaMetadataRetriever()
        try{
            retriever.setDataSource(context,video.uri)
            assertEquals("60",retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
            assertFalse(studio.videoRestart.pending)
        }finally {
            retriever.release()
            context.contentResolver.delete(video.uri,null,null)
            marker.delete()
        }
    }
    private fun processBoundary(stage:String){
        val studio=instrumentation.startActivitySync(Intent(context,Studio::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
        try {
            if(stage.startsWith("movie-"))return movieBoundary(studio,stage=="movie-seed")
            val plan=org.json.JSONObject(File(context.filesDir,"expected-scan.json").readText())
            val expected=plan.getJSONObject("sky")
            if(stage=="seed"){
                val source=List(3,::night)
                plan.remove("sky")
                val journal=studio.journal
                journal.start(plan)
                val sky=Sky(source,plan.getDouble("centre"),plan.getInt("edge"),plan.getDouble("tilt"))
                sky.analyze(studio.reader,plan.getInt("choice"),null,plan.getDouble("threshold"),journal){ i,_->
                    if(i==5){
                        File(context.filesDir,"kill-ready").writeText(android.os.Process.myPid().toString())
                        Thread.sleep(45000)
                        error("Expected a force-stop from the emulator driver")
                    }
                }
                error("No checkpoint reached")
            }
            assertEquals("restore",stage)
            val marker=File(context.filesDir,"kill-ready")
            assertNotEquals(marker.readText(),android.os.Process.myPid().toString())
            assertTrue(studio.journal.pending)
            instrumentation.runOnMainSync { studio.review.process(null) }
            waitForJob(studio)
            val restored=checkNotNull(studio.review.sky){ studio.status.text.toString() }
            assertEquals(expected.getInt("reference"),restored.reference)
            assertEquals(expected.getJSONArray("candidates").toString(),restored.json().getJSONArray("candidates").toString())
            assertFalse(studio.journal.pending)
            marker.delete()
        }finally { instrumentation.runOnMainSync { studio.finish() } }
    }

    @Test fun exportPortraitMovies(){
        InstrumentationRegistry.getArguments().getString("boundary")?.let { processBoundary(it);return }
        assertEquals("com.dan.timelapse.astro",context.packageName)
        assertEquals("TimeLapse Astro",context.getString(R.string.app_name))
        val frames=List(61,::fixture).also { it[30].excluded=true }
        val modes=listOf(OutputMode.TIMELAPSE,OutputMode.TRAIL_VIDEO,OutputMode.TRAIL_VIDEO,OutputMode.METEORS,OutputMode.TRAILS,OutputMode.COMPOSITE)
        for((j,mode) in modes.withIndex()){
            val studio=instrumentation.startActivitySync(Intent(context,Studio::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
            try {
                instrumentation.waitForIdleSync()
                if(j==0){
                    instrumentation.runOnMainSync {
                        assertEquals("Folder",studio.workspace.primary.text.toString())
                        assertEquals("Pick photos",studio.workspace.secondary.text.toString())
                    }
                    screen(studio,3)
                    groupImport(studio)
                }
                if(mode==OutputMode.COMPOSITE)findMeteor(studio)
                else instrumentation.runOnMainSync {
                    assertEquals(6,studio.movie.mode.count)
                    assertEquals(OutputMode.TIMELAPSE.ordinal,studio.movie.mode.selectedItemPosition)
                    studio.compositions.replace(frames)
                    studio.show(15)
                    studio.movie.mode.setSelection(mode.ordinal)
                    studio.movie.trails.setSelection(if(j==2)1 else 0)
                    studio.movie.hold.setText("0")
                    studio.movie.duration.setText("2")
                    studio.movie.rate.setText("2")
                    if(mode.sky){
                        studio.movie.meteor.setSelection(2)
                        studio.movie.compact.isChecked=true
                        studio.movie.overlap.setText("1")
                        studio.movie.fadeIn.setText("200")
                        studio.movie.fadeOut.setText("300")
                        studio.movie.visible.setText("1000")
                        studio.movie.brightness.setText("85")
                        val session=Sky(studio.active,.75,2048)
                        session.width=360
                        session.measurements[1]=doubleArrayOf(0.0,0.0,4.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,1.0)
                        session.candidates.add(Streak(1,doubleArrayOf(270.0,100.0,330.0,220.0),1.0,"Manual",true))
                        studio.review.reset(session)
                    }
                }
                instrumentation.waitForIdleSync()
                if(j==0){
                    screen(studio,0)
                    instrumentation.runOnMainSync {
                        assertTrue(studio.thumbnails[2].isShown)
                        studio.workspace.select(2)
                    }
                    screen(studio,12)
                    instrumentation.runOnMainSync {
                        assertFalse(studio.thumbnails[2].isShown)
                        studio.workspace.select(1)
                    }
                    screen(studio,13)
                    instrumentation.runOnMainSync { studio.workspace.select(0) }
                    instrumentation.runOnMainSync {
                        val cached=checkNotNull(studio.timeline.thumbnail(frames[15]))
                        studio.show(16)
                        assertSame(cached,(studio.thumbnails[1].drawable as android.graphics.drawable.BitmapDrawable).bitmap)
                        studio.show(15)
                        assertSame(cached,studio.image.getBitmap())
                    }
                }
                if(j==3){
                    instrumentation.runOnMainSync { studio.workspace.select(1) }
                    screen(studio,10)
                }
                if(j==1){
                    screen(studio,1)
                    val height=studio.image.height
                    instrumentation.runOnMainSync {
                        assertFalse(studio.movie.size.isShown)
                        studio.movie.outputPanel.performClick()
                        assertTrue(studio.movie.size.isShown)
                        studio.layout.grip.performClick()
                        studio.layout.grip.performClick()
                    }
                    screen(studio,11)
                    assertTrue(studio.image.height<height)
                    instrumentation.runOnMainSync {
                        studio.layout.grip.performClick()
                        studio.movie.outputPanel.performClick()
                        assertFalse(studio.movie.size.isShown)
                    }
                    screen(studio,2,true)
                    screen(studio,4)
                }
                instrumentation.runOnMainSync {
                    assertTrue(studio.workspace.primary.isShown)
                    assertEquals(studio.local(if(mode.video)"Export MP4" else "Export photo"),studio.workspace.primary.text.toString())
                    studio.workspace.primary.performClick()
                }
                waitForJob(studio)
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
                            if(mode==OutputMode.METEORS){
                                fun peak(i:Int):Int{
                                    val picture=checkNotNull(retriever.getFrameAtIndex(i))
                                    try { return (297..303).maxOf { x-> Color.green(picture.getPixel(x,160)) } }
                                    finally { picture.recycle() }
                                }
                                val full=peak(12)
                                assertTrue("Peak $full",full>110)
                                assertTrue(peak(0)<full-45)
                                assertTrue(peak(28)<full-45)
                                assertTrue(peak(40)<45)
                            }
                        }finally{ retriever.release() }
                        context.contentResolver.openInputStream(result.uri)!!.use { source ->
                            File(context.filesDir,"movie-$j.mp4").outputStream().use { source.copyTo(it) }
                        }
                    }else{
                        val photo=context.contentResolver.openInputStream(result.uri)!!.use { BitmapFactory.decodeStream(it) }!!
                        assertEquals(480,photo.height)
                        if(mode==OutputMode.COMPOSITE){
                            val offset=8*(studio.review.sky!!.reference-1)
                            val bright=(195..259).count { y->
                                val x=165+offset+(y-187)*36/80
                                (x-2..x+2).any {
                                    val pixel=photo.getPixel(it,y)
                                    Color.blue(pixel)>50 && Color.blue(pixel)>Color.red(pixel)+20
                                }
                            }
                            assertTrue("Merged blue streak missing: $bright",bright>40)
                        }
                        photo.recycle()
                    }
                }finally{ context.contentResolver.delete(result.uri,null,null) }
            }finally{
                instrumentation.runOnMainSync { studio.finish() }
                instrumentation.waitForIdleSync()
            }
        }
        replaceScreenDuringScan()
        // Grouping intentionally replaces Last scan. Keep the process-test oracle independent.
        File(context.filesDir,"scan.json").copyTo(File(context.filesDir,"expected-scan.json"),true)
        replaceScreenDuringGrouping()
        replaceScreenDuringVideo()
    }

    private fun replaceScreenDuringVideo(){
        fun launch()=instrumentation.startActivitySync(Intent(context,Studio::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
        val first=launch()
        val input=List(31,::fixture).also { it[15].excluded=true }
        instrumentation.runOnMainSync {
            first.compositions.replace(input)
            first.movie.rate.setText("3")
            first.movie.hold.setText("0")
            first.movie.launch(false)
        }
        val deadline=SystemClock.elapsedRealtime()+15000
        while(!first.videoRestart.pending && SystemClock.elapsedRealtime()<deadline)Thread.sleep(10)
        assertTrue(first.videoRestart.pending)
        instrumentation.runOnMainSync {
            ScanJob.pause(first,true)
            first.finish()
        }
        instrumentation.waitForIdleSync()
        val next=launch()
        try {
            instrumentation.runOnMainSync {
                assertTrue(next.busy && next.paused)
                ScanJob.cancel(first)
                ScanJob.pause(next,false)
            }
            waitForJob(next)
            val result=checkNotNull(next.output){ next.status.text.toString() }
            val retriever=MediaMetadataRetriever()
            try {
                retriever.setDataSource(context,result.uri)
                assertEquals("30",retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT))
                assertFalse(next.videoRestart.pending)
                instrumentation.runOnMainSync {
                    assertEquals(30,next.active.size)
                    assertTrue(next.frames[15].excluded)
                    assertEquals("3",next.movie.rate.text.toString())
                }
            }finally {
                retriever.release()
                context.contentResolver.delete(result.uri,null,null)
            }
        }finally {
            instrumentation.runOnMainSync { next.finish() }
            instrumentation.waitForIdleSync()
        }
    }

    private fun replaceScreenDuringGrouping(){
        fun launch()=instrumentation.startActivitySync(Intent(context,Studio::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
        val input=List(6,::landscape)
        input[2].excluded=true
        val first=launch()
        instrumentation.runOnMainSync {
            first.compositions.replace(input)
            first.compositions.group(false)
            ScanJob.pause(first,true)
            first.finish()
        }
        instrumentation.waitForIdleSync()
        val next=launch()
        try {
            instrumentation.runOnMainSync {
                assertTrue(next.busy && next.paused)
                ScanJob.cancel(first)
                ScanJob.pause(next,false)
            }
            waitForJob(next)
            clickOption("view-0.jpg")
            instrumentation.runOnMainSync {
                assertEquals(listOf(input[0],input[4]),next.active)
                assertFalse(next.compositions.journal.pending)
            }
        }finally {
            instrumentation.runOnMainSync { next.finish() }
            instrumentation.waitForIdleSync()
        }
    }

    private fun checkLayer(studio:Studio){
        val sky=checkNotNull(studio.review.sky)
        instrumentation.runOnMainSync {
            val initial=studio.projectOptions()
            studio.review.feather.setText("3")
            val saved=studio.projectOptions()
            studio.projectOptions(org.json.JSONObject())
            assertEquals("0",studio.review.feather.text.toString())
            studio.projectOptions(saved)
            assertEquals("3",studio.review.feather.text.toString())
            studio.projectOptions(initial)
        }
        val trailBase=Bitmap.createBitmap(120,300,Bitmap.Config.ARGB_8888)
        trailBase.eraseColor(Color.BLACK)
        val trailSrc=trailBase.copy(Bitmap.Config.ARGB_8888,true)
        val trailOut=trailBase.copy(Bitmap.Config.ARGB_8888,true)
        try {
            Canvas(trailSrc).drawLine(50f,12f,50f,260f,Paint().apply { color=Color.WHITE;strokeWidth=3f })
            Astro.trail(trailOut,trailBase,trailSrc,.95,1.0,0,1.0,0,0.0,doubleArrayOf(50.0,12.0,50.0,260.0,4.0,42.0,128.0,58.0,128.0,-1.0))
            assertEquals(Color.WHITE,trailOut.getPixel(50,128))
            assertEquals(Color.BLACK,trailOut.getPixel(50,256))
        }finally { trailSrc.recycle();trailOut.recycle();trailBase.recycle() }
        val mask=Bitmap.createBitmap(100,200,Bitmap.Config.ARGB_8888)
        val ground=Bitmap.createBitmap(100,200,Bitmap.Config.ARGB_8888)
        try {
            mask.eraseColor(Color.WHITE)
            ground.eraseColor(Color.BLACK)
            Astro.feather(mask,ground,.75,.2,floatArrayOf(0f,.5f,1f,.5f),.1,0)
            assertTrue(Color.red(mask.getPixel(40,90)) in 110..128)
            assertEquals(Color.WHITE,mask.getPixel(40,79))
        }finally { mask.recycle();ground.recycle() }
        val stackSky=Sky(List(3,::night),.8,480).apply {
            width=360
            for(i in 1..2)measurements[i]=DoubleArray(6)+doubleArrayOf(1.0,0.0,-8.0*i,0.0,1.0,0.0,0.0,0.0,1.0)
        }
        fun scratch()=studio.cacheDir.list().orEmpty().filter { it.endsWith(".rgba") }.toSet()
        val before=scratch()
        val cancelled=runCatching {
            stackSky.photo(studio.reader,stackSky.frames,Int.MAX_VALUE,1.0,0,3,true){ i,_->
                if(i==1)throw java.util.concurrent.CancellationException()
            }
        }
        assertTrue(cancelled.exceptionOrNull() is java.util.concurrent.CancellationException)
        assertEquals(before,scratch())
        for(kind in 3..5){
            val stacked=stackSky.photo(studio.reader,stackSky.frames,Int.MAX_VALUE,1.0,0,kind,true){_,_->}
            try {
                val expected=if(kind==5)75 else 30
                assertTrue(kotlin.math.abs(Color.red(stacked.getPixel(120,460))-expected)<8)
                assertTrue((195..259).count { y->
                    val pixel=stacked.getPixel(157+(y-187)*36/80,y)
                    Color.blue(pixel)>55 && Color.blue(pixel)>Color.red(pixel)+20
                }<6)
            }finally { stacked.recycle() }
        }
        sky.candidates.first { it.frame==1 }.accepted=true
        sky.foreground=if(sky.reference==0)2 else 0
        val restored=Sky.restore(sky.json(),sky.frames)
        assertEquals(sky.foreground,restored.foreground)
        val colored=restored.photo(studio.reader,restored.frames,Int.MAX_VALUE,1.0,3,0,false){_,_->}
        try {
            val red=Color.red(colored.getPixel(120,460))
            assertTrue("Wrong foreground $red",kotlin.math.abs(red-(30+45*sky.foreground))<8)
        }finally { colored.recycle() }
        val transparent=restored.photo(studio.reader,restored.frames,Int.MAX_VALUE,1.0,4,0,false){_,_->}
        var output:SavedMedia?=null
        try { Export(context.contentResolver,{}){output=it}.photo(transparent,true) }
        finally { transparent.recycle() }
        val file=checkNotNull(output)
        try {
            assertEquals("image/png",file.mime)
            val layer=checkNotNull(context.contentResolver.openInputStream(file.uri)).use { BitmapFactory.decodeStream(it)!! }
            try {
                assertTrue(layer.hasAlpha())
                assertEquals(360,layer.width)
                assertEquals(480,layer.height)
                assertEquals(0,Color.alpha(layer.getPixel(120,460)))
                assertEquals(0,Color.alpha(layer.getPixel(100,100)))
                val signal=(190..260).count { y->
                    (130..240).any { x->
                        val p=layer.getPixel(x,y)
                        Color.alpha(p)>8 && Color.blue(p)>Color.red(p)
                    }
                }
                assertTrue("Missing transparent streak $signal",signal>35)
            }finally { layer.recycle() }
        }finally { context.contentResolver.delete(file.uri,null,null) }
    }

    private fun checkBatch(studio:Studio){
        val same=night(0)
        val original=File(checkNotNull(same.uri.path))
        val duplicate=File(context.cacheDir,"extra-copy.jpg")
        original.copyTo(duplicate,overwrite=true)
        val copy=same.copy(uri=Uri.fromFile(duplicate),name=duplicate.name)
        val broken=File(context.cacheDir,"broken.jpg").apply { writeText("bad data") }
        val skipped=mutableListOf<String>()
        val scanned=studio.reader.scan(listOf(same.uri,copy.uri,Uri.fromFile(broken)),false,{_,_->}){skipped.add(it)}
        assertEquals(2,scanned.size)
        assertEquals(listOf(broken.name),skipped)
        val issue=same.copy(uri=Uri.fromFile(broken),name=broken.name)
        val candidates=listOf(copy,same,issue,landscape(1).copy(time=3000),night(1),night(2),night(3).copy(time=10000))
        val report=studio.reader.audit(candidates,setOf(same.uri),same){_,_->}
        assertEquals(listOf(copy to same),report.duplicates)
        assertEquals(listOf(issue),report.inaccessible)
        assertEquals(1,report.mismatched.size)
        assertEquals(1,report.gaps.size)
        assertTrue(candidates.none { it.excluded })
        instrumentation.runOnMainSync { studio.benchmarkFrames(listOf(same,copy),3) }
        waitForJob(studio)
        val result=checkNotNull(studio.output)
        try {
            val text=checkNotNull(context.contentResolver.openInputStream(result.uri)).bufferedReader().use { it.readText() }
            val json=org.json.JSONObject(text)
            assertTrue(json.getBoolean("cycled"))
            assertEquals(2,json.getInt("sourceCount"))
            assertEquals(3,json.getInt("frames"))
            assertTrue(json.getDouble("p95DecodeMs")>=json.getDouble("medianDecodeMs"))
            assertFalse(text.contains(copy.name) || text.contains(same.name) || text.contains("file://"))
        }finally { context.contentResolver.delete(result.uri,null,null) }
    }
    private fun replaceScreenDuringScan(){
        fun launch()=instrumentation.startActivitySync(Intent(context,Studio::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio
        val first=launch()
        val saved=first.latestScan.readText()
        val plan=org.json.JSONObject(saved).apply { remove("sky") }
        val bad=org.json.JSONObject(plan.toString())
        val rows=bad.getJSONArray("sequence")
        rows.getJSONArray(0).put(0,Uri.fromFile(File(context.cacheDir,"unavailable.jpg")).toString())
        rows.getJSONArray(1).put(4,999)
        instrumentation.runOnMainSync { first.review.process(bad) }
        waitForJob(first)
        assertEquals(saved,first.latestScan.readText())
        assertFalse(first.journal.pending)
        clickOption("Cancel")
        instrumentation.runOnMainSync {
            first.review.process(plan)
            ScanJob.pause(first,true)
            first.finish()
        }
        instrumentation.waitForIdleSync()
        val next=launch()
        try {
            instrumentation.runOnMainSync {
                assertTrue(next.busy && next.paused)
                ScanJob.cancel(first) // A stale screen cannot control its replacement.
                ScanJob.pause(next,false)
            }
            waitForJob(next)
            assertNotNull(next.status.text.toString(),next.review.sky)
            assertFalse(next.journal.pending)
            assertTrue(next.review.sky!!.candidates.any { it.frame==1 })
            checkLayer(next)
            checkBatch(next)
        }finally {
            instrumentation.runOnMainSync { ScanJob.cancel(next);next.finish() }
        }
    }
}
