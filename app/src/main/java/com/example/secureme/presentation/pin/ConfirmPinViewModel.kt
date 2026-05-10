package com.example.secureme.presentation.pin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.domain.usecase.SavePinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConfirmPinViewModel @Inject constructor(
    private val savePinUseCase: SavePinUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<ConfirmPinUiState>(ConfirmPinUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<ConfirmPinNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    fun confirmPin(originalPin: String, confirmedPin: String) {
        if (originalPin != confirmedPin) {
            _uiState.value = ConfirmPinUiState.Error("PINs do not match")
            return
        }

        viewModelScope.launch {
            _uiState.value = ConfirmPinUiState.Loading
            savePinUseCase(confirmedPin)
            _uiState.value = ConfirmPinUiState.Success
            _navigationEvent.emit(ConfirmPinNavigation.ToFingerprint)
        }
    }
}

sealed class ConfirmPinUiState {
    object Idle : ConfirmPinUiState()
    object Loading : ConfirmPinUiState()
    object Success : ConfirmPinUiState()
    data class Error(val message: String) : ConfirmPinUiState()
}

sealed class ConfirmPinNavigation {
    object ToFingerprint : ConfirmPinNavigation()
}
