package com.example.secureme.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.usecase.GetUserUseCase
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.usecase.VerifyPinUseCase
import com.example.secureme.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val getUserUseCase: GetUserUseCase,
    private val verifyPinUseCase: VerifyPinUseCase,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        fetchUserProfile()
    }

    private fun fetchUserProfile() {
        val uid = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            getUserUseCase(uid).onSuccess { user ->
                if (user != null) {
                    _uiState.value = ProfileUiState.Success(user, getLocalIpAddress())
                } else {
                    _uiState.value = ProfileUiState.Error("User not found")
                }
            }.onFailure {
                _uiState.value = ProfileUiState.Error("Failed to load profile")
            }
        }
    }

    private val _isUploadingImage = MutableStateFlow(false)
    val isUploadingImage = _isUploadingImage.asStateFlow()

    fun uploadProfileImage(context: android.content.Context, uri: android.net.Uri) {
        val uid = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            _isUploadingImage.value = true
            com.example.secureme.core.CloudinaryHelper.uploadProfileImage(context, uri)
                .onSuccess { imageUrl ->
                    userRepository.updateProfileImage(uid, imageUrl)
                        .onSuccess {
                            fetchUserProfile()
                        }
                        .onFailure { error ->
                            _uiState.value = ProfileUiState.Error("Failed to save image URL: ${error.message}")
                        }
                    _isUploadingImage.value = false
                }
                .onFailure { error ->
                    _uiState.value = ProfileUiState.Error("Upload failed: ${error.message}")
                    _isUploadingImage.value = false
                }
        }
    }

    fun logout() {
        authRepository.signOut()
    }

    fun verifyPin(pin: String): Boolean {
        return verifyPinUseCase(pin)
    }

    fun isBiometricEnabled(): Boolean {
        return secureDataStore.isBiometricEnabled()
    }

    fun getUserId(): String {
        return authRepository.getCurrentUser() ?: "unknown"
    }

    private fun getLocalIpAddress(): String {
        try {
            val en = NetworkInterface.getNetworkInterfaces()
            while (en.hasMoreElements()) {
                val intf = en.nextElement()
                val enumIpAddr = intf.inetAddresses
                while (enumIpAddr.hasMoreElements()) {
                    val inetAddress = enumIpAddr.nextElement()
                    if (!inetAddress.isLoopbackAddress && inetAddress is Inet4Address) {
                        return inetAddress.hostAddress ?: "Unknown"
                    }
                }
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return "Unknown"
    }
}

sealed class ProfileUiState {
    object Loading : ProfileUiState()
    data class Success(val user: User, val ipAddress: String) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}
