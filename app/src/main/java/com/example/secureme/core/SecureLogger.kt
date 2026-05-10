package com.example.secureme.core

import android.util.Log
import com.example.secureme.BuildConfig

object SecureLogger {
    private const val TAG = "SecureMe_LOG"

    fun d(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable)
        }
    }

    fun logSecurityEvent(event: String) {
        if (BuildConfig.DEBUG) {
            Log.i("SECURITY", "[SECURE_EVENT] $event")
        }
    }
}
