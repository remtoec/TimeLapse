package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class TripodTest {
    private fun branch(frame:Int,x:Double=830.0)=Streak(frame,doubleArrayOf(x,902.0,x+18,955.0),.9,"Possible meteor")

    @Test fun intermittentBranchDoesNotRemoveAnotherMeteorFromSameFrame(){
        val a=branch(0)
        val b=branch(4,832.0).also { it.line.reverseEndpoints() }
        val meteor=Streak(4,doubleArrayOf(484.0,606.0,509.0,666.0),.71)
        val c=branch(9,829.0)
        val all=listOf(a,b,meteor,c)
        flagTripodRepeats(all,960)
        assertEquals(listOf(meteor),all.filter { it.visibleInReview(false) })
        assertTrue(all.all { it.visibleInReview(true) })
        assertEquals("Uncertain",meteor.label)
        b.accepted=true
        assertTrue(b.visibleInReview(false))
    }

    @Test fun preserveShortTrainsMovingTracksAndSeparateDirections(){
        val train=listOf(branch(0),branch(1),branch(2))
        val moving=listOf(branch(0),branch(4),branch(8)).onEachIndexed { i,c->
            c.line[1]+=40*i.toDouble();c.line[3]+=40*i.toDouble()
        }
        val crossing=listOf(branch(0),Streak(5,doubleArrayOf(810.0,928.0,870.0,928.0),.9),branch(9))
        val duplicates=listOf(branch(0),branch(0),branch(9))
        for(track in listOf(train,moving,crossing,duplicates)){
            flagTripodRepeats(track,960)
            assertTrue(track.all { it.visibleInReview(false) })
        }
    }
    @Test fun containedFragmentsButNotAContinuation(){
        val fragment=branch(5).apply { line[2]=838.0;line[3]=926.0 }
        val extension=branch(6).apply { line[0]=848.0;line[1]=955.0;line[2]=856.0;line[3]=979.0 }
        val all=listOf(branch(0),fragment,extension,branch(10))
        flagTripodRepeats(all,960)
        assertEquals(listOf(extension),all.filter { it.visibleInReview(false) })
    }
    private fun DoubleArray.reverseEndpoints(){
        val (x,y)=this
        this[0]=this[2];this[1]=this[3];this[2]=x;this[3]=y
    }
}
