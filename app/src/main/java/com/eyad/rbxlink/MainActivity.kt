package com.eyad.rbxlink

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Background = Color(0xFF080A10)
private val Red = Color(0xFFFF3658)
private val Green = Color(0xFF42D9A2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RbxLinkApp() }
    }
}

@Composable
private fun RbxLinkApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var state by remember { mutableStateOf("DISCONNECTED") }
    var error by remember { mutableStateOf("") }
    val connected = state == "CONNECTED"
    val busy = state == "CONNECTING"
    val accent = if (connected) Green else Red
    val buttonScale by animateFloatAsState(
        targetValue = if (busy) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "connect-button"
    )

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            ContextCompat.startForegroundService(context, Intent(context, RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_START))
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                state = i?.getStringExtra(RobloxVpnService.EXTRA_STATE) ?: "DISCONNECTED"
                error = i?.getStringExtra(RobloxVpnService.EXTRA_ERROR) ?: ""
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(RobloxVpnService.ACTION_STATE), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Background,
        surface = Color(0xFF151923),
        primary = Red
    )) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF101522), Background, Color(0xFF090B11)))
            ).statusBarsPadding().navigationBarsPadding().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("RbxLink", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
                Spacer(Modifier.height(58.dp))

                Button(
                    onClick = {
                        if (connected || busy) {
                            context.startService(Intent(context, RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_STOP))
                        } else {
                            val request = VpnService.prepare(context)
                            if (request == null) {
                                ContextCompat.startForegroundService(context, Intent(context, RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_START))
                            } else {
                                permission.launch(request)
                            }
                        }
                    },
                    modifier = Modifier.size(190.dp).scale(buttonScale),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (connected) Color(0xFF12372D) else Color(0xFF351522),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 12.dp, pressedElevation = 2.dp)
                ) {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                                radius = 310f
                            ),
                            CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(targetState = state, label = "button-state") { current ->
                            Text(
                                when (current) {
                                    "CONNECTED" -> "CONNECTED"
                                    "CONNECTING" -> "CONNECTING"
                                    "ERROR" -> "RETRY"
                                    else -> "CONNECT"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
                AnimatedContent(targetState = state, label = "status-text") { current ->
                    Text(
                        when (current) {
                            "CONNECTED" -> "You're connected"
                            "CONNECTING" -> "Connecting securely…"
                            "ERROR" -> error.ifBlank { "Connection failed" }
                            else -> "Tap to connect"
                        },
                        color = if (current == "ERROR") Color(0xFFFF8798) else Color(0xFFB7C0CE),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("Cloudflare WARP", color = Color(0xFF687386), fontSize = 12.sp, letterSpacing = 0.8.sp)
            }
        }
    }
}
