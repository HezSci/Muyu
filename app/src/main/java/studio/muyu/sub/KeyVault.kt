package studio.muyu.sub

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Only ciphertext and the random IV are written to the private, non-backup directory. */
internal class KeyVault(context:Context){
    private val file=AtomicFile(File(context.noBackupFilesDir,"credential.v1"))
    private val alias="studio.muyu.api.v1"
    private fun key(create:Boolean):SecretKey {
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it};check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").run{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());generateKey()
        }
    }
    fun read():String {
        val bytes=try{file.readFully()}catch(_:java.io.FileNotFoundException){return ""};require(bytes.size>=28)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,bytes,0,12));return String(cipher.doFinal(bytes,12,bytes.size-12),Charsets.UTF_8)
    }
    fun write(value:String){
        if(value.isBlank()){file.delete();check(!file.baseFile.exists());return}
        val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));val iv=cipher.iv;check(iv.size==12);val data=cipher.doFinal(value.toByteArray(Charsets.UTF_8));val out=file.startWrite();try{out.write(iv);out.write(data);file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}
    }
}
