package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository

class SignOutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.signOut()
}