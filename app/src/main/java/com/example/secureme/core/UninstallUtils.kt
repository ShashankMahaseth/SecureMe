package com.example.secureme.core

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.secureme.service.AppLockerService
import com.example.secureme.service.SecureDeviceAdminReceiver

/**
 * TACTICAL UNINSTALL UTILITY:
 * Provides a secure pathway for authorized uninstallation of the application.
 * This bypasses the anti-uninstall protections by opening a timed authorization window.
 */
object UninstallUtils {

    fun initiateSecureUninstall(context: Context) {
        val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, SecureDeviceAdminReceiver::class.java)

        // 1. Open the 45-second authorization window in the Accessibility Service
        AppLockerService.uninstallAuthTimestamp = System.currentTimeMillis()

        // 2. Set the uninstall initiated flag in SharedPreferences to coordinate with SecureDeviceAdminReceiver
        val prefs = context.getSharedPreferences("secureme_uninstall_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_uninstall_initiated", true).commit()

        // 3. Remove Device Admin privileges
        if (devicePolicyManager.isAdminActive(adminComponent)) {
            devicePolicyManager.removeActiveAdmin(adminComponent)
        } else {
            // If Device Admin is already inactive, launch system uninstall immediately
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}
