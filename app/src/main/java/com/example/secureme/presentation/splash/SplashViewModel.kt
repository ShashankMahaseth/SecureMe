package com.example.secureme.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.usecase.GetUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val getUserUseCase: GetUserUseCase,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _navigationEvent = MutableSharedFlow<SplashNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    init {
        checkAuthState()
    }

    private fun checkAuthState() {
        viewModelScope.launch {
            delay(2000)
            val uid = authRepository.getCurrentUser()
            
            if (uid != null) {
                // If local flag is missing, check Firestore (handles app re-install)
                if (!secureDataStore.isRegistered()) {
                    getUserUseCase(uid).onSuccess { user ->
                        if (user != null) {
                            secureDataStore.setRegistered(true)
                            checkPinAndNavigate()
                        } else {
                            _navigationEvent.emit(SplashNavigation.ToRegister)
                        }
                    }.onFailure {
                        _navigationEvent.emit(SplashNavigation.ToRegister)
                    }
                } else {
                    checkPinAndNavigate()
                }
            } else {
                _navigationEvent.emit(SplashNavigation.ToPhone)
            }
        }
    }

    private suspend fun checkPinAndNavigate() {
        if (secureDataStore.getPinHash() != null) {
            _navigationEvent.emit(SplashNavigation.ToPinEntry)
        } else {
            _navigationEvent.emit(SplashNavigation.ToCreatePin)
        }
    }
}

sealed class SplashNavigation {
    object ToPhone : SplashNavigation()
    object ToRegister : SplashNavigation()
    object ToCreatePin : SplashNavigation()
    object ToPinEntry : SplashNavigation()
}
