package com.dan.timelapse

import org.junit.Assert.assertEquals
import org.junit.Test

class SequenceTest {
    @Test fun numbersSortByMagnitude(){
        assertEquals(listOf("A2.JPG","a10.jpg","A125.JPG"),
            listOf("A125.JPG","A2.JPG","a10.jpg").sortedBy(::natural))
        assertEquals(natural("P0002.JPG"),natural("p2.jpg"))
    }
}
