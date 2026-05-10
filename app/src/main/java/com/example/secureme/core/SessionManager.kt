package com.example.secureme.core

import android.os.Handler
import android.os.Looper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor() {
    private val INACTIVITY_TIMEOUT = 5 * 60 * 1000L // 5 minutes
    private val handler = Handler(Looper.getMainLooper())
    private var onTimeout: (() -> Unit)? = null

    private val logoutRunnable = Runnable {
        onTimeout?.invoke()
    }

    fun startTracking(callback: () -> Unit) {
        onTimeout = callback
        resetTimer()
    }

    fun resetTimer() {
        handler.removeCallbacks(logoutRunnable)
        handler.postDelayed(logoutRunnable, INACTIVITY_TIMEOUT)
    }

    fun stopTracking() {
        handler.removeCallbacks(logoutRunnable)
        onTimeout = null
    }
}
