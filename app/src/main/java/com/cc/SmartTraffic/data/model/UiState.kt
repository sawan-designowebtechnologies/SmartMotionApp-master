package com.cc.SmartTraffic.data.model

/**
 * Generic UI state wrapper
 */
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

/**
 * Authentication state
 */
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Authenticated : AuthState()
    data class Error(val message: String) : AuthState()
}

/**
 * Location coordinates
 */
data class LocationCoordinates(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    fun isValid(): Boolean = latitude != 0.0 && longitude != 0.0
}
