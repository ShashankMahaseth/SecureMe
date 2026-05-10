package com.example.secureme.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.UserRepository
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.usecase.GetUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val getUserUseCase: GetUserUseCase,
    private val userRepository: UserRepository,
    private val secureDataStore: SecureDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        fetchUserData()
    }

    private fun fetchUserData() {
        val uid = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            val userResult = getUserUseCase(uid)
            val activitiesResult = userRepository.getRecentActivities(uid)
            
            if (userResult.isSuccess) {
                _uiState.value = DashboardUiState.Success(
                    user = userResult.getOrNull(),
                    recentActivities = activitiesResult.getOrDefault(emptyList())
                )
            } else {
                _uiState.value = DashboardUiState.Error("Failed to load profile")
            }
        }
    }

    fun logout() {
        authRepository.signOut()
        secureDataStore.clear()
    }
}

sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Success(
        val user: User?,
        val recentActivities: List<LoginActivity> = emptyList()
    ) : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
}
