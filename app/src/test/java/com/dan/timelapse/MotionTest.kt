package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class MotionTest {
    private fun line(i:Int,x:Int,y:Int=420)=Streak(i,doubleArrayOf(x-40.0,y.toDouble(),x+40.0,y.toDouble()),.93,"Possible meteor")

    @Test fun jpegSequenceKeepsBothMeteorsAndSeparatesMovingStreaks(){
        // Rounded native endpoints from tests/sequence.py through tests/jpeg.cpp.
        val meteor=Streak(2,doubleArrayOf(299.0,299.0,601.0,380.0),.9,"Possible meteor")
        val lines=listOf(meteor,
            Streak(3,doubleArrayOf(413.0,422.0,481.0,419.0),.8),
            Streak(4,doubleArrayOf(480.0,422.0,567.0,418.0),.9),
            Streak(5,doubleArrayOf(670.0,422.0,574.0,420.0),.9),
            Streak(6,doubleArrayOf(671.0,418.0,706.0,422.0),.8),
            meteor.copy(frame=7))
        flagMovingTracks(lines,1296){ 0 }
        assertEquals(listOf(3,4,5,6),lines.filter { it.label==MOVING_TRACK }.map { it.frame })
        assertEquals(listOf(2,7),lines.filter { it.label=="Possible meteor" }.map { it.frame })
        assertTrue(lines.all { it.visibleInReview(false) && !it.accepted && !it.reviewed })
    }

    @Test fun checkTimeDirectionAndManualOverrides(){
        val events=listOf(line(0,100),line(1,170),line(2,310),line(1,170,500))
        flagMovingTracks(events,1000){ 1000L*(it+1) }
        assertTrue(events.none { it.label==MOVING_TRACK })
        flagMovingTracks(events,1000){ listOf(4000L,3000L,1000L)[it] }
        assertEquals(3,events.count { it.label==MOVING_TRACK })
        assertEquals("Possible meteor",events.last().label)
        for(last in listOf(line(2,100),line(2,170),line(2,240).apply { reviewed=true },
            line(2,240).apply { label="Manual" },line(2,240).apply { label=FIXED_REPEAT },line(3,240))){
            val values=listOf(line(0,100),line(1,170),last)
            flagMovingTracks(values,1000){0}
            assertTrue(values.none { it.label==MOVING_TRACK })
        }
    }
}
