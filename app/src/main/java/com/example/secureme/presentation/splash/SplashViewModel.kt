package com.example.secureme.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _navigationEvent = MutableSharedFlow<SplashNavigation>(replay = 1)
    val navigationEvent = _navigationEvent.asSharedFlow()

    init {
        checkAuthState()
    }

    private fun checkAuthState() {
        viewModelScope.launch {
            // TACTICAL DELAY: Ensure the specialist brand animation is visible
            delay(2000L)

            // Requirement: Request tactical clearance on first deployment
            if (secureDataStore.isFirstLaunch()) {
                _navigationEvent.emit(SplashNavigation.RequestPermissions)
                return@launch
            }

            proceedToAuth()
        }
    }

    fun onPermissionsHandled() {
        secureDataStore.setFirstLaunch(false)
        viewModelScope.launch {
            proceedToAuth()
        }
    }

    private suspend fun proceedToAuth() {
        val uid = authRepository.getCurrentUser()
        if (uid != null) {
            if (secureDataStore.isRegistered()) {
                if (secureDataStore.getPinHash() != null) {
                    _navigationEvent.emit(SplashNavigation.ToPinEntry)
                } else {
                    _navigationEvent.emit(SplashNavigation.ToCreatePin)
                }
            } else {
                _navigationEvent.emit(SplashNavigation.ToRegister)
            }
        } else {
            _navigationEvent.emit(SplashNavigation.ToPhone)
        }
    }
}

sealed class SplashNavigation {
    object RequestPermissions : SplashNavigation()
    object ToPhone : SplashNavigation()
    object ToRegister : SplashNavigation()
    object ToCreatePin : SplashNavigation()
    object ToPinEntry : SplashNavigation()
}
