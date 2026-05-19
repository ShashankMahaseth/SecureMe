package com.example.secureme.presentation.pin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.example.secureme.core.CulpritTracker
import com.example.secureme.presentation.components.PinIndicator
import com.example.secureme.presentation.components.PinKeypad
import com.example.secureme.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.collect

@Composable
fun PinEntryScreen(
    viewModel: PinEntryViewModel = hiltViewModel(),
    onNavigateToFingerprint: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToResetPin: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val culpritTracker = remember { CulpritTracker(context.applicationContext) }

    var pin by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    var showMaxAttemptsAlert by remember { mutableStateOf<Long?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                PinEntryNavigation.ToFingerprintAuth -> onNavigateToFingerprint()
                PinEntryNavigation.ToDashboard -> onNavigateToDashboard()
            }
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is PinEntryUiState.MaxAttemptsReached) {
            showMaxAttemptsAlert = (uiState as PinEntryUiState.MaxAttemptsReached).durationSeconds
        }
    }

    LaunchedEffect(Unit) {
        viewModel.captureSignal.collect { userId ->
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                culpritTracker.captureCulprit(lifecycleOwner, userId)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    if (showMaxAttemptsAlert != null) {
        AlertDialog(
            onDismissRequest = { showMaxAttemptsAlert = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red) },
            title = { Text("Too Many Attempts", color = Color.White) },
            text = { Text("Too many incorrect attempts. Please try again after ${showMaxAttemptsAlert}s", color = Color.Gray) },
            confirmButton = {
                TextButton(onClick = { showMaxAttemptsAlert = null }) {
                    Text("OK", color = CyberGreen)
                }
            },
            containerColor = CardBackground
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 48.dp)
        ) {
            val isLocked = uiState is PinEntryUiState.Locked
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = if (isLocked) Color.Red else CyberGreen
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (isLocked) "Too Many Attempts" else "Enter PIN",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = when (val state = uiState) {
                    is PinEntryUiState.Locked -> "Too many incorrect attempts. Please try again in ${state.remainingSeconds} seconds."
                    else -> "Enter your PIN to open the app"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            PinIndicator(pinLength = pin.length, maxDigits = 4)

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

            if (uiState is PinEntryUiState.Error) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = (uiState as PinEntryUiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        PinKeypad(
            onDigitClick = { digit ->
                if (pin.length < 4 && uiState !is PinEntryUiState.Locked && uiState !is PinEntryUiState.Loading) {
                    pin += digit
                    if (pin.length == 4) {
                        viewModel.verifyPin(pin)
                        pin = ""
                    }
                }
            },
            onDeleteClick = {
                if (pin.isNotEmpty() && uiState !is PinEntryUiState.Locked) {
                    pin = pin.dropLast(1)
                }
            },
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }
}
