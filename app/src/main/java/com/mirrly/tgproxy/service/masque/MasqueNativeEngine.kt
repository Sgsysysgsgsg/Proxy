package com.mirrly.tgproxy.service.masque

import org.json.JSONObject

data class MasqueIdentityInfo(
    val ok:Boolean, val identityJson:String?=null, val ipv4:String?=null, val ipv6:String?=null, val error:String?=null
)
data class MasqueEngineStatus(
    val phase:String="disconnected", val errorCode:String?=null, val errorMessage:String?=null,
    val txBytes:Long=0L, val rxBytes:Long=0L
)
interface MasqueServiceCallback {
    fun protectAndBindSocket(fd:Int, expectedGeneration:Long, requireVpnProtection:Boolean):Int
    fun getUnderlyingFamilyMask():Int
    fun getUnderlyingNetworkGeneration():Long
    fun resolveUnderlyingHost(host:String):Array<String>
    fun onIdentityRefreshed(portableJsonBytes:ByteArray):Boolean
}
object MasqueNativeEngine {
    const val START_OK=0
    const val FAMILY_MASK_IPV4=1
    const val FAMILY_MASK_IPV6=2
    const val FAMILY_MASK_AUTHORITATIVE=4
    const val BIND_BOUND=0
    const val BIND_STALE=1
    const val BIND_REJECTED=2
    init { System.loadLibrary("masquevpn") }
    @JvmStatic external fun nativeRegisterFree(deviceName:String):String
    @JvmStatic external fun nativeInspectIdentity(identityJson:String):String
    @JvmStatic external fun nativeStartSession(identityJson:String, configJson:String, tunFd:Int, serviceCallback:Any):Int
    @JvmStatic external fun nativeStopSession()
    @JvmStatic external fun nativeNotifyNetworkChanged(generation:Long)
    @JvmStatic external fun nativeRequestRecovery()
    @JvmStatic external fun nativeGetStatusJson():String
    fun registerFree(name:String):MasqueIdentityInfo = parse(nativeRegisterFree(name))
    fun inspectIdentity(json:String):MasqueIdentityInfo = parse(nativeInspectIdentity(json))
    fun getStatus():MasqueEngineStatus = try {
        val o=JSONObject(nativeGetStatusJson())
        MasqueEngineStatus(o.optString("phase","disconnected"),o.optString("errorCode").takeIf{it.isNotBlank()&&it!="null"},o.optString("errorMessage").takeIf{it.isNotBlank()&&it!="null"},o.optLong("txBytes"),o.optLong("rxBytes"))
    } catch(_:Throwable) { MasqueEngineStatus() }
    private fun parse(raw:String):MasqueIdentityInfo = try {
        val o=JSONObject(raw)
        MasqueIdentityInfo(o.optBoolean("ok"),o.optString("identityJson").takeIf{it.isNotBlank()&&it!="null"},o.optString("ipv4").takeIf{it.isNotBlank()&&it!="null"},o.optString("ipv6").takeIf{it.isNotBlank()&&it!="null"},o.optString("error").takeIf{it.isNotBlank()&&it!="null"})
    } catch(t:Throwable) { MasqueIdentityInfo(false,error=t.message ?: "Invalid engine response") }
}
