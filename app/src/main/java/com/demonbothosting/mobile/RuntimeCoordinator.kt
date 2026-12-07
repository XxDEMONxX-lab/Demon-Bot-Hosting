package com.demonbothosting.mobile
import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
object RuntimeCoordinator {
 private val running=ConcurrentHashMap.newKeySet<Long>()
 suspend fun initialize(context:Context){NodeEngine.ensureStarted(context.applicationContext);ensurePython(context.applicationContext)}
 suspend fun startBot(context:Context,bot:HostedBot)=withContext(Dispatchers.IO){
  require(bot.language!="BDScript (BDFD)"){"BDScript is edited/exported here; BDFD's own platform is required to execute it."}
  val token=SecureTokenStore.get(context,bot.id)?:error("Save this bot's Discord token before starting.")
  when(bot.language){
   "JavaScript"->NodeEngine.startBot(context.applicationContext,bot,token)
   "Python"->{ensurePython(context.applicationContext);BotFiles.writeSource(context,bot);val r=Python.getInstance().getModule("bot_runtime").callAttr("start_bot",bot.id.toString(),bot.sourceCode,token);check(r.toBoolean())}
   else->error("Unsupported bot language.")
  }
  running.add(bot.id)
 }
 suspend fun stopBot(bot:HostedBot)=withContext(Dispatchers.IO){
  when(bot.language){"JavaScript"->NodeEngine.stopBot(bot.id);"Python"->if(Python.isStarted())Python.getInstance().getModule("bot_runtime").callAttr("stop_bot",bot.id.toString())}
  running.remove(bot.id)
 }
 suspend fun stopAll()=withContext(Dispatchers.IO){NodeEngine.stopAll();if(Python.isStarted())Python.getInstance().getModule("bot_runtime").callAttr("stop_all");running.clear()}
 fun isRunning(id:Long)=running.contains(id)
 private fun ensurePython(context:Context){if(!Python.isStarted())Python.start(AndroidPlatform(context))}
}