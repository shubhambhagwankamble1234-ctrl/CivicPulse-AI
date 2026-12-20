package com.mitaoe.civicpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mitaoe.civicpulse.data.local.TokenManager
import com.mitaoe.civicpulse.data.model.UserDto
import com.mitaoe.civicpulse.data.repository.ApiResult
import com.mitaoe.civicpulse.data.repository.CivicPulseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val user: UserDto? = null,
    val error: String? = null,
    val isSessionChecked: Boolean = false
)

class AuthViewModel(
    private val repository: CivicPulseRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(user = tokenManager.getCachedUser()))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun checkSession() {
        viewModelScope.launch {
            val token = tokenManager.getToken()
            if (token.isNullOrBlank()) {
                _uiState.value = AuthUiState(user = null, isSessionChecked = true)
                return@launch
            }
            when (val result = repository.fetchCurrentUser()) {
                is ApiResult.Success -> _uiState.value = AuthUiState(
                    user = result.data,
                    isSessionChecked = true
                )
                is ApiResult.Error -> _uiState.value = AuthUiState(
                    user = if (result.code == 401) null else tokenManager.getCachedUser(),
                    isSessionChecked = true,
                    error = if (result.code == 401) null else result.message
                )
            }
        }
    }

    fun register(name: String, email: String, password: String, confirmPassword: String) {
        if (name.isBlank() || email.isBlank() || password.length < 6) {
            _uiState.value = _uiState.value.copy(error = "Enter a valid name, email, and password (6+ characters).")
            return
        }
        if (password != confirmPassword) {
            _uiState.value = _uiState.value.copy(error = "Passwords do not match.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = repository.register(name, email, password)) {
                is ApiResult.Success -> _uiState.value = AuthUiState(
                    isLoading = false,
                    user = result.data,
                    isSessionChecked = true
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.message
                )
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Email and password are required.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = repository.login(email, password)) {
                is ApiResult.Success -> _uiState.value = AuthUiState(
                    isLoading = false,
                    user = result.data,
                    isSessionChecked = true
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = result.message
                )
            }
        }
    }

    fun logout() {
        repository.logout()
        _uiState.value = AuthUiState(user = null, isSessionChecked = true)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun hasSeenOnboarding(): Boolean = tokenManager.hasSeenOnboarding()

    fun markOnboardingSeen() = tokenManager.setOnboardingSeen()
}
