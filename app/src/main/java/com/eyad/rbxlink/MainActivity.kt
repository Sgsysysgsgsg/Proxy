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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Ink=Color(0xFF07080B)
private val Panel=Color(0xFF11151D)
private val Red=Color(0xFFFF334F)
private val Muted=Color(0xFF8993A4)

class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{RbxLinkApp()}} }

@Composable private fun RbxLinkApp(){
 val context=androidx.compose.ui.platform.LocalContext.current
 var state by remember{mutableStateOf("DISCONNECTED")}
 var error by remember{mutableStateOf("")}
 var settings by remember{mutableStateOf(false)}
 val connected=state=="CONNECTED"
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){ result -> if(result.resultCode==android.app.Activity.RESULT_OK) ContextCompat.startForegroundService(context,Intent(context,RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_START)) }
 DisposableEffect(context){
  val receiver=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){state=i?.getStringExtra(RobloxVpnService.EXTRA_STATE)?:"DISCONNECTED";error=i?.getStringExtra(RobloxVpnService.EXTRA_ERROR)?:""}}
  ContextCompat.registerReceiver(context,receiver,IntentFilter(RobloxVpnService.ACTION_STATE),ContextCompat.RECEIVER_NOT_EXPORTED)
  onDispose{runCatching{context.unregisterReceiver(receiver)}}
 }
 val pulse by rememberInfiniteTransition(label="pulse").animateFloat(.96f,1.03f,infiniteRepeatable(tween(1700,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="pulse")
 val glow=if(connected).32f else .10f
 MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,primary=Red)){
  Box(Modifier.fillMaxSize().background(Ink)){
   Canvas(Modifier.fillMaxSize()){drawCircle(Red.copy(alpha=.09f),size.width*.54f,Offset(size.width*.85f,size.height*.34f));drawCircle(Color(0xFF54162C).copy(alpha=.08f),size.width*.42f,Offset(size.width*.05f,size.height*.8f));for(i in 0..19){val x=((i*97+31)%997)/997f*size.width;val y=((i*173+47)%991)/991f*size.height;drawCircle(Color.White.copy(alpha=.11f),1.1.dp.toPx(),Offset(x,y))}}
   Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=24.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Row(Modifier.fillMaxWidth().height(54.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF1A202B)),contentAlignment=Alignment.Center){RobloxMark(Modifier.size(25.dp),Red)};Spacer(Modifier.width(11.dp));Text("RbxLink",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));IconButton(onClick={settings=true},modifier=Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Panel)){Icon(Icons.Outlined.Settings,null,tint=Color(0xFFB7C0CE))}}
    Spacer(Modifier.weight(1f))
    Box(Modifier.size(270.dp),contentAlignment=Alignment.Center){Box(Modifier.size(215.dp).scale(pulse).clip(CircleShape).background(Red.copy(alpha=glow)).blur(60.dp));Box(Modifier.size(190.dp).border(1.dp,Color.White.copy(alpha=.08f),CircleShape));Box(Modifier.size(140.dp).clip(RoundedCornerShape(38.dp)).background(Brush.linearGradient(listOf(Color(0xFF35121D),Color(0xFF15151D),Color(0xFF2A101A)))),contentAlignment=Alignment.Center){RobloxMark(Modifier.size(78.dp),Color(0xFFF0F2F7))}}
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){Box(Modifier.size(7.dp).clip(CircleShape).background(if(connected)Color(0xFF45D6A1)else if(state=="ERROR")Red else Muted));Text(when(state){"CONNECTED"->"CONNECTED";"CONNECTING"->"CONNECTING";"ERROR"->"CONNECTION FAILED";else->"NOT CONNECTED"},color=if(connected)Color(0xFF45D6A1)else Color(0xFFD1D6DF),fontSize=13.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)}
    Spacer(Modifier.height(9.dp));Text(when(state){"CONNECTED"->"Your Roblox route is active";"CONNECTING"->"Establishing secure route…";"ERROR"->error.ifBlank{"Connection could not start"};else->"Ready when you are"},color=Muted,fontSize=13.sp)
    Spacer(Modifier.height(30.dp))
    Button(onClick={if(connected||state=="CONNECTING"){context.startService(Intent(context,RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_STOP))}else{val i=VpnService.prepare(context);if(i==null)ContextCompat.startForegroundService(context,Intent(context,RobloxVpnService::class.java).setAction(RobloxVpnService.ACTION_START))else permission.launch(i)}},modifier=Modifier.fillMaxWidth().height(58.dp),shape=RoundedCornerShape(18.dp),colors=ButtonDefaults.buttonColors(containerColor=if(connected)Color(0xFF252B35)else Red)){Text(if(connected||state=="CONNECTING")"DISCONNECT"else"CONNECT",fontWeight=FontWeight.ExtraBold,letterSpacing=1.6.sp)}
    Spacer(Modifier.height(18.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){InfoTile("ROUTE","Roblox only",Modifier.weight(1f));InfoTile("TRANSPORT","Automatic",Modifier.weight(1f))}
    Spacer(Modifier.weight(1f));Text("RBXLINK",color=Color(0xFF4E5664),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Spacer(Modifier.height(10.dp))
   }
   if(settings)AlertDialog(onDismissRequest={settings=false},title={Text("Settings")},text={Text("Routing: Roblox only\nTransport: Automatic\nEngine: WARP MASQUE\n\nConnection status is reported by the VPN service.")},confirmButton={TextButton(onClick={settings=false}){Text("Close")}},containerColor=Panel,titleContentColor=Color.White,textContentColor=Muted)
  }
 }
}

@Composable private fun InfoTile(label:String,value:String,modifier:Modifier=Modifier){Column(modifier.clip(RoundedCornerShape(15.dp)).background(Panel).border(1.dp,Color.White.copy(alpha=.055f),RoundedCornerShape(15.dp)).padding(15.dp)){Text(label,color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp);Spacer(Modifier.height(8.dp));Text(value,color=Color(0xFFE7EBF2),fontSize=14.sp,fontWeight=FontWeight.SemiBold)}}
@Composable private fun RobloxMark(modifier:Modifier=Modifier,color:Color){Canvas(modifier){rotate(-12f){val side=size.minDimension*.78f;val left=(size.width-side)/2;val top=(size.height-side)/2;drawRoundRect(color,Offset(left,top),Size(side,side),androidx.compose.ui.geometry.CornerRadius(side*.1f));val hole=side*.30f;drawRoundRect(Ink,Offset(center.x-hole/2,center.y-hole/2),Size(hole,hole),androidx.compose.ui.geometry.CornerRadius(hole*.06f))}}}
