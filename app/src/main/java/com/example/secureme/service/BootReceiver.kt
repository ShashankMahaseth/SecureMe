package com.example.secureme.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.secureme.data.local.SecureDataStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var secureDataStore: SecureDataStore

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            // TACTICAL ENGINE ADJUSTMENT:
            // AppLockerService (Accessibility Service) starts automatically on boot by the system if enabled.
            // AppLockService polling service is completely disabled to satisfy the requirement to remove the persistent notification.
        }
    }
}
