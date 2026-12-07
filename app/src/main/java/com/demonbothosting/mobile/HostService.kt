package com.demonbothosting.mobile
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
class HostService:Service(){
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val c=NotificationChannel(CHANNEL,"Hosting status",NotificationManager.IMPORTANCE_LOW);c.description="Status while this phone runs Discord bots";getSystemService(NotificationManager::class.java).createNotificationChannel(c)}}
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  if(intent?.action==ACTION_STOP){scope.launch{runCatching{RuntimeCoordinator.stopAll()};HostState.setRunning(this@HostService,false);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf(startId)};return START_NOT_STICKY}
  startForeground(ID,notification("Starting embedded runtimes…"));HostState.setRunning(this,true)
  scope.launch{try{RuntimeCoordinator.initialize(applicationContext);HostState.setRuntimeStatus(this@HostService,"Ready");getSystemService(NotificationManager::class.java).notify(ID,notification("Runtime ready · bots run on this phone"))}catch(e:Exception){HostState.setRuntimeStatus(this@HostService,e.message?:"Runtime error");getSystemService(NotificationManager::class.java).notify(ID,notification("Runtime error · open app for details"))}}
  return START_STICKY
 }
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onDestroy(){HostState.setRunning(this,false);scope.cancel();super.onDestroy()}
 private fun notification(message:String):Notification{
  val stop=Intent(this,HostService::class.java).apply{action=ACTION_STOP}
  val flags=android.app.PendingIntent.FLAG_UPDATE_CURRENT or (if(Build.VERSION.SDK_INT>=23)android.app.PendingIntent.FLAG_IMMUTABLE else 0)
  val pi=android.app.PendingIntent.getService(this,2,stop,flags)
  val b=if(Build.VERSION.SDK_INT>=26){Notification.Builder(this,CHANNEL)}else{
   @Suppress("DEPRECATION")
   Notification.Builder(this)
  }
  return b.setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("Demon Bot Hosting").setContentText(message).setOngoing(true).setCategory(Notification.CATEGORY_SERVICE).addAction(android.R.drawable.ic_media_pause,"Stop bots",pi).build()
 }
 companion object{
  const val ACTION_START="com.demonbothosting.mobile.action.START_HOST";const val ACTION_STOP="com.demonbothosting.mobile.action.STOP_HOST"
  private const val CHANNEL="demon_host_status";private const val ID=4101
  fun start(c:Context){val i=Intent(c,HostService::class.java).setAction(ACTION_START);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i)else c.startService(i)}
  fun stop(c:Context){c.startService(Intent(c,HostService::class.java).setAction(ACTION_STOP))}
 }
}
object HostState{
 private const val PREFS="host_state"
 fun isRunning(c:Context)=c.getSharedPreferences(PREFS,0).getBoolean("controller_running",false)
 fun setRunning(c:Context,v:Boolean){c.getSharedPreferences(PREFS,0).edit().putBoolean("controller_running",v).apply()}
 fun runtimeStatus(c:Context)=c.getSharedPreferences(PREFS,0).getString("runtime_status","Not started")?:"Not started"
 fun setRuntimeStatus(c:Context,v:String){c.getSharedPreferences(PREFS,0).edit().putString("runtime_status",v.take(160)).apply()}
}