package com.example.secureme.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.presentation.applock.AppLockAuthActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * TACTICAL ACCESSIBILITY SERVICE:
 * This is the core engine for App Locking, Settings Protection, and Anti-Uninstall.
 * It monitors window state changes to intercept unauthorized access.
 */
@AndroidEntryPoint
class AppLockerService : AccessibilityService() {

    @Inject
    lateinit var secureDataStore: SecureDataStore

    private var lastAppPackage: String? = null

    companion object {
        // Shared state for authorization windows
        @Volatile var isAuthVerifiedForSettings = false
        @Volatile var uninstallAuthTimestamp = 0L
        private const val UNINSTALL_AUTH_DURATION = 45000L // 45 seconds

        // Keep track of the active running accessibility service instance
        @Volatile var isServiceRunning = false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString() ?: ""

        // DEADLOCK SAFEGUARD:
        // Do not process accessibility lockouts for the app locker app itself!
        if (packageName == this.packageName) {
            return
        }

        // SESSION HARDENING (ACTIVE REVOKER):
        // 1. Clear session if the user navigates away from the unlocked application.
        // 2. Clear session if the user is on the Home screen / Recents or system UI.
        val isLauncher = isLauncherApp(packageName)
        val tempUnlocked = secureDataStore.temporarilyUnlockedApp
        
        if (tempUnlocked != null && (packageName != tempUnlocked || isLauncher)) {
            secureDataStore.temporarilyUnlockedApp = null
        }

        // 1. SETTINGS DEACTIVATION PROTECTION
        if (packageName == "com.android.settings") {
            if (isDeactivationScreen(className) && !isAuthVerifiedForSettings) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                launchAuthOverlay(packageName, isSettingsProtection = true)
                return
            }
        }

        // 2. SELF-UNINSTALL PROTECTION
        if (isPackageInstaller(packageName)) {
            val windowContent = rootInActiveWindow
            if (windowContent != null) {
                val nodes = windowContent.findAccessibilityNodeInfosByText(getApplicationName())
                if (nodes.isNotEmpty() && !isUninstallAuthorized()) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    launchAuthOverlay(packageName, isUninstallAttempt = true)
                    return
                }
            }
        }

        // 3. CORE APP LOCK
        if (!isLauncher) {
            val lockedApps = secureDataStore.getLockedApps()
            if (lockedApps.contains(packageName) && packageName != lastAppPackage) {
                // Check if it's currently temporarily unlocked
                if (packageName != secureDataStore.temporarilyUnlockedApp) {
                    launchAuthOverlay(packageName)
                }
            }
        }

        lastAppPackage = packageName
    }

    private fun isLauncherApp(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = packageManager.resolveActivity(intent, 0)
        return resolveInfo?.activityInfo?.packageName == packageName || 
               packageName == "com.android.systemui"
    }

    private fun isDeactivationScreen(className: String): Boolean {
        // Matches screens related to Device Admin and Accessibility deactivation
        return className.contains("DeviceAdminAdd", ignoreCase = true) ||
               className.contains("DeviceAdminSettings", ignoreCase = true) ||
               className.contains("AccessibilitySettings", ignoreCase = true)
    }

    private fun isPackageInstaller(packageName: String): Boolean {
        return packageName == "com.android.packageinstaller" ||
               packageName == "com.google.android.packageinstaller" ||
               packageName == "com.android.settings" // Some OEMs use settings for uninstall prompts
    }

    private fun isUninstallAuthorized(): Boolean {
        return System.currentTimeMillis() - uninstallAuthTimestamp < UNINSTALL_AUTH_DURATION
    }

    private fun getApplicationName(): String {
        return applicationInfo.loadLabel(packageManager).toString()
    }

    private fun launchAuthOverlay(
        targetPackage: String,
        isSettingsProtection: Boolean = false,
        isUninstallAttempt: Boolean = false
    ) {
        val intent = Intent(this, AppLockAuthActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or 
                     Intent.FLAG_ACTIVITY_CLEAR_TASK or 
                     Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra("TARGET_PACKAGE", targetPackage)
            putExtra("IS_SETTINGS_PROTECTION", isSettingsProtection)
            putExtra("IS_UNINSTALL_ATTEMPT", isUninstallAttempt)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
    }
}

