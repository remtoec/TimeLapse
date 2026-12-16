package com.dan.timelapse

import android.app.*
import android.content.Intent
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.*

class ProcessingService:Service(){
    companion object {
        // All ownership transitions occur on the main thread. Late notification taps
        // and old Activity callbacks must never cancel or stop a subsequent job.
        private var owner:String?=null
        private var cancel:(()->Unit)?=null
        fun begin(context:Context,stop:()->Unit):String{
            check(owner==null){ context.say("A job is still finishing","上一項工作仍在結束中") }
            val id=java.util.UUID.randomUUID().toString()
            context.startForegroundService(Intent(context,ProcessingService::class.java).putExtra("job",id))
            owner=id
            cancel=stop
            return id
        }
        fun end(context:Context,id:String){
            if(id!=owner)return
            owner=null
            cancel=null
            context.stopService(Intent(context,ProcessingService::class.java))
        }
    }
    private var lock:PowerManager.WakeLock?=null
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val job=intent?.getStringExtra("job")
        if(job==null || job!=owner){
            if(owner==null)stopSelf(startId)
            return START_NOT_STICKY
        }
        if(intent.action=="cancel"){
            cancel?.invoke()
            return START_NOT_STICKY
        }
        val channel="processing"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel,getString(R.string.app_name),NotificationManager.IMPORTANCE_LOW))
        val notification=Notification.Builder(this,channel)
            .setContentTitle(getString(R.string.app_name)+" • "+say("Processing","處理中"))
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this,0,Intent(this,Studio::class.java),PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null,local("Cancel"),PendingIntent.getService(this,1,
                Intent(this,ProcessingService::class.java).setAction("cancel").setData(android.net.Uri.parse("astro:job/$job")).putExtra("job",job),PendingIntent.FLAG_IMMUTABLE)).build())
            .build()
        startForeground(10,notification,if(Build.VERSION.SDK_INT>=35)ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
            else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if(lock==null) lock=getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"TimeLapse:processing").apply { acquire(6*3600000L) }
        return START_NOT_STICKY
    }
    override fun onTimeout(startId:Int,fgsType:Int){ cancel?.invoke();stopSelf() }
    override fun onDestroy(){
        lock?.let { if(it.isHeld)it.release() }
        super.onDestroy()
    }
}
