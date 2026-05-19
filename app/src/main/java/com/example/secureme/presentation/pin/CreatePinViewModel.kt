package com.example.secureme.presentation.pin

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.core.PinValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreatePinViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val pinType: String = savedStateHandle.get<String>("pinType") ?: "auth_pin"

    private val _uiState = MutableStateFlow<CreatePinUiState>(CreatePinUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<CreatePinNavigation>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    fun onPinEntered(pin: String) {
        if (pin.length == 4) {
            if (PinValidator.isWeak(pin)) {
                _uiState.value = CreatePinUiState.Error("PIN is too weak. Avoid sequential or repeated digits.")
            } else {
                _uiState.value = CreatePinUiState.Idle
                viewModelScope.launch {
                    _navigationEvent.emit(CreatePinNavigation.ToConfirmPin(pin))
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = CreatePinUiState.Idle
    }
}

sealed class CreatePinUiState {
    object Idle : CreatePinUiState()
    data class Error(val message: String) : CreatePinUiState()
}

sealed class CreatePinNavigation {
    data class ToConfirmPin(val pin: String) : CreatePinNavigation()
}
