package com.dan.timelapse

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*

class ProcessingService:Service(){
    companion object {
        @Volatile var cancel:(()->Unit)?=null
    }
    private var lock:PowerManager.WakeLock?=null
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(intent?.action=="cancel"){
            cancel?.invoke()
            stopSelf()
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
                Intent(this,ProcessingService::class.java).setAction("cancel"),PendingIntent.FLAG_IMMUTABLE)).build())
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
