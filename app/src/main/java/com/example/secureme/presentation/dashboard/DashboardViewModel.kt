package com.example.secureme.presentation.dashboard

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.UserRepository
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.repository.LocationRepository
import com.example.secureme.domain.usecase.GetUserUseCase
import com.example.secureme.service.LocationService
import com.example.secureme.domain.usecase.VerifyPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val application: Application,
    private val authRepository: AuthRepository,
    private val getUserUseCase: GetUserUseCase,
    private val userRepository: UserRepository,
    private val locationRepository: LocationRepository,
    private val secureDataStore: SecureDataStore,
    private val verifyPinUseCase: VerifyPinUseCase
) : ViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user = _user.asStateFlow()

    private val _activities = MutableStateFlow<List<LoginActivity>>(emptyList())
    val activities = _activities.asStateFlow()

    val isTrackingEnabled = locationRepository.isTrackingEnabled()

    private val _isBiometricEnabled = MutableStateFlow(secureDataStore.isBiometricEnabled())
    val isBiometricEnabled = _isBiometricEnabled.asStateFlow()
    
    private val _isAppLockEnabled = MutableStateFlow(secureDataStore.isAppLockServiceEnabled())
    val isAppLockEnabled = _isAppLockEnabled.asStateFlow()

    init {
        fetchUserData()
        // TACTICAL ADJUSTMENT: 
        // Polling-based AppLockService has been decommissioned to remove persistent notifications.
        // The system now relies exclusively on the high-performance Accessibility Service (AppLockerService)
        // which operates silently without a background notification.
    }

    private fun fetchUserData() {
        val uid = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            getUserUseCase(uid).onSuccess {
                _user.value = it
            }
            
            userRepository.getRecentActivities(uid).onSuccess {
                _activities.value = it
            }
        }
    }

    fun toggleTracking() {
        viewModelScope.launch {
            val currentState = isTrackingEnabled.first()
            val newState = !currentState
            val uid = authRepository.getCurrentUser() ?: return@launch
            
            locationRepository.setTrackingEnabled(newState)
            locationRepository.updateGpsStatus(uid, newState)
            
            val intent = Intent(application, LocationService::class.java).apply {
                action = if (newState) LocationService.ACTION_START else LocationService.ACTION_STOP
            }
            
            if (newState) {
                ContextCompat.startForegroundService(application, intent)
            } else {
                application.startService(intent)
            }
        }
    }

    fun toggleAppLockService() {
        // Since we removed the polling service, we just update the preference.
        // The AppLockerService (Accessibility) will check getLockedApps() in real-time.
        val newState = !secureDataStore.isAppLockServiceEnabled()
        secureDataStore.setAppLockServiceEnabled(newState)
        _isAppLockEnabled.value = newState
    }

    fun toggleBiometric() {
        val newState = !secureDataStore.isBiometricEnabled()
        secureDataStore.setBiometricEnabled(newState)
        _isBiometricEnabled.value = newState
    }

    fun logout() {
        authRepository.signOut()
        secureDataStore.clear()
    }

    fun verifyPin(pin: String): Boolean {
        return verifyPinUseCase(pin)
    }

    fun getUserId(): String {
        return authRepository.getCurrentUser() ?: "unknown"
    }
}
