package com.example.secureme.presentation.pin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.presentation.components.PinIndicator
import com.example.secureme.presentation.components.PinKeypad
import com.example.secureme.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color

@Composable
fun CreatePinScreen(
    viewModel: CreatePinViewModel = hiltViewModel(),
    onNavigateToConfirmPin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val maxDigits = 4
    val pinType = viewModel.pinType

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                is CreatePinNavigation.ToConfirmPin -> onNavigateToConfirmPin(event.pin)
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
                imageVector = Icons.Default.Security,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = CyberGreen
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (pinType == "app_lock_pin") "Set App Lock PIN" else "Set App PIN",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = if (pinType == "app_lock_pin") "Set a separate 4-digit PIN to protect other apps" else "Set a 4-digit PIN to secure this app",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            PinIndicator(pinLength = pin.length, maxDigits = maxDigits)

            if (uiState is CreatePinUiState.Error) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = (uiState as CreatePinUiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }

        PinKeypad(
            onDigitClick = { digit ->
                if (pin.length < maxDigits) {
                    if (pin.isEmpty()) viewModel.clearError()
                    pin += digit
                    if (pin.length == maxDigits) {
                        viewModel.onPinEntered(pin)
                    }
                }
            },
            onDeleteClick = {
                if (pin.isNotEmpty()) {
                    pin = pin.dropLast(1)
                    if (pin.isEmpty()) viewModel.clearError()
                }
            },
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }
}
