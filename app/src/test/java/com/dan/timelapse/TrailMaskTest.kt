package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class TrailMaskTest {
    private fun mark(label:String,keep:Boolean=false)=Streak(1,doubleArrayOf(1.0,2.0,3.0,4.0),.9,label,keep,radius=2.0)
    @Test fun noAutomaticDeletion(){
        assertNull(trailMask(listOf(mark("Aircraft",true),mark(MOVING_TRACK),mark("Uncertain"),mark("Meteor")),2.0))
    }
    @Test fun keptAndMeteorStrokesWinAtIntersections(){
        val lines=listOf(mark("Satellite",true),mark("Aircraft"),mark("Meteor"),mark("Satellite"))
        val mask=checkNotNull(trailMask(lines,2.0))
        assertEquals(listOf(4.0,4.0,-4.0,-4.0),mask.toList().chunked(5).map { it.last() })
        assertArrayEquals(doubleArrayOf(2.0,4.0,6.0,8.0),mask.copyOf(4),.001)
    }
}
