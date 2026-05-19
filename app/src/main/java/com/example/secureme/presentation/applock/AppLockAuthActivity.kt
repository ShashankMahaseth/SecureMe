package com.example.secureme.presentation.applock

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.MainActivity
import com.example.secureme.core.BiometricAuthenticator
import com.example.secureme.core.CulpritTracker
import com.example.secureme.presentation.components.PinIndicator
import com.example.secureme.presentation.components.PinKeypad
import com.example.secureme.service.AppLockerService
import com.example.secureme.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

@AndroidEntryPoint
class AppLockAuthActivity : FragmentActivity() {

    @Inject
    lateinit var culpritTracker: CulpritTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // CYBER SECURITY HARDENING: Prevent screenshots, screen recording and recent apps preview
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()

        val targetPackage = intent.getStringExtra("TARGET_PACKAGE") ?: ""
        val isSettingsProtection = intent.getBooleanExtra("IS_SETTINGS_PROTECTION", false)
        val isUninstallAttempt = intent.getBooleanExtra("IS_UNINSTALL_ATTEMPT", false)

        setContent {
            SecureMeTheme {
                if (isUninstallAttempt) {
                    AppUninstallProtectedDialog(
                        onDismiss = {
                            redirectToHome()
                        },
                        onOpenApp = {
                            val intent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            }
                            startActivity(intent)
                            finish()
                        }
                    )
                } else {
                    AppLockAuthScreen(
                        targetPackage = targetPackage,
                        isSettingsProtection = isSettingsProtection,
                        isUninstallAttempt = isUninstallAttempt,
                        culpritTracker = culpritTracker,
                        onAuthenticated = {
                            if (isSettingsProtection) {
                                AppLockerService.isAuthVerifiedForSettings = true
                            }
                            finish()
                        },
                        onBreach = {
                            redirectToHome()
                        },
                        onNavigateToResetPin = {
                            val intent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                putExtra("RESET_TYPE", "app_lock_pin")
                            }
                            startActivity(intent)
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun redirectToHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    override fun onBackPressed() {
        redirectToHome()
    }
}

@Composable
fun AppUninstallProtectedDialog(
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent), // 100% clean background - completely transparent to show the OS/settings screen perfectly!
        contentAlignment = Alignment.Center
    ) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(36.dp)) },
            title = { 
                Text(
                    "Application Protected", 
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                ) 
            },
            text = { 
                Text(
                    "SecureMe is currently active under enterprise Device Administration. Direct OS uninstalls have been restricted to protect device telemetry and prevent unauthorized deactivation.\n\nTo safely uninstall, please launch SecureMe, navigate to your Profile Settings, and use the secure 'Uninstall App' utility.",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            containerColor = CardBackground,
            shape = RoundedCornerShape(24.dp),
            confirmButton = {
                Button(
                    onClick = onOpenApp,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open SecureMe", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
fun AppLockAuthScreen(
    targetPackage: String,
    isSettingsProtection: Boolean,
    isUninstallAttempt: Boolean,
    culpritTracker: CulpritTracker,
    viewModel: AppLockAuthViewModel = hiltViewModel(),
    onAuthenticated: () -> Unit,
    onBreach: () -> Unit,
    onNavigateToResetPin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current as FragmentActivity
    val biometricAuthenticator = remember { BiometricAuthenticator(context) }
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPinError by remember { mutableStateOf(false) }
    var biometricPromptTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.authEvent.collectLatest { event ->
            when (event) {
                is AppLockAuthEvent.Success -> onAuthenticated()
                is AppLockAuthEvent.Error -> {
                    errorMessage = event.message
                    pin = ""
                    isPinError = true
                }
                is AppLockAuthEvent.BreachDetected -> onBreach()
            }
        }
    }

    LaunchedEffect(isPinError) {
        if (isPinError) {
            delay(500)
            isPinError = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.captureSignal.collectLatest { userId ->
            culpritTracker.captureCulprit(context, userId)
        }
    }

    LaunchedEffect(uiState, biometricPromptTrigger) {
        if (uiState is AppLockAuthState.BiometricRequired) {
            val biometricManager = BiometricManager.from(context)
            val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            
            if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                biometricAuthenticator.promptBiometric(
                    activity = context,
                    title = "Tactical Auth Required",
                    subtitle = if (isSettingsProtection) "Authorize Settings Access" else "Unlock $targetPackage",
                    onSuccess = { viewModel.onBiometricSuccess() },
                    onError = { errorCode, err -> 
                        if (errorCode == BiometricPrompt.ERROR_USER_CANCELED || 
                            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                            viewModel.onBiometricCancel()
                        } else {
                            viewModel.onBiometricError(err.toString())
                        }
                    },
                    onFailed = { viewModel.onBiometricError("Biometric Match Failed") }
                )
            } else {
                // FALLBACK: If biometric hardware is unavailable or not enrolled on the device,
                // bypass it gracefully after PIN success to prevent user lockout.
                viewModel.onBiometricSuccess()
            }
        }
    }


    
    // High tech pulse animation for lockout warning
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B13)) // Enterprise Hardened Solid Deep Dark Tactical Shield (100% Opaque visual isolation)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 48.dp)
            ) {
                when (val state = uiState) {
                    is AppLockAuthState.Lockout -> {
                        val remaining = state.remainingSeconds
                        Spacer(modifier = Modifier.height(32.dp))
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier
                                .size(96.dp)
                                .scale(pulseScale)
                                .background(Color.Red.copy(alpha = 0.1f), CircleShape)
                                .padding(16.dp),
                            tint = Color.Red
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "SYSTEM LOCKED",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.Red,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tactical lockout active. Try again in ${remaining}s",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.LightGray,
                            textAlign = TextAlign.Center
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = if (uiState is AppLockAuthState.PinRequired) Icons.Default.Lock else Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = CyberGreen
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = when {
                                isSettingsProtection -> "Security Settings"
                                isUninstallAttempt -> "Anti-Uninstall Lock"
                                else -> "Tactical Shield"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isSettingsProtection) "Confirm identity to manage device policies" 
                                   else "Authorization required for: $targetPackage",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(48.dp))
                        if (uiState is AppLockAuthState.PinRequired) {
                            PinIndicator(pinLength = pin.length, maxDigits = 4, isError = isPinError)

                            Spacer(modifier = Modifier.height(16.dp))
                            
                            TextButton(
                                onClick = onNavigateToResetPin,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Forgot PIN?",
                                    color = CyberGreen,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            CircularProgressIndicator(color = CyberGreen)
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { biometricPromptTrigger++ },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                            ) {
                                Text("Retry Biometric", color = Color.Black)
                            }
                        }
                        errorMessage?.let {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            if (uiState is AppLockAuthState.PinRequired) {
                PinKeypad(
                    onDigitClick = { digit ->
                        if (pin.length < 4) {
                            pin += digit
                            if (pin.length == 4) {
                                viewModel.verifyPin(pin)
                            }
                        }
                    },
                    onDeleteClick = {
                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                    },
                    modifier = Modifier.padding(bottom = 32.dp)
                )
            }
        }
    }
}
