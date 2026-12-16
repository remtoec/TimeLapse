package com.dan.timelapse

import kotlin.math.*

const val FIXED_REPEAT="Fixed-position repeat"

private class Track(val first:Streak,val length:Double,val ux:Double,val uy:Double,
                    val x:Double,val y:Double) {
    val members=mutableListOf(first)
    var exposures=1

    fun matches(cx:Double,cy:Double,dx:Double,dy:Double,len:Double,tolerance:Double):Boolean {
        // The native endpoints are in the original frame. Reversed endpoints
        // describe the same ridge. Parallel tracks moving along a path do not.
        val shorter=min(length,len)
        val longer=max(length,len)
        if(abs(ux*dy-uy*dx)>.10*len || shorter<.38*longer)return false
        val mx=cx-x
        val my=cy-y
        // Exposure changes can break a branch into a shorter fragment.
        // Require near containment and tighter lateral agreement for those.
        val along=abs(mx*ux+my*uy)
        val across=abs(mx*uy-my*ux)
        if(shorter<.75*longer)
            return across<=tolerance*.65 && along<=(longer-shorter)*.5+tolerance
        return across<=tolerance && along<=shorter*.32+tolerance
    }
}

/** Called once on the ordered automatic proposals, before manual review. */
fun flagTripodRepeats(lines:List<Streak>,width:Int){
    val tolerance=max(3.0,width*.004)
    val cell=max(16.0,width*.04)
    val grid=mutableMapOf<Pair<Int,Int>,MutableList<Track>>()
    for(c in lines){
        if(c.reviewed || c.accepted || c.label=="Manual")continue
        val (x0,y0,x1,y1)=c.line
        val x=(x1+x0)*.5
        val y=(y1+y0)*.5
        val dx=x1-x0
        val dy=y1-y0
        val length=hypot(dx,dy)
        if(length<1)continue
        val gx=(x/cell).toInt()
        val gy=(y/cell).toInt()
        val reach=ceil((length*.82+2*tolerance)/cell).toInt()
        var match:Track?=null
        search@ for(i in gx-reach..gx+reach)for(j in gy-reach..gy+reach){
            val bucket=grid[i to j] ?: continue
            for(anchor in bucket)if(anchor.matches(x,y,dx,dy,length,tolerance)){
                match=anchor
                break@search
            }
        }
        if(match==null){
            grid.getOrPut(gx to gy){mutableListOf()}.add(Track(c,length,dx/length,dy/length,x,y))
        }else{
            if(c.frame!=match.members.last().frame)match.exposures++
            match.members.add(c)
        }
    }
    for(bucket in grid.values)for(t in bucket){
        // Keep brief consecutive meteor trains in the ordinary review queue.
        if(t.exposures>=3 && t.members.last().frame-t.first.frame>=5)
            t.members.forEach { it.label=FIXED_REPEAT }
    }
}

fun Streak.visibleInReview(showRepeats:Boolean)=showRepeats || label!=FIXED_REPEAT || accepted
