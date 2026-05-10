package com.example.secureme.core

sealed class UiEvent {
    data class Navigate(val route: String, val popUpTo: String? = null, val inclusive: Boolean = false) : UiEvent()
    data class ShowSnackbar(val message: String) : UiEvent()
    object NavigateUp : UiEvent()
}
