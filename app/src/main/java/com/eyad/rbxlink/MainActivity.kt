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
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Ink = Color(0xFF07090E)
private val Panel = Color(0xFF111722)
private val Red = Color(0xFFFF3658)
private val Muted = Color(0xFF8994A6)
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
    var settings by remember { mutableStateOf(false) }
    val connected = state == "CONNECTED"
    val busy = state == "CONNECTING"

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

    val transition = rememberInfiniteTransition(label = "rbxlink-orbit")
    val orbit by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(12500, easing = LinearEasing)), label = "orbit")
    val reverseOrbit by transition.animateFloat(360f, 0f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "reverse-orbit")
    val breathe by transition.animateFloat(0.97f, 1.035f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val glow by animateFloatAsState(if (connected) 0.28f else if (busy) 0.20f else 0.10f, tween(700), label = "glow")
    val accent = if (connected) Green else Red

    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Red)) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color(0xFF6E1429).copy(alpha = 0.14f), size.width * 0.66f, Offset(size.width * 0.92f, size.height * 0.35f))
                drawCircle(Color(0xFF1B2940).copy(alpha = 0.13f), size.width * 0.50f, Offset(size.width * 0.02f, size.height * 0.85f))
                for (i in 0..34) {
                    val x = ((i * 137 + 19) % 997) / 997f * size.width
                    val y = ((i * 193 + 61) % 991) / 991f * size.height
                    drawCircle(Color.White.copy(alpha = if (i % 4 == 0) 0.16f else 0.055f), if (i % 4 == 0) 1.5.dp.toPx() else 0.8.dp.toPx(), Offset(x, y))
                }
            }

            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 25.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF171F2B)), contentAlignment = Alignment.Center) {
                        RobloxMark(Modifier.size(25.dp), Red)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("RbxLink", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { settings = true }, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Panel)) {
                        Icon(Icons.Outlined.Settings, null, tint = Color(0xFFB7C1D0))
                    }
                }

                Spacer(Modifier.weight(1f))

                WarpToggleVisual(connected = connected, busy = busy)

                Spacer(Modifier.height(25.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    AnimatedContent(targetState = state, label = "connection-label") { current ->
                        Text(when (current) { "CONNECTED" -> "CONNECTED"; "CONNECTING" -> "ESTABLISHING SECURE LINK"; "ERROR" -> "CONNECTION FAILED"; else -> "READY TO CONNECT" }, color = if (connected) Green else Color(0xFFE3E7EE), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.1.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                AnimatedContent(targetState = state, label = "connection-subtitle") { current ->
                    Text(when (current) { "CONNECTED" -> "WARP MASQUE tunnel is active"; "CONNECTING" -> "Negotiating secure Cloudflare route…"; "ERROR" -> error.ifBlank { "Unable to establish the tunnel" }; else -> "Your Roblox connection, privately routed" }, color = Muted, fontSize = 13.sp)
                }

                Spacer(Modifier.height(31.dp))
                Button(
                    onClick = {
                        if (connected || busy) {
                            context.startService(Intent(context, RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_STOP))
                        } else {
                            val request = VpnService.prepare(context)
                            if (request == null) ContextCompat.startForegroundService(context, Intent(context, RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_START))
                            else permission.launch(request)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(19.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (connected) Color(0xFF202B35) else Red)
                ) {
                    Text(if (busy) "CANCEL" else if (connected) "DISCONNECT" else "CONNECT", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp, fontSize = 14.sp)
                }

                Spacer(Modifier.height(17.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoTile("ROUTING", "Roblox only", Modifier.weight(1f))
                    InfoTile("PROTOCOL", "WARP · MASQUE", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Panel.copy(alpha = 0.88f))
                        .border(1.dp, Color.White.copy(alpha = 0.055f), RoundedCornerShape(15.dp))
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PRIVATE GAME ROUTE", color = Color(0xFFE8ECF3), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.25.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("Other apps stay on your normal network", color = Muted, fontSize = 11.sp)
                    }
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            color = Red,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (connected) "ACTIVE" else "READY", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("RBXLINK  •  PRIVATE GAME ROUTE", color = Color(0xFF596273), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.1.sp)
                Spacer(Modifier.height(12.dp))
            }

            if (settings) {
                AlertDialog(
                    onDismissRequest = { settings = false },
                    title = { Text("Connection settings") },
                    text = { Text("Routing: Roblox only\nProtocol: Cloudflare WARP MASQUE\nTransport: Automatic (HTTP/3 with fallback)\n\nOther apps continue using your normal connection.", color = Muted) },
                    confirmButton = { TextButton(onClick = { settings = false }) { Text("Close") } },
                    containerColor = Panel,
                    titleContentColor = Color.White
                )
            }
        }
    }
}


@Composable
private fun WarpToggleVisual(connected: Boolean, busy: Boolean) {
    val accent = if (connected) Green else Red
    val knobOffset by animateDpAsState(
        targetValue = if (connected) 154.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 190f),
        label = "vpn-toggle-position"
    )
    val glow by animateFloatAsState(
        targetValue = if (connected) 0.24f else if (busy) 0.18f else 0.07f,
        animationSpec = tween(650),
        label = "vpn-toggle-glow"
    )
    val pulse = rememberInfiniteTransition(label = "vpn-toggle-pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vpn-toggle-scale"
    )
    Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(width = 286.dp, height = 140.dp)
                .scale(pulseScale)
                .clip(RoundedCornerShape(80.dp))
                .background(accent.copy(alpha = glow))
                .blur(34.dp)
        )
        Canvas(Modifier.size(width = 310.dp, height = 170.dp)) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.045f),
                style = Stroke(width = 1.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
            )
            if (busy || connected) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, accent.copy(alpha = 0.08f), accent, Color.Transparent)),
                    startAngle = -35f,
                    sweepAngle = 105f,
                    useCenter = false,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Box(
            Modifier.size(width = 270.dp, height = 112.dp)
                .clip(RoundedCornerShape(70.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF171D28), Color(0xFF24202A), Color(0xFF171D28))))
                .border(1.dp, accent.copy(alpha = if (connected) 0.42f else 0.16f), RoundedCornerShape(70.dp))
        ) {
            Box(
                Modifier.offset(x = knobOffset, y = 8.dp)
                    .size(96.dp)
                    .shadow(22.dp, CircleShape, ambientColor = accent.copy(alpha = 0.25f), spotColor = accent.copy(alpha = 0.30f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFFFFF), Color(0xFFE8EAF0), Color(0xFFBFC5D0))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                RobloxMark(Modifier.size(37.dp), Color(0xFF171B24))
            }
            Text(
                text = if (connected) "ON" else "OFF",
                modifier = Modifier.align(if (connected) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 27.dp),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
private fun InfoTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Panel.copy(alpha = 0.92f)).border(1.dp, Color.White.copy(alpha = 0.065f), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 15.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
        Spacer(Modifier.height(9.dp))
        Text(value, color = Color(0xFFE8ECF3), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RobloxMark(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier) {
        rotate(-12f) {
            val side = size.minDimension * 0.78f
            val left = (size.width - side) / 2
            val top = (size.height - side) / 2
            drawRoundRect(color, Offset(left, top), Size(side, side), androidx.compose.ui.geometry.CornerRadius(side * 0.1f))
            val hole = side * 0.30f
            drawRoundRect(Ink, Offset(center.x - hole / 2, center.y - hole / 2), Size(hole, hole), androidx.compose.ui.geometry.CornerRadius(hole * 0.06f))
        }
    }
}
