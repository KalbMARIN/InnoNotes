package com.belonozhko.notetakingapp.presentation.auth

data class AuthState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false // Флаг для успешного перехода на главный экран
)