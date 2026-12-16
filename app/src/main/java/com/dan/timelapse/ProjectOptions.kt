package com.dan.timelapse

import org.json.JSONObject

/** Snapshot controls on the UI thread. Device performance and thermal policy stay local. */
internal fun Studio.projectOptions(saved:JSONObject?=null):JSONObject{
    val result=JSONObject()
    val choices=mapOf(
        "sort" to sort, "reference" to review.reference, "blend" to review.blend,
        "background" to review.stack, "format" to review.format, "trails" to movie.trails,
        "animation" to movie.meteor, "fps" to movie.fps, "size" to movie.size,
        "codec" to movie.codec, "trailBlend" to movie.kind, "mode" to movie.mode
    )
    choices.forEach { (key,view)->
        val index=saved?.optInt(key,-1) ?: -1
        if(index in 0 until view.count)view.setSelection(index)
        result.put(key,view.selectedItemPosition)
    }
    val numbers=mapOf(
        "feather" to review.feather, "strictness" to review.noise, "gain" to review.gain, "rate" to movie.rate,
        "hold" to movie.hold, "length" to movie.length, "step" to movie.skip,
        "opacity" to movie.opacity, "noise" to movie.threshold,
        "fadeIn" to movie.fadeIn, "fadeOut" to movie.fadeOut, "overlap" to movie.overlap,
        "baseLight" to movie.brightness, "duration" to movie.duration, "visibility" to movie.visible
    )
    numbers.forEach { (key,view)->
        val fallback=when(key){ "baseLight"->100; "feather","fadeIn","fadeOut","overlap"->0; else->-1 }
        val value=saved?.optInt(key,fallback) ?: -1
        if(value in 0..60000)view.setText(value.toString())
        view.text.toString().toIntOrNull()?.let { result.put(key,it) }
    }
    mapOf("removeTracks" to movie.removeTracks,"reverse" to reverse,"linear" to movie.linear,"deflicker" to movie.smooth,"wb" to movie.balance,"compact" to movie.compact)
        .forEach { (key,view)->
            if(saved!=null)view.isChecked=saved.optBoolean(key,if(key=="compact" || key=="removeTracks")false else view.isChecked)
            result.put(key,view.isChecked)
        }
    return result
}
