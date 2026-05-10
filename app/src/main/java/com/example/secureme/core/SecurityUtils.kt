package com.example.secureme.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {

    private const val ALGORITHM = "SHA-256"

    fun hashPin(pin: String, salt: String): String {
        val md = MessageDigest.getInstance(ALGORITHM)
        md.update(Base64.decode(salt, Base64.DEFAULT))
        val bytes = md.digest(pin.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    private fun getSecretKey(uid: String): javax.crypto.SecretKey {
        // Derive a 256-bit AES key using SHA-256 on the UID + constant
        val md = MessageDigest.getInstance("SHA-256")
        val keyBytes = md.digest((uid + "SECURE_ME_APP_SECRET").toByteArray(Charsets.UTF_8))
        return javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
    }

    fun encryptPinAes(pin: String, uid: String): Pair<String, String> {
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        val key = getSecretKey(uid)
        
        // Generate a random 12-byte IV for GCM
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        val spec = javax.crypto.spec.GCMParameterSpec(128, iv)
        
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key, spec)
        val encrypted = cipher.doFinal(pin.toByteArray(Charsets.UTF_8))
        
        return Pair(
            Base64.encodeToString(encrypted, Base64.NO_WRAP),
            Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decryptPinAes(encryptedPinBase64: String, ivBase64: String, uid: String): String? {
        return try {
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            val key = getSecretKey(uid)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val spec = javax.crypto.spec.GCMParameterSpec(128, iv)
            
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, spec)
            val encrypted = Base64.decode(encryptedPinBase64, Base64.NO_WRAP)
            val decrypted = cipher.doFinal(encrypted)
            
            String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
