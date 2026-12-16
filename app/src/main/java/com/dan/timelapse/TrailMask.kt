package com.dan.timelapse

/** Camera-space capsules. Positive radius removes a contribution, negative protects it. */
internal fun Streak.removeFromTrails()=!accepted && (label=="Aircraft" || label=="Satellite")

internal fun trailMask(lines:List<Streak>,scale:Double):DoubleArray?{
    val remove=lines.filter { it.removeFromTrails() }
    if(remove.isEmpty())return null
    val strokes=remove+lines.filter { it.accepted || it.label=="Meteor" }
    return DoubleArray(strokes.size*5){ i->
        val c=strokes[i/5]
        if(i%5<4)c.line[i%5]*scale
        else c.radius*scale*(if(c.removeFromTrails())1 else -1)
    }
}
