package com.demonbothosting.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val CommandPanel = Color(0xFF15171B)
private val CommandSilver = Color(0xFFD0D4DA)
private val CommandMuted = Color(0xFF9299A3)
private val CommandRed = Color(0xFFB7444B)

@Composable
fun CommandsScreen() {
    val context = LocalContext.current
    val database = remember { BotDatabase(context) }
    val scope = rememberCoroutineScope()
    var bots by remember { mutableStateOf<List<HostedBot>>(emptyList()) }
    var selectedBot by remember { mutableStateOf<HostedBot?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var commandName by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("!") }
    var status by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        bots = withContext(Dispatchers.IO) { database.listBots() }
        selectedBot = bots.firstOrNull()
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Command builder", color = CommandSilver, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Generate a prefix-command handler and add it to a bot's source code.", color = CommandMuted, fontSize = 12.sp)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CommandPanel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TARGET BOT", color = CommandMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedBot?.let { "${it.name} · ${it.language}" } ?: "Select a bot")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        bots.forEach { bot ->
                            DropdownMenuItem(text = { Text("${bot.name} · ${bot.language}") }, onClick = {
                                selectedBot = bot
                                menuOpen = false
                                status = null
                            })
                        }
                    }
                }
                OutlinedTextField(commandName, { commandName = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }.take(32) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Command name") }, placeholder = { Text("ping") })
                OutlinedTextField(prefix, { prefix = it.take(3).filterNot { c -> c.isWhitespace() } },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Prefix") }, placeholder = { Text("!") })
                OutlinedTextField(response, { response = it.take(2000) }, modifier = Modifier.fillMaxWidth(),
                    minLines = 3, maxLines = 6, label = { Text("Bot response") }, placeholder = { Text("Pong!") })
                Text(
                    when (selectedBot?.language) {
                        "JavaScript" -> "Requires a discord.js client named client and Message Content Intent."
                        "Python" -> "Requires a discord.py commands.Bot named bot and message_content intent."
                        "BDScript (BDFD)" -> "BDScript executes on BDFD, not in this phone runtime. Use BDFD's command editor."
                        else -> "Create a bot first, then select it here."
                    },
                    color = CommandMuted, fontSize = 11.sp, lineHeight = 16.sp
                )
                Button(
                    onClick = {
                        val bot = selectedBot ?: return@Button
                        val name = commandName.trim()
                        val commandPrefix = prefix
                        val reply = response
                        scope.launch {
                            saving = true
                            status = null
                            try {
                                withContext(Dispatchers.IO) {
                                    val current = database.listBots().firstOrNull { it.id == bot.id }
                                        ?: error("Selected bot no longer exists.")
                                    require(name.matches(Regex("[a-z0-9_]{1,32}"))) { "Invalid command name." }
                                    require(commandPrefix.isNotBlank()) { "Enter a command prefix." }
                                    require(reply.isNotBlank()) { "Enter a response." }
                                    when (bot.language) {
                                        "JavaScript" -> {
                                            require(current.sourceCode.contains("client")) { "Your JavaScript source must create a discord.js client named client first." }
                                            val marker = "// DEMON_BOT_COMMAND:$name"
                                            require(!current.sourceCode.contains(marker)) { "That command is already in this bot's source." }
                                            val code = """
                                                $marker
                                                client.on('messageCreate', async (message) => {
                                                  if (message.author.bot || !message.content.startsWith(${JSONObject.quote(commandPrefix)})) return;
                                                  const parts = message.content.slice(${commandPrefix.length}).trim().split(/\s+/);
                                                  const invoked = (parts.shift() || '').toLowerCase();
                                                  if (invoked !== ${JSONObject.quote(name)}) return;
                                                  await message.reply(${JSONObject.quote(reply)});
                                                });
                                            """.trimIndent()
                                            database.updateSource(bot.id, current.sourceCode.trimEnd() + "\n\n" + code + "\n")
                                        }
                                        "Python" -> {
                                            require(current.sourceCode.contains("bot")) { "Your Python source must create a discord.py commands.Bot named bot first." }
                                            val marker = "# DEMON_BOT_COMMAND:$name"
                                            require(!current.sourceCode.contains(marker)) { "That command is already in this bot's source." }
                                            val code = """
                                                $marker
                                                bot.command_prefix = ${JSONObject.quote(commandPrefix)}
                                                @bot.command(name=${JSONObject.quote(name)})
                                                async def demon_command_$name(ctx):
                                                    await ctx.send(${JSONObject.quote(reply)})
                                            """.trimIndent()
                                            database.updateSource(bot.id, current.sourceCode.trimEnd() + "\n\n" + code + "\n")
                                        }
                                        else -> error("BDScript commands must be created in the BDFD platform.")
                                    }
                                }
                                status = "Command added to ${bot.name}'s source. Restart the bot to load the updated code."
                                commandName = ""
                                response = ""
                                bots = withContext(Dispatchers.IO) { database.listBots() }
                                selectedBot = bots.firstOrNull { it.id == bot.id }
                            } catch (e: Exception) {
                                status = e.message ?: "Could not add command."
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving && selectedBot != null && commandName.isNotBlank() && prefix.isNotBlank() && response.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CommandSilver, contentColor = Color(0xFF090A0C))
                ) {
                    Icon(Icons.Default.Code, contentDescription = null)
                    Text(if (saving) "Adding…" else "Add command to bot")
                }
                status?.let { Text(it, color = if (it.startsWith("Command added")) Color(0xFF83C995) else CommandRed, fontSize = 12.sp) }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CommandPanel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("IMPORTANT", color = CommandSilver, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "This builder edits saved source code; it does not register slash commands or deploy commands to Discord. Enable Message Content Intent in the Discord Developer Portal, then restart the bot. BDScript must be executed by BDFD.",
                    color = CommandMuted, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
        }
    }
}
