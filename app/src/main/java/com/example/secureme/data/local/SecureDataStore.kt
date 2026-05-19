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
    // Non-persisted in-memory cache to keep track of the active unlocked session
    @Volatile
    var temporarilyUnlockedApp: String? = null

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

    fun saveAppLockPinHash(hash: String) {
        sharedPrefs.edit().putString(KEY_APP_LOCK_PIN_HASH, hash).apply()
    }

    fun getAppLockPinHash(): String? = sharedPrefs.getString(KEY_APP_LOCK_PIN_HASH, null)

    fun saveAppLockSalt(salt: String) {
        sharedPrefs.edit().putString(KEY_APP_LOCK_SALT, salt).apply()
    }

    fun getAppLockSalt(): String? = sharedPrefs.getString(KEY_APP_LOCK_SALT, null)

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isBiometricEnabled(): Boolean = sharedPrefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setRegistered(registered: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_IS_REGISTERED, registered).apply()
    }

    fun isRegistered(): Boolean = sharedPrefs.getBoolean(KEY_IS_REGISTERED, false)

    fun setFirstLaunch(isFirst: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_FIRST_LAUNCH, isFirst).apply()
    }

    fun isFirstLaunch(): Boolean = sharedPrefs.getBoolean(KEY_FIRST_LAUNCH, true)

    fun setLockoutTimestamp(timestamp: Long) {
        sharedPrefs.edit().putLong(KEY_LOCKOUT_TIMESTAMP, timestamp).apply()
    }

    fun getLockoutTimestamp(): Long = sharedPrefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0L)

    fun setFailedAttempts(count: Int) {
        sharedPrefs.edit().putInt(KEY_FAILED_ATTEMPTS, count).apply()
    }

    fun getFailedAttempts(): Int = sharedPrefs.getInt(KEY_FAILED_ATTEMPTS, 0)

    fun setLockoutDuration(durationMs: Long) {
        sharedPrefs.edit().putLong(KEY_LOCKOUT_DURATION, durationMs).apply()
    }

    fun getLockoutDuration(): Long = sharedPrefs.getLong(KEY_LOCKOUT_DURATION, 30000L) // Default 30s

    fun setAppLockFailedAttempts(count: Int) {
        sharedPrefs.edit().putInt(KEY_APP_LOCK_FAILED_ATTEMPTS, count).apply()
    }

    fun getAppLockFailedAttempts(): Int = sharedPrefs.getInt(KEY_APP_LOCK_FAILED_ATTEMPTS, 0)

    fun setAppLockLockoutTimestamp(timestamp: Long) {
        sharedPrefs.edit().putLong(KEY_APP_LOCK_LOCKOUT_TIMESTAMP, timestamp).apply()
    }

    fun getAppLockLockoutTimestamp(): Long = sharedPrefs.getLong(KEY_APP_LOCK_LOCKOUT_TIMESTAMP, 0L)

    fun setAppLockLockoutDuration(durationMs: Long) {
        sharedPrefs.edit().putLong(KEY_APP_LOCK_LOCKOUT_DURATION, durationMs).apply()
    }

    fun getAppLockLockoutDuration(): Long = sharedPrefs.getLong(KEY_APP_LOCK_LOCKOUT_DURATION, 30000L) // Default 30s

    fun setLockedApps(packageNames: Set<String>) {
        sharedPrefs.edit().putStringSet(KEY_LOCKED_APPS, packageNames).apply()
    }

    fun getLockedApps(): Set<String> = sharedPrefs.getStringSet(KEY_LOCKED_APPS, emptySet()) ?: emptySet()

    fun addLockedApp(packageName: String) {
        val apps = getLockedApps().toMutableSet()
        apps.add(packageName)
        setLockedApps(apps)
    }

    fun removeLockedApp(packageName: String) {
        val apps = getLockedApps().toMutableSet()
        apps.remove(packageName)
        setLockedApps(apps)
    }

    fun setAppLockServiceEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean(KEY_APP_LOCK_SERVICE_ENABLED, enabled).apply()
    }

    fun isAppLockServiceEnabled(): Boolean = sharedPrefs.getBoolean(KEY_APP_LOCK_SERVICE_ENABLED, false)

    fun clear() {
        sharedPrefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SALT = "salt"
        private const val KEY_APP_LOCK_PIN_HASH = "app_lock_pin_hash"
        private const val KEY_APP_LOCK_SALT = "app_lock_salt"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_IS_REGISTERED = "is_registered"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_LOCKOUT_TIMESTAMP = "lockout_timestamp"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_DURATION = "lockout_duration"
        private const val KEY_LOCKED_APPS = "locked_apps"
        private const val KEY_APP_LOCK_SERVICE_ENABLED = "app_lock_service_enabled"
        private const val KEY_APP_LOCK_FAILED_ATTEMPTS = "app_lock_failed_attempts"
        private const val KEY_APP_LOCK_LOCKOUT_TIMESTAMP = "app_lock_lockout_timestamp"
        private const val KEY_APP_LOCK_LOCKOUT_DURATION = "app_lock_lockout_duration"
    }
}
