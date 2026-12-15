package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class MeteorFinderTest {
    @Test fun rankPhotosWithoutDroppingUncertainLines(){
        fun line(i:Int,score:Double,label:String)=Streak(i,doubleArrayOf(1.0,2.0,30.0,45.0),score,label)
        val possible=line(8,.87,"Possible meteor")
        val faint=line(8,.56,"Uncertain")
        val input=listOf(faint,line(1,.96,"Persistent • satellite / train?"),
            line(2,.75,"Uncertain"),possible,line(3,.96,"Possible meteor"),line(4,.87,"Possible meteor"))
        val groups=shortlist(input){it!=3}
        assertEquals(listOf(4,8,2,1),groups.map { it.frame })
        assertEquals(listOf(possible,faint),groups[1].lines)
        assertTrue(input.none { it.accepted })
        groups[1].lines.first().accepted=true
        assertTrue(possible.accepted)
        assertFalse(faint.accepted)
        assertTrue(shortlist(input){false}.isEmpty())
    }
}
