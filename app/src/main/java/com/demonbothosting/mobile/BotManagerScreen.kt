package com.demonbothosting.mobile

import android.database.sqlite.SQLiteConstraintException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BotPanel = Color(0xFF15171B)
private val BotSilver = Color(0xFFD0D4DA)
private val BotMuted = Color(0xFF9299A3)
private val BotRed = Color(0xFFB7444B)

private fun languageCapability(language: String): String = when (language) {
    "BDScript (BDFD)" -> "Editor/import-export only · BDFD runtime required"
    else -> "Embedded runtime integration pending"
}

@Composable
fun BotManagerScreen() {
    val context = LocalContext.current
    val database = remember { BotDatabase(context) }
    val scope = rememberCoroutineScope()
    var bots by remember { mutableStateOf<List<HostedBot>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HostedBot?>(null) }
    var screenError by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        bots = withContext(Dispatchers.IO) { database.listBots() }
    }

    LaunchedEffect(database) {
        try {
            refresh()
        } catch (error: Exception) {
            screenError = error.message ?: "Could not load saved bots."
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your bots", color = BotSilver, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("${bots.size} saved project(s)", color = BotMuted, fontSize = 12.sp)
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BotSilver,
                    contentColor = Color(0xFF090A0C)
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" Add bot")
            }
        }

        Text(
            "Saved projects are local drafts. They are not running until the Android runtime is connected.",
            color = BotMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )

        screenError?.let {
            Text(it, color = BotRed, fontSize = 12.sp)
        }

        if (loading) {
            CircularProgressIndicator(color = BotSilver)
        } else if (bots.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = BotPanel),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null, tint = BotSilver)
                    Text("No bot projects yet", color = BotSilver, fontWeight = FontWeight.SemiBold)
                    Text("Create a project to start organizing your bot deployments.", color = BotMuted, fontSize = 12.sp)
                    OutlinedButton(onClick = { showAddDialog = true }) { Text("Create first bot") }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(bots, key = { it.id }) { bot ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = BotPanel),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(bot.name, color = BotSilver, fontWeight = FontWeight.SemiBold)
                                Text("${bot.template} · ${bot.language}", color = BotMuted, fontSize = 12.sp)
                                Text(languageCapability(bot.language), color = BotMuted, fontSize = 10.sp)
                                Text("Not deployed", color = BotRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { pendingDelete = bot }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${bot.name}", tint = BotMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBotDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, template, language ->
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { database.addBot(name, template, language) }
                        refresh()
                        showAddDialog = false
                        screenError = null
                    } catch (_: SQLiteConstraintException) {
                        screenError = "A bot with that name already exists."
                    } catch (error: Exception) {
                        screenError = error.message ?: "Could not save this bot."
                    }
                }
            }
        )
    }

    pendingDelete?.let { bot ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${bot.name}?") },
            text = { Text("This removes the saved local project record. It does not stop or delete any running bot.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { database.deleteBot(bot.id) }
                        refresh()
                        pendingDelete = null
                    }
                }) { Text("Delete", color = BotRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AddBotDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("Basic") }
    var language by remember { mutableStateOf("JavaScript") }
    var languageExpanded by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create bot project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(40)
                        error = null
                    },
                    label = { Text("Bot name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Language", fontWeight = FontWeight.SemiBold)
                Column {
                    OutlinedButton(onClick = { languageExpanded = true }) { Text(language) }
                    DropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                        listOf("JavaScript", "Python", "BDScript (BDFD)").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { language = option; languageExpanded = false }
                            )
                        }
                    }
                }
                Text("Template", fontWeight = FontWeight.SemiBold)
                Column {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(template)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("Basic", "Moderation", "Welcome").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    template = option
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                error?.let { Text(it, color = BotRed, fontSize = 12.sp) }
                Text("This creates a local project record only. Runtime support depends on the selected language; no Discord token is requested or stored.", color = BotMuted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    error = "Enter a bot name."
                } else {
                    onSave(name.trim(), template, language)
                }
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
