package com.eyad.rbxlink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF07080B)
private val Panel = Color(0xFF11151D)
private val Red = Color(0xFFFF334F)
private val Muted = Color(0xFF8993A4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RbxLinkApp() }
    }
}

@Composable
private fun RbxLinkApp() {
    var connected by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showEngineNotice by remember { mutableStateOf(false) }
    val transition = updateTransition(connected, label = "connection")
    val pulse by rememberInfiniteTransition(label = "idle-pulse").animateFloat(
        initialValue = .94f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val scale by transition.animateFloat(label = "logo-scale") { if (it) 1.08f else pulse }
    val glow by transition.animateFloat(label = "glow") { if (it) .48f else .12f }

    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Red)) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Red.copy(alpha = .10f), radius = size.width * .55f, center = Offset(size.width*.88f,size.height*.34f))
                drawCircle(Color(0xFF54162C).copy(alpha=.10f), radius=size.width*.42f, center=Offset(size.width*.05f,size.height*.78f))
                for (i in 0..23) {
                    val x = ((i * 97 + 31) % 997) / 997f * size.width
                    val y = ((i * 173 + 47) % 991) / 991f * size.height
                    drawCircle(Color.White.copy(alpha=.12f), radius=1.2.dp.toPx(), center=Offset(x,y))
                }
            }
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=24.dp, vertical=12.dp),
                horizontalAlignment=Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A202B)), contentAlignment=Alignment.Center) {
                        RobloxMark(Modifier.size(23.dp), Color(0xFFFF5367))
                    }
                    Spacer(Modifier.width(11.dp))
                    Text("RbxLink", color=Color.White, fontSize=22.sp, fontWeight=FontWeight.Bold, letterSpacing=(-.5).sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick={showSettings=true}, modifier=Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Panel)) {
                        Icon(Icons.Outlined.Settings, contentDescription="Settings", tint=Color(0xFFB7C0CE))
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(contentAlignment=Alignment.Center, modifier=Modifier.size(270.dp)) {
                    Box(Modifier.size(218.dp).scale(scale).clip(CircleShape).background(Red.copy(alpha=glow)).blur(65.dp))
                    Box(Modifier.size(196.dp).clip(CircleShape).border(1.dp, Color.White.copy(alpha=.07f), CircleShape).background(Color.White.copy(alpha=.018f)))
                    Box(Modifier.size(142.dp).scale(scale).clip(RoundedCornerShape(38.dp)).background(Brush.linearGradient(listOf(Color(0xFF35121D),Color(0xFF15151D),Color(0xFF2A101A)))), contentAlignment=Alignment.Center) {
                        RobloxMark(Modifier.size(76.dp), if (connected) Color(0xFFFF5269) else Color(0xFFE8EDF5))
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if(connected) Color(0xFF45D6A1) else Muted))
                    Text(if(connected) "CONNECTED" else "NOT CONNECTED", color=if(connected) Color(0xFF45D6A1) else Color(0xFFD1D6DF), fontSize=13.sp, fontWeight=FontWeight.Bold, letterSpacing=2.sp)
                }
                Spacer(Modifier.height(9.dp))
                Text(if(connected) "Your Roblox route is active" else "Ready when you are", color=Muted, fontSize=14.sp)
                Spacer(Modifier.height(30.dp))
                Button(
                    onClick={ if (connected) connected=false else showEngineNotice=true },
                    modifier=Modifier.fillMaxWidth().height(58.dp),
                    shape=RoundedCornerShape(18.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=if(connected) Color(0xFF252B35) else Red, contentColor=Color.White)
                ) {
                    Text(if(connected) "DISCONNECT" else "CONNECT", fontSize=15.sp, fontWeight=FontWeight.ExtraBold, letterSpacing=1.6.sp)
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    InfoTile("ROUTE", "Roblox only", Modifier.weight(1f))
                    InfoTile("MODE", "Automatic", Modifier.weight(1f))
                }
                Spacer(Modifier.weight(1f))
                Text("RBXLINK", color=Color(0xFF4E5664), fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=3.sp)
                Spacer(Modifier.height(10.dp))
            }
            if(showEngineNotice) AlertDialog(
                onDismissRequest={showEngineNotice=false},
                title={Text("Connection engine not linked yet")},
                text={Text("This clean RbxLink shell is the new app foundation. The WARP MASQUE engine still needs to be integrated and tested before Connect can start a real VPN.")},
                confirmButton={TextButton(onClick={showEngineNotice=false){Text("OK")}}
                },
                containerColor=Panel,
                titleContentColor=Color.White,
                textContentColor=Muted
            )
            if(showSettings) AlertDialog(
                onDismissRequest={showSettings=false},
                title={Text("Settings")},
                text={Text("RbxLink settings will contain only Roblox routing, connection diagnostics and app preferences.")},
                confirmButton={TextButton(onClick={showSettings=false){Text("Close")}}},
                containerColor=Panel,
                titleContentColor=Color.White,
                textContentColor=Muted
            )
        }
    }
}

@Composable
private fun InfoTile(label:String, value:String, modifier:Modifier=Modifier) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(Panel).border(1.dp,Color.White.copy(alpha=.055f),RoundedCornerShape(15.dp)).padding(15.dp)) {
        Text(label,color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
        Spacer(Modifier.height(8.dp))
        Text(value,color=Color(0xFFE7EBF2),fontSize=14.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
private fun RobloxMark(modifier:Modifier=Modifier, color:Color) {
    Canvas(modifier) {
        rotate(-12f, center) {
            val side=size.minDimension*.78f
            val left=(size.width-side)/2
            val top=(size.height-side)/2
            drawRoundRect(color, Offset(left,top), Size(side,side), androidx.compose.ui.geometry.CornerRadius(side*.10f))
            val hole=side*.30f
            drawRoundRect(Ink, Offset(center.x-hole/2,center.y-hole/2), Size(hole,hole), androidx.compose.ui.geometry.CornerRadius(hole*.06f))
        }
    }
}
