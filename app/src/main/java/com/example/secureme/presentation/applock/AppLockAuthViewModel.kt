package com.example.secureme.presentation.applock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.usecase.VerifyAppLockPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppLockAuthViewModel @Inject constructor(
    private val verifyAppLockPinUseCase: VerifyAppLockPinUseCase,
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val targetPackage: String = savedStateHandle["TARGET_PACKAGE"] ?: ""

    private val _uiState = MutableStateFlow<AppLockAuthState>(AppLockAuthState.PinRequired)
    val uiState = _uiState.asStateFlow()

    private val _authEvent = MutableSharedFlow<AppLockAuthEvent>()
    val authEvent = _authEvent.asSharedFlow()

    private val _captureSignal = MutableSharedFlow<String>()
    val captureSignal = _captureSignal.asSharedFlow()

    private var isPinVerified = false
    private var timerJob: Job? = null
    private val INITIAL_LOCKOUT = 30000L // 30 seconds

    init {
        checkLockout()
    }

    private fun checkLockout() {
        val lockoutTimestamp = secureDataStore.getAppLockLockoutTimestamp()
        val duration = secureDataStore.getAppLockLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
        val currentTime = System.currentTimeMillis()
        
        if (currentTime < lockoutTimestamp + duration) {
            startTimer(lockoutTimestamp + duration - currentTime)
        } else {
            _uiState.value = AppLockAuthState.PinRequired
        }
    }

    private fun startTimer(initialTimeMs: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = initialTimeMs
            while (remaining > 0) {
                _uiState.value = AppLockAuthState.Lockout(remaining / 1000)
                delay(1000)
                remaining -= 1000
            }
            _uiState.value = AppLockAuthState.PinRequired
        }
    }

    fun verifyPin(pin: String) {
        viewModelScope.launch {
            val isValid = verifyAppLockPinUseCase(pin)
            if (isValid) {
                isPinVerified = true
                secureDataStore.setAppLockFailedAttempts(0)
                secureDataStore.setAppLockLockoutDuration(INITIAL_LOCKOUT)
                
                // Requirement: Strictly proceed to Biometric after PIN success
                _uiState.value = AppLockAuthState.BiometricRequired
            } else {
                val attempts = secureDataStore.getAppLockFailedAttempts() + 1
                secureDataStore.setAppLockFailedAttempts(attempts)
                
                if (attempts >= 3) {
                    val uid = authRepository.getCurrentUser() ?: "unknown"
                    _captureSignal.emit(uid)
                    
                    val currentDuration = secureDataStore.getAppLockLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
                    secureDataStore.setAppLockLockoutTimestamp(System.currentTimeMillis())
                    
                    // Unified Protocol: Show lockout instead of immediate breach redirect for PIN
                    _authEvent.emit(AppLockAuthEvent.Error("Max attempts reached. Evidence captured."))
                    startTimer(currentDuration)
                    
                    secureDataStore.setAppLockLockoutDuration(currentDuration * 2)
                } else {
                    _authEvent.emit(AppLockAuthEvent.Error("Incorrect PIN. Attempt $attempts/3"))
                }
            }
        }
    }

    fun onBiometricSuccess() {
        if (isPinVerified && targetPackage.isNotEmpty()) {
            viewModelScope.launch {
                // TACTICAL SUCCESS: Mark app as temporarily unlocked in memory
                secureDataStore.temporarilyUnlockedApp = targetPackage
                _authEvent.emit(AppLockAuthEvent.Success)
            }
        }
    }

    fun onBiometricCancel() {
        viewModelScope.launch {
            // Cancel is a breach of attempt to bypass
            _authEvent.emit(AppLockAuthEvent.BreachDetected("Authentication Cancelled"))
        }
    }

    fun onBiometricError(error: String) {
        viewModelScope.launch {
            val uid = authRepository.getCurrentUser() ?: "unknown"
            _captureSignal.emit(uid)
            _authEvent.emit(AppLockAuthEvent.BreachDetected("Biometric Failure: $error"))
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

sealed class AppLockAuthState {
    object PinRequired : AppLockAuthState()
    object BiometricRequired : AppLockAuthState()
    data class Lockout(val remainingSeconds: Long) : AppLockAuthState()
}

sealed class AppLockAuthEvent {
    object Success : AppLockAuthEvent()
    data class Error(val message: String) : AppLockAuthEvent()
    data class BreachDetected(val reason: String) : AppLockAuthEvent()
}
