package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class ReviewQueueTest {
    @Test fun decisionsStayIndependentAndHiddenBranchesAreNotEmptyPhotos(){
        val new=Streak(3,doubleArrayOf(),.8)
        val kept=Streak(3,doubleArrayOf(),.9,accepted=true)
        val skipped=Streak(5,doubleArrayOf(),.5,reviewed=true)
        val branch=Streak(6,doubleArrayOf(),.8,FIXED_REPEAT)
        val visible=listOf(new,kept,skipped)
        fun queue(filter:QueueFilter)=reviewItems(filter,visible,visible+branch,listOf(3,4,5,6))
        assertEquals(listOf(3,3,5),queue(QueueFilter.ALL).map { it.frame })
        assertSame(new,queue(QueueFilter.NEW).single().streak)
        assertSame(kept,queue(QueueFilter.KEPT).single().streak)
        assertSame(skipped,queue(QueueFilter.SKIPPED).single().streak)
        assertSame(branch,queue(QueueFilter.REPEATS).single().streak)
        assertEquals(listOf(ReviewItem(4,null)),queue(QueueFilter.EMPTY))
        assertFalse(new.reviewed)
    }
}
