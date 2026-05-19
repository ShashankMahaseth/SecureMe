package com.example.secureme.presentation.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign

@Composable
fun OtpScreen(
    verificationId: String,
    resetType: String = "",
    viewModel: OtpViewModel = hiltViewModel(),
    onNavigateToRegister: () -> Unit,
    onNavigateToPinEntry: () -> Unit,
    onNavigateToCreatePin: (String) -> Unit
) {
    var otpCode by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val timerValue by viewModel.timerValue.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                OtpNavigation.ToRegister -> onNavigateToRegister()
                OtpNavigation.ToPinEntry -> onNavigateToPinEntry()
                is OtpNavigation.ToCreatePin -> onNavigateToCreatePin(event.pinType)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = CyberGreen
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Verify OTP",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = "Enter the 6-digit code sent to your mobile number",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        BasicTextField(
            value = otpCode,
            onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) otpCode = it },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            decorationBox = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(6) { index ->
                        val char = when {
                            index >= otpCode.length -> ""
                            else -> otpCode[index].toString()
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(CardBackground, RoundedCornerShape(12.dp))
                                .border(
                                    width = 2.dp,
                                    color = if (index == otpCode.length) CyberGreen else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (index == otpCode.length) CyberGreen else Color.White
                            )
                        }
                    }
                }
            }
        )

        if (uiState is OtpUiState.Error) {
            Text(
                text = (uiState as OtpUiState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Start).padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (timerValue > 0) "Resend in ${timerValue}s" else "Didn't receive code?",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                letterSpacing = 1.sp
            )
            
            TextButton(
                onClick = { 
                    viewModel.startResendTimer()
                },
                enabled = timerValue == 0,
                colors = ButtonDefaults.textButtonColors(contentColor = CyberGreen)
            ) {
                Text("Resend", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.verifyOtp(verificationId, otpCode) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = uiState !is OtpUiState.Loading && otpCode.length == 6,
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberGreen,
                disabledContainerColor = CyberGreen.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (uiState is OtpUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = DarkBackground,
                    strokeWidth = 2.dp
                )
            } else {
                Text("VERIFY & CONTINUE", color = DarkBackground, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
        }
    }
}
