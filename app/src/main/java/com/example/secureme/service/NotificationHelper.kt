package com.example.secureme.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.secureme.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val LOCATION_CHANNEL_ID = "location_tracking_channel"
        const val APPLOCK_CHANNEL_ID = "app_lock_channel"
        const val LOCATION_NOTIFICATION_ID = 1001
        const val APPLOCK_NOTIFICATION_ID = 1002
    }

    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // Location Channel - High importance for visibility but silent to avoid annoyance
            val locationChannel = NotificationChannel(
                LOCATION_CHANNEL_ID,
                "Tactical Surveillance Engine",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Used for background telemetry and coordinate interception"
                setShowBadge(false)
            }
            manager.createNotificationChannel(locationChannel)

            // App Lock Channel
            val appLockChannel = NotificationChannel(
                APPLOCK_CHANNEL_ID,
                "Cyber Shield Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors tactical applications for unauthorized access"
            }
            manager.createNotificationChannel(appLockChannel)
        }
    }

    /**
     * Professional Tactical Notification:
     * - Blinking status title
     * - Indeterminate progress for 'active scan' feel
     * - Cyber-green branding
     */
    fun buildNotification(pulseState: Int = 0): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Blinking logic for cybersecurity specialist feel:
        // 0: SCANNING..., 1: INTERCEPTING..., 2: TRANSMITTING...
        val (title, content) = when (pulseState % 3) {
            0 -> "○ [SIGNAL SCANNING] ..." to "Intercepting real-time device telemetry"
            1 -> "● [SIGNAL ACQUIRED] .." to "Analyzing coordinate packets..."
            else -> "▲ [DATA TRANSMITTING] ." to "Broadcasting telemetry to tactical node..."
        }
        
        return NotificationCompat.Builder(context, LOCATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSubText("SURVEILLANCE ACTIVE")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setColor(0xFF00FF41.toInt()) // Cyber Green (Matrix/Cybersecurity themed)
            .setColorized(true)
            .setProgress(0, 0, true) // Continuous visual activity
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun createAppLockNotification(): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, APPLOCK_CHANNEL_ID)
            .setContentTitle("CYBER SHIELD: PROTECTED")
            .setContentText("Monitoring tactical applications for breaches...")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setColor(0xFF00FF41.toInt())
            .build()
    }

    fun updateLocationNotification(pulseState: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(LOCATION_NOTIFICATION_ID, buildNotification(pulseState))
    }
}
