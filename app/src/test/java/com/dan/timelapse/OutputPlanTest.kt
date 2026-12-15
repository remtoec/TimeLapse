package com.dan.timelapse

import org.junit.Assert.assertEquals
import org.junit.Test

class OutputPlanTest {
    @Test fun importedSequence(){
        fun count(mode:OutputMode,n:Int=435,stride:Int=1,style:Int=0)=plannedFrames(mode,n,stride,30,10,2,style)
        assertEquals(435L,count(OutputMode.TIMELAPSE))
        assertEquals(44L,count(OutputMode.TIMELAPSE,stride=10))
        assertEquals(495L,count(OutputMode.TRAIL_VIDEO))
        assertEquals(555L,count(OutputMode.TRAIL_VIDEO,style=3))
        assertEquals(360L,count(OutputMode.METEORS))
        assertEquals(0L,count(OutputMode.TRAIL_VIDEO,n=0))
        assertEquals(1L,count(OutputMode.COMPOSITE))
    }
}
