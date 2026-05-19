package com.example.secureme.presentation.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.secureme.core.BiometricAuthenticator
import com.example.secureme.core.CulpritTracker
import com.example.secureme.ui.theme.CardBackground
import com.example.secureme.ui.theme.CyberGreen
import com.example.secureme.ui.theme.DarkBackground

@Composable
fun SecurityVerificationDialog(
    title: String,
    subtitle: String,
    userId: String,
    verifyPin: (String) -> Boolean,
    requireBiometric: Boolean = false,
    isBiometricEnabled: Boolean = false,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? FragmentActivity
    
    val culpritTracker = remember { CulpritTracker(context.applicationContext) }
    val biometricAuthenticator = remember { BiometricAuthenticator(context) }
    
    var pin by remember { mutableStateOf("") }
    var attempts by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPinError by remember { mutableStateOf(false) }
    
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            culpritTracker.captureCulprit(lifecycleOwner, userId)
        }
    }

    fun handlePinFailure() {
        attempts++
        isPinError = true
        pin = ""
        
        if (attempts >= 3) {
            // Security Protocol: Capture culprit photo silently
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                culpritTracker.captureCulprit(lifecycleOwner, userId)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            
            Toast.makeText(
                context, 
                "Security Breach: Max attempts exceeded. Intruder image captured.", 
                Toast.LENGTH_LONG
            ).show()
            onDismiss()
        } else {
            errorMessage = "Incorrect PIN. Attempt $attempts/3"
        }
    }

    fun initiateBiometricVerification() {
        if (activity == null) {
            onSuccess()
            return
        }
        val canAuth = biometricAuthenticator.canAuthenticate()
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            biometricAuthenticator.promptBiometric(
                activity = activity,
                title = "Authorize Action",
                subtitle = "Confirm biometric authentication to proceed",
                onSuccess = {
                    onSuccess()
                },
                onError = { _, err ->
                    errorMessage = err.toString()
                },
                onFailed = {
                    errorMessage = "Biometric mismatch. Try again."
                }
            )
        } else {
            // Fallback if biometric has no hardware or enrolled templates
            onSuccess()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground.copy(alpha = 0.95f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(CardBackground, RoundedCornerShape(28.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                
                Icon(
                    imageVector = if (attempts >= 2) Icons.Default.Warning else Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = if (attempts >= 2) Color.Red else CyberGreen
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                
                Spacer(modifier = Modifier.height(28.dp))
                
                PinIndicator(
                    pinLength = pin.length,
                    maxDigits = 4,
                    isError = isPinError
                )
                
                LaunchedEffect(isPinError) {
                    if (isPinError) {
                        kotlinx.coroutines.delay(800)
                        isPinError = false
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                
                PinKeypad(
                    onDigitClick = { digit ->
                        if (pin.length < 4) {
                            pin += digit
                            if (pin.length == 4) {
                                val isValid = verifyPin(pin)
                                if (isValid) {
                                    if (requireBiometric && isBiometricEnabled) {
                                        initiateBiometricVerification()
                                    } else {
                                        onSuccess()
                                    }
                                } else {
                                    handlePinFailure()
                                }
                            }
                        }
                    },
                    onDeleteClick = {
                        if (pin.isNotEmpty()) {
                            pin = pin.dropLast(1)
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = Color.Gray, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
