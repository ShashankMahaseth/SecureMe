package com.example.secureme.service

import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.presentation.applock.AppLockAuthActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

@AndroidEntryPoint
class AppLockService : Service() {

    @Inject
    lateinit var secureDataStore: SecureDataStore

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    companion object {
        private const val CHECK_INTERVAL = 100L // Increased frequency for professional responsiveness
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper.createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(
                    NotificationHelper.APPLOCK_NOTIFICATION_ID,
                    notificationHelper.createAppLockNotification()
                )
                startMonitoring()
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        serviceScope.launch {
            while (isActive) {
                // CYBER ENGINE OPTIMIZATION:
                // If the premium Accessibility service (AppLockerService) is currently connected and active,
                // we yield all interception responsibility to it and pause polling to maximize battery savings.
                if (AppLockerService.isServiceRunning) {
                    delay(1000L) // Sleep longer since the primary zero-latency engine is handling intercepts
                    continue
                }

                val currentApp = getForegroundApp()
                if (currentApp != null) {
                    val lockedApps = secureDataStore.getLockedApps()
                    
                    // SESSION HARDENING: 
                    // 1. Clear session if user navigates away from the unlocked application.
                    // 2. Clear session if user is on Home screen or Recents.
                    val isLauncher = isLauncherApp(currentApp)
                    
                    if (secureDataStore.temporarilyUnlockedApp != null && 
                        (currentApp != secureDataStore.temporarilyUnlockedApp || isLauncher)) {
                        secureDataStore.temporarilyUnlockedApp = null
                    }
                    
                    // SHIELD ACTIVATION:
                    // If target is locked and not in the "unlocked" state, intercept immediately.
                    if (currentApp != packageName && !isLauncher) {
                        if (lockedApps.contains(currentApp) && currentApp != secureDataStore.temporarilyUnlockedApp) {
                            launchAuthOverlay(currentApp)
                        }
                    }
                }
                delay(CHECK_INTERVAL)
            }
        }
    }


    private fun isLauncherApp(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = packageManager.resolveActivity(intent, 0)
        return resolveInfo?.activityInfo?.packageName == packageName || 
               packageName == "com.android.systemui" // Detect system UI/Recents
    }

    private fun getForegroundApp(): String? {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val time = System.currentTimeMillis()
        
        // Query events from the last 10 seconds (optimized range)
        val events = usageStatsManager.queryEvents(time - 1000 * 10, time)
        val event = android.app.usage.UsageEvents.Event()
        var lastForegroundApp: String? = null
        
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                lastForegroundApp = event.packageName
            }
        }
        
        return lastForegroundApp
    }

    private fun launchAuthOverlay(targetPackage: String) {
        val intent = Intent(this, AppLockAuthActivity::class.java).apply {
            // CYBER SECURITY FLAGS:
            // FLAG_ACTIVITY_NEW_TASK: Required for service launch
            // FLAG_ACTIVITY_NO_HISTORY: Don't keep in back stack
            // FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS: Don't show in recent apps list
            // FLAG_ACTIVITY_SINGLE_TOP: Avoid multiple instances
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or 
                     Intent.FLAG_ACTIVITY_CLEAR_TOP or 
                     Intent.FLAG_ACTIVITY_NO_HISTORY or 
                     Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                     Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("TARGET_PACKAGE", targetPackage)
        }
        startActivity(intent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
