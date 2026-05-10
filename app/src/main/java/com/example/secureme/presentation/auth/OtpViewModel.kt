package com.example.secureme.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import javax.inject.Inject

@HiltViewModel
class OtpViewModel @Inject constructor(
    private val verifyOtpUseCase: VerifyOtpUseCase,
    private val getUserUseCase: GetUserUseCase,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<OtpUiState>(OtpUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<OtpNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    private val _timerValue = MutableStateFlow(60)
    val timerValue = _timerValue.asStateFlow()

    private var timerJob: Job? = null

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
                            if (user != null) {
                                secureDataStore.setRegistered(true)
                                if (user.encryptedPin.isNotEmpty() && user.pinIv.isNotEmpty()) {
                                    secureDataStore.savePinHash(user.encryptedPin)
                                    secureDataStore.saveSalt(user.pinIv)
                                }
                                userRepository.updateDeviceIp(uid, NetworkUtils.getLocalIpAddress())
                                
                                // Record login activity
                                val activity = LoginActivity(
                                    deviceName = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                                    deviceIp = NetworkUtils.getLocalIpAddress(),
                                    timestamp = System.currentTimeMillis()
                                )
                                userRepository.recordLoginActivity(uid, activity)

                                _uiState.value = OtpUiState.Success
                                _navigationEvent.emit(OtpNavigation.ToPinEntry)
                            } else {
                                _uiState.value = OtpUiState.Success
                                _navigationEvent.emit(OtpNavigation.ToRegister)
                            }
                        }.onFailure {
                            _uiState.value = OtpUiState.Success
                            _navigationEvent.emit(OtpNavigation.ToRegister)
                        }
                    } else {
                        _uiState.value = OtpUiState.Success
                        _navigationEvent.emit(OtpNavigation.ToRegister)
                    }
                }.onFailure { exception ->
                    _uiState.value = OtpUiState.Error(exception.message ?: "Verification failed")
                }
            }
        }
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
}
