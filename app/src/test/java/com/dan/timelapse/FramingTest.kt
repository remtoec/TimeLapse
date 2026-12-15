package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class FramingTest {
    @Test fun nonAdjacentGroupsAndBoundaries(){
        val classifier=FramingIndex()
        val a=longArrayOf(0xffff,0)
        val b=longArrayOf(0,0xffff)
        val first=classifier.assign(5184,3888,a)
        val other=classifier.assign(5184,3888,b)
        assertNotEquals(first,other)
        assertEquals(first,classifier.assign(5184,3888,longArrayOf(0xfffe,0)))
        assertNotEquals(first,classifier.assign(3888,5184,a))
        assertNotEquals(first,classifier.assign(2592,1944,a))
        assertNotEquals(classifier.assign(5184,3888,longArrayOf()),classifier.assign(5184,3888,longArrayOf()))
        repeat(3000){ assertEquals(other,classifier.assign(5184,3888,b)) }
    }
    @Test fun tiedViewsStaySeparate(){
        val classifier=FramingIndex()
        fun add(bits:Long)=classifier.assign(1000,800,longArrayOf(bits))
        val first=add(0b111111110000)
        val second=add(0b000011111111)
        val mixed=add(0b111111111111)
        assertEquals(3,setOf(first,second,mixed).size)
        assertEquals(first,add(0b111111110000))
    }
}
