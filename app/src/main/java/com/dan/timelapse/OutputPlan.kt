package com.dan.timelapse

/** Counts the same retained inputs, final hold and two-second fade as Renderer. */
fun plannedFrames(mode:OutputMode,selected:Int,stride:Int,fps:Int,duration:Int,hold:Int,style:Int):Long {
    if(selected==0)return 0
    val retained=1L+(selected-1)/stride
    return when(mode){
        OutputMode.TIMELAPSE->retained
        OutputMode.TRAIL_VIDEO->retained+(hold+if(style==3)2L else 0L)*fps
        OutputMode.METEORS->(duration+hold.toLong())*fps
        else->1
    }
}
