package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository

class SignUpUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> {
        return repository.signUp(email, password)
    }
}