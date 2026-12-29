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
                    Text(when (current) { "CONNECTED" -> "WARP MASQUE tunnel is active"; "CONNECTING" -> "Negotiating secure Cloudflare route…"; "ERROR" -> error.ifBlank { "Unable to establish the tunnel" }; else -> "Your device traffic, privately routed" }, color = Muted, fontSize = 13.sp)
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
                    InfoTile("ROUTING", "All apps", Modifier.weight(1f))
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
                        Text("FULL DEVICE ROUTE", color = Color(0xFFE8ECF3), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.25.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("All apps use Cloudflare WARP", color = Muted, fontSize = 11.sp)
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
                Text("RBXLINK  •  FULL DEVICE VPN", color = Color(0xFF596273), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.1.sp)
                Spacer(Modifier.height(12.dp))
            }

            if (settings) {
                AlertDialog(
                    onDismissRequest = { settings = false },
                    title = { Text("Connection settings") },
                    text = { Text("Routing: Full device tunnel\nProtocol: Cloudflare WARP MASQUE\nTransport: Automatic (HTTP/3 with fallback)\n\nAll apps except RbxLink use the WARP tunnel.", color = Muted) },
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
    val accent = Color(0xFF00C8FF)
    val pulse = rememberInfiniteTransition(label = "portal-orb-pulse")
    val phase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "orb-phase"
    )
    val breathe by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb-breathe"
    )
    val glow by animateFloatAsState(
        targetValue = if (connected) 1f else if (busy) 0.62f else 0.20f,
        animationSpec = tween(800),
        label = "orb-glow"
    )
    Box(
        Modifier.fillMaxWidth().height(270.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension * 0.235f
            val halo = radius * (2.15f + 0.12f * breathe)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.27f * glow), accent.copy(alpha = 0.07f * glow), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = halo
                ),
                radius = halo,
                center = Offset(cx, cy)
            )
            // Three expanding signal waves, matching Portal Play's orb motion.
            for (i in 0..2) {
                val progress = (phase + i / 3f) % 1f
                val waveRadius = radius * (1.18f + progress * 1.08f)
                drawCircle(
                    color = accent.copy(alpha = (1f - progress) * 0.48f * glow),
                    radius = waveRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            drawCircle(
                color = Color(0xFF141A27),
                radius = radius * 1.08f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accent.copy(alpha = if (connected) 0.95f else 0.42f),
                radius = radius * 1.08f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2.dp.toPx())
            )
            if (busy || connected) {
                val sweep = if (busy) 105f else 65f
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.12f), accent, Color.Transparent),
                        center = Offset(cx, cy)
                    ),
                    startAngle = phase * 360f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 1.08f, cy - radius * 1.08f),
                    size = androidx.compose.ui.geometry.Size(radius * 2.16f, radius * 2.16f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Box(
            Modifier.size(116.dp)
                .scale(breathe)
                .shadow(
                    elevation = if (connected) 30.dp else 18.dp,
                    shape = CircleShape,
                    ambientColor = accent.copy(alpha = 0.30f * glow),
                    spotColor = accent.copy(alpha = 0.38f * glow)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF263449), Color(0xFF111927), Color(0xFF090E18))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.55f * glow), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            RobloxMark(Modifier.size(48.dp), if (connected) Color.White else Color(0xFF8490A2))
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
