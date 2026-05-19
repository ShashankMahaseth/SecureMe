package com.example.secureme.presentation.pin

sealed class PinEntryUiState {
    data object Idle : PinEntryUiState()
    data object Loading : PinEntryUiState()
    data object Success : PinEntryUiState()
    data class Error(val message: String) : PinEntryUiState()
    data class Locked(val remainingSeconds: Long) : PinEntryUiState()
    data class MaxAttemptsReached(val durationSeconds: Long) : PinEntryUiState()
}

sealed class PinEntryNavigation {
    data object ToFingerprintAuth : PinEntryNavigation()
    data object ToDashboard : PinEntryNavigation()
}
