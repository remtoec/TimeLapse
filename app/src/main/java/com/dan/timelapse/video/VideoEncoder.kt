package com.dan.timelapse.video

import android.graphics.Bitmap
import android.media.*
import android.os.SystemClock
import android.view.Surface
import org.opencv.android.Utils
import org.opencv.core.Mat

class VideoEncoder private constructor(
    val fps:Int, val width:Int, val height:Int,
    private val encoder:MediaCodec, private val muxer:MediaMuxer,
    private val surface:Surface
) {
    companion object {
        fun create(path:String,fps:Int,width:Int,height:Int,bitRate:Int,h265:Boolean):VideoEncoder{
            val codecs=MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                .filter { it.isEncoder && !it.isAlias }.sortedByDescending { it.isHardwareAccelerated }
            val formats=if(h265)listOf("video/hevc","video/avc") else listOf("video/avc")
            var failure:Exception?=null
            for(info in codecs)for(mime in formats){
                if(mime !in info.supportedTypes)continue
                var encoder:MediaCodec?=null
                var surface:Surface?=null
                try{
                    val caps=info.getCapabilitiesForType(mime)
                    if(MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface !in caps.colorFormats)continue
                    val vc=caps.videoCapabilities ?: continue
                    val w=width/ vc.widthAlignment*vc.widthAlignment
                    val h=height/ vc.heightAlignment*vc.heightAlignment
                    if(!vc.areSizeAndRateSupported(w,h,fps.toDouble()))continue
                    val rate=vc.bitrateRange.clamp(if(bitRate>0)bitRate else (w.toLong()*h*fps/6).toInt())
                    val format=MediaFormat.createVideoFormat(mime,w,h).apply {
                        setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                        setInteger(MediaFormat.KEY_BIT_RATE,rate)
                        setInteger(MediaFormat.KEY_FRAME_RATE,fps)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,2)
                        setInteger(MediaFormat.KEY_MAX_B_FRAMES,0)
                    }
                    encoder=MediaCodec.createByCodecName(info.name)
                    encoder.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)
                    surface=encoder.createInputSurface()
                    encoder.start()
                    val muxer=MediaMuxer(path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    return VideoEncoder(fps,w,h,encoder,muxer,surface)
                }catch(e:Exception){
                    failure=e
                    surface?.release()
                    encoder?.release()
                }
            }
            error("No encoder for ${width}×$height at $fps fps. Try lower settings. ${failure?.message.orEmpty()}")
        }
    }
    private var track=-1
    private val info=MediaCodec.BufferInfo()
    private var sent=0
    private var received=0
    private var legacy:Bitmap?=null
    var isOpened=true
        private set

    private fun drain(end:Boolean){
        if(end)encoder.signalEndOfInputStream()
        var last=SystemClock.elapsedRealtime()
        while(true){
            when(val index=encoder.dequeueOutputBuffer(info,if(end)10000L else 0L)){
                MediaCodec.INFO_TRY_AGAIN_LATER->{
                    if(!end)return
                    check(SystemClock.elapsedRealtime()-last<15000){ "Encoder timeout" }
                }
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED->{
                    check(track<0)
                    track=muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                }
                else->if(index>=0){
                    last=SystemClock.elapsedRealtime()
                    try {
                        if(info.size>0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                            check(track>=0)
                            info.presentationTimeUs=received*1000000L/fps
                            muxer.writeSampleData(track,checkNotNull(encoder.getOutputBuffer(index)),info)
                            if(info.flags and MediaCodec.BUFFER_FLAG_PARTIAL_FRAME==0)received++
                        }
                    }finally { encoder.releaseOutputBuffer(index,false) }
                    if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0)return
                }
            }
        }
    }

    fun submit(frame:Bitmap){
        check(isOpened)
        drain(false)
        val canvas=surface.lockHardwareCanvas()
        try {
            canvas.drawBitmap(frame,null,android.graphics.Rect(0,0,width,height),
                android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        }finally { surface.unlockCanvasAndPost(canvas) }
        sent++
        drain(false)
    }
    fun write(frame:Mat){
        val b=legacy ?: Bitmap.createBitmap(frame.cols(),frame.rows(),Bitmap.Config.ARGB_8888).also { legacy=it }
        Utils.matToBitmap(frame,b)
        submit(b)
    }
    fun release(){
        if(!isOpened)return
        isOpened=false
        try {
            if(sent>0){
                drain(true)
                check(received==sent){ "Encoder produced $received of $sent frames" }
            }
        } finally {
            runCatching { encoder.stop() }
            encoder.release()
            legacy?.recycle()
            surface.release()
            try { if(track>=0)muxer.stop() }finally { muxer.release() }
        }
    }
}
