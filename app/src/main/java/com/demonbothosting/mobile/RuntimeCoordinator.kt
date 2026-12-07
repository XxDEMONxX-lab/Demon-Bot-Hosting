package com.demonbothosting.mobile
import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object RuntimeCoordinator {
 private val running = ConcurrentHashMap.newKeySet<Long>()

 suspend fun initialize(context: Context) {
  NodeEngine.ensureStarted(context.applicationContext)
  ensurePython(context.applicationContext)
 }

 suspend fun startBot(context: Context, bot: HostedBot) = withContext(Dispatchers.IO) {
  require(bot.language != "BDScript (BDFD)") { "BDScript is edited/exported here; BDFD's own platform is required to execute it." }
  val app = context.applicationContext
  check(HostingTimeStore.hasTime(app)) { "No hosting time remains. Watch a rewarded ad to add 240 minutes." }
  check(!running.contains(bot.id)) { "This bot is already running." }
  val token = SecureTokenStore.get(app, bot.id) ?: error("Save this bot's Discord token before starting.")
  when (bot.language) {
   "JavaScript" -> NodeEngine.startBot(app, bot, token)
   "Python" -> {
    ensurePython(app)
    BotFiles.writeSource(app, bot)
    val result = Python.getInstance().getModule("bot_runtime")
     .callAttr("start_bot", bot.id.toString(), bot.sourceCode, token)
    check(result.toBoolean())
   }
   else -> error("Unsupported bot language.")
  }
  val first = running.isEmpty()
  if (first) {
   try { HostingTimeStore.begin(app) }
   catch (e: Exception) {
    when (bot.language) {
     "JavaScript" -> NodeEngine.stopBot(bot.id)
     "Python" -> Python.getInstance().getModule("bot_runtime").callAttr("stop_bot", bot.id.toString())
    }
    throw e
   }
  }
  running.add(bot.id)
 }

 suspend fun stopBot(context: Context, bot: HostedBot) = withContext(Dispatchers.IO) {
  if (!running.contains(bot.id)) return@withContext
  when (bot.language) {
   "JavaScript" -> NodeEngine.stopBot(bot.id)
   "Python" -> if (Python.isStarted()) Python.getInstance().getModule("bot_runtime").callAttr("stop_bot", bot.id.toString())
  }
  running.remove(bot.id)
  if (running.isEmpty()) HostingTimeStore.end(context.applicationContext)
 }

 suspend fun stopAll(context: Context) = withContext(Dispatchers.IO) {
  NodeEngine.stopAll()
  if (Python.isStarted()) Python.getInstance().getModule("bot_runtime").callAttr("stop_all")
  running.clear()
  HostingTimeStore.end(context.applicationContext)
 }

 fun isRunning(id: Long) = running.contains(id)
 fun runningCount() = running.size
 private fun ensurePython(context: Context) {
  if (!Python.isStarted()) Python.start(AndroidPlatform(context))
 }
}