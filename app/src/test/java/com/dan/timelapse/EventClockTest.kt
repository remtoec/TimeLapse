package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class EventClockTest{
    @Test fun gapsAndTies(){
        val times=listOf(0L,10L,10L,100L)
        assertArrayEquals(intArrayOf(0,1,1,10),EventClock.starts(times,0,100,11,false,0))
        assertArrayEquals(intArrayOf(0,5,5,10),EventClock.starts(times,0,100,11,true,0))
        assertArrayEquals(intArrayOf(0),EventClock.starts(listOf(5),5,5,1,false,0))
    }
    @Test fun boundedOverlapKeepsEveryEvent(){
        for(cap in 1..5)for(n in 1..cap*12)for(t in listOf(0L,30L,100L)){
            val frames=EventClock.starts(List(n){t},0,100,12,false,cap)
            assertEquals(n,frames.size)
            assertTrue(frames.all { it in 0..11 })
            assertTrue(frames.toList().zipWithNext().all { it.first<=it.second })
            assertTrue(frames.toList().groupingBy { it }.eachCount().values.all { it<=cap })
        }
        assertTrue(runCatching { EventClock.starts(listOf(0L,1L,2L),0,2,2,false,1) }.isFailure)
    }
    @Test fun envelope(){
        val values=(-1..5).map { EventClock.strength(it,5,2,2) }
        assertEquals(listOf(0.0,.5,1.0,1.0,1.0,.5,0.0),values)
        assertEquals(1.0,EventClock.strength(0,1,15,12),0.0)
        assertEquals(.2,EventClock.strength(4,5,0,5),1e-9)
    }
}
