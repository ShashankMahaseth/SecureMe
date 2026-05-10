package com.example.secureme.data.local

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPrefs = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun savePinHash(hash: String) {
        sharedPrefs.edit().putString(KEY_PIN_HASH, hash).apply()
    }

    fun getPinHash(): String? = sharedPrefs.getString(KEY_PIN_HASH, null)

    fun saveSalt(salt: String) {
        sharedPrefs.edit().putString(KEY_SALT, salt).apply()
    }

    fun getSalt(): String? = sharedPrefs.getString(KEY_SALT, null)

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isBiometricEnabled(): Boolean = sharedPrefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setRegistered(registered: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_IS_REGISTERED, registered).apply()
    }

    fun isRegistered(): Boolean = sharedPrefs.getBoolean(KEY_IS_REGISTERED, false)

    fun setLockoutTimestamp(timestamp: Long) {
        sharedPrefs.edit().putLong(KEY_LOCKOUT_TIMESTAMP, timestamp).apply()
    }

    fun getLockoutTimestamp(): Long = sharedPrefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0L)

    fun clear() {
        sharedPrefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SALT = "salt"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_IS_REGISTERED = "is_registered"
        private const val KEY_LOCKOUT_TIMESTAMP = "lockout_timestamp"
    }
}
