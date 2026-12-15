package com.dan.timelapse

import android.graphics.*
import kotlin.math.*

// Median channel values are insensitive to small bright objects such as meteors.
class Deflicker(private val whiteBalance:Boolean){
    private var average:DoubleArray?=null
    fun correct(b:Bitmap):Bitmap{
        val small=Bitmap.createScaledBitmap(b,64,48,true)
        val pixels=IntArray(64*48)
        small.getPixels(pixels,0,64,0,0,64,48)
        if(small!==b)small.recycle()
        val med=DoubleArray(3){ c->
            val values=IntArray(pixels.size){ pixels[it] shr (16-8*c) and 255 }
            values.sort()
            max(6,values[values.size/2]).toDouble()
        }
        val target=average ?: med.clone().also { average=it }
        val matrix=ColorMatrix()
        val scale=FloatArray(3){ c->
            target[c]+=(med[c]-target[c])*.12
            (target[c]/med[c]).coerceIn(.8,1.25).toFloat()
        }
        if(!whiteBalance)scale.fill(scale[1])
        matrix.setScale(scale[0],scale[1],scale[2],1f)
        val output=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888)
        val p=Paint().apply { colorFilter=ColorMatrixColorFilter(matrix) }
        Canvas(output).drawBitmap(b,0f,0f,p)
        return output
    }
}
