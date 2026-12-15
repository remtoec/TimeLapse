package com.dan.timelapse.video

import android.graphics.Bitmap
import android.opengl.EGL14.*
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.GLES20.*
import android.opengl.GLUtils
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One synchronous buffer swap per source frame, independent of display refresh. */
internal class CodecSurface : AutoCloseable {
    private val display=eglGetDisplay(EGL_DEFAULT_DISPLAY)
    private var context=EGL_NO_CONTEXT
    private var window=EGL_NO_SURFACE
    private var initialized=false
    private var texWidth=0
    private var texHeight=0
    private val vertices=ByteBuffer.allocateDirect(16*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private fun egl(ok:Boolean){
        check(ok){ "Encoder surface EGL error 0x${eglGetError().toString(16)}" }
    }

    fun attach(surface:Surface,w:Int,h:Int){
        egl(eglInitialize(display,IntArray(2),0,IntArray(2),0))
        initialized=true
        val attrs=intArrayOf(EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,
            EGL_SURFACE_TYPE,EGL_WINDOW_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,
            EGLExt.EGL_RECORDABLE_ANDROID,1,EGL_NONE)
        val configs=arrayOfNulls<EGLConfig>(1)
        egl(eglChooseConfig(display,attrs,0,configs,0,1,IntArray(1),0))
        val config=checkNotNull(configs[0]){ "No recordable EGL configuration" }
        context=eglCreateContext(display,config,EGL_NO_CONTEXT,intArrayOf(EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE),0)
        egl(context!=EGL_NO_CONTEXT)
        window=eglCreateWindowSurface(display,config,surface,intArrayOf(EGL_NONE),0)
        egl(window!=EGL_NO_SURFACE)
        egl(eglMakeCurrent(display,window,window,context))
        glViewport(0,0,w,h)
        val program=glCreateProgram()
        val status=IntArray(1)
        fun shader(kind:Int,source:String){
            val id=glCreateShader(kind)
            glShaderSource(id,source)
            glCompileShader(id)
            glGetShaderiv(id,GL_COMPILE_STATUS,status,0)
            check(status[0]!=0){glGetShaderInfoLog(id)}
            glAttachShader(program,id)
            glDeleteShader(id)
        }
        shader(GL_VERTEX_SHADER,"attribute vec4 vertex; varying vec2 uv; void main(){gl_Position=vec4(vertex.xy,0.,1.); uv=vertex.zw;}")
        shader(GL_FRAGMENT_SHADER,"precision mediump float; varying vec2 uv; uniform sampler2D image; void main(){gl_FragColor=texture2D(image,uv);}")
        glBindAttribLocation(program,0,"vertex")
        glLinkProgram(program)
        glGetProgramiv(program,GL_LINK_STATUS,status,0)
        check(status[0]!=0){glGetProgramInfoLog(program)}
        glUseProgram(program)
        // Android bitmaps store the top scanline first.
        vertices.put(floatArrayOf(-1f,-1f,0f,1f, 1f,-1f,1f,1f, -1f,1f,0f,0f, 1f,1f,1f,0f))
        vertices.position(0)
        glVertexAttribPointer(0,4,GL_FLOAT,false,0,vertices)
        glEnableVertexAttribArray(0)
        val texture=IntArray(1)
        glGenTextures(1,texture,0)
        glBindTexture(GL_TEXTURE_2D,texture[0])
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE)
        check(glGetError()==GL_NO_ERROR){ "Encoder texture setup failed" }
    }

    fun draw(bitmap:Bitmap,timeNs:Long){
        if(texWidth!=bitmap.width || texHeight!=bitmap.height){
            GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0)
            texWidth=bitmap.width;texHeight=bitmap.height
        }else GLUtils.texSubImage2D(GL_TEXTURE_2D,0,0,0,bitmap)
        glDrawArrays(GL_TRIANGLE_STRIP,0,4)
        check(glGetError()==GL_NO_ERROR){ "Frame upload failed. Try a lower resolution." }
        egl(EGLExt.eglPresentationTimeANDROID(display,window,timeNs))
        egl(eglSwapBuffers(display,window))
    }

    override fun close(){
        if(!initialized)return
        eglMakeCurrent(display,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT)
        if(window!=EGL_NO_SURFACE)eglDestroySurface(display,window)
        if(context!=EGL_NO_CONTEXT)eglDestroyContext(display,context)
        eglReleaseThread()
        eglTerminate(display)
        initialized=false
    }
}
