package com.example.secureme

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import com.cloudinary.android.MediaManager

@HiltAndroidApp
class SecureMeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Cloudinary for Culprit Tracking
        val config = mapOf(
            "cloud_name" to "dvjkuux6l",
            "api_key" to "741479492118566",
            "api_secret" to "TcyK28tr24bP_lTKXdwdIn0yG-Q"
        )
        try {
            MediaManager.init(this, config)
        } catch (e: Exception) {
            // MediaManager might already be initialized in some cases
            e.printStackTrace()
        }
    }
}
