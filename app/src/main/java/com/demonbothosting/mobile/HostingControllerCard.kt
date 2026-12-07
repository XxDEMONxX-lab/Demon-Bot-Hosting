package com.demonbothosting.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val HostCardPanel = Color(0xFF15171B)
private val HostCardSilver = Color(0xFFD0D4DA)
private val HostCardMuted = Color(0xFF9299A3)
private val HostCardRed = Color(0xFFB7444B)

@Composable
fun HostingControllerCard() {
    val context = LocalContext.current
    var running by remember { mutableStateOf(HostState.isRunning(context)) }
    var permissionDenied by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            HostService.start(context)
            running = true
            permissionDenied = false
        } else {
            permissionDenied = true
        }
    }

    LaunchedEffect(Unit) {
        running = HostState.isRunning(context)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HostCardPanel)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                "PHONE HOST CONTROLLER",
                color = HostCardMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (running) "Controller active" else "Controller stopped",
                        color = HostCardSilver,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Embedded bot runtimes: not connected",
                        color = HostCardRed,
                        fontSize = 12.sp
                    )
                }
                Text(
                    if (running) "ACTIVE" else "OFF",
                    color = if (running) Color(0xFF83C995) else HostCardMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Text(
                "Starting this controller adds a persistent Android notification. " +
                    "It does not start Discord bots until the embedded language runtimes are installed and connected.",
                color = HostCardMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            if (running) {
                Button(
                    onClick = {
                        HostService.stop(context)
                        running = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HostCardRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Stop host controller")
                }
            } else {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            HostService.start(context)
                            running = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HostCardSilver,
                        contentColor = Color(0xFF090A0C)
                    )
                ) {
                    Text("Start phone host controller")
                }
            }

            if (permissionDenied) {
                Text(
                    "Notifications are disabled. Allow notifications in Android Settings to see hosting status.",
                    color = HostCardRed,
                    fontSize = 11.sp
                )
            }
        }
    }
}
