package com.example.secureme.presentation.pin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.usecase.VerifyPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.secureme.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PinEntryViewModel @Inject constructor(
    private val verifyPinUseCase: VerifyPinUseCase,
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<PinEntryUiState>(PinEntryUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<PinEntryNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    private val _captureSignal = MutableSharedFlow<String>()
    val captureSignal = _captureSignal.asSharedFlow()

    private val _lockoutTimeRemaining = MutableStateFlow(0L)
    val lockoutTimeRemaining = _lockoutTimeRemaining.asStateFlow()

    private val _showAlert = MutableSharedFlow<String>()
    val showAlert = _showAlert.asSharedFlow()

    private var timerJob: Job? = null
    private val INITIAL_LOCKOUT = 30000L // 30 seconds

    init {
        checkLockout()
    }

    private fun checkLockout() {
        val lockoutTimestamp = secureDataStore.getLockoutTimestamp()
        val duration = secureDataStore.getLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
        val currentTime = System.currentTimeMillis()
        
        if (currentTime < lockoutTimestamp + duration) {
            startTimer(lockoutTimestamp + duration - currentTime)
        } else {
            _uiState.value = PinEntryUiState.Idle
        }
    }

    private fun startTimer(initialTimeMs: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = initialTimeMs
            while (remaining > 0) {
                _lockoutTimeRemaining.value = remaining / 1000
                _uiState.value = PinEntryUiState.Error("Tactical Lockout: Try again in ${_lockoutTimeRemaining.value}s")
                delay(1000)
                remaining -= 1000
            }
            _lockoutTimeRemaining.value = 0
            _uiState.value = PinEntryUiState.Idle
        }
    }

    fun verifyPin(pin: String) {
        if (_lockoutTimeRemaining.value > 0) return

        viewModelScope.launch {
            _uiState.value = PinEntryUiState.Loading
            val isValid = verifyPinUseCase(pin)
            
            if (isValid) {
                secureDataStore.setFailedAttempts(0)
                secureDataStore.setLockoutDuration(INITIAL_LOCKOUT)
                _uiState.value = PinEntryUiState.Success
                // Compulsory Biometric: Always navigate to FingerprintAuth after successful PIN
                _navigationEvent.emit(PinEntryNavigation.ToFingerprintAuth)
            } else {
                val attempts = secureDataStore.getFailedAttempts() + 1
                secureDataStore.setFailedAttempts(attempts)
                
                // Professional Protocol: Capture culprit on 3rd attempt and every attempt after that
                if (attempts >= 3) {
                    val uid = authRepository.getCurrentUser() ?: "unknown"
                    _captureSignal.emit(uid)
                    
                    val currentDuration = secureDataStore.getLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
                    secureDataStore.setLockoutTimestamp(System.currentTimeMillis())
                    
                    _showAlert.emit("Alert: Max attempts reached. System locked for ${currentDuration / 1000}s.")
                    startTimer(currentDuration)
                    
                    // Requirement: Incremental Increase (30s -> 1m -> 2m...)
                    secureDataStore.setLockoutDuration(currentDuration * 2)
                } else {
                    _uiState.value = PinEntryUiState.Error("Incorrect PIN. Attempt $attempts/3")
                }
            }
        }
    }
}
