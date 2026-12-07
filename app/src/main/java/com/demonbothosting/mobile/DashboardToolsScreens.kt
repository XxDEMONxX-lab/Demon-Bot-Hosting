package com.demonbothosting.mobile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ToolPanel = Color(0xFF15171B)
private val ToolSilver = Color(0xFFD0D4DA)
private val ToolMuted = Color(0xFF9299A3)
private val ToolGreen = Color(0xFF83C995)
private val ToolRed = Color(0xFFB7444B)

private data class ConsoleEntry(
    val id: Long,
    val timestamp: Long,
    val level: String,
    val botId: String,
    val message: String
)

@Composable
fun ConsoleScreen() {
    var entries by remember { mutableStateOf<List<ConsoleEntry>>(emptyList()) }
    var lastId by remember { mutableLongStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val result = withContext(Dispatchers.IO) { NodeEngine.logs(lastId) }
                val array = result.optJSONArray("logs")
                if (array != null) {
                    val added = buildList {
                        for (i in 0 until array.length()) {
                            val item = array.optJSONObject(i) ?: continue
                            val id = item.optLong("id")
                            if (id <= lastId) continue
                            add(
                                ConsoleEntry(
                                    id = id,
                                    timestamp = item.optLong("at"),
                                    level = item.optString("level", "info"),
                                    botId = item.optString("botId", "system"),
                                    message = item.optString("message", "")
                                )
                            )
                        }
                    }
                    if (added.isNotEmpty()) {
                        entries = (entries + added).takeLast(250)
                        lastId = maxOf(lastId, added.maxOf { it.id })
                    }
                }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Unable to read runtime logs."
            }
            delay(1200)
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Live console", color = ToolSilver, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Node.js runtime events · newest 250 entries", color = ToolMuted, fontSize = 11.sp)
            }
            TextButton(onClick = { entries = emptyList() }) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null)
                Text(" Clear")
            }
        }
        error?.let { Text(it, color = ToolRed, fontSize = 12.sp) }
        if (entries.isEmpty()) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ToolPanel)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = ToolSilver, modifier = Modifier.size(32.dp))
                    Text("Waiting for runtime logs", color = ToolSilver, fontWeight = FontWeight.SemiBold)
                    Text("Start the phone host and a JavaScript bot to see startup messages, output and errors here.", color = ToolMuted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(entries, key = { it.id }) { entry ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = ToolPanel)) {
                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("\${entry.level.uppercase()} · \${entry.botId}", color = when (entry.level.lowercase()) {
                                    "error" -> ToolRed
                                    "warn", "warning" -> Color(0xFFE0B56D)
                                    else -> ToolGreen
                                }, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestamp)), color = ToolMuted, fontSize = 10.sp)
                            }
                            Text(entry.message, color = ToolSilver, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        Text("Python stdout is not yet connected to this in-app console; use the Android log output for Python runtime diagnostics.", color = ToolMuted, fontSize = 10.sp)
    }
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var hostRunning by remember { mutableStateOf(HostState.isRunning(context)) }
    var runtimeStatus by remember { mutableStateOf(HostState.runtimeStatus(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            hostRunning = HostState.isRunning(context)
            runtimeStatus = HostState.runtimeStatus(context)
            delay(1000)
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Settings", color = ToolSilver, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Device runtime and app controls", color = ToolMuted, fontSize = 12.sp)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ToolPanel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HOST RUNTIME", color = ToolMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Foreground service", color = ToolSilver)
                    Text(if (hostRunning) "Running" else "Stopped", color = if (hostRunning) ToolGreen else ToolMuted, fontWeight = FontWeight.Bold)
                }
                Text("Runtime status: $runtimeStatus", color = ToolMuted, fontSize = 12.sp)
                Text("Active bot processes: \${RuntimeCoordinator.runningCount()}", color = ToolMuted, fontSize = 12.sp)
                Button(
                    onClick = { HostService.stop(context) },
                    enabled = hostRunning,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ToolRed, contentColor = Color.White)
                ) { Text("Stop all bots and host") }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ToolPanel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DEVICE", color = ToolMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Device: \${Build.MANUFACTURER} \${Build.MODEL}", color = ToolSilver, fontSize = 13.sp)
                Text("Android: \${Build.VERSION.RELEASE} (API \${Build.VERSION.SDK_INT})", color = ToolMuted, fontSize = 12.sp)
                Text("Bots run locally on this device. Android battery management, force-stop and network loss can interrupt hosting.", color = ToolMuted, fontSize = 12.sp)
            }
        }
        OutlinedButton(
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Text(" Open Android app settings")
        }
        Text("Bot tokens are encrypted with Android Keystore. Do not share your APK with embedded tokens or publish user scripts as trusted code.", color = ToolMuted, fontSize = 11.sp)
    }
}
