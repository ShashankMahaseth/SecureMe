package com.example.secureme.presentation.pin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
fun ConfirmPinScreen(
    originalPin: String,
    viewModel: ConfirmPinViewModel = hiltViewModel(),
    onNavigateToFingerprint: () -> Unit
) {
    var confirmedPin by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val maxDigits = 4

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                ConfirmPinNavigation.ToFingerprint -> onNavigateToFingerprint()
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
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Confirm PIN",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Re-enter your PIN to confirm",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(48.dp))

            PinIndicator(pinLength = confirmedPin.length, maxDigits = maxDigits)
            
            if (uiState is ConfirmPinUiState.Error) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = (uiState as ConfirmPinUiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        PinKeypad(
            onDigitClick = { digit ->
                if (confirmedPin.length < maxDigits) {
                    confirmedPin += digit
                    if (confirmedPin.length == maxDigits) {
                        viewModel.confirmPin(originalPin, confirmedPin)
                        if (originalPin != confirmedPin) {
                            confirmedPin = "" // Reset on mismatch
                        }
                    }
                }
            },
            onDeleteClick = {
                if (confirmedPin.isNotEmpty()) {
                    confirmedPin = confirmedPin.dropLast(1)
                }
            },
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }
}
