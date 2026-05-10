package com.example.secureme.presentation.biometric

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FingerprintViewModel @Inject constructor(
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _navigationEvent = MutableSharedFlow<FingerprintNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    fun onBiometricSuccess() {
        secureDataStore.setBiometricEnabled(true)
        viewModelScope.launch {
            _navigationEvent.emit(FingerprintNavigation.ToDashboard)
        }
    }
}

sealed class FingerprintNavigation {
    object ToDashboard : FingerprintNavigation()
}
