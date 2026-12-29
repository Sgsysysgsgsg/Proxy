package com.mirrly.tgproxy.service.masque

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object MasqueIdentityStore {
    private const val KEY_ALIAS="rbxlink_masque_identity_v1"
    private const val FILE_NAME="rbxlink_masque_identity_v1.enc"
    private val lock=Any()
    private fun file(c:Context)=File(c.noBackupFilesDir,FILE_NAME)
    fun loadIdentityJson(c:Context):String?=synchronized(lock) {
        val f=file(c); if(!f.exists()) return null
        try {
            val (iv,data)=DataInputStream(f.inputStream()).use { d ->
                val n=d.readInt(); require(n in 12..32); val iv=ByteArray(n); d.readFully(iv)
                val len=d.readInt(); require(len in 1..262144); val b=ByteArray(len); d.readFully(b); iv to b
            }
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,iv))
            String(cipher.doFinal(data),StandardCharsets.UTF_8)
        } catch(t:Throwable) { android.util.Log.e("RbxLink","Identity read failed",t); null }
    }
    fun saveIdentityJson(c:Context,s:String)=saveIdentityBytes(c,s.toByteArray(StandardCharsets.UTF_8))
    fun saveIdentityBytes(c:Context,b:ByteArray):Boolean=synchronized(lock) {
        if(b.isEmpty()) return false
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE,key())
            val payload=ByteArrayOutputStream().use { out -> DataOutputStream(out).use { d -> d.writeInt(cipher.iv.size); d.write(cipher.iv); val enc=cipher.doFinal(b); d.writeInt(enc.size); d.write(enc) }; out.toByteArray() }
            val target=file(c); target.parentFile?.mkdirs(); val tmp=File(target.parentFile,"$FILE_NAME.tmp"); tmp.writeBytes(payload)
            if(!tmp.renameTo(target)){target.writeBytes(payload);tmp.delete()}; true
        } catch(t:Throwable){android.util.Log.e("RbxLink","Identity save failed",t);false}
    }
    private fun key():SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(KEY_ALIAS,null) as? SecretKey)?.let{return it}
        val gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).setRandomizedEncryptionRequired(true).build())
        return gen.generateKey()
    }
}
