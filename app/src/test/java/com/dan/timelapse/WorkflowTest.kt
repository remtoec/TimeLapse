package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class WorkflowTest {
    @Test fun firstActionForEveryMode(){
        for(mode in OutputMode.entries){
            assertEquals(Actions(Action.PHOTOS,Action.FOLDER),actionsFor(mode,0,0,false,false,0,0,false))
            assertEquals(Action.FRAMES,actionsFor(mode,8,0,false,false,0,0,false).primary)
            val ready=actionsFor(mode,8,8,true,false,1,2,false)
            assertEquals(when {
                mode==OutputMode.FINDER -> Action.MERGE
                mode.video -> Action.VIDEO
                else -> Action.PHOTO
            },ready.primary)
        }
        for(action in Action.entries)assertTrue(action.label,action.label in tips)
    }
    @Test fun meteorWorkflow(){
        fun next(n:Int=2,analyzed:Boolean=true,excluded:Boolean=false,kept:Int=0,
                 hits:Int=0,edit:Boolean=false,mode:OutputMode=OutputMode.FINDER)=
            actionsFor(mode,3,n,analyzed,excluded,kept,hits,edit).primary
        assertEquals(Action.FRAMES,next(1,false))
        assertEquals(Action.SCAN,next(analyzed=false))
        assertEquals(Action.REVIEW,next(hits=3))
        assertEquals(Action.TRACE,next())
        assertEquals(Action.BASE,next(excluded=true,kept=1))
        assertEquals(Action.SCAN,next(kept=1,edit=true))
        for(m in listOf(OutputMode.COMPOSITE,OutputMode.METEORS)){
            assertEquals(Action.ANALYZE,next(analyzed=false,mode=m))
            assertEquals(Action.FINDER,next(mode=m))
        }
    }
    @Test fun staleCallbacksCannotWinOnSameFrame(){
        val requests=PreviewRequests()
        val a=requests.next()
        val b=requests.next()
        val revisit=requests.next()
        assertFalse(requests.owns(a))
        assertFalse(requests.owns(b))
        assertTrue(requests.owns(revisit))
        requests.next()
        assertFalse(requests.owns(revisit))
    }
}
