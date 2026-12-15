package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SkyLineTest {
    @Test fun rotateMoveAndClamp(){
        val line=SkyLine(.5).rotate(.91,.205)
        assertEquals(.25,line.height(0.0),1e-6)
        assertEquals(.75,line.height(1.0),1e-6)
        assertEquals(line.tilt,line.move(.1).tilt,1e-6)
        assertEquals(1.0,line.move(2.0).height(1.0),1e-6)
        assertEquals(.05,line.move(-1.0).height(0.0),1e-6)
        assertTrue(SkyLine().rotate(.09,.5).tilt<0)
    }
    @Test fun cleanOnlyRecognisedInactiveFiles(){
        val dir=Files.createTempDirectory("cleanup").toFile()
        try {
            fun create(name:String)=File(dir,name).apply { writeText("test") }
            val retained=listOf("movie-final.mp4","scan.json","sequence.json","photo.jpg","draft.tmp").map(::create)
            val preview=create("tmp_video.mp4")
            val active=WorkingFiles.startMovie(dir)
            val old=WorkingFiles.startMovie(dir)
            val partial=create("scan.tmp")
            WorkingFiles.classicEditors=1
            assertEquals(listOf(partial),WorkingFiles.candidates(dir,dir))
            WorkingFiles.classicEditors=0
            WorkingFiles.finishMovie(old)
            old.writeText("stale")
            assertEquals(3,WorkingFiles.clean(dir,dir,dir.listFiles()!!.toList()))
            assertTrue((retained+active).all { it.exists() })
            assertFalse(preview.exists())
            WorkingFiles.finishMovie(active)
        }finally { WorkingFiles.classicEditors=0;dir.deleteRecursively() }
    }
}
