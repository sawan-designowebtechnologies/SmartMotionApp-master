package com.cc.SmartTraffic.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cc.SmartTraffic.data.model.AuthState
import com.cc.SmartTraffic.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for authentication operations
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    /**
     * Sign in with email and password
     */
    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Email and password cannot be empty")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = authRepository.signIn(email, password)
            _authState.value = if (result.isSuccess) {
                AuthState.Authenticated
            } else {
                AuthState.Error(result.exceptionOrNull()?.message ?: "Login failed")
            }
        }
    }

    /**
     * Sign out
     */
    fun signOut() {
        authRepository.signOut()
        _authState.value = AuthState.Idle
    }

    /**
     * Check if user is already logged in
     */
    fun checkAuthStatus() {
        _authState.value = if (authRepository.isLoggedIn()) {
            AuthState.Authenticated
        } else {
            AuthState.Idle
        }
    }

    /**
     * Reset auth state
     */
    fun resetAuthState() {
        _authState.value = AuthState.Idle
    }
}
