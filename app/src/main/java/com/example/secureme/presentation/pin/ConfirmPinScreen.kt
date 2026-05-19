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
import com.example.secureme.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign

@Composable
fun ConfirmPinScreen(
    originalPin: String,
    viewModel: ConfirmPinViewModel = hiltViewModel(),
    onNavigateToFingerprint: () -> Unit,
    onNavigateToAppLock: () -> Unit
) {
    var confirmedPin by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val maxDigits = 4
    val pinType = viewModel.pinType

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                ConfirmPinNavigation.ToFingerprint -> onNavigateToFingerprint()
                ConfirmPinNavigation.ToAppLock -> onNavigateToAppLock()
            }
        }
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
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = CyberGreen
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (pinType == "app_lock_pin") "Confirm App Lock PIN" else "Confirm App PIN",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = if (pinType == "app_lock_pin") "Please re-enter your new App Lock PIN to confirm" else "Please re-enter your PIN to confirm",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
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
