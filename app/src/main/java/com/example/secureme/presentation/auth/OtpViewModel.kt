package com.example.secureme.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.SavedStateHandle
import com.example.secureme.domain.usecase.VerifyOtpUseCase
import com.example.secureme.domain.usecase.GetUserUseCase
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.repository.UserRepository
import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.core.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class OtpViewModel @Inject constructor(
    private val verifyOtpUseCase: VerifyOtpUseCase,
    private val getUserUseCase: GetUserUseCase,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val secureDataStore: SecureDataStore,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow<OtpUiState>(OtpUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<OtpNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    private val _timerValue = MutableStateFlow(60)
    val timerValue = _timerValue.asStateFlow()

    private var timerJob: Job? = null
    private val resetType: String? = savedStateHandle["resetType"]

    init {
        startResendTimer()
    }

    fun startResendTimer() {
        timerJob?.cancel()
        _timerValue.value = 60
        timerJob = viewModelScope.launch {
            while (_timerValue.value > 0) {
                delay(1000)
                _timerValue.value -= 1
            }
        }
    }

    fun verifyOtp(verificationId: String, otp: String) {
        if (otp.length < 6) {
            _uiState.value = OtpUiState.Error("Invalid OTP")
            return
        }

        viewModelScope.launch {
            _uiState.value = OtpUiState.Loading
            verifyOtpUseCase(verificationId, otp).collect { result ->
                result.onSuccess {
                    val uid = authRepository.getCurrentUser()
                    if (uid != null) {
                        getUserUseCase(uid).onSuccess { user ->
                            _uiState.value = OtpUiState.Success
                            val typeOfReset = resetType
                            if (!typeOfReset.isNullOrBlank()) {
                                _navigationEvent.emit(OtpNavigation.ToCreatePin(typeOfReset))
                            } else if (user != null && user.name.isNotBlank()) {
                                // Existing user found with personal details
                                secureDataStore.setRegistered(true)
                                
                                // Restore PIN if available
                                if (user.encryptedPin.isNotEmpty() && user.pinIv.isNotEmpty()) {
                                    secureDataStore.savePinHash(user.encryptedPin)
                                    secureDataStore.saveSalt(user.pinIv)
                                    
                                    userRepository.updateDeviceIp(uid, NetworkUtils.getLocalIpAddress())
                                    recordLogin(uid)
                                    
                                    _navigationEvent.emit(OtpNavigation.ToPinEntry)
                                } else {
                                    // User exists but has no PIN set
                                    _navigationEvent.emit(OtpNavigation.ToCreatePin("auth_pin"))
                                }
                            } else {
                                // New user or incomplete profile - ask for personal details
                                _navigationEvent.emit(OtpNavigation.ToRegister)
                            }
                        }.onFailure { error ->
                            // Don't default to register on network error
                            _uiState.value = OtpUiState.Error("Failed to fetch user data: ${error.message}")
                        }
                    } else {
                        _uiState.value = OtpUiState.Error("Authentication failed: No user found")
                    }
                }.onFailure { exception ->
                    _uiState.value = OtpUiState.Error(exception.message ?: "Verification failed")
                }
            }
        }
    }

    private suspend fun recordLogin(uid: String) {
        val activity = LoginActivity(
            deviceName = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
            deviceIp = NetworkUtils.getLocalIpAddress(),
            timestamp = Date()
        )
        userRepository.recordLoginActivity(uid, activity)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

sealed class OtpUiState {
    object Idle : OtpUiState()
    object Loading : OtpUiState()
    object Success : OtpUiState()
    data class Error(val message: String) : OtpUiState()
}

sealed class OtpNavigation {
    object ToRegister : OtpNavigation()
    object ToPinEntry : OtpNavigation()
    data class ToCreatePin(val pinType: String) : OtpNavigation()
}
