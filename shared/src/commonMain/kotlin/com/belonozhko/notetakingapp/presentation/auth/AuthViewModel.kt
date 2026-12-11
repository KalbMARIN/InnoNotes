package com.belonozhko.notetakingapp.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.repository.SignUpOutcome
import com.belonozhko.notetakingapp.domain.usecase.auth.SignInUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignUpUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.auth_confirm_email
import notetakingapp.shared.generated.resources.error_empty_fields
import notetakingapp.shared.generated.resources.error_sign_in
import notetakingapp.shared.generated.resources.error_sign_up
import notetakingapp.shared.generated.resources.error_unknown
import org.jetbrains.compose.resources.getString

class AuthViewModel(
    private val signInUseCase: SignInUseCase,
    private val signUpUseCase: SignUpUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    fun onEmailChange(email: String) {
        _state.update { it.copy(email = email, error = null, infoMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _state.update { it.copy(password = password, error = null, infoMessage = null) }
    }

    fun signIn() {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState.email.isBlank() || currentState.password.isBlank()) {
                val errorMsg = getString(Res.string.error_empty_fields)
                _state.update { it.copy(error = errorMsg) }
                return@launch
            }

            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            val result = signInUseCase(currentState.email, currentState.password)

            result.onSuccess {
                _state.update { it.copy(isLoading = false, isSuccess = true) }
            }.onFailure { exception ->
                val backendError = exception.message ?: getString(Res.string.error_unknown)
                val errorMsg = getString(Res.string.error_sign_in, backendError)
                _state.update { it.copy(isLoading = false, error = errorMsg) }
            }
        }
    }

    fun signUp() {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState.email.isBlank() || currentState.password.isBlank()) {
                val errorMsg = getString(Res.string.error_empty_fields)
                _state.update { it.copy(error = errorMsg) }
                return@launch
            }

            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            val result = signUpUseCase(currentState.email, currentState.password)

            result.onSuccess { outcome ->
                when (outcome) {
                    SignUpOutcome.SIGNED_IN ->
                        _state.update { it.copy(isLoading = false, isSuccess = true) }
                    // Сессии нет: остаёмся на экране входа и просим подтвердить почту
                    SignUpOutcome.CONFIRMATION_REQUIRED ->
                        _state.update {
                            it.copy(isLoading = false, infoMessage = Res.string.auth_confirm_email)
                        }
                }
            }.onFailure { exception ->
                val backendError = exception.message ?: getString(Res.string.error_unknown)
                val errorMsg = getString(Res.string.error_sign_up, backendError)
                _state.update { it.copy(isLoading = false, error = errorMsg) }
            }
        }
    }
}