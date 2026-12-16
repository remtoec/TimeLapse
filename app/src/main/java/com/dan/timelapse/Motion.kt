package com.dan.timelapse

import kotlin.math.*

internal const val MOVING_TRACK="Steady motion across 3+ photos"

private class Segment(val streak:Streak){
    private val line=streak.line
    val x=(line[0]+line[2])/2
    val y=(line[1]+line[3])/2
    val length=hypot(line[2]-line[0],line[3]-line[1])
    val ux=(line[2]-line[0])/length
    val uy=(line[3]-line[1])/length

    // Work in camera coordinates. Endpoint order need not follow travel direction.
    fun along(other:Segment,tolerance:Double):Double?{
        val dx=other.x-x
        val dy=other.y-y
        val distance=dx*ux+dy*uy
        if(abs(dx*uy-dy*ux)>tolerance || abs(ux*other.uy-uy*other.ux)>.12)return null
        if(abs(distance)<max(tolerance*2,min(length,other.length)*.45))return null
        if(abs(distance)>max(length,other.length)*2.5)return null
        return distance
    }
}

/** Only relabel proposals. Never delete, accept, or hide a moving streak. */
internal fun flagMovingTracks(lines:List<Streak>,width:Int,time:(Int)->Long){
    val groups=lines.asSequence().filter {
        !it.reviewed && !it.accepted && it.label!="Manual" && it.label!=FIXED_REPEAT
    }.map(::Segment).filter { it.length>=1 }.groupBy { it.streak.frame }
    val tolerance=max(3.0,width*.006)
    for((i,middle) in groups){
        val before=groups[i-1] ?: continue
        val after=groups[i+1] ?: continue
        val a=time(i-1)
        val b=time(i)
        val c=time(i+1)
        val ratio=if(a>0 && b>0 && c>0){
            val first=b-a
            val second=c-b
            if(first==0L || second==0L || (first>0)!=(second>0))continue
            second.toDouble()/first
        }else 1.0
        if(ratio !in .4..2.5)continue
        for(m in middle){
            val incoming=before.mapNotNull { p->m.along(p,tolerance)?.let { p to -it } }
            if(incoming.isEmpty())continue
            for(n in after){
                val outgoing=m.along(n,tolerance) ?: continue
                for((p,step) in incoming){
                    val expected=step*ratio
                    if(outgoing*expected<=0 || abs(outgoing-expected)>max(tolerance,(abs(expected)+abs(outgoing))*.20))continue
                    p.streak.label=MOVING_TRACK
                    m.streak.label=MOVING_TRACK
                    n.streak.label=MOVING_TRACK
                }
            }
        }
    }
}
