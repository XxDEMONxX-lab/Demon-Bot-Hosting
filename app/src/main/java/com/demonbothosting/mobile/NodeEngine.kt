package com.demonbothosting.mobile
import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
object NodeEngine {
 private val lock=Any();private val started=AtomicBoolean(false)
 @Volatile private var port=0
 @Volatile private var auth=""
 suspend fun ensureStarted(context:Context)=withContext(Dispatchers.IO){
  synchronized(lock){
   if(started.get()){check(command(JSONObject().put("action","ping")).optBoolean("ok")){"Node runtime is unavailable; restart the app."};return@withContext}
   val runtime=BotFiles.copyNodeRuntimeAssets(context.applicationContext)
   val selectedPort=ServerSocket(0).use{it.localPort}
   val bytes=ByteArray(32).also{SecureRandom().nextBytes(it)}
   val selectedAuth=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
   val root=File(context.filesDir,"projects").apply{mkdirs()}
   port=selectedPort;auth=selectedAuth;started.set(true)
   Thread({NodeBridge.startNodeWithArguments(arrayOf("node",File(runtime,"supervisor.js").absolutePath,selectedPort.toString(),selectedAuth,root.absolutePath,File(runtime,"node_modules").absolutePath))},"Demon-Node-Runtime").apply{isDaemon=true;start()}
   var failure:Exception?=null
   repeat(40){try{if(command(JSONObject().put("action","ping")).optBoolean("ok"))return@withContext}catch(e:Exception){failure=e};Thread.sleep(250)}
   started.set(false);throw IllegalStateException("Node.js supervisor failed to start.",failure)
  }
 }
 suspend fun startBot(context:Context,bot:HostedBot,token:String)=withContext(Dispatchers.IO){
  ensureStarted(context);val entry=BotFiles.writeSource(context,bot);check(entry.extension=="js")
  val r=command(JSONObject().put("action","start").put("id",bot.id.toString()).put("entry",entry.absolutePath).put("token",token))
  check(r.optBoolean("ok")){r.optString("error","Could not start JavaScript bot.")}
 }
 suspend fun stopBot(id:Long)=withContext(Dispatchers.IO){if(started.get()){val r=command(JSONObject().put("action","stop").put("id",id.toString()));check(r.optBoolean("ok")){r.optString("error")}}}
 suspend fun stopAll()=withContext(Dispatchers.IO){if(started.get())command(JSONObject().put("action","stopAll"))}
 suspend fun logs(after:Long=0)=withContext(Dispatchers.IO){if(!started.get())JSONObject().put("ok",true).put("logs",org.json.JSONArray())else command(JSONObject().put("action","logs").put("after",after))}
 private fun command(payload:JSONObject):JSONObject{
  check(port>0&&auth.isNotBlank()){"Node runtime is not initialized."}
  val req=JSONObject(payload.toString()).put("auth",auth)
  Socket().use{s->s.connect(java.net.InetSocketAddress("127.0.0.1",port),1500);s.soTimeout=4000
   val w=s.getOutputStream().bufferedWriter(Charsets.UTF_8);w.write(req.toString());w.newLine();w.flush()
   return JSONObject(s.getInputStream().bufferedReader(Charsets.UTF_8).readLine()?:error("Runtime closed socket"))
  }
 }
}