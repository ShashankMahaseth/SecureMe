package com.example.secureme.presentation.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.domain.usecase.SendOtpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhoneViewModel @Inject constructor(
    private val sendOtpUseCase: SendOtpUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<PhoneUiState>(PhoneUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<PhoneNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    fun sendOtp(phoneNumber: String, activity: Activity) {
        if (phoneNumber.isBlank() || phoneNumber.length < 10) {
            _uiState.value = PhoneUiState.Error("Invalid phone number")
            return
        }

        viewModelScope.launch {
            _uiState.value = PhoneUiState.Loading
            sendOtpUseCase(phoneNumber, activity).collect { result ->
                result.onSuccess { verificationId ->
                    _uiState.value = PhoneUiState.Success
                    _navigationEvent.emit(PhoneNavigation.ToOtp(verificationId))
                }.onFailure { exception ->
                    _uiState.value = PhoneUiState.Error(exception.message ?: "Failed to send OTP")
                }
            }
        }
    }
}

sealed class PhoneUiState {
    object Idle : PhoneUiState()
    object Loading : PhoneUiState()
    object Success : PhoneUiState()
    data class Error(val message: String) : PhoneUiState()
}

sealed class PhoneNavigation {
    data class ToOtp(val verificationId: String) : PhoneNavigation()
}
