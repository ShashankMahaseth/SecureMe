package com.example.secureme.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.core.NetworkUtils
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.usecase.RegisterUserUseCase
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val registerUserUseCase: RegisterUserUseCase,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<RegisterUiState>(RegisterUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<RegisterNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    fun register(name: String, dob: Long, gender: String) {
        when {
            name.isBlank() -> {
                _uiState.value = RegisterUiState.Error("Please enter your full name")
                return
            }
            dob == 0L -> {
                _uiState.value = RegisterUiState.Error("Please select your date of birth")
                return
            }
            gender.isBlank() -> {
                _uiState.value = RegisterUiState.Error("Please select your gender")
                return
            }
            !isAtLeast18(dob) -> {
                _uiState.value = RegisterUiState.Error("You must be at least 18 years old")
                return
            }
        }

        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val uid = firebaseUser?.uid ?: return
        val phone = firebaseUser.phoneNumber ?: ""
        
        viewModelScope.launch {
            _uiState.value = RegisterUiState.Loading
            val user = User(
                uid = uid,
                name = name,
                phone = phone,
                dob = dob,
                gender = gender,
                createdAt = null, // Handled by @ServerTimestamp
                lastLogin = null, // Handled by @ServerTimestamp
                deviceInfo = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                deviceIp = NetworkUtils.getLocalIpAddress()
            )
            
            registerUserUseCase(user).onSuccess {
                secureDataStore.setRegistered(true)
                _uiState.value = RegisterUiState.Success
                _navigationEvent.emit(RegisterNavigation.ToCreatePin)
            }.onFailure { exception ->
                _uiState.value = RegisterUiState.Error(exception.message ?: "Registration failed")
            }
        }
    }

    fun clearError() {
        if (_uiState.value is RegisterUiState.Error) {
            _uiState.value = RegisterUiState.Idle
        }
    }

    private fun isAtLeast18(dobMillis: Long): Boolean {
        val dob = Calendar.getInstance().apply { timeInMillis = dobMillis }
        val today = Calendar.getInstance()
        var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        
        // Adjust age if birthday hasn't occurred yet this year
        if (today.get(Calendar.MONTH) < dob.get(Calendar.MONTH) || 
            (today.get(Calendar.MONTH) == dob.get(Calendar.MONTH) && today.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))) {
            age--
        }
        return age >= 18
    }
}

sealed class RegisterUiState {
    object Idle : RegisterUiState()
    object Loading : RegisterUiState()
    object Success : RegisterUiState()
    data class Error(val message: String) : RegisterUiState()
}

sealed class RegisterNavigation {
    object ToCreatePin : RegisterNavigation()
}
