package com.example.secureme.core

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLifecycleObserver @Inject constructor() : DefaultLifecycleObserver {

    private var onAppBackgrounded: (() -> Unit)? = null

    fun setListener(listener: () -> Unit) {
        onAppBackgrounded = listener
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        // App went to background
        onAppBackgrounded?.invoke()
    }
}
