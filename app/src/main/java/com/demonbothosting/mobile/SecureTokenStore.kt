package com.demonbothosting.mobile
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
object SecureTokenStore {
 private const val ALIAS="demon_bot_token_key_v1";private const val PREFS="encrypted_bot_tokens"
 @Synchronized fun put(context:Context,id:Long,token:String){
  require(id>0);require(token.isNotBlank()&&token.length<=256){"Enter a valid Discord bot token."}
  val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key())
  val encrypted=cipher.doFinal(token.toByteArray(Charsets.UTF_8));val value=Base64.encodeToString(cipher.iv+encrypted,Base64.NO_WRAP)
  check(context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(id.toString(),value).commit())
 }
 @Synchronized fun get(context:Context,id:Long):String?{
  val value=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(id.toString(),null)?:return null
  val bytes=Base64.decode(value,Base64.NO_WRAP);require(bytes.size>12){"Stored token is corrupt."}
  val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)))
  return cipher.doFinal(bytes.copyOfRange(12,bytes.size)).toString(Charsets.UTF_8)
 }
 @Synchronized fun remove(context:Context,id:Long){context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().remove(id.toString()).commit()}
 private fun key():SecretKey{
  val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (ks.getKey(ALIAS,null) as? SecretKey)?.let{return it}
  val gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
  gen.init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
  return gen.generateKey()
 }
}