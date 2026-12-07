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
    private val lock = Any()
    private val started = AtomicBoolean(false)
    @Volatile private var attempted = false
    @Volatile private var port = 0
    @Volatile private var auth = ""

    suspend fun ensureStarted(context: Context) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (started.get()) {
                val healthy = runCatching {
                    command(JSONObject().put("action", "ping")).optBoolean("ok")
                }.getOrDefault(false)
                check(healthy) { "Node.js supervisor stopped. Restart Demon Bot Hosting to recover the embedded runtime." }
                return@withContext
            }

            // Node.js Mobile supports one Node runtime per Android process. Never
            // attempt a second start after a failed or exited first attempt.
            check(!attempted) {
                "Node.js runtime startup already failed in this app process. Close and reopen Demon Bot Hosting, then try again."
            }
            attempted = true

            val runtime = BotFiles.copyNodeRuntimeAssets(context.applicationContext)
            val selectedPort = ServerSocket(0).use { it.localPort }
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val selectedAuth = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            val root = File(context.filesDir, "projects").apply { mkdirs() }
            val nodeTemp = File(context.cacheDir, "node-tmp").apply { mkdirs() }
            val compileCache = File(context.cacheDir, "node-compile-cache").apply { mkdirs() }
            port = selectedPort
            auth = selectedAuth

            Thread({
                runCatching {
                    NodeBridge.startNodeWithArguments(
                        arrayOf(
                            "node",
                            File(runtime, "supervisor.js").absolutePath,
                            selectedPort.toString(),
                            selectedAuth,
                            root.absolutePath,
                            File(runtime, "node_modules").absolutePath,
                            nodeTemp.absolutePath,
                            context.filesDir.absolutePath,
                            compileCache.absolutePath
                        )
                    )
                }
            }, "Demon-Node-Runtime").apply {
                isDaemon = true
                start()
            }

            var failure: Exception? = null
            repeat(40) {
                try {
                    if (command(JSONObject().put("action", "ping")).optBoolean("ok")) {
                        started.set(true)
                        return@withContext
                    }
                } catch (e: Exception) {
                    failure = e
                }
                Thread.sleep(250)
            }
            throw IllegalStateException("Node.js supervisor failed to start. Restart the app before retrying.", failure)
        }
    }

    suspend fun startBot(context: Context, bot: HostedBot, token: String) = withContext(Dispatchers.IO) {
        ensureStarted(context)
        val entry = BotFiles.writeSource(context, bot)
        check(entry.extension == "js") { "JavaScript source file expected." }
        val response = command(
            JSONObject()
                .put("action", "start")
                .put("id", bot.id.toString())
                .put("entry", entry.absolutePath)
                .put("token", token)
        )
        check(response.optBoolean("ok")) {
            response.optString("error", "Could not start JavaScript bot.")
        }
    }

    suspend fun stopBot(id: Long) = withContext(Dispatchers.IO) {
        if (started.get()) {
            val response = command(JSONObject().put("action", "stop").put("id", id.toString()))
            check(response.optBoolean("ok")) { response.optString("error", "Could not stop JavaScript bot.") }
        }
    }

    suspend fun stopAll() = withContext(Dispatchers.IO) {
        if (started.get()) {
            val response = command(JSONObject().put("action", "stopAll"))
            check(response.optBoolean("ok")) { response.optString("error", "Could not stop JavaScript bots.") }
        }
    }

    suspend fun logs(after: Long = 0) = withContext(Dispatchers.IO) {
        if (!started.get()) JSONObject().put("ok", true).put("logs", org.json.JSONArray())
        else command(JSONObject().put("action", "logs").put("after", after))
    }

    private fun command(payload: JSONObject): JSONObject {
        check(port > 0 && auth.isNotBlank()) { "Node runtime is not initialized." }
        val request = JSONObject(payload.toString()).put("auth", auth)
        Socket().use { socket ->
            socket.connect(java.net.InetSocketAddress("127.0.0.1", port), 1500)
            socket.soTimeout = 4000
            val writer = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)
            writer.write(request.toString())
            writer.newLine()
            writer.flush()
            return JSONObject(
                socket.getInputStream().bufferedReader(Charsets.UTF_8).readLine()
                    ?: error("Runtime closed socket without a response.")
            )
        }
    }
}
