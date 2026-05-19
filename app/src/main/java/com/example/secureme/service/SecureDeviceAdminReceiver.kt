package com.example.secureme.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * TACTICAL DEVICE ADMINISTRATION:
 * This receiver handles device policy management events. 
 * Required for enforcing "Force Lock" and preventing unauthorized uninstalls.
 */
class SecureDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "Tactical Device Administration: ENABLED", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(context, "SECURITY ALERT: Device Administration DISABLED", Toast.LENGTH_LONG).show()

        val prefs = context.getSharedPreferences("secureme_uninstall_prefs", Context.MODE_PRIVATE)
        val isUninstallInitiated = prefs.getBoolean("is_uninstall_initiated", false)
        if (isUninstallInitiated) {
            prefs.edit().putBoolean("is_uninstall_initiated", false).commit()

            try {
                val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(uninstallIntent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling this will compromise tactical security protocols. Do you wish to proceed?"
    }
}
