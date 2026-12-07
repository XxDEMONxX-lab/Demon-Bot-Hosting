package com.demonbothosting.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MatteBlack = Color(0xFF090A0C)
private val Panel = Color(0xFF15171B)
private val Titanium = Color(0xFFD0D4DA)
private val Muted = Color(0xFF9299A3)
private val AccentRed = Color(0xFFB7444B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Titanium,
                    secondary = AccentRed,
                    background = MatteBlack,
                    surface = Panel,
                    onPrimary = MatteBlack,
                    onBackground = Titanium,
                    onSurface = Titanium
                )
            ) {
                DemonBotHostingApp()
            }
        }
    }
}

private enum class AppTab(
    val title: String,
    val icon: ImageVector
) {
    Dashboard("Home", Icons.Default.Dashboard),
    Bots("Bots", Icons.Default.Bolt),
    Console("Console", Icons.Default.Terminal),
    Settings("Settings", Icons.Default.Tune)
}

@Composable
private fun DemonBotHostingApp() {
    var selectedTab by remember { mutableStateOf(AppTab.Dashboard) }
    var showRuntimeInfo by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MatteBlack,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Header()
            Spacer(Modifier.height(24.dp))

            when (selectedTab) {
                AppTab.Dashboard -> DashboardScreen(
                    onRuntimeSetup = { showRuntimeInfo = true }
                )
                AppTab.Bots -> InformationalScreen(
                    title = "Your bots",
                    description = "Bot deployment becomes available after the phone runtime and secure backend are configured.",
                    icon = Icons.Default.Bolt
                )
                AppTab.Console -> InformationalScreen(
                    title = "Live console",
                    description = "Runtime logs will appear here after a hosting runtime is connected. No simulated logs are shown.",
                    icon = Icons.Default.Terminal
                )
                AppTab.Settings -> InformationalScreen(
                    title = "Settings",
                    description = "Runtime, account and security settings will be enabled as their services are implemented.",
                    icon = Icons.Default.Tune
                )
            }
        }
    }

    if (showRuntimeInfo) {
        AlertDialog(
            onDismissRequest = { showRuntimeInfo = false },
            containerColor = Panel,
            title = { Text("Android runtime setup") },
            text = {
                Text(
                    "The Android hosting runtime is not connected yet. " +
                        "The next implementation phase must install and verify Termux, " +
                        "configure its documented command integration, and add a supervised Node.js service. " +
                        "Bot execution is intentionally not enabled in this starter build."
                )
            },
            confirmButton = {
                TextButton(onClick = { showRuntimeInfo = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "DEMON",
            color = Titanium,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
        Text(
            text = "Bot Hosting",
            color = Titanium,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Your phone. Your bots. Your control.",
            color = Muted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DashboardScreen(onRuntimeSetup: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = AccentRed.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(
                            Icons.Default.Code,
                            contentDescription = null,
                            tint = AccentRed,
                            modifier = Modifier.padding(9.dp).size(20.dp)
                        )
                    }
                    Text(
                        "HOST STATUS",
                        color = Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
                Text(
                    "Runtime not connected",
                    color = Titanium,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Connect the Android hosting runtime before deploying bots.",
                    color = Muted,
                    fontSize = 13.sp
                )
                androidx.compose.material3.Button(
                    onClick = onRuntimeSetup,
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Titanium,
                        contentColor = MatteBlack
                    )
                ) {
                    Text("Runtime setup")
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                modifier = Modifier.weight(1f),
                title = "Running bots",
                value = "—"
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                title = "Registered users",
                value = "—"
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    "GETTING STARTED",
                    color = Titanium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    "The first release establishes the Android app foundation. " +
                        "Termux integration, the local API, authentication and bot lifecycle " +
                        "will be added and tested in subsequent implementation phases.",
                    color = Muted,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(
                value,
                color = Titanium,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun InformationalScreen(
    title: String,
    description: String,
    icon: ImageVector
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Icon(icon, contentDescription = null, tint = Titanium, modifier = Modifier.size(42.dp))
        Text(title, color = Titanium, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(
            description,
            color = Muted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}
