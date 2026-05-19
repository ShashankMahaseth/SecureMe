package com.example.secureme

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.navigation.compose.rememberNavController
import com.example.secureme.core.AppLifecycleObserver
import com.example.secureme.core.NetworkMonitor
import com.example.secureme.core.SessionManager
import com.example.secureme.presentation.components.OfflineBanner
import com.example.secureme.presentation.navigation.NavGraph
import com.example.secureme.presentation.navigation.Screen
import com.example.secureme.ui.theme.SecureMeTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    @Inject
    lateinit var appLifecycleObserver: AppLifecycleObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Security Requirement: Prevent screenshots and screen recording across the app
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()
        
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLifecycleObserver)

        setContent {
            val navController = rememberNavController()
            val isConnected by networkMonitor.isConnected.collectAsState(initial = true)

            // Auto-lock when app moves to background
            LaunchedEffect(Unit) {
                appLifecycleObserver.setListener {
                    // Navigate directly to PinEntry to trigger instant re-authentication
                    navController.navigate(Screen.PinEntry.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            // Route dynamically if started with reset request from lock overlay
            val resetType = intent?.getStringExtra("RESET_TYPE")
            LaunchedEffect(resetType) {
                if (!resetType.isNullOrEmpty()) {
                    intent?.removeExtra("RESET_TYPE")
                    navController.navigate(Screen.Phone.createRoute(resetType)) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            SecureMeTheme {
                Scaffold(
                    topBar = {
                        OfflineBanner(visible = !isConnected)
                    }
                ) { padding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NavGraph(navController = navController)
                    }
                }
            }

            // Inactivity Session Management
            LaunchedEffect(Unit) {
                sessionManager.startTracking {
                    // Navigate directly to PinEntry to trigger instant re-authentication
                    navController.navigate(Screen.PinEntry.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        sessionManager.resetTimer()
    }

    override fun onDestroy() {
        super.onDestroy()
        sessionManager.stopTracking()
        ProcessLifecycleOwner.get().lifecycle.removeObserver(appLifecycleObserver)
    }
}
