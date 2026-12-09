package com.belonozhko.notetakingapp.presentation.auth

import org.jetbrains.compose.resources.StringResource

data class AuthState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: StringResource? = null, // Нейтральное сообщение, например «подтвердите почту»
    val isSuccess: Boolean = false // Флаг для успешного перехода на главный экран
)