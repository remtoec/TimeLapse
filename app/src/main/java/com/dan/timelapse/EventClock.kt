package com.dan.timelapse

import kotlin.math.roundToInt

/** All offsets are frame indices. Input events are in capture order. */
internal object EventClock {
    fun starts(positions:List<Long>,first:Long,last:Long,ticks:Int,compact:Boolean,limit:Int):IntArray{
        require(ticks>0 && limit>=0)
        require(positions.zipWithNext().all { it.first<=it.second })
        require(limit==0 || positions.size.toLong()<=ticks.toLong()*limit)
        val groups=if(compact)positions.distinct().withIndex().associate { it.value to it.index } else emptyMap()
        val result=IntArray(positions.size)
        for((i,time) in positions.withIndex()){
            val fraction=when {
                compact->groups.getValue(time).toDouble()/maxOf(1,groups.size-1)
                last>first->(time.toDouble()-first)/(last.toDouble()-first)
                else->0.0
            }
            val ideal=(fraction.coerceIn(0.0,1.0)*(ticks-1)).roundToInt()
            // Reserve enough future slots for every remaining streak. Simultaneous
            // events keep the same tick unless the requested cap would hide one.
            result[i]=if(limit==0)ideal else {
                val earliest=maxOf(if(i>0)result[i-1] else 0,if(i>=limit)result[i-limit]+1 else 0)
                val latest=ticks-1-(positions.lastIndex-i)/limit
                ideal.coerceIn(earliest,latest)
            }
        }
        return result
    }

    fun strength(age:Int,span:Int,rise:Int,fall:Int):Double{
        if(age !in 0 until span)return 0.0
        val up=rise.coerceIn(0,span)
        val down=fall.coerceIn(0,span-up)
        return when {
            age<up->(age+1.0)/up
            age>=span-down->(span-age).toDouble()/down
            else->1.0
        }
    }
}
