package com.example.secureme.presentation.pin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.presentation.components.PinIndicator
import com.example.secureme.presentation.components.PinKeypad

@Composable
fun PinEntryScreen(
    viewModel: PinEntryViewModel = hiltViewModel(),
    onNavigateToFingerprint: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val maxDigits = 4

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                PinEntryNavigation.ToFingerprintAuth -> onNavigateToFingerprint()
                PinEntryNavigation.ToDashboard -> onNavigateToDashboard()
            }
        }
    }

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
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Enter your PIN to unlock SecureMe",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(48.dp))

            PinIndicator(pinLength = pin.length, maxDigits = maxDigits)

            if (uiState is PinEntryUiState.Error) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = (uiState as PinEntryUiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            if (uiState is PinEntryUiState.Loading) {
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }

        PinKeypad(
            onDigitClick = { digit ->
                if (pin.length < maxDigits && uiState !is PinEntryUiState.Loading) {
                    pin += digit
                    if (pin.length == maxDigits) {
                        viewModel.verifyPin(pin)
                        pin = "" // Clear for next attempt if failed
                    }
                }
            },
            onDeleteClick = {
                if (pin.isNotEmpty() && uiState !is PinEntryUiState.Loading) {
                    pin = pin.dropLast(1)
                }
            },
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }
}
