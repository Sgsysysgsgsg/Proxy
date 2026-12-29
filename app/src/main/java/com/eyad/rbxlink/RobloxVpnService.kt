package com.eyad.rbxlink

import android.app.*
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import com.mirrly.tgproxy.service.masque.*
import kotlinx.coroutines.*
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicBoolean

class RobloxVpnService:VpnService(),MasqueServiceCallback {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private val destroyed=AtomicBoolean(false)
    @Volatile private var monitor:MasquePhysicalNetworkMonitor?=null
    @Volatile private var tun:ParcelFileDescriptor?=null
    private var telemetry:Job?=null
    private var startJob:Job?=null
    override fun onCreate(){super.onCreate();createChannel();val cm=getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager;monitor=MasquePhysicalNetworkMonitor(cm){g->MasqueNativeEngine.nativeNotifyNetworkChanged(g)};monitor?.start()}
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
        when(i?.action){ACTION_STOP->{stopTunnel();stopSelf();return START_NOT_STICKY};else->{startForeground(NOTIF_ID,notification("Connecting to Roblox"));startJob?.cancel();startJob=scope.launch{startTunnel()};return START_NOT_STICKY}}
    }
    private suspend fun startTunnel(){
        try {
            monitor?.start()
            val sessionStartedAt = SystemClock.elapsedRealtime()
            var json=MasqueIdentityStore.loadIdentityJson(this)
            var info=json?.let{MasqueNativeEngine.inspectIdentity(it)}
            if(json==null||info?.ok!=true){
                info=withContext(Dispatchers.IO){MasqueNativeEngine.registerFree("RbxLink Android")}
                if(!info.ok||info.identityJson.isNullOrBlank()) throw IllegalStateException(info.error ?: "WARP registration failed")
                json=info.identityJson
                if(!MasqueIdentityStore.saveIdentityJson(this,json!!)) throw IllegalStateException("Could not securely save WARP identity")
            }
            val v4=info.ipv4?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("WARP identity did not provide an assigned IPv4 address")
            val v6=info.ipv6?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("WARP identity did not provide an assigned IPv6 address")
            android.util.Log.i("RbxLink","WARP assigned interface addresses: IPv4=$v4 IPv6=$v6")
            val b=Builder().setSession("RbxLink").setMtu(1280).setBlocking(false)
            monitor?.currentUnderlyingNetwork()?.let { if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.LOLLIPOP_MR1) b.setUnderlyingNetworks(arrayOf(it)) }
            b.addAddress(InetAddress.getByName(v4),32)
            b.addAddress(InetAddress.getByName(v6),128)
            b.addDnsServer("1.1.1.1")
            b.addDnsServer("1.0.0.1")
            b.addDnsServer(InetAddress.getByName("2606:4700:4700::1111"))
            b.addDnsServer(InetAddress.getByName("2606:4700:4700::1001"))
            b.addRoute("0.0.0.0",0)
            b.addRoute("::",0)
            // Match Mirrly's full-tunnel behavior: route every app through WARP,
            // excluding only RbxLink itself to avoid routing the VPN controller into its own TUN.
            b.addDisallowedApplication(packageName)
            tun=b.establish() ?: throw IllegalStateException("Android did not create the VPN interface")
            val config="""{"transport":"auto","tlsFingerprint":"chrome155","congestionControl":"cubic","ipPolicy":"auto","mtu":1280,"allowLan":false,"dnsMode":"standard"}"""
            val code=MasqueNativeEngine.nativeStartSession(json!!,config,tun!!.fd,this)
            if(code!=MasqueNativeEngine.START_OK) throw IllegalStateException(MasqueNativeEngine.getStatus().errorMessage ?: "MASQUE start failed ($code)")
            sendState("CONNECTING","")
            telemetry?.cancel()
            telemetry=scope.launch {
                while(isActive&&!destroyed.get()){
                    val s=MasqueNativeEngine.getStatus()
                    when(s.phase){
                        "connected"->sendState("CONNECTED","")
                        "error"->{
                            val message=s.errorMessage ?: s.errorCode ?: "MASQUE tunnel error"
                            android.util.Log.e("RbxLink","MASQUE engine error: ${s.errorCode} $message")
                            sendState("ERROR",message)
                            stopTunnel();stopSelf();break
                        }
                        "disconnected"->{
                            if(SystemClock.elapsedRealtime()-sessionStartedAt>5000L){
                                val message=s.errorMessage ?: s.errorCode ?: "MASQUE disconnected during startup"
                                android.util.Log.e("RbxLink",message)
                                sendState("ERROR",message)
                                stopTunnel();stopSelf();break
                            }
                            sendState("CONNECTING","")
                        }
                        else->sendState("CONNECTING","")
                    }
                    delay(3000)
                }
            }
        } catch(t:Throwable){android.util.Log.e("RbxLink","VPN start failed",t);sendState("ERROR",t.message ?: "Connection failed");stopTunnel();stopSelf()}
    }
    private fun stopTunnel(){startJob?.cancel();startJob=null;telemetry?.cancel();telemetry=null;MasqueNativeEngine.nativeStopSession();runCatching{tun?.close()};tun=null;monitor?.stop();sendState("DISCONNECTED","")}
    override fun onDestroy(){destroyed.set(true);stopTunnel();scope.cancel();super.onDestroy()}
    override fun onRevoke(){stopTunnel();stopSelf();super.onRevoke()}
    override fun onBind(intent:Intent?):IBinder?=super.onBind(intent)
    override fun protectAndBindSocket(fd:Int,expectedGeneration:Long,requireVpnProtection:Boolean):Int {
        val m=monitor ?: return MasqueNativeEngine.BIND_REJECTED
        return MasqueSocketBinder.bind(fd,expectedGeneration,requireVpnProtection,{destroyed.get()},m){protect(it)}
    }
    override fun getUnderlyingFamilyMask()=monitor?.familyMask() ?: 0
    override fun getUnderlyingNetworkGeneration()=monitor?.currentGeneration() ?: 0L
    override fun resolveUnderlyingHost(host:String)=monitor?.resolveHost(host) ?: emptyArray()
    override fun onIdentityRefreshed(portableJsonBytes:ByteArray)=MasqueIdentityStore.saveIdentityBytes(this,portableJsonBytes)
    private fun createChannel(){if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"RbxLink VPN",NotificationManager.IMPORTANCE_LOW))}
    private fun notification(status:String)=Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_warning).setContentTitle("RbxLink").setContentText(status).setOngoing(true).build()
    private fun sendState(state:String,error:String){sendBroadcast(Intent(ACTION_STATE).setPackage(packageName).putExtra(EXTRA_STATE,state).putExtra(EXTRA_ERROR,error))}
    companion object {
        const val ACTION_START="com.eyad.rbxlink.START"
        const val ACTION_STOP="com.eyad.rbxlink.STOP"
        const val ACTION_STATE="com.eyad.rbxlink.STATE"
        const val EXTRA_STATE="state";const val EXTRA_ERROR="error"
        private const val CHANNEL="rbxlink_vpn";private const val NOTIF_ID=701
    }
}
