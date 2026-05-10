package com.example.secureme.presentation.biometric

import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.core.BiometricAuthenticator
import kotlinx.coroutines.launch

@Composable
fun FingerprintScreen(
    viewModel: FingerprintViewModel = hiltViewModel(),
    isEnrollment: Boolean = false,
    onNavigateToDashboard: () -> Unit
) {
    val context = LocalContext.current as FragmentActivity
    val biometricAuthenticator = remember { BiometricAuthenticator(context) }
    val scope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(Unit) {
        scope.launch {
            viewModel.navigationEvent.collect { event ->
                when (event) {
                    FingerprintNavigation.ToDashboard -> onNavigateToDashboard()
                }
            }
        }
        
        val canAuth = biometricAuthenticator.canAuthenticate()
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            if (!isEnrollment) {
                biometricAuthenticator.promptBiometric(
                    activity = context,
                    title = "Unlock SecureMe",
                    subtitle = "Confirm your identity",
                    onSuccess = { viewModel.onBiometricSuccess() },
                    onError = { _, err -> errorMessage = err.toString() },
                    onFailed = { errorMessage = "Authentication failed" }
                )
            }
        } else {
            errorMessage = when (canAuth) {
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No biometrics enrolled. Please set up fingerprint in device settings."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Biometric hardware not available on this device."
                else -> "Biometric authentication is currently unavailable."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (isEnrollment) "Secure with Biometrics" else "Security Check",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (isEnrollment) 
                "Biometric authentication is compulsory for SecureMe. Please scan your fingerprint to continue." 
                else "Please authenticate to access your secure dashboard.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        errorMessage?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            
            if (it.contains("enrolled")) {
                TextButton(onClick = { biometricAuthenticator.openBiometricSettings(context) }) {
                    Text("Open Settings")
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = {
                val canAuth = biometricAuthenticator.canAuthenticate()
                if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                    biometricAuthenticator.promptBiometric(
                        activity = context,
                        title = if (isEnrollment) "Enroll Biometrics" else "Unlock App",
                        subtitle = "Confirm biometric to proceed",
                        onSuccess = { viewModel.onBiometricSuccess() },
                        onError = { _, err -> errorMessage = err.toString() },
                        onFailed = { errorMessage = "Authentication failed" }
                    )
                } else if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
                    biometricAuthenticator.openBiometricSettings(context)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (isEnrollment) "Enable Fingerprint" else "Unlock Now", fontSize = 16.sp)
        }
    }
}
