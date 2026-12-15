package com.dan.timelapse

import java.lang.Long.bitCount
import kotlin.math.sqrt

/** Keep one compact, fixed anchor per framing, avoiding drift across a slow pan. */
class FramingIndex {
    private class Anchor(val id:Int,val bits:LongArray,val norm:Double)
    private val buckets=mutableMapOf<Pair<Int,Int>,MutableList<Anchor>>()
    private var next=1

    fun assign(width:Int,height:Int,bits:LongArray):Int {
        val norm=sqrt(bits.sumOf { bitCount(it) }.toDouble())
        if(norm==0.0)return next++ // Unknown frames remain individually accessible.
        val anchors=buckets.getOrPut(width to height){ mutableListOf() }
        var best=0.0
        var second=0.0
        var id=0
        for(anchor in anchors){
            var common=0
            for(i in bits.indices)common+=bitCount(bits[i] and anchor.bits[i])
            val similarity=common/(norm*anchor.norm)
            if(similarity>best){
                second=best;best=similarity;id=anchor.id
            }else if(similarity>second)second=similarity
        }
        if(best>=.80 && best-second>=.04)return id
        val fresh=next++
        // Ambiguous images should not become competing templates.
        if(best<.80)anchors.add(Anchor(fresh,bits,norm))
        return fresh
    }
}
