package com.example.secureme.presentation.pin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.usecase.VerifyPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PinEntryViewModel @Inject constructor(
    private val verifyPinUseCase: VerifyPinUseCase,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<PinEntryUiState>(PinEntryUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<PinEntryNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    private var retryCount = 0
    private val MAX_RETRIES = 5
    private val LOCKOUT_DURATION = 30 * 1000L // 30 seconds for demo, could be longer

    init {
        checkLockout()
    }

    private fun checkLockout() {
        val lockoutTime = secureDataStore.getLockoutTimestamp()
        val currentTime = System.currentTimeMillis()
        if (currentTime < lockoutTime + LOCKOUT_DURATION) {
            val remaining = (lockoutTime + LOCKOUT_DURATION - currentTime) / 1000
            _uiState.value = PinEntryUiState.Error("App locked. Try again in $remaining seconds.")
        }
    }

    fun verifyPin(pin: String) {
        val lockoutTime = secureDataStore.getLockoutTimestamp()
        if (System.currentTimeMillis() < lockoutTime + LOCKOUT_DURATION) {
            checkLockout()
            return
        }

        if (pin.length < 4) return

        viewModelScope.launch {
            _uiState.value = PinEntryUiState.Loading
            val isValid = verifyPinUseCase(pin)
            
            if (isValid) {
                retryCount = 0
                _uiState.value = PinEntryUiState.Success
                _navigationEvent.emit(PinEntryNavigation.ToFingerprintAuth)
            } else {
                retryCount++
                if (retryCount >= MAX_RETRIES) {
                    secureDataStore.setLockoutTimestamp(System.currentTimeMillis())
                    retryCount = 0
                    _uiState.value = PinEntryUiState.Error("Too many attempts. App locked for 30s.")
                } else {
                    _uiState.value = PinEntryUiState.Error("Incorrect PIN. Attempt $retryCount/$MAX_RETRIES")
                }
            }
        }
    }
}

sealed class PinEntryUiState {
    object Idle : PinEntryUiState()
    object Loading : PinEntryUiState()
    object Success : PinEntryUiState()
    data class Error(val message: String) : PinEntryUiState()
}

sealed class PinEntryNavigation {
    object ToFingerprintAuth : PinEntryNavigation()
    object ToDashboard : PinEntryNavigation()
}
